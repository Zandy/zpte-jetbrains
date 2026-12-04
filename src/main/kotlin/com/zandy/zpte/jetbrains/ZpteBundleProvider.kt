package com.zandy.zpte.jetbrains

import com.intellij.openapi.application.PathManager
import org.jetbrains.plugins.textmate.api.TextMateBundleProvider
import org.jetbrains.plugins.textmate.api.TextMateBundleProvider.PluginBundle
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.Comparator

/**
 * 向 TextMate 插件提供 ZPTE 语法 bundle。
 *
 * bundle 资源打包在插件 JAR 内（resources/textmate/zpte/），而 TextMate 引擎
 * 需要真实文件系统路径（[TextMateBundleProvider.PluginBundle.path]），因此
 * 每次调用都把资源解包覆盖到 IDE system 目录下的固定缓存目录（bundle 仅数 KB，
 * 覆盖拷贝开销可忽略；同时天然规避插件升级后的旧语法残留问题）。
 *
 * bundle 为 VSCode 扩展形态：package.json（languages + grammars 声明）+
 * syntaxes/zpte.tmLanguage.json（scopeName: text.html.zpte）。
 */
class ZpteBundleProvider : TextMateBundleProvider {

  override fun getBundles(): List<PluginBundle> {
    val bundleDir = ensureBundleOnDisk()
    ZptePlugin.LOG.info("[诊断] getBundles 被调用：bundleDir=" + bundleDir)
    return if (bundleDir != null) {
      listOf(PluginBundle(BUNDLE_NAME, bundleDir))
    } else {
      ZptePlugin.LOG.warn("ZPTE TextMate bundle 解包失败，语法高亮将不可用（语义能力不受影响）")
      emptyList()
    }
  }

  /**
   * 把 JAR 内的 bundle 资源解包覆盖到磁盘缓存目录：
   * `<idea.system.path>/zpte-jetbrains-textmate/zpte/`。
   */
  private fun ensureBundleOnDisk(): Path? {
    return try {
      val bundleDir = Path.of(PathManager.getSystemPath()).resolve(SYSTEM_DIR_NAME).resolve(BUNDLE_NAME)
      // 先清后解包：升级时旧形态文件（如 VSCode package.json）不残留——
      // TextMate 引擎会扫描 Syntaxes 目录，残留旧语法可能造成重复注册
      if (Files.exists(bundleDir)) {
        Files.walk(bundleDir).sorted(Comparator.reverseOrder()).forEach { Files.deleteIfExists(it) }
      }
      for (resource in BUNDLE_RESOURCES) {
        val target = bundleDir.resolve(resource)
        val input = javaClass.classLoader.getResourceAsStream("$RESOURCE_ROOT/$resource")
          ?: return null // 资源缺失（打包异常）：整体放弃，交给调用方记录告警
        Files.createDirectories(target.parent)
        input.use { stream -> Files.copy(stream, target, StandardCopyOption.REPLACE_EXISTING) }
      }
      bundleDir
    } catch (e: Exception) {
      ZptePlugin.LOG.warn("ZPTE TextMate bundle 解包异常：" + e.message, e)
      null
    }
  }

  companion object {
    const val BUNDLE_NAME = "zpte"
    const val RESOURCE_ROOT = "textmate/zpte"

    /** bundle 内资源清单（相对 [RESOURCE_ROOT]）——TM bundle 规范形态：
     * Info.plist（fileTypes/scopeName 声明）+ Syntaxes 目录下的 .tmLanguage
     * 语法（XML plist；JetBrains TextMate 引擎不识别 VSCode 的 package.json 形态） */
    val BUNDLE_RESOURCES = listOf(
      "info.plist",
      "Syntaxes/zpte.tmLanguage",
    )

    private const val SYSTEM_DIR_NAME = "zpte-jetbrains-textmate"
  }
}
