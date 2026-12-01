package com.zandy.zpte.jetbrains

import com.intellij.openapi.diagnostic.Logger
import com.intellij.ide.plugins.PluginManagerCore
import com.intellij.openapi.extensions.PluginDescriptor
import com.intellij.openapi.extensions.PluginId

/**
 * 插件级常量与日志入口。
 */
object ZptePlugin {
  const val PLUGIN_ID = "com.zandy.zpte.jetbrains"

  val LOG: Logger = Logger.getInstance("zpte.jetbrains")

  /** 当前插件版本（取 plugin descriptor 的 version；异常时回退未知标记） */
  fun version(): String {
    return descriptor()?.version ?: "unknown"
  }

  /** 当前插件的 PluginDescriptor（未安装/测试环境可能为 null） */
  fun descriptor(): PluginDescriptor? {
    return PluginManagerCore.getPlugin(PluginId.getId(PLUGIN_ID))
  }
}
