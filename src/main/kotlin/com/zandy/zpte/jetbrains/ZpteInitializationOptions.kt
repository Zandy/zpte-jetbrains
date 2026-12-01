package com.zandy.zpte.jetbrains

import com.google.gson.JsonObject

/**
 * 构造 zpte-language-server 的 initializationOptions（纯逻辑，可单测）。
 *
 * 契约（server 0.2.0，见 zpte-language-server/src/Handlers.php）：
 * ```json
 * {"zpte": {"tplDir": "...", "enginePath": "...", "delimiters": {
 *   "logicLeft": "...", "logicRight": "...", "varLeft": "...", "varRight": "..."}}}
 * ```
 *
 * 规则：
 * - tplDir / enginePath 空串时不下发（server 端按默认逻辑自行探测）；
 * - 定界符四键全量下发（server 端逐键校验：空串 / 含 NUL 或换行回退默认值）。
 */
object ZpteInitializationOptions {

  /** 从设置各项构造 initializationOptions 根对象 */
  fun build(
    tplDir: String,
    enginePath: String,
    logicLeft: String,
    logicRight: String,
    varLeft: String,
    varRight: String,
  ): JsonObject {
    val zpte = JsonObject()
    addIfPresent(zpte, "tplDir", tplDir)
    addIfPresent(zpte, "enginePath", enginePath)
    zpte.add("delimiters", delimiters(logicLeft, logicRight, varLeft, varRight))
    return JsonObject().also { it.add("zpte", zpte) }
  }

  /** 从设置态构造 */
  fun build(settings: ZpteSettingsState): JsonObject = build(
    settings.tplDir,
    settings.enginePath,
    settings.logicLeft,
    settings.logicRight,
    settings.varLeft,
    settings.varRight,
  )

  /** 定界符子对象（四键全量下发，交由 server 校验回退） */
  fun delimiters(
    logicLeft: String,
    logicRight: String,
    varLeft: String,
    varRight: String,
  ): JsonObject {
    val delimiters = JsonObject()
    delimiters.addProperty("logicLeft", logicLeft)
    delimiters.addProperty("logicRight", logicRight)
    delimiters.addProperty("varLeft", varLeft)
    delimiters.addProperty("varRight", varRight)
    return delimiters
  }

  /** trim 后非空才写入（空值交给 server 端默认逻辑） */
  private fun addIfPresent(target: JsonObject, key: String, value: String) {
    val trimmed = value.trim()
    if (trimmed.isNotEmpty()) {
      target.addProperty(key, trimmed)
    }
  }
}
