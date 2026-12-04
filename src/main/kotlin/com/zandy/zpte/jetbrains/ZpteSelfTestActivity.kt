package com.zandy.zpte.jetbrains

import com.intellij.openapi.application.EDT
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.ProjectActivity
import com.intellij.openapi.vfs.LocalFileSystem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 沙箱自检活动（仅 runIde 验证用，生产默认关闭）。
 *
 * 当 IDE 进程带有系统属性 `zpte.jetbrains.selftest=1` 时，项目打开后自动打开
 * 指定文件（`zpte.jetbrains.selftest.file`），从而触发：
 * 1. ZpteFileType 的文件类型识别（日志记录识别结果）；
 * 2. LspServerSupportProvider.fileOpened → LSP server 拉起。
 *
 * 这为「runIde 真实运行时验证」提供确定性证据路径；属性不存在时本活动直接返回，
 * 对生产环境零影响。
 */
class ZpteSelfTestActivity : ProjectActivity {

  override suspend fun execute(project: Project) {
    if (System.getProperty("zpte.jetbrains.selftest") != "1") {
      return
    }
    val path = System.getProperty("zpte.jetbrains.selftest.file") ?: return
    // VFS 刷新是慢操作——必须离开 EDT（否则 SlowOperations 告警；自检仅
    // runIde 生效，但保持日志干净利于证据审计）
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
      // TextMate 关联真值（诊断）：descriptor 非空 = bundle fileTypes 已匹配该文件
      val tm = try {
        org.jetbrains.plugins.textmate.TextMateService.getInstance()
          .getLanguageDescriptorByFileName(virtualFile.name)
      } catch (t: Throwable) {
        ZptePlugin.LOG.warn("自检：TextMateService 不可用 " + t.message)
        null
      }
      ZptePlugin.LOG.info("自检：TextMate descriptor = " + tm)
    }
  }
}
