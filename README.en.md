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

initializationOptions contract (strictly aligned with zpte-language-server 0.5.0 `src/Handlers.php`):

```json
{"zpte": {"tplDir": "...", "enginePath": "...",
  "delimiters": {"logicLeft": "...", "logicRight": "...", "varLeft": "...", "varRight": "..."}}}
```

- Empty `tplDir` / `enginePath` are **not sent** (the server probes with its own default logic);
- The four delimiter keys are always sent in full and validated key-by-key on the server side (empty strings / values containing NUL or newlines fall back to defaults);
- Delimiters and paths are configured once at LSP `initialize` — **after changing settings you must restart the language service** (reopen the file or restart the IDE) for them to take effect; diagnostics always reflect the engine's constant configuration (a server contract boundary).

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
| Diagnostics (error/warning highlights + quick fixes) | 2023.2+ | server `publishDiagnostics` push (ZTE100–ZTE107) |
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
./gradlew runIde        # launches an IDEA Community sandbox to test the plugin live
./gradlew test          # pure-logic unit tests (initializationOptions / server path probing)
./gradlew verifyPlugin  # Plugin Verifier compatibility check (downloads IDEs, slower)
```

Requirements: JDK 17+ (Gradle daemon) + JDK 21 toolchain (auto-downloaded for compilation via the
foojay resolver). For networks in mainland China: point the Gradle distribution at a mirror
(`gradle-wrapper.properties` is already configured with the Tencent Cloud mirror).

## Runtime verification (sandbox-tested)

**Verified live in an IntelliJ IDEA Ultimate 2025.2.2 sandbox** (`./gradlew runIde`, not merely
compile-time verification). Full evidence chain (verbatim excerpts from `idea.log`):

| Verification item | Evidence (idea.log) | Result |
| --- | --- | --- |
| Plugin loaded | `PluginMainDescriptor(name=ZPTE, id=com.zandy.zpte.jetbrains, version=0.1.0, ...)` | ✅ |
| File type registered + TextMate takeover | `自检：已打开 .../sample.zpte（fileType=textmate，编辑器就绪=true）` — `ZpteFileType implements TextMateBackedFileType` is taken over by the TextMate engine under the `text.html.zpte` grammar, i.e. the highlight chain is active | ✅ |
| LSP server launched | `ZpteLspServerDescriptor@sandbox-project: starting LSP server: php [.../zpte-language-server/bin/zpte-lsp]` (server path auto-detection hit) | ✅ |
| Process actually started | `STDERR: [17:50:46] 客户端已就绪（initialized）` (the zpte-language-server process banner captured by the IDE) | ✅ |
| initialize handshake complete | `LSP server initialized in 0.245s, name = zpte-language-server, version = 0.2.0` (initializationOptions delivered, capability declaration complete, Running state entered) | ✅ |
| HTML base syntax coloring | `entity.name.tag.html=#d5b778` (tag names), `string.quoted.double.html=#6aab73` (attribute values), `entity.other.attribute-name.html=#bababa` (attribute names) — `include: text.html.basic` matched the built-in HTML bundle | ✅ |
| ZPTE syntax highlighting actually coloring | `token 总数=149 \| scope→前景色={constant.numeric=#2aacb8（指令/围栏/运算符）, constant=#c77dbb（变量）, entity.name.tag.html=#d5b778（HTML 标签）, string=#6aab73, entity.name.function=#56a8f5（过滤器）, punctuation=#bcbec4（输出花括号）, comment=#7a7e85}` (directive/fence/operator, variable, HTML tag, filter, output braces), with an offscreen-rendered editor PNG emitted as self-proof | ✅ |

Verification method (reproducible): `./gradlew runIde` injects `-Dzpte.jetbrains.selftest=1`
and the self-check file path into the IDE process, and passes the sandbox project directory as a
launch argument; the in-plugin `ZpteSelfTestActivity` (off by default, active only when that
property exists) automatically opens `sandbox-project/sample.zpte` after the project opens,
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
