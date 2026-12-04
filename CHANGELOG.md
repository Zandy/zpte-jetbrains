# Changelog

## 0.1.0

首个版本。预发布期间的 0.1.1–0.1.4 内部迭代未对外发布，已合并入此版本。

- ZPTE 文件类型：`.zpte` / `.zpte.htm`（`ZpteFileType` 实现 `TextMateBackedFileType`）
- TextMate 语法高亮（TM 规范 bundle：`info.plist` + `Syntaxes/zpte.tmLanguage`）：
  - 语法 plist 声明 `fileTypes: [zpte, zpte.htm]`——JetBrains 的扩展名 matcher
    只读语法文件自身的 `fileTypes`，bundle `info.plist` 的同名字段不参与匹配；
  - 指令名正则使用 Joni/Oniguruma 兼容形态（`(?<![\w-])`），避免变长
    lookbehind 导致的静默失配；
  - HTML 基础语法通过 `include: text.html.basic` 复用内置 html bundle；
  - 语义分层配色：逻辑层冷色（`constant.numeric`）、HTML 标记金、注释灰、
    变量粉紫、字符串绿、过滤器蓝；指令围栏与指令词同色，逻辑块边界清晰；
  - 指令关键字覆盖 `as` / `with`。
- LSP 接入：`com.intellij.platform.lsp.serverSupportProvider` 拉起
  zpte-language-server（`php <zpte-lsp>`，stdIO；server 路径支持设置与两级向上
  自动探测；initializationOptions 与 server 0.3.0 契约对齐）
- 设置页：PHP 路径 / zpte-lsp 路径 / tplDir / enginePath / 定界符四键（project 级持久化）
- 运行时验证：IntelliJ IDEA Ultimate 2025.2.2 沙箱（`runIde`）实测——插件加载 /
  fileType 注册（TextMate 接管）/ TextMate descriptor / token 着色（七色）/
  LSP 拉起 / initialize 握手 / 优雅退出；编辑器离屏渲染 PNG 像素自证
- verifyPlugin：IU-241 / 242 / 243 / 251 / 252 / 253 / 261 七版本二进制兼容校验通过
