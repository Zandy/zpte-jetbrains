package com.zandy.zpte.jetbrains

import com.intellij.openapi.extensions.ExtensionPointName
import com.intellij.openapi.fileTypes.FileTypeManager
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import org.jetbrains.plugins.textmate.TextMateService
import org.jetbrains.plugins.textmate.api.TextMateBundleProvider

/**
 * TextMate bundle 集成测试（头less，平台测试框架）。
 *
 * 分层定位注册链路：
 * 1. provider 供应：解包目录与内容（info.plist + Syntaxes）
 * 2. bundle 解析：TextMateService.readBundle 能否解析
 * 3. EP 收集：com.intellij.textmate.bundleProvider 列表是否含我们的 provider
 * 4. 服务注册：getLanguageDescriptorByFileName(.zpte) 是否命中
 * 5. 插件描述符：plugin.xml 是否在测试环境注册（ZPTE 文件类型）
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
    assertTrue("readGrammars 应发现至少一个语法（Syntaxes 目录/解析问题）", grammars.isNotEmpty())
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

  fun testBundleProvidesZpteLanguageDescriptor() {
    val service = TextMateService.getInstance()
    val descriptor = service.getLanguageDescriptorByFileName("template_tests_demo.htm.zpte")
    assertNotNull(
      "bundle 未注册或 fileTypes(.zpte) 未匹配——TextMate 服务找不到语言描述符",
      descriptor,
    )
  }
}
