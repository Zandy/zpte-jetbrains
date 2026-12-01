# Changelog

## 0.1.0

- ZPTE 文件类型注册：`.zpte` / `.zpte.htm`
- TextMate 语法高亮（bundle 复制自 zpte-vscode，经 `com.intellij.textmate.bundleProvider` 加载；
  `ZpteFileType` 实现 `TextMateBackedFileType`，高亮开箱即用）
- LSP 接入：`com.intellij.platform.lsp.serverSupportProvider` 扩展点拉起
  zpte-language-server（`php <zpte-lsp>`，stdIO；server 路径支持设置与两级向上自动探测）
- initializationOptions 按 server 0.2.0 契约下发（tplDir / enginePath / 定界符四键）
- 设置页：PHP 路径 / zpte-lsp 路径 / tplDir / enginePath / 定界符四键（project 级持久化）
- 运行时验证：IDEA Ultimate 2025.2.2 沙箱实测——插件加载 / fileType 注册（TextMate 接管）/
  LSP server 拉起 / initialize 握手（server 0.2.0 进入 Running）全部通过（详见 README「运行时验证」）
- verifyPlugin 通过：IU-241 / 242 / 243 / 251 / 252 / 253 / 261 七版本二进制兼容校验，
  失败级别内零问题（发现并修复 PluginId 跨版本形态差异导致的真实兼容性问题）
