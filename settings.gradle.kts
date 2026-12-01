// ZPTE JetBrains 插件构建设置
plugins {
  // Toolchain 自动供给（本机无 JDK 21 时自动下载）
  id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "zpte-jetbrains"
