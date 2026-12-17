package com.zandy.zpte.jetbrains

import com.intellij.openapi.extensions.ExtensionPointName
import com.intellij.openapi.fileTypes.FileTypeManager
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import org.jetbrains.plugins.textmate.TextMateService
import org.jetbrains.plugins.textmate.api.TextMateBundleProvider

/**
 * TextMate bundle 集成测试（头less，平台测试框架）。
 */
class ZpteTextMateBundleTest : BasePlatformTestCase() {

  fun testProviderSuppliesUnpackedBundle() {
    val bundles = ZpteBundleProvider().getBundles()
    assertEquals("provider 应供应 1 个 bundle", 1, bundles.size)
    val path = bundles[0].path
    assertTrue("解包目录应含 info.plist: $path", java.nio.file.Files.isRegularFile(path.resolve("info.plist")))
    assertTrue("解包目录应含 Syntaxes/zpte.tmLanguage", java.nio.file.Files.isRegularFile(path.resolve("Syntaxes/zpte.tmLanguage")))
  }

  fun testReadBundleParsesOurBundle() {
    val service = TextMateService.getInstance()
    val bundles = ZpteBundleProvider().getBundles()
    val reader = service.readBundle(bundles[0].path)
    assertNotNull("readBundle 应能解析我们的 bundle（否则是格式/plist 内容问题）", reader)
    val grammars = reader!!.readGrammars().toList()
    println("readGrammars: " + grammars.map { g -> g.fileNameMatchers.map { it.toString() } })
    assertTrue("readGrammars 应发现至少一个语法", grammars.isNotEmpty())
    val matchers = grammars.flatMap { it.fileNameMatchers }
    assertTrue(
      "语法 fileTypes 应产生 matcher（实际: ${grammars.map { g -> g.fileNameMatchers }}）",
      matchers.any { it.toString().contains("zpte", ignoreCase = true) },
    )
  }

  fun testExtensionPointContainsOurProvider() {
    val ep = ExtensionPointName.create<TextMateBundleProvider>("com.intellij.textmate.bundleProvider")
    val providers = ep.extensionList
    println("bundleProvider EP 全量: " + providers.map { it.javaClass.name })
    assertTrue(
      "EP 列表应含 ZpteBundleProvider（实际: ${providers.map { it.javaClass.name }}）",
      providers.any { it is ZpteBundleProvider },
    )
  }

  fun testPluginXmlLoadedFileType() {
    val ft = FileTypeManager.getInstance().getStdFileType("ZPTE")
    assertNotNull("插件 plugin.xml 应已加载（ZPTE 文件类型注册）", ft)
  }

  /**
   * 语法回归护栏：
   * 1. scope 名不得带 `.zpte` 后缀（TextMateDefaultColorsProvider 是精确/前缀匹配，
   *    带后缀会全量 miss → 全部渲染为正文色）；
   * 2. 不得使用 Joni 不支持的变长 lookbehind（`(?<=^|\s)` 会静默失配，
   *    导致指令名等规则永不生效）；
   * 3. 必须使用在明/暗默认配色方案下都有颜色的标准 scope；
   * 4. 禁止使用默认方案下与正文同色的 scope（variable / keyword.operator /
   *    punctuation.definition.tag / entity.other.attribute-name / support.function）。
   */
  fun testGrammarUsesThemeColorableScopes() {
    val text = javaClass.classLoader
      .getResourceAsStream("textmate/zpte/Syntaxes/zpte.tmLanguage")!!
      .bufferedReader()
      .readText()
    assertFalse("scope 名不得带 .zpte 后缀", text.contains("<string>keyword.zpte</string>"))
    assertFalse("指令名正则不得使用变长 lookbehind", text.contains("(?<=^|"))
    // HTML 基础语法：必须引用内置 html bundle 的真实 scopeName，
    // 写 "text.html" 不存在，include 会静默失效 → HTML 部分全灰
    assertTrue("根模式应 include text.html.basic", text.contains("<string>text.html.basic</string>"))
    assertFalse("不得 include 不存在的 text.html", text.contains("<string>text.html</string>"))
    // 指令关键字表：loop ... as ...、template ... with {...} 必须覆盖
    // （as/with 不必在枚举末尾——后续可追加新指令）
    assertTrue("指令关键字应含 as/with", text.contains("|as|") && text.contains("|with|"))
    // 引擎 v1.21.2 组件 props 契约：props 属于指令关键字
    assertTrue("指令关键字应含 props", text.contains("|props|"))
    // 引擎 v1.22.0 组件流式延迟交付：裸 defer（等同 defer="append"）应按属性键着色，
    // 且使用严格边界避免误染 $row.defer / data-defer；两项必须属于同一条属性键规则。
    val attributeKeyPattern = Regex(
      """<key>comment</key>\s*<string>属性键[^<]*</string>\s*<key>match</key>\s*<string>([^<]+)</string>""",
    ).find(text)?.groupValues?.get(1)
    assertNotNull("应定位到属性键 match 规则", attributeKeyPattern)
    assertTrue(
      "属性规则应支持裸 defer（defer 后接空白、}--> 或行尾）",
      attributeKeyPattern!!.contains("defer(?=\\s|\\}--&gt;|$)"),
    )
    assertTrue(
      "裸 defer 规则应有严格左边界（不误染变量成员与 data- 前缀）",
      attributeKeyPattern.contains("(?&lt;![A-Za-z0-9_$.-])"),
    )

    val colorableScopes = listOf(
      "string", "comment", "constant", "constant.numeric",
      "constant.character.escape", "entity.name.function", "meta.tag", "punctuation",
    )
    for (scope in colorableScopes) {
      assertTrue("语法应使用有主题颜色的 scope: $scope", text.contains("<string>$scope</string>"))
    }

    val plainTextScopes = listOf(
      "variable", "keyword", "keyword.operator", "punctuation.definition.tag",
      "entity.other.attribute-name", "support.function", "entity.name.tag",
    )
    for (scope in plainTextScopes) {
      assertFalse("scope $scope 在默认方案下与正文同色，禁止使用", text.contains("<string>$scope</string>"))
    }
  }

