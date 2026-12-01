package com.zandy.zpte.jetbrains

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths

/**
 * zpte-lsp 启动脚本解析（纯路径逻辑，可单测）。
 *
 * 优先级：
 * 1. 用户在设置页显式配置的路径（非空即用）；
 * 2. 自动探测：项目目录同级 / 子目录的 `zpte-language-server/bin/zpte-lsp`
 *    （ZPTE 系列仓库并列布局的约定，见 zpte-language-server README）。
 */
object ZpteServerPath {

  /** 探测候选的相对片段（本级 / 上级 / 上两级，覆盖仓库并列与沙箱子项目布局） */
  private val PROBE_SEGMENTS = listOf(
    listOf("..", "zpte-language-server", "bin", "zpte-lsp"),
    listOf("..", "..", "zpte-language-server", "bin", "zpte-lsp"),
    listOf("zpte-language-server", "bin", "zpte-lsp"),
  )

  /**
   * 解析最终使用的 server 路径；均不可得时返回 null（调用方给出可操作的报错）。
   *
   * @param configured 设置页配置的路径（可为空）
   * @param projectBasePath 项目根目录绝对路径（可为空，如测试环境）
   */
  fun resolve(configured: String, projectBasePath: String?): String? {
    val trimmed = configured.trim()
    if (trimmed.isNotEmpty()) {
      return trimmed
    }
    val base = projectBasePath?.trim().takeUnless { it.isNullOrEmpty() } ?: return null
    for (segments in PROBE_SEGMENTS) {
      var candidate: Path = Paths.get(base)
      for (segment in segments) {
        candidate = candidate.resolve(segment)
      }
      candidate = candidate.normalize()
      if (Files.isRegularFile(candidate)) {
        return candidate.toString()
      }
    }
    return null
  }
}
