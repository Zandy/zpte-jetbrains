# Changelog

## 0.2.3 — 2026-12-17

- 修复 `.zpte.htm` 文件中 `<!--{...}-->` 指令无 ZPTE 高亮（整段呈灰色 HTML 注释）的问题：
  根因是 `extensions="zpte;zpte.htm"` 在平台文件类型查表中只按末级 `.htm` 命中内置
  `HtmlFileType`，导致 `TextMateFileDetector` 拒绝接管；现改为
  `extensions="zpte"` + `patterns="*.zpte.htm"`（通配符优先于末级后缀命中）
- `info.plist` 扩展名补齐 `zpte.htm`，与 `Syntaxes/zpte.tmLanguage` 保持一致
- 测试收紧：断言 `.zpte.htm` 归属 `ZPTE` 文件类型且描述符为 `text.html.zpte`，
  新增真实 `EditorHighlighterFactory` 链路回归（指令 token 带 `constant.numeric` 前景色、
  无 `XML_COMMENT`）

## 0.2.2 — 2026-12-17

- 沙箱示例模板统一改为 `.zpte.htm` 后缀：`sandbox-project/sample.zpte.htm` 与
  `sandbox-project/partials/footer.zpte.htm`，同步更新模板包含路径、
  `runIde` 自检默认打开文件与 README；README 补充模板后缀推荐说明

## 0.2.1 — 2026-12-16

- 对齐引擎 v1.22.0 语法面：指令关键字补 `props`，属性规则支持裸 `defer`
  （严格边界，不误染 `$row.defer` / `data-defer`），测试断言收紧至属性键规则本身
- 修正沙箱示例：模板包含改用合法 `template` 指令（`include` 仅用于 PHP 文件），
  并补齐 `sandbox-project/partials/footer.htm` 页脚
- README 修正 `runIde` 沙箱为 IntelliJ IDEA Ultimate 并说明测试范围含平台集成测试；
  KDoc 资源路径对齐 `Syntaxes/zpte.tmLanguage`

## 0.2.0 — 2026-12-11

- TextMate bundle 转为 TM 规范形态（`info.plist` + `Syntaxes/zpte.tmLanguage`）：
  修复语法高亮此前未生效的根因；语法 plist 声明 `fileTypes: [zpte, zpte.htm]`，
  指令正则使用 Joni/Oniguruma 兼容形态（避免变长 lookbehind 静默失配），
  HTML 基础语法经 `include: text.html.basic` 复用内置 bundle
- 语义分层配色：逻辑层冷色、HTML 标记金、注释灰、变量粉紫、字符串绿、过滤器蓝；
  指令围栏与指令词同色；覆盖 `as` / `with`
- 指令枚举追平引擎 v1.19（component / slot / embed 等），补 ICU 复数/选择块
  与 {|函数输出} 高亮
- Markdown 代码栅栏展示上下文：栅栏内零高亮，与 VSCode 扩展同步
- LSP initializationOptions 契约随 server 0.3.1 → 0.5.0 演进（设置四键；
  pullDiagnostics 为 server 侧可选能力，本插件暂未下发）；文档口径同步至 0.6.1
- 插件图标、自检 Activity EDT 修复、README 双语单文件化
- 0.1.1–0.1.4 为未对外单发的内部迭代，改动随 0.2.0 首次对外交付

## 0.1.0

首个版本。

- ZPTE 文件类型：`.zpte` / `.zpte.htm`（`ZpteFileType` 实现 `TextMateBackedFileType`）
- TextMate 语法高亮（`textmate/zpte` 包形态：`package.json` +
  `syntaxes/zpte.tmLanguage.json`）
- LSP 接入：`com.intellij.platform.lsp.serverSupportProvider` 拉起
  zpte-language-server（`php <zpte-lsp>`，stdIO；server 路径支持设置与两级向上
  自动探测；initializationOptions 按 server 0.2.0 契约下发）
- 设置页：PHP 路径 / zpte-lsp 路径 / tplDir / enginePath / 定界符四键（project 级持久化）
- verifyPlugin：IU-241 / 242 / 243 / 251 / 252 / 253 / 261 七版本二进制兼容校验通过
