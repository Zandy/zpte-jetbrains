package com.zandy.zpte.jetbrains

import com.intellij.openapi.options.BoundConfigurable
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.DialogPanel
import com.intellij.ui.dsl.builder.panel
import com.intellij.ui.dsl.builder.bindText

/**
 * 设置页：Settings → Languages & Frameworks → ZPTE。
 *
 * 可配置项（与 zpte-language-server 0.2.0 契约对齐）：
 * - PHP 可执行路径（默认 php，走 PATH）
 * - zpte-lsp 启动脚本路径（为空时自动探测同级 zpte-language-server）
 * - tplDir 模板根目录
 * - enginePath 引擎 Template.php 路径
 * - 定界符四键（logicLeft / logicRight / varLeft / varRight）
 *
 * 注意：定界符与路径在 LSP initialize 时一次性下发，修改后需重启语言服务
 * （IDE 重启或重新打开文件）生效。
 */
class ZpteSettingsConfigurable(project: Project) : BoundConfigurable("ZPTE") {

  // bindText 通过 Kotlin 属性引用双向绑定：isModified/apply/reset 由
  // BoundConfigurable 基类委托给面板处理，无需手动覆写。
  private val state = project.zpteSettings

  override fun createPanel(): DialogPanel {
    return panel {
      group("语言服务（zpte-language-server）") {
        row("PHP 可执行路径：") {
          textField().bindText(state::phpExecutable)
            .comment("php 可执行文件路径；留空使用 PATH 中的 php")
        }
        row("zpte-lsp 启动脚本路径：") {
          textField().bindText(state::serverPath)
            .comment("zpte-language-server/bin/zpte-lsp 的绝对路径；留空时自动探测项目同级的 zpte-language-server 仓库")
        }
      }
      group("模板解析") {
        row("模板根目录（tplDir）：") {
          textField().bindText(state::tplDir)
            .comment("include / extends / template 跳转的解析基准目录")
        }
        row("引擎路径（enginePath）：") {
          textField().bindText(state::enginePath)
            .comment("php-template-engine 的 Template.php；留空时由语言服务自动定位")
        }
      }
      group("定界符（需与服务端引擎常量一致）") {
        row("逻辑定界符左：") { textField().bindText(state::logicLeft) }
        row("逻辑定界符右：") { textField().bindText(state::logicRight) }
        row("输出定界符左：") { textField().bindText(state::varLeft) }
        row("输出定界符右：") { textField().bindText(state::varRight) }
          .comment("默认组合：<!--{ }--> 与 { }；空串或含换行的值会被语言服务拒绝并回退默认")
      }
    }
  }
}
