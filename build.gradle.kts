// Top-level build file where you can add configuration options common to all sub-projects/modules.
buildscript {
  dependencies {
    constraints {
      // The Android Gradle Plugin still pulls in vulnerable versions of these.
      "classpath"(libs.guava)
      "classpath"(libs.bouncycastle.bcprov)
      "classpath"(libs.bouncycastle.bcpkix)
      "classpath"(libs.bouncycastle.bcutil)
    }
  }
}

plugins {
  alias(libs.plugins.android.application) apply false
  alias(libs.plugins.kotlin.compose.compiler) apply false
  alias(libs.plugins.kotlinx.serialization) apply false
  alias(libs.plugins.ksp) apply false
  alias(libs.plugins.room) apply false
  alias(libs.plugins.roborazzi) apply false
}
