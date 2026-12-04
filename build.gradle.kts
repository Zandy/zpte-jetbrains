// ZPTE 模板语言 —— JetBrains IDE 插件构建脚本
// 使用 IntelliJ Platform Gradle Plugin 2.x（业界标准）
import org.jetbrains.intellij.platform.gradle.TestFrameworkType

plugins {
  id("java")
  id("org.jetbrains.kotlin.jvm") version "2.1.21"
  id("org.jetbrains.intellij.platform") version "2.20.1"
}

group = "com.zandy"
version = "0.1.4"

// Platform 2.x 要求 Java 21 toolchain（foojay resolver 自动供给）
kotlin {
  jvmToolchain(21)
}

repositories {
  mavenCentral()
  intellijPlatform {
    defaultRepositories()
  }
}

dependencies {
  intellijPlatform {
    // 编译 / 沙箱运行目标：IntelliJ IDEA Ultimate 2025.2.2。
    // LSP client API 仅存在于商业 IDE（文档明确：非 IC/AS）；IU 全版本自带 LSP 模块，
    // 且沙箱可无许可证启动（试用态）做真实运行时验证。
    intellijIdeaUltimate("2025.2.2")
    // TextMate bundle 支持插件（提供 com.intellij.textmate.bundleProvider EP 与 TextMateBackedFileType）
    bundledPlugin("org.jetbrains.plugins.textmate")
    // LSP client 模块（官方文档要求 depends com.intellij.modules.lsp；
    // 编译 classpath 需显式声明，IU 发行版中该模块别名存在）
    bundledModule("com.intellij.modules.lsp")
    // 平台测试框架（BasePlatformTestCase）
    testFramework(TestFrameworkType.Platform)
    // Plugin Verifier（verifyPlugin 用）
    pluginVerifier()
  }
  testImplementation("junit:junit:4.13.2")
  testImplementation("com.google.code.gson:gson:2.11.0")
}

intellijPlatform {
  pluginConfiguration {
    id = "com.zandy.zpte.jetbrains"
    name = "ZPTE"
    version = project.version.toString()
    description = """
      ZPTE template language support for JetBrains IDEs. TextMate-based syntax highlighting works out of the box,
      while semantic features (diagnostics, completion, hover, go-to-definition, outline, folding) are provided by
      the standalone zpte-language-server through the built-in LSP client (2023.2+). Single backend, zero drift
      across IDEs. ZPTE 模板语言支持：TextMate 高亮开箱即用，诊断 / 补全 / 悬停 / 跳转 / 大纲 / 折叠等
      语义能力由独立的 zpte-language-server 经内置 LSP client 接入——单后端，全 IDE 零漂移。
    """.trimIndent()
    changeNotes = """
      0.1.4：指令围栏并入逻辑冷色（整块 <!--{...}--> 成为清晰的逻辑块），
      注释围栏统一为灰；指令关键字补 as / with。
      0.1.3：高亮观感分层——指令/运算符改用冷色（与暖金 HTML 标签分开），
      指令围栏 <!--{ / }--> 降为正文色，消除与 HTML 注释的视觉纠缠。
      0.1.2：恢复 HTML 基础语法高亮——根语法 include 改为内置 HTML TextMate
      语法的真实 scope 名 text.html.basic（原 text.html 不存在，整段 include 失效）。
      0.1.1：修复 TextMate 高亮不生效——语法 plist 补 fileTypes（matcher 来源）、
      指令名正则改为 Joni 兼容形态、scope 改用跨主题有色的标准族名。
      0.1.0：首个版本——ZPTE 文件类型（.zpte / .zpte.htm）、TextMate 高亮、
      基于 LSP API 的 zpte-language-server 接入与设置页。
    """.trimIndent()

    ideaVersion {
      // 保守选择：2024.1（LSP API 自 2023.2 起可用，241 起稳定）
      sinceBuild = "241"
      // 上限留空：兼容未来版本（含 2026.1+ 的 LspIntegrationProvider 改名——旧 API 保留可用）
      untilBuild = provider { null }
    }
  }
}

// ---------------------------------------------------------------------------
// runIde 沙箱自检：向 IDE 进程注入系统属性，由 ZpteSelfTestActivity 在项目打开时
// 自动打开 sample.zpte，从而在 idea.log 留下「fileType 注册 + LSP server 拉起」证据。
// 生产安装不受影响（属性默认不存在，自检直接返回）。
// ---------------------------------------------------------------------------
val selfTestFile = layout.projectDirectory.file("sandbox-project/sample.zpte").asFile.absolutePath

tasks.runIde {
  // 启动即打开沙箱项目目录（否则 IDE 停在欢迎窗口，ProjectActivity 不会执行）
  args(layout.projectDirectory.dir("sandbox-project").asFile.absolutePath)
  systemProperty("idea.trust.all.projects", "true") // 跳过沙箱项目的信任对话框
  systemProperty("idea.gui.error.reporting", "false") // 禁用错误上报弹窗
  systemProperty("zpte.jetbrains.selftest", "1")
  systemProperty("zpte.jetbrains.selftest.file", selfTestFile)
}