  /** 双扩展名（.zpte / .zpte.htm）都必须命中 ZPTE 文件类型与 text.html.zpte 描述符。 */
  fun testBundleProvidesLanguageDescriptorForBothExtensions() {
    val service = TextMateService.getInstance()
    val ftm = FileTypeManager.getInstance()
    // 平台 patterns 通配符按惯例大小写敏感（同内置 Flow *.js.flow、SARIF *.sarif.json）
    for (name in listOf("template_tests_demo.htm.zpte", "page.zpte.htm", "template_with.zpte.htm")) {
      assertEquals(
        "$name 必须归属 ZPTE 文件类型——若落到 HtmlFileType，TextMateFileDetector 会拒绝接管，指令被渲染成灰色 HTML 注释",
        "ZPTE",
        ftm.getFileTypeByFileName(name).name,
      )
      assertEquals(
        "$name 的 TextMate 语法必须是 text.html.zpte，而不是回退到内置 text.html.basic",
        "text.html.zpte",
        service.getLanguageDescriptorByFileName(name)?.scopeName?.toString(),
      )
    }
  }

  /** 真实编辑器高亮链路回归：.zpte.htm 中的 <!--{...}--> 必须走 TextMate 指令高亮，不得退化为 XML 注释。 */
  fun testZpteHtmDirectiveHighlightedAsTextMateNotXmlComment() {
    val content = "<h2>1. 传统包含</h2>\n<!--{template with_child.zpte.htm}-->\n"
    for (name in listOf("sample.zpte", "template_with.zpte.htm")) {
      val vf = com.intellij.testFramework.LightVirtualFile(name, content)
      val hl = com.intellij.openapi.editor.highlighter.EditorHighlighterFactory.getInstance()
        .createEditorHighlighter(
          vf,
          com.intellij.openapi.editor.colors.EditorColorsManager.getInstance().globalScheme,
          project,
        )
      hl.setText(content)
      val it = hl.createIterator(0)
      var seenBegin = false
      var seenKeyword = false
      while (!it.atEnd()) {
        val tokenText = content.substring(it.start, it.end)
        assertFalse(
          "$name 的指令片段 [$tokenText] 被当作 XML 注释渲染——.zpte.htm 被 HtmlFileType 抢占",
          it.tokenType.toString().contains("XML_COMMENT"),
        )
        val scope = tokenScopeName(it.tokenType)
        if (tokenText == "<!--{" || tokenText == "template") {
          assertEquals("$name 的 [$tokenText] 应使用指令围栏/指令词 scope", "constant.numeric", scope)
          assertNotNull("$name 的 [$tokenText] 在默认配色下应有前景色", it.textAttributes?.foregroundColor)
          if (tokenText == "<!--{") seenBegin = true else seenKeyword = true
        }
        it.advance()
      }
      assertTrue("$name 应命中 <!--{ 指令起始 token", seenBegin)
      assertTrue("$name 应命中 template 指令词 token", seenKeyword)
    }
  }

  /** 反射读取 TextMate token 的 scope 名（非 TextMate token 返回 null）。 */
  private fun tokenScopeName(tokenType: Any): String? {
    return try {
      val scope = tokenType.javaClass.getMethod("getScope").invoke(tokenType) ?: return null
      scope.javaClass.getMethod("getScopeName").invoke(scope)?.toString()
    } catch (t: Throwable) {
      null
    }
  }
}
