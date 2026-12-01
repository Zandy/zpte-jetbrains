package com.zandy.zpte.jetbrains

import com.intellij.icons.AllIcons
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.platform.lsp.api.LspServer
import com.intellij.platform.lsp.api.LspServerSupportProvider
import com.intellij.platform.lsp.api.lsWidget.LspServerWidgetItem

/**
 * ZPTE 的 LSP server 支持入口（IntelliJ Platform LSP API，2023.2+）。
 *
 * - EP：`com.intellij.platform.lsp.serverSupportProvider`（plugin.xml 注册）；
 * - 打开 .zpte / .zpte.htm 文件时由平台回调 [fileOpened]，此处启动
 *   zpte-language-server（stdIO，`php <zpte-lsp>`）；
 * - 状态栏 widget 提供状态查看入口，并链接到本插件的设置页。
 *
 * 说明：2026.1.4 起 LSP API 类改名为 LspIntegrationProvider 等，
 * 旧名（本类所用）已标记过时但全版本保留可用，兼容 sinceBuild 241 目标。
 */
internal class ZpteLspServerSupportProvider : LspServerSupportProvider {

  override fun fileOpened(
    project: Project,
    file: VirtualFile,
    serverStarter: LspServerSupportProvider.LspServerStarter,
  ) {
    if (ZpteFileType.isZpteFile(file)) {
      serverStarter.ensureServerStarted(ZpteLspServerDescriptor(project))
    }
  }

  override fun createLspServerWidgetItem(
    lspServer: LspServer,
    currentFile: VirtualFile?,
  ): LspServerWidgetItem? {
    return LspServerWidgetItem(lspServer, currentFile, AllIcons.FileTypes.Text, ZpteSettingsConfigurable::class.java)
  }
}
