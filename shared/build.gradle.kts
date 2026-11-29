import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  alias(libs.plugins.kotlin.multiplatform)
  alias(libs.plugins.android.kotlin.multiplatform.library)
  alias(libs.plugins.compose.multiplatform)
  alias(libs.plugins.kotlin.compose.compiler)
  alias(libs.plugins.kotlinx.serialization)
}

kotlin {
  androidLibrary {
    namespace = "app.aryan447.mpvium.shared"
    compileSdk = 37
    minSdk = 26

    compilerOptions {
      jvmTarget.set(JvmTarget.JVM_17)
    }
  }

  jvm("desktop") {
    compilerOptions {
      jvmTarget.set(JvmTarget.JVM_17)
    }
  }

  sourceSets {
    commonMain.dependencies {
      implementation(compose.runtime)
      implementation(compose.foundation)
      implementation(compose.material3)
      implementation(compose.materialIconsExtended)
      implementation(compose.ui)
      implementation(libs.kotlinx.coroutines.core)
      implementation(libs.kotlinx.serialization.json)
      implementation(libs.kotlinx.immutable.collections)
      implementation(project.dependencies.platform(libs.koin.bom))
      implementation(libs.koin.core)
    }

    val desktopMain by getting {
      dependencies {
        implementation(libs.kotlinx.coroutines.swing)
        implementation(libs.jna)
      }
    }
  }
}
