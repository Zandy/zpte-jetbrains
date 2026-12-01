package com.zandy.zpte.jetbrains

import com.intellij.execution.ExecutionException
import com.intellij.execution.configurations.GeneralCommandLine
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.platform.lsp.api.ProjectWideLspServerDescriptor
import com.google.gson.JsonObject

/**
 * zpte-language-server 的 LSP server 描述符。
 *
 * - 启动命令：`<php> <zpte-lsp路径>`（php 与 server 路径取自设置，server
 *   路径为空时自动探测同仓库布局）；
 * - initializationOptions 与 server 0.2.0 契约对齐
 *   （tplDir / enginePath / delimiters，见 [ZpteInitializationOptions]）；
 * - languageId 固定 "zpte"（.zpte.htm 的扩展名是 htm，需覆写默认推断）；
 * - 通信通道：StdIO（2023.2 起支持）。
 */
class ZpteLspServerDescriptor(project: Project) : ProjectWideLspServerDescriptor(project, "ZPTE") {

  override fun isSupportedFile(file: VirtualFile): Boolean = ZpteFileType.isZpteFile(file)

  override fun createCommandLine(): GeneralCommandLine {
    val settings = project.zpteSettings
    val php = settings.phpExecutable.trim().ifEmpty { ZpteSettingsState.DEFAULT_PHP }
    val serverPath = ZpteServerPath.resolve(settings.serverPath, project.basePath)
      ?: throw ExecutionException(
        "未找到 zpte-lsp 启动脚本：请在 设置 → Languages & Frameworks → ZPTE 中配置" +
          "「zpte-lsp 启动脚本路径」（通常为 zpte-language-server/bin/zpte-lsp）"
      )
    ZptePlugin.LOG.info("启动 ZPTE LSP server：$php $serverPath")
    return GeneralCommandLine(php)
      .withParameters(serverPath)
      .withCharset(Charsets.UTF_8)
  }

  /** initializationOptions（Gson JsonObject；返回类型窄化兼容 241–263 的签名演化） */
  override fun createInitializationOptions(): JsonObject =
    ZpteInitializationOptions.build(project.zpteSettings)

  /** didOpen 的 languageId 固定为 "zpte"（server 按 zpte/html 两种语言提供服务） */
  override fun getLanguageId(file: VirtualFile): String = "zpte"
}
