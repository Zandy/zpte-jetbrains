package com.zandy.zpte.jetbrains

import com.intellij.openapi.application.EDT
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.fileEditor.TextEditor
import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.ProjectActivity
import com.intellij.openapi.vfs.LocalFileSystem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * 沙箱自检活动（仅 runIde 验证用，生产默认关闭）。
 *
 * 当 IDE 进程带有系统属性 `zpte.jetbrains.selftest=1` 时，项目打开后自动打开
 * 指定文件，并输出三层诊断：
 * 1. 文件类型识别（fileType 名称）；
 * 2. TextMate descriptor 真值（bundle fileTypes → matcher → 语言描述符）；
 * 3. 全文 token 的 scope → 前景色分布（有颜色 = 高亮真实生效）。
 *
 * 属性不存在时本活动直接返回，对生产环境零影响。
 */
class ZpteSelfTestActivity : ProjectActivity {

  override suspend fun execute(project: Project) {
    if (System.getProperty("zpte.jetbrains.selftest") != "1") {
      return
    }
    val path = System.getProperty("zpte.jetbrains.selftest.file") ?: return
    // VFS 刷新是慢操作——必须离开 EDT（否则 SlowOperations 告警）
    val virtualFile = withContext(Dispatchers.IO) {
      LocalFileSystem.getInstance().refreshAndFindFileByPath(path)
    }
    if (virtualFile == null) {
      ZptePlugin.LOG.warn("自检：找不到目标文件 $path")
      return
    }
    withContext(Dispatchers.EDT) {
      val opened = FileEditorManager.getInstance(project).openFile(virtualFile, true)
      ZptePlugin.LOG.info(
        "自检：已打开 ${virtualFile.path}（fileType=${virtualFile.fileType.name}，编辑器就绪=${opened.isNotEmpty()}）"
      )
      // TextMate descriptor 真值（null = bundle fileTypes 未匹配）
      val descriptor = try {
        org.jetbrains.plugins.textmate.TextMateService.getInstance()
          .getLanguageDescriptorByFileName(virtualFile.name)
      } catch (t: Throwable) {
        ZptePlugin.LOG.warn("自检：TextMateService 不可用 " + t.message)
        null
      }
      ZptePlugin.LOG.info("自检：TextMate descriptor = " + descriptor)

      // 高亮是异步应用的——等待编辑器完成首次渲染后再采样
      delay(2000)
      val textEditor = opened.filterIsInstance<TextEditor>().firstOrNull()
      if (textEditor == null) {
        ZptePlugin.LOG.warn("自检：未取得 TextEditor，无法读取高亮属性")
        return@withContext
      }
      val editor = textEditor.editor
      val text = editor.document.text
      val hi = editor.highlighter.createIterator(0)
      val scopeColors = LinkedHashMap<String, String>()
      var count = 0
      while (!hi.atEnd() && count < 5000) {
        val fg = hi.getTextAttributes()?.foregroundColor
        val rgb = if (fg == null) "null" else "#%02x%02x%02x".format(fg.red, fg.green, fg.blue)
        val scope = tokenScopeName(hi.tokenType) ?: "?"
        scopeColors.putIfAbsent(scope, rgb)
        hi.advance()
        count++
      }
      ZptePlugin.LOG.info("自检：token 总数=$count | scope→前景色=$scopeColors")
      ZptePlugin.LOG.info("自检：编辑器就绪文本长度=" + text.length)

      // 离屏渲染编辑器为 PNG——绕过 macOS 屏幕录制权限，直接验证像素颜色
      try {
        val component = editor.contentComponent
        if (component.width > 0 && component.height > 0) {
          val image = java.awt.image.BufferedImage(
            component.width, component.height, java.awt.image.BufferedImage.TYPE_INT_RGB
          )
          val g = image.createGraphics()
          component.paint(g)
          g.dispose()
          val out = java.io.File(System.getProperty("java.io.tmpdir"), "zpte_highlight_check.png")
          javax.imageio.ImageIO.write(image, "png", out)
          ZptePlugin.LOG.info("自检：编辑器渲染截图=" + out.absolutePath + "（" + component.width + "x" + component.height + "）")
        } else {
          ZptePlugin.LOG.warn("自检：编辑器组件尺寸为 0，跳过离屏截图")
        }
      } catch (t: Throwable) {
        ZptePlugin.LOG.warn("自检：离屏渲染失败 " + t.message)
      }
    }
  }

  /** 反射读取 TextMateElementType 的 scope 名（避免依赖 TextMate 内部 API 的编译期可见性）。 */
  private fun tokenScopeName(tokenType: Any): String? {
    return try {
      val scope = tokenType.javaClass.getMethod("getScope").invoke(tokenType)
      scope?.javaClass?.getMethod("getScopeName")?.invoke(scope)?.toString()
    } catch (t: Throwable) {
      null
    }
  }
}
