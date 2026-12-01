package com.zandy.zpte.jetbrains

import com.intellij.openapi.application.PathManager
import org.jetbrains.plugins.textmate.api.TextMateBundleProvider
import org.jetbrains.plugins.textmate.api.TextMateBundleProvider.PluginBundle
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

/**
 * 向 TextMate 插件提供 ZPTE 语法 bundle。
 *
 * bundle 资源打包在插件 JAR 内（resources/textmate/zpte/），而 TextMate 引擎
 * 需要真实文件系统路径（[TextMateBundleProvider.PluginBundle.path]），因此这里
 * 首次调用时把资源解包到 IDE system 目录下的缓存目录（随插件版本隔离，
 * 升级后自动重拷，避免旧语法残留）。
 *
 * bundle 为 VSCode 扩展形态：package.json（languages + grammars 声明）+
 * syntaxes/zpte.tmLanguage.json（scopeName: text.html.zpte）。
 */
class ZpteBundleProvider : TextMateBundleProvider {

  override fun getBundles(): List<PluginBundle> {
    val bundleDir = ensureBundleOnDisk()
    return if (bundleDir != null) {
      listOf(PluginBundle(BUNDLE_NAME, bundleDir))
    } else {
      ZptePlugin.LOG.warn("ZPTE TextMate bundle 解包失败，语法高亮将不可用（语义能力不受影响）")
      emptyList()
    }
  }

  /**
   * 把 JAR 内的 bundle 资源解包到磁盘缓存目录。
   * 目录结构：`<idea.system.path>/zpte-jetbrains-textmate/<pluginVersion>/zpte/`。
   */
  private fun ensureBundleOnDisk(): Path? {
    return try {
      val version = ZptePlugin.version()
      val bundleDir = Path.of(PathManager.getSystemPath())
        .resolve(SYSTEM_DIR_NAME).resolve(version).resolve(BUNDLE_NAME)
      for (resource in BUNDLE_RESOURCES) {
        val target = bundleDir.resolve(resource)
        if (!Files.isRegularFile(target)) {
          val input = javaClass.classLoader.getResourceAsStream("$RESOURCE_ROOT/$resource")
            ?: return null // 资源缺失（打包异常）：整体放弃，交给调用方记录告警
          Files.createDirectories(target.parent)
          input.use { stream -> Files.copy(stream, target, StandardCopyOption.REPLACE_EXISTING) }
        }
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

    /** bundle 内资源清单（相对 [RESOURCE_ROOT]） */
    val BUNDLE_RESOURCES = listOf(
      "package.json",
      "syntaxes/zpte.tmLanguage.json",
    )

    private const val SYSTEM_DIR_NAME = "zpte-jetbrains-textmate"
  }
}
