package com.zandy.zpte.jetbrains

import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.project.Project

/**
 * ZPTE 插件设置（project 级持久化，存于 `.idea/zpte.xml` / 沙箱 config/zpte.xml）。
 *
 * 各项与 zpte-language-server 0.2.0 的 initializationOptions 契约对齐：
 * `{"zpte": {"tplDir": ..., "enginePath": ..., "delimiters": {...}}}`。
 * 定界符默认值 = 引擎默认组合（<!--{ }--> / { }）。
 */
@Service(Service.Level.PROJECT)
@State(name = "ZpteSettings", storages = [Storage("zpte.xml")])
class ZpteSettingsState {
  /** PHP 可执行路径（默认走 PATH 中的 php） */
  var phpExecutable: String = "php"

  /** zpte-lsp 启动脚本路径；空则自动探测 ../zpte-language-server/bin/zpte-lsp */
  var serverPath: String = ""

  /** 模板根目录（include/extends/template 跳转解析基准） */
  var tplDir: String = ""

  /** 引擎 Template.php 路径；空则由 server 自行探测 */
  var enginePath: String = ""

  /** 逻辑定界符左（默认 <!--{） */
  var logicLeft: String = DEFAULT_LOGIC_LEFT

  /** 逻辑定界符右（默认 }-->） */
  var logicRight: String = DEFAULT_LOGIC_RIGHT

  /** 输出定界符左（默认 {） */
  var varLeft: String = DEFAULT_VAR_LEFT

  /** 输出定界符右（默认 }） */
  var varRight: String = DEFAULT_VAR_RIGHT

  companion object {
    const val DEFAULT_LOGIC_LEFT = "<!--{"
    const val DEFAULT_LOGIC_RIGHT = "}-->"
    const val DEFAULT_VAR_LEFT = "{"
    const val DEFAULT_VAR_RIGHT = "}"
    const val DEFAULT_PHP = "php"
  }
}

/** ZpteSettingsState 的服务入口（习惯用法别名） */
val Project.zpteSettings: ZpteSettingsState
  get() = getService(ZpteSettingsState::class.java)
