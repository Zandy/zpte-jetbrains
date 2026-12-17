package com.zandy.zpte.jetbrains

import com.intellij.openapi.fileTypes.LanguageFileType
import com.intellij.openapi.vfs.VirtualFile
import org.jetbrains.plugins.textmate.TextMateBackedFileType

/**
 * ZPTE 文件类型（.zpte / .zpte.htm）。
 *
 * 实现 [TextMateBackedFileType] 标记接口：TextMate 插件检测到该标记后，
 * 会把 .zpte 文件交给 TextMate 引擎高亮（语法来自本插件 bundleProvider
 * 提供的 text.html.zpte grammar），实现「高亮开箱即用」。
 */
class ZpteFileType private constructor() : LanguageFileType(ZpteLanguage.INSTANCE), TextMateBackedFileType {

  override fun getName(): String = "ZPTE"

  override fun getDescription(): String = "ZPTE 模板（ZPTE template，HTML + <!--{...}--> 指令）"

  override fun getIcon(): javax.swing.Icon? = null // 无自定义图标：走平台默认（TextMate 接管后由图标 Provider 补充）

  override fun getDefaultExtension(): String = DEFAULT_EXTENSION

  companion object {
    const val DEFAULT_EXTENSION = "zpte"
    const val HTM_EXTENSION = "zpte.htm"

    @JvmField
    val INSTANCE = ZpteFileType()

    /**
     * 判断文件是否属于 ZPTE（.zpte 或 .zpte.htm 后缀，大小写不敏感）。
     * 注意：此处供 LSP 判定使用；IDE 高亮关联在 plugin.xml 中用 patterns="*.zpte.htm"，
     * 平台通配符按惯例大小写敏感（同内置 Flow *.js.flow）。
     */
    @JvmStatic
    fun isZpteFile(file: VirtualFile): Boolean {
      val name = file.name
      return name.endsWith(".$DEFAULT_EXTENSION", ignoreCase = true) ||
        name.endsWith(".$HTM_EXTENSION", ignoreCase = true)
    }
  }
}
