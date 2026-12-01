package com.zandy.zpte.jetbrains

import com.intellij.openapi.diagnostic.Logger

/**
 * 插件级常量与日志入口。
 *
 * 说明：刻意不引入 PluginManagerCore / PluginId——这些 API 在不同平台版本间
 * 存在 Java 类 / Kotlin object 形态差异（verifyPlugin 实测 241 与 252 互不兼容），
 * 避免引用可让插件在 sinceBuild 241 至最新版本间保持字节码兼容。
 */
object ZptePlugin {
  const val PLUGIN_ID = "com.zandy.zpte.jetbrains"

  val LOG: Logger = Logger.getInstance("zpte.jetbrains")
}
