package com.zandy.zpte.jetbrains

import com.google.gson.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files
import java.nio.file.Paths

/**
 * initializationOptions 构造与 server 路径探测的纯逻辑单测（无需平台运行时）。
 */
class ZpteInitializationOptionsTest {

  @Test
  fun `默认定界符全量下发`() {
    val options = ZpteInitializationOptions.build(ZpteSettingsState())
    val zpte = options.getAsJsonObject("zpte")
    val delimiters = zpte.getAsJsonObject("delimiters")
    assertEquals("<!--{", delimiters.get("logicLeft").asString)
    assertEquals("}-->", delimiters.get("logicRight").asString)
    assertEquals("{", delimiters.get("varLeft").asString)
    assertEquals("}", delimiters.get("varRight").asString)
  }

  @Test
  fun `空 tplDir 与 enginePath 不下发`() {
    val options = ZpteInitializationOptions.build(ZpteSettingsState())
    val zpte = options.getAsJsonObject("zpte")
    assertFalse(zpte.has("tplDir"))
    assertFalse(zpte.has("enginePath"))
  }

  @Test
  fun `非空配置按契约下发`() {
    val options = ZpteInitializationOptions.build(
      tplDir = " /tmp/tpl ",
      enginePath = " /eng/Template.php ",
      logicLeft = "{{",
      logicRight = "}}",
      varLeft = "${"$"}{",
      varRight = "}",
    )
    val zpte = options.getAsJsonObject("zpte")
    assertEquals("/tmp/tpl", zpte.get("tplDir").asString) // trim 生效
    assertEquals("/eng/Template.php", zpte.get("enginePath").asString)
    assertEquals("{{", zpte.getAsJsonObject("delimiters").get("logicLeft").asString)
    // 根对象仅含 "zpte" 一键（契约根形态）
    assertEquals(setOf("zpte"), options.keySet())
  }

  @Test
  fun `定界符子对象四键齐备`() {
    val delimiters = ZpteInitializationOptions.delimiters("a", "b", "c", "d")
    assertEquals(setOf("logicLeft", "logicRight", "varLeft", "varRight"), delimiters.keySet())
  }

  @Test
  fun `显式配置的 server 路径优先`() {
    val resolved = ZpteServerPath.resolve("/custom/zpte-lsp", projectBasePath = null)
    assertEquals("/custom/zpte-lsp", resolved)
  }

  @Test
  fun `空配置且无项目根返回 null`() {
    assertEquals(null, ZpteServerPath.resolve("  ", projectBasePath = null))
  }

  @Test
  fun `同仓库布局自动探测命中`() {
    val tempDir = Files.createTempDirectory("zpte-probe-test").toAbsolutePath()
    val probe = tempDir.resolve("zpte-language-server/bin/zpte-lsp")
    Files.createDirectories(probe.parent)
    Files.write(probe, "#!/usr/bin/env php".toByteArray())
    // 上级布局（仓库并列）
    assertEquals(probe.toString(), ZpteServerPath.resolve("", projectBasePath = tempDir.toString()))
    // 子项目布局：项目目录的下两级探测命中
    assertEquals(
      probe.toString(),
      ZpteServerPath.resolve("", tempDir.resolve("nest/project").toString()),
    )
  }

  @Test
  fun `探测未命中返回 null`() {
    val tempDir = Files.createTempDirectory("zpte-probe-miss").toAbsolutePath()
    assertTrue(ZpteServerPath.resolve("", tempDir.toString()) == null)
  }

  @Test
  fun `显式路径做 trim 与 normalize`() {
    // 显式配置的路径：trim 后即用、末段路径完整保留（normalize 尽力而为，不锁定中间段行为）
    val resolved = ZpteServerPath.resolve(" ./x/../y/zpte-lsp ", null)
    assertNotNull(resolved)
    assertFalse(resolved!!.startsWith(" "))
    assertFalse(resolved.endsWith(" "))
    assertTrue(resolved.endsWith("y/zpte-lsp"))
  }
}
