# Changelog

## 0.1.4

- 指令围栏 `<!--{` / `}-->` 并入逻辑冷色（`constant.numeric`）：
  整块 `<!--{...}-->` 成为一个边界清晰的冷色逻辑块——修正 0.1.3 围栏过弱、
  逻辑块起止不明显的问题；与灰色注释、金色 HTML 标签保持明确区分。
- ZPTE 注释 `<!--{* *}-->` 的围栏也统一为注释灰，整块不再有亮暗断层。
- 指令关键字补 `as` / `with`（`loop ... as ...`、`template ... with {...}`），
  JetBrains 与 VS Code 两版语法同步。

## 0.1.3

- 高亮观感调整（语义分层，解决 `<!--{else}-->` 与 HTML 注释的视觉纠缠）：
  - 指令名 / `is` 测试 / 逻辑连接词 / 输出关键字改为冷色 `constant.numeric`
    （暗色主题青、浅色主题蓝），与暖金的 HTML 标签拉开色相；
  - 指令围栏 `<!--{` / `}-->` 降为 `punctuation`（正文色），不再成为醒目色块，
    信号留给内部的指令词；
  - ZPTE 注释 `<!--{* *}-->` 保持灰、变量粉紫、字符串绿、过滤器蓝、HTML 标签金。
  - 结果：逻辑=冷色 / 标记=暖金 / 注释=灰 / 变量=粉 / 值=绿，扫读分组更清晰。

## 0.1.2

- 恢复 HTML 基础语法高亮：根模式的 `include: text.html` 改为 `text.html.basic`
  （JetBrains 内置 html TextMate bundle 的真实 scopeName；`text.html` 不存在，
  include 静默失效，导致修复 ZPTE 高亮后 HTML 部分反而全灰）。
  标签名 / 属性名 / 属性值 / 标签标点 / DOCTYPE / 注释重新着色。

## 0.1.1

- 修复 TextMate 高亮在真实 IDE 中从未生效（LSP/文件类型正常、唯独无颜色），三处根因：
  - 语法 plist 缺 `fileTypes`：JetBrains 的 matcher 只读语法文件自身的 fileTypes，
    bundle `info.plist` 的 fileTypes 不被读取 → matcher 为空 → 无语言描述符；
  - 指令名正则使用 `(?<=^|\s)` 变长 lookbehind：Joni/Oniguruma 不支持，规则静默失配；
  - scope 名映射到默认配色方案下等于正文色的色键（variable / keyword.operator /
    punctuation.definition.tag 等）→ 分词正常但视觉全灰。
- 配色改用跨明/暗主题均有颜色的标准 scope：keyword / string / constant /
  constant.numeric / constant.character.escape / comment / entity.name.tag /
  entity.name.function / meta.tag。
- 回归护栏：单测锁定 scope 白名单与 Joni 兼容正则；沙箱自检增加离屏渲染截图
  （`-Dzpte.jetbrains.selftest=1`），可直接查看着色像素。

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
