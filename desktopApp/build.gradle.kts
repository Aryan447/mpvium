import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  alias(libs.plugins.kotlin.jvm)
  alias(libs.plugins.compose.multiplatform)
  alias(libs.plugins.kotlin.compose.compiler)
}

java {
  sourceCompatibility = JavaVersion.VERSION_17
  targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
  compilerOptions {
    jvmTarget.set(JvmTarget.JVM_17)
  }
}

dependencies {
  implementation(project(":shared"))
  implementation(compose.desktop.currentOs)
  implementation(compose.material3)
  implementation(compose.materialIconsExtended)
  implementation(libs.kotlinx.coroutines.swing)
  implementation(libs.jna)
}

compose.desktop {
  application {
    mainClass = "app.aryan447.mpvium.desktop.MainKt"

    nativeDistributions {
      targetFormats(
        TargetFormat.Deb,
        TargetFormat.Rpm,
        TargetFormat.AppImage,
        TargetFormat.Msi,
        TargetFormat.Exe,
      )
      packageName = "mpvium"
      packageVersion = "1.5.0"
      description = "Sane defaults, pro-level control — libmpv video player"
      vendor = "mpvium"

      linux {
        packageName = "mpvium"
        debMaintainer = "aryan447"
        menuGroup = "AudioVideo"
        appCategory = "Video"
      }

      windows {
        menuGroup = "mpvium"
        perUserInstall = true
        upgradeUuid = "8f4b2a9d-3e1c-4d62-9b8a-1f4470001500"
      }
    }
  }
}
