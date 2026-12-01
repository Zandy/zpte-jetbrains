package com.zandy.zpte.jetbrains

import com.intellij.lang.Language

/**
 * ZPTE 模板语言定义。
 *
 * languageId 与 zpte-language-server 约定一致（"zpte"），TextMate scopeName 为
 * text.html.zpte（见 resources/textmate/zpte/syntaxes/zpte.tmLanguage.json）。
 */
class ZpteLanguage private constructor() : Language("zpte") {

  override fun getDisplayName(): String = "ZPTE"

  companion object {
    @JvmField
    val INSTANCE = ZpteLanguage()
  }
}
