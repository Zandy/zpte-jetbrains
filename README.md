English | [中文](#zpte-jetbrains中文版)

# zpte-jetbrains

**JetBrains IDE plugin** for the ZPTE template language: TextMate syntax highlighting works out of the box, while semantic capabilities — diagnostics, completion, hover, go-to-definition, outline, folding — are **supplied uniformly by the standalone zpte-language-server** (a stdIO JSON-RPC Language Server implemented in PHP). This plugin is the **LSP bridge** on the JetBrains platform — one backend, zero drift across IDEs.

## Supported IDEs

| Requirement | Details |
| --- | --- |
| Minimum version | **2024.1** (`sinceBuild 241`; the LSP API has been available since 2023.2 — 241 chosen conservatively for stability) |
| Applicable products | Commercial IDEs with a built-in LSP client: IntelliJ IDEA Ultimate, PhpStorm, WebStorm, PyCharm Professional, GoLand, CLion, DataGrip, RubyMine, RustRover, etc. |
| Not applicable | IntelliJ IDEA Community (**verified in practice: its distribution does not include the LSP module** — `com.intellij.modules.lsp` does not exist, so the plugin auto-disables and does not load); Android Studio likewise |
| Runtime dependencies | PHP 5.6+ (same constraint as zpte-language-server), a zpte-language-server checkout (started via `php bin/zpte-lsp`) |

## Installation (install the plugin zip from disk)

1. Build the plugin package: `./gradlew buildPlugin`; the artifact lands at `build/distributions/zpte-jetbrains-<version>.zip`;
2. In the IDE: **Settings → Plugins → ⚙ → Install Plugin from Disk...**, pick that zip;
3. Restart the IDE.

## Configuration

**Settings → Languages & Frameworks → ZPTE** (project-level settings, stored in `.idea/zpte.xml`):

| Setting | Default | Description |
| --- | --- | --- |
| PHP executable path | `php` | PHP used to launch the language service; leave empty to use PATH |
| zpte-lsp launcher script path | (empty) | Absolute path to `zpte-language-server/bin/zpte-lsp`; when left empty the plugin **auto-detects** a `zpte-language-server` checkout in sibling/subdirectories of the project (ZPTE sibling-layout convention) |
| Template root directory (tplDir) | (empty) | Resolution base for `include` / `extends` / `template` jumps; sent to the server as `zpte.tplDir` |
| Engine path (enginePath) | (empty) | php-template-engine's `Template.php`; if empty the server probes it itself |
| Logic delimiter left/right | `<!--{` / `}-->` | Sent to the server as `zpte.delimiters.logicLeft/logicRight` |
| Output delimiter left/right | `{` / `}` | Sent to the server as `zpte.delimiters.varLeft/varRight` |

initializationOptions contract (strictly aligned with zpte-language-server 0.6.1 `src/Handlers.php`):

```json
{"zpte": {"tplDir": "...", "enginePath": "...",
  "delimiters": {"logicLeft": "...", "logicRight": "...", "varLeft": "...", "varRight": "..."}}}
```

- Empty `tplDir` / `enginePath` are **not sent** (the server probes with its own default logic);
- The four delimiter keys are always sent in full and validated key-by-key on the server side (empty strings / values containing NUL or newlines fall back to defaults);
- Delimiters and paths are configured once at LSP `initialize` — **after changing settings you must restart the language service** (reopen the file or restart the IDE) for them to take effect; diagnostics always reflect the engine's constant configuration (a server contract boundary).

Template suffix recommendation: use **`.zpte.htm`** for new templates (previewable directly as HTML in a browser, with a dedicated file type); **`.zpte`** works out of the box for pure IDE projects; plain `.htm` is kept for backward compatibility and is not taken over by the plugin (you can associate it manually in `Settings → Editor → File Types` if needed).

## Architectural position

IDE support for ZPTE is **LSP-centric**:

```
            ┌──────────────────────────────────────┐
            │          zpte-language-server        │
            │  (PHP stdIO JSON-RPC, sole semantic backend)  │
            │  diagnostics/completion/hover/definition/outline/folding/semantic coloring │
            └───────────────▲──────────────────────┘
                            │ LSP (StdIO)
   ┌────────────────────────┼────────────────────────┐
   │ VSCode (zpte-vscode)   │ JetBrains (this plugin)  │  Zed / Vim / Neovim ...
   │ vscode-languageclient  │ IntelliJ LSP API       │  their own LSP clients
   └────────────────────────┴────────────────────────┘
```

This plugin itself does only two things:

1. **Language registration + TextMate highlighting**: `ZpteFileType` (`.zpte` / `.zpte.htm`) implements
   the `TextMateBackedFileType` marker interface; the bundle ships with the plugin in TM spec form
   (`info.plist` + `Syntaxes/zpte.tmLanguage`); the syntax is maintained from the same source as
   zpte-vscode, with the JetBrains side adapting matcher/fileTypes, the HTML base-grammar include,
   and color mapping;
2. **The LSP bridge for JetBrains**: implements the `com.intellij.platform.lsp.serverSupportProvider`
   extension point (`LspServerSupportProvider.fileOpened` → `ensureServerStarted`), launching
   `php <zpte-lsp>` according to settings and sending initializationOptions.

Implementation and evolution of all semantic capabilities live in the single zpte-language-server
repo; IDE clients see zero drift.

## Feature coverage (determined by the LSP API version)

| Capability | IDE version required | Notes |
| --- | --- | --- |
| Diagnostics (error/warning highlights + quick fixes) | 2023.2+ | server `publishDiagnostics` push (ZPTE1xx: ZPTE100–ZPTE107 / ZPTE110) |
| Code completion | 2023.2+ | Directives / filters / is tests |
| Go to definition | 2023.2+ | include / extends / template paths |
| Hover documentation | 2023.3+ | Directives / filters / is tests (bilingual Chinese-English) |
| Semantic coloring | 2024.2+ | `textDocument/semanticTokens/full` (layered over TextMate) |
| Document outline / breadcrumbs | 2025.3+ | `textDocument/documentSymbol` |
| Code folding | 2025.2.2+ | `textDocument/foldingRange` |

The IDE side automatically enables the subset available for its version; capabilities beyond
coverage degrade silently (TextMate highlighting is always available).

## Troubleshooting

- **LSP not launched / no diagnostics**: open `idea.log` via `Help | Show Log` and search for
  `zpte.jetbrains` or `starting LSP server`; this plugin's log prefix is `zpte.jetbrains` (in Chinese);
- **Protocol-level logging**: under `Help | Diagnostic Tools | Debug Log Settings…` add
  `#com.intellij.platform.lsp`, reproduce the issue, and the full LSP traffic becomes visible;
- **Server status**: the status bar **Language Services** widget shows the server's run status;
  clicking it jumps to the settings page.

## Build & development

```bash
./gradlew buildPlugin   # produces build/distributions/*.zip
./gradlew runIde        # launches an IntelliJ IDEA Ultimate 2025.2.2 sandbox to test the plugin live
./gradlew test          # unit + IntelliJ Platform integration tests (initializationOptions / server path
                        # probing + TextMate bundle provider/readBundle/fileType/grammar/language descriptors)
./gradlew verifyPlugin  # Plugin Verifier compatibility check (downloads IDEs, slower)
```

Requirements: JDK 17+ (Gradle daemon) + JDK 21 toolchain (auto-downloaded for compilation via the
foojay resolver). If the Gradle distribution service is unreachable: a mirror is already
configured in `gradle-wrapper.properties`.

`test` covers both pure-logic unit tests and `BasePlatformTestCase` integration tests running on the
IntelliJ IDEA Ultimate 2025.2.2 platform test runtime (TextMate bundle unpacking, `readBundle` parsing,
bundle provider extension point, ZPTE file type, grammar scope guards and both-extension language
descriptors); live LSP process interaction is not part of `test` and is verified via the `runIde` sandbox.

## Runtime verification (sandbox-tested)

**Verified live in an IntelliJ IDEA Ultimate 2025.2.2 sandbox** (`./gradlew runIde`, not merely
compile-time verification). Full evidence chain (verbatim excerpts from `idea.log`):

> Captured during the 0.1.0 / 0.3.0 era; the initializationOptions contract remains forward-compatible with later server versions.

| Verification item | Evidence (idea.log) | Result |
| --- | --- | --- |
| Plugin loaded | `PluginMainDescriptor(name=ZPTE, id=com.zandy.zpte.jetbrains, version=0.1.0, ...)` | ✅ |
| File type registered + TextMate takeover | `自检：已打开 .../sample.zpte（fileType=textmate，编辑器就绪=true）` — `ZpteFileType implements TextMateBackedFileType` is taken over by the TextMate engine under the `text.html.zpte` grammar, i.e. the highlight chain is active | ✅ |
| LSP server launched | `ZpteLspServerDescriptor@sandbox-project: starting LSP server: php [.../zpte-language-server/bin/zpte-lsp]` (server path auto-detection hit) | ✅ |
| Process actually started | `STDERR: [17:50:46] 客户端已就绪（initialized）` (the zpte-language-server process banner captured by the IDE) | ✅ |
| initialize handshake complete | `LSP server initialized in 0.202s, name = zpte-language-server, version = 0.3.0` (initializationOptions delivered, capability declaration complete, Running state entered) | ✅ |
| HTML base syntax coloring | `entity.name.tag.html=#d5b778` (tag names), `string.quoted.double.html=#6aab73` (attribute values), `entity.other.attribute-name.html=#bababa` (attribute names) — `include: text.html.basic` matched the built-in HTML bundle | ✅ |
| ZPTE syntax highlighting actually coloring | `token 总数=149 \| scope→前景色={constant.numeric=#2aacb8（指令/围栏/运算符）, constant=#c77dbb（变量）, entity.name.tag.html=#d5b778（HTML 标签）, string=#6aab73, entity.name.function=#56a8f5（过滤器）, punctuation=#bcbec4（输出花括号）, comment=#7a7e85}` (directive/fence/operator, variable, HTML tag, filter, output braces), with an offscreen-rendered editor PNG emitted as self-proof | ✅ |

Verification method (reproducible): `./gradlew runIde` injects `-Dzpte.jetbrains.selftest=1`
and the self-check file path into the IDE process, and passes the sandbox project directory as a
launch argument; the in-plugin `ZpteSelfTestActivity` (off by default, active only when that
property exists) automatically opens `sandbox-project/sample.zpte.htm` after the project opens,
leaving definitive evidence of fileType recognition and LSP launch in `idea.log`. Production
installs are unaffected by this self-check.

Issues found and fixed during live testing (all regression-verified):

1. The `com.intellij.modules.ultimate` dependency was disabled by the Gradle plugin in the
   unlicensed sandbox, so the plugin did not load — the final depends set converged to
   `platform + textmate + lsp` (the `lsp` module is the actual capability gate);
2. The IDEA Community distribution has no `com.intellij.modules.lsp` module (verified live);
   both the sandbox and the target runtime were unified to commercial IDEs (this table is from
   IDEA Ultimate live testing);
3. Server path auto-detection missed in the subproject layout — probing was extended two levels up.

**Plugin Verifier binary-compatibility check (verifyPlugin) passed**: covering the seven versions
IU-241 / 242 / 243 / 251 / 252 / 253 / 261 with zero problems at failure level. The check surfaced
and led to fixing one real compatibility issue (`PluginId` is a Java class in 241 and a Kotlin
object in 252+; directly referencing its Companion triggers NoSuchFieldError on older versions —
replaced with an implementation that avoids that API). Two classes of non-failure notices remain
in the report, both known limitations: `com.intellij.modules.lsp` is a product-level module not
covered by the verifier's bundled-plugins search location (runtime verified fine as above); the
LSP API is officially annotated `@ApiStatus.Experimental` (industry-wide for LSP plugins; 251+
versions no longer flag it).

Known boundary: the in-editor **interactive experience** (completion popup feel, diagnostic
latency, hover layout) cannot be assessed automatically and follows standard JetBrains LSP client
behavior; this plugin's LSP chain (process launch, handshake, config delivery) has been live-tested
as above.

## Related repositories

- [php-template-engine](../php-template-engine): the ZPTE engine (final source of truth for diagnostics)
- [zpte-language-server](../zpte-language-server): the unified Language Server (this plugin's backend)
- [zpte-vscode](../zpte-vscode): VSCode extension (source of this plugin's TextMate syntax)
- zpte-zed / zpte-vim: other editor integrations

## License

MIT

---

[English](#zpte-jetbrains) | 中文

# zpte-jetbrains（中文版）

ZPTE 模板语言的 **JetBrains IDE 插件**：TextMate 语法高亮开箱即用，诊断、补全、悬停、
跳转、大纲、折叠等**语义能力统一由独立的 zpte-language-server 供给**（PHP 实现的
stdIO JSON-RPC Language Server），本插件是 JetBrains 平台的 **LSP 桥**——单后端，
全 IDE 零漂移。

## 适用 IDE

| 要求 | 说明 |
| --- | --- |
| 最低版本 | **2024.1**（`sinceBuild 241`；LSP API 自 2023.2 起可用，241 起选择保守稳定） |
| 适用产品 | IntelliJ IDEA Ultimate、PhpStorm、WebStorm、PyCharm Professional、GoLand、CLion、DataGrip、RubyMine、RustRover 等内置 LSP client 的商业 IDE |
| 不适用 | IntelliJ IDEA Community（**实测确认其发行版不含 LSP 模块**，`com.intellij.modules.lsp` 不存在，插件自动禁用不加载）、Android Studio 同理 |
| 运行时依赖 | PHP 5.6+（与 zpte-language-server 同款约束）、zpte-language-server 仓库（`php bin/zpte-lsp` 启动） |

## 安装（从磁盘安装插件 zip）

1. 构建插件包：`./gradlew buildPlugin`，产物在 `build/distributions/zpte-jetbrains-<version>.zip`；
2. IDE 内：**Settings → Plugins → ⚙ → Install Plugin from Disk...**，选择该 zip；
3. 重启 IDE。

## 配置

**Settings → Languages & Frameworks → ZPTE**（project 级配置，存于 `.idea/zpte.xml`）：

| 配置项 | 默认值 | 说明 |
| --- | --- | --- |
| PHP 可执行路径 | `php` | 启动语言服务所用 PHP；留空走 PATH |
| zpte-lsp 启动脚本路径 | （空） | `zpte-language-server/bin/zpte-lsp` 绝对路径；**留空时自动探测**项目同级/子目录的 `zpte-language-server` 仓库（ZPTE 系列并列布局约定） |
| 模板根目录（tplDir） | （空） | `include` / `extends` / `template` 跳转的解析基准；下发给 server 的 `zpte.tplDir` |
| 引擎路径（enginePath） | （空） | php-template-engine 的 `Template.php`；留空由 server 自行探测 |
| 逻辑定界符左/右 | `<!--{` / `}-->` | 下发给 server 的 `zpte.delimiters.logicLeft/logicRight` |
| 输出定界符左/右 | `{` / `}` | 下发给 server 的 `zpte.delimiters.varLeft/varRight` |

initializationOptions 契约（与 zpte-language-server 0.6.1 `src/Handlers.php` 严格对齐）：

```json
{"zpte": {"tplDir": "...", "enginePath": "...",
  "delimiters": {"logicLeft": "...", "logicRight": "...", "varLeft": "...", "varRight": "..."}}}
```

- `tplDir` / `enginePath` 为空时**不下发**（server 按自身默认逻辑探测）；
- 定界符四键全量下发，server 端逐键校验（空串 / 含 NUL 或换行回退默认）；
- 定界符与路径在 LSP `initialize` 时一次性配置——**修改设置后需重启语言服务**
  （重新打开文件或重启 IDE）生效；诊断始终反映引擎常量配置（server 契约边界）。

模板后缀推荐：新增模板推荐 **`.zpte.htm`**（浏览器可直接以 HTML 预览 + 专属文件类型）；
纯 IDE 项目也可用 **`.zpte`**（全端零配置）；普通 `.htm` 保留向后兼容，插件不主动接管
（如需可在 `Settings → Editor → File Types` 手动关联）。

## 架构定位

ZPTE 的 IDE 支持以 **LSP 为中心**：

```
            ┌──────────────────────────────────────┐
            │          zpte-language-server        │
            │   （PHP stdIO JSON-RPC，唯一语义后端）│
            │  诊断/补全/悬停/跳转/大纲/折叠/语义着色│
            └───────────────▲──────────────────────┘
                            │ LSP (StdIO)
   ┌────────────────────────┼────────────────────────┐
   │ VSCode (zpte-vscode)   │ JetBrains (本插件)     │  Zed / Vim / Neovim ...
   │ vscode-languageclient  │ IntelliJ LSP API       │  各自的 LSP client
   └────────────────────────┴────────────────────────┘
```

本插件自身只做两件事：

1. **语言注册 + TextMate 高亮**：`ZpteFileType`（`.zpte` / `.zpte.htm`）实现
   `TextMateBackedFileType` 标记接口，bundle 以 TM 规范形态随插件分发
   （`info.plist` + `Syntaxes/zpte.tmLanguage`）；语法与 zpte-vscode 同源维护，
   JetBrains 侧做 matcher/fileTypes、HTML 基础语法 include 与配色适配；
2. **JetBrains 的 LSP 桥**：实现 `com.intellij.platform.lsp.serverSupportProvider`
   扩展点（`LspServerSupportProvider.fileOpened` → `ensureServerStarted`），按设置
   拉起 `php <zpte-lsp>` 并下发 initializationOptions。

语义能力的实现与演进全部在 zpte-language-server 单仓库内完成，各 IDE 客户端零漂移。

## 功能覆盖（由 LSP API 版本决定）

| 能力 | IDE 版本要求 | 说明 |
| --- | --- | --- |
| 诊断（错误/警告高亮 + 快速修复） | 2023.2+ | server `publishDiagnostics` 推送（ZPTE1xx：ZPTE100–ZPTE107 / ZPTE110） |
| 代码补全 | 2023.2+ | 指令 / 过滤器 / is 测试 |
| 跳转定义 | 2023.2+ | include / extends / template 路径 |
| 悬停文档 | 2023.3+ | 指令 / 过滤器 / is 测试（中英双语） |
| 语义着色 | 2024.2+ | `textDocument/semanticTokens/full`（与 TextMate 叠加） |
| 文档大纲 / 面包屑 | 2025.3+ | `textDocument/documentSymbol` |
| 代码折叠 | 2025.2.2+ | `textDocument/foldingRange` |

IDE 侧按版本自动启用可用子集，未覆盖版本能力静默降级（TextMate 高亮始终可用）。

## 排查

- **LSP 未拉起 / 无诊断**：`Help | Show Log` 打开 `idea.log`，搜索 `zpte.jetbrains`
  或 `starting LSP server`；本插件日志前缀为 `zpte.jetbrains`（中文）；
- **协议级日志**：`Help | Diagnostic Tools | Debug Log Settings…` 添加
  `#com.intellij.platform.lsp` 后重现问题，可看到完整 LSP 报文；
- **server 状态**：状态栏 **Language Services** widget 显示 server 运行状态，
  点击可跳到设置页。

## 构建与开发

```bash
./gradlew buildPlugin   # 产出 build/distributions/*.zip
./gradlew runIde        # 启动 IntelliJ IDEA Ultimate 2025.2.2 沙箱实测插件
./gradlew test          # 单测 + IntelliJ 平台集成测试（initializationOptions / server 路径探测，
                        # 以及 TextMate bundle provider/readBundle/文件类型/语法作用域/语言描述符）
./gradlew verifyPlugin  # Plugin Verifier 兼容性校验（需下载 IDE，较慢）
```

要求：JDK 17+（Gradle daemon）+ JDK 21 toolchain（foojay resolver 自动下载供给编译）。
无法直连 Gradle 分发服务时：可使用镜像（`gradle-wrapper.properties` 已配置）。

`test` 同时包含纯逻辑单测与基于 `BasePlatformTestCase` 的 IntelliJ 平台集成测试（运行于
IntelliJ IDEA Ultimate 2025.2.2 平台测试运行时）：除 initializationOptions / server 路径探测外，
还验证 TextMate bundle 解包、`readBundle` 解析、bundle provider 扩展点、ZPTE 文件类型、
语法 scope 护栏与双扩展名语言描述符；LSP 真实进程交互不在 `test` 范围内，由 `runIde` 沙箱实测。

## 运行时验证（沙箱实测）

**已在 IntelliJ IDEA Ultimate 2025.2.2 沙箱实测通过**（`./gradlew runIde`，非仅编译期验证）。
完整证据链（`idea.log` 原文摘录）：

> 证据采集于 0.1.0 / 0.3.0 时期；initializationOptions 契约在后续 server 版本保持前向兼容。

| 验证项 | 证据（idea.log） | 结果 |
| --- | --- | --- |
| 插件加载 | `PluginMainDescriptor(name=ZPTE, id=com.zandy.zpte.jetbrains, version=0.1.0, ...)` | ✅ |
| 文件类型注册 + TextMate 接管 | `自检：已打开 .../sample.zpte（fileType=textmate，编辑器就绪=true）`——`ZpteFileType implements TextMateBackedFileType` 被 TextMate 引擎按 `text.html.zpte` 语法接管，即高亮链路生效 | ✅ |
| LSP server 拉起 | `ZpteLspServerDescriptor@sandbox-project: starting LSP server: php [.../zpte-language-server/bin/zpte-lsp]`（server 路径自动探测命中） | ✅ |
| 进程真实启动 | `STDERR: [17:50:46] 客户端已就绪（initialized）`（zpte-language-server 进程 banner 经 IDE 捕获） | ✅ |
| initialize 握手完成 | `LSP server initialized in 0.202s, name = zpte-language-server, version = 0.3.0`（initializationOptions 下发、能力声明完成、进入 Running 状态） | ✅ |
| HTML 基础语法着色 | `entity.name.tag.html=#d5b778`（标签名）、`string.quoted.double.html=#6aab73`（属性值）、`entity.other.attribute-name.html=#bababa`（属性名）——`include: text.html.basic` 命中内置 HTML bundle | ✅ |
| ZPTE 语法高亮真实着色 | `token 总数=149 \| scope→前景色={constant.numeric=#2aacb8（指令/围栏/运算符）, constant=#c77dbb（变量）, entity.name.tag.html=#d5b778（HTML 标签）, string=#6aab73, entity.name.function=#56a8f5（过滤器）, punctuation=#bcbec4（输出花括号）, comment=#7a7e85}`，并输出编辑器离屏渲染 PNG 自证 | ✅ |

实测方式（可复现）：`./gradlew runIde` 会向 IDE 进程注入 `-Dzpte.jetbrains.selftest=1`
与自检文件路径，并把沙箱项目目录作为启动参数传入；插件内的 `ZpteSelfTestActivity`
（默认关闭，仅该属性存在时激活）在项目打开后自动打开 `sandbox-project/sample.zpte.htm`，
从而在 `idea.log` 中留下 fileType 识别与 LSP 拉起的确定证据。生产安装不受该自检影响。

实测中发现并修复的问题（均已回归验证）：

1. `com.intellij.modules.ultimate` 依赖在无许可证沙箱中被 Gradle 插件禁用导致插件
   不加载——最终 depends 收敛为 `platform + textmate + lsp`（`lsp` 模块才是能力判定点）；
2. IDEA Community 发行版无 `com.intellij.modules.lsp` 模块（实测确认），沙箱与目标
   运行时统一为商业 IDE（本表即 IDEA Ultimate 实测）；
3. server 路径自动探测在子项目布局下未命中——探测扩展为向上两级。

**Plugin Verifier 二进制兼容性校验（verifyPlugin）通过**：覆盖 IU-241 / 242 / 243 /
251 / 252 / 253 / 261 七个版本，失败级别内零问题。校验过程中发现并修复了一个真实
兼容性问题（`PluginId` 在 241 为 Java 类、252+ 为 Kotlin object，直接引用其
Companion 会在旧版本触发 NoSuchFieldError——已改为不依赖该 API 的实现）。
报告中残留两类非失败级提示，属已知局限：`com.intellij.modules.lsp` 为产品级模块，
verifier 的 bundled-plugins 搜索位置不覆盖（运行时已如上实测正常）；LSP API 官方
标注 `@ApiStatus.Experimental`（业界 LSP 插件普遍如此，251+ 版本已不再提示）。

已知边界：编辑器内的**交互体验**（补全弹窗手感、诊断实时性、悬停排版）无法在
自动化中评估，属 JetBrains LSP client 标准行为；本插件的 LSP 链路（进程拉起、
握手、配置下发）已如上实测。

## 相关仓库

- [php-template-engine](../php-template-engine)：ZPTE 引擎（诊断的最终事实来源）
- [zpte-language-server](../zpte-language-server)：统一 Language Server（本插件的后端）
- [zpte-vscode](../zpte-vscode)：VSCode 扩展（本插件 TextMate 语法的来源）
- zpte-zed / zpte-vim：其他编辑器接入

## License

MIT
