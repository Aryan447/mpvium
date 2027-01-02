import com.android.build.api.variant.FilterConfiguration
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose.compiler)
  alias(libs.plugins.kotlinx.serialization)
  alias(libs.plugins.ksp)
  alias(libs.plugins.room)
  alias(libs.plugins.roborazzi)
}

android {
  namespace = "app.aryan447.mpvium"
  // Compose 1.12.x / OkHttp 5.5.0 require compiling against API 37+.
  // targetSdk stays 36, so no runtime behavior change.
  compileSdk = 37
  compileSdkMinor = 2

  defaultConfig {
    applicationId = "app.aryan447.mpvium"
    minSdk = 26
    targetSdk = 36
    versionCode = providers.gradleProperty("versionCode").orNull?.toIntOrNull() ?: 177
    versionName = "27.01"

    vectorDrawables {
      useSupportLibrary = true
    }

    buildConfigField("String", "GIT_SHA", "\"${getCommitSha()}\"")
    buildConfigField("int", "GIT_COUNT", getCommitCount())
    buildConfigField(
      "String",
      "ANNOUNCEMENTS_GIST_URL",
      "\"https://gist.githubusercontent.com/Aryan447/5eb8e61b2257be6957b963c5dd9c6e2d/raw/announcements.json\""
    )
  }

  flavorDimensions += "distribution"

  productFlavors {
    create("standard") {
      dimension = "distribution"
      buildConfigField("boolean", "ENABLE_UPDATE_FEATURE", "true")
      buildConfigField("boolean", "SCOPED_STORAGE_ONLY", "false")
      buildConfigField("boolean", "ENABLE_YOUTUBE_PLAYBACK", "true")
      buildConfigField("boolean", "ENABLE_SUPPORT_LINK", "true")
    }

    create("github") {
      dimension = "distribution"
      applicationIdSuffix = ".github"
      buildConfigField("boolean", "ENABLE_UPDATE_FEATURE", "true")
      buildConfigField("boolean", "SCOPED_STORAGE_ONLY", "false")
      buildConfigField("boolean", "ENABLE_YOUTUBE_PLAYBACK", "true")
      buildConfigField("boolean", "ENABLE_SUPPORT_LINK", "true")
    }

    create("playstore") {
      dimension = "distribution"
      versionNameSuffix = "-playstore"
      buildConfigField("boolean", "ENABLE_UPDATE_FEATURE", "false")
      buildConfigField("boolean", "SCOPED_STORAGE_ONLY", "true")
      buildConfigField("boolean", "ENABLE_YOUTUBE_PLAYBACK", "false")
      buildConfigField("boolean", "ENABLE_SUPPORT_LINK", "false")
    }
  }

  dependenciesInfo {
    includeInApk = false
    includeInBundle = false
  }

  splits {
    abi {
      // ABI splits produce per-ABI APKs, but an App Bundle must be built
      // with splits disabled (AGP fails buildPreBundle otherwise). CI passes
      // -PbundleBuild for the bundle step to switch splits off.
      isEnable = !providers.gradleProperty("bundleBuild").isPresent
      reset()
      // -PciFastBuild (CI only): build just arm64-v8a + universal to cut
      // CI time. Production releases omit it and build all ABIs.
      if (providers.gradleProperty("ciFastBuild").isPresent) {
        include("arm64-v8a")
      } else {
        include("armeabi-v7a", "arm64-v8a", "x86", "x86_64")
      }
      isUniversalApk = true
    }
  }

  buildTypes {
    named("release") {
      // Only CI may opt into the debug key; production releases use the
      // secret-based signing step in the release workflow.
      if (providers.gradleProperty("ciDebugSigning").isPresent) {
        signingConfig = signingConfigs.getByName("debug")
      }
      // -PciFastBuild (CI only) skips R8 minify + resource shrinking:
      // the single biggest CI time saver. Artifacts are larger but
      // functionally identical. Production releases omit it.
      val ciFastBuild = providers.gradleProperty("ciFastBuild").isPresent
      isMinifyEnabled = !ciFastBuild
      isShrinkResources = !ciFastBuild
      proguardFiles(
        getDefaultProguardFile("proguard-android-optimize.txt"),
        "proguard-rules.pro"
      )
      ndk {
        debugSymbolLevel = "none"
      }
    }

    create("preview") {
      initWith(getByName("release"))
      signingConfig = null
      applicationIdSuffix = ".preview"
      versionNameSuffix = "-${getCommitCount()}"
    }

    named("debug") {
      applicationIdSuffix = ".debug"
      versionNameSuffix = "-${getCommitCount()}"
    }
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }

  buildFeatures {
    compose = true
    viewBinding = true
    buildConfig = true
  }

  testOptions {
    unitTests {
      isIncludeAndroidResources = true
    }
    unitTests.all {
      it.jvmArgs(
        "--add-opens=java.base/java.lang=ALL-UNNAMED",
        "--add-opens=java.base/java.util=ALL-UNNAMED",
        "--add-opens=java.base/java.io=ALL-UNNAMED",
        "--add-opens=java.base/java.net=ALL-UNNAMED",
        "--add-opens=java.base/java.security=ALL-UNNAMED",
        "--add-opens=java.base/java.text=ALL-UNNAMED",
        "--add-opens=java.base/jdk.internal.access=ALL-UNNAMED",
        "--add-opens=java.desktop/java.awt.font=ALL-UNNAMED",
        "--add-opens=jdk.compiler/com.sun.tools.javac.api=ALL-UNNAMED",
      )
    }
  }

  packaging {
    resources {
      // Keep (don't exclude) META-INF LICENSE/NOTICE files: several
      // bundled dependencies require their notices to ship with the app.
      // pickFirsts avoids duplicate-file build failures.
      pickFirsts += "/META-INF/{AL2.0,LGPL2.1}"
      pickFirsts += "META-INF/LICENSE*"
      pickFirsts += "META-INF/NOTICE*"
      excludes += "META-INF/DEPENDENCIES"
      excludes += "META-INF/*.kotlin_module"
      excludes += "META-INF/versions/9/OSGI-INF/MANIFEST.MF"
    }
    jniLibs {
      useLegacyPackaging = true
    }
  }

  @Suppress("UnstableApiUsage")
  androidResources {
    generateLocaleConfig = true
  }
}

androidComponents {
  val abiCodes = mapOf(
    "armeabi-v7a" to 1,
    "arm64-v8a" to 2,
    "x86" to 3,
    "x86_64" to 4
  )

  onVariants { variant ->
    variant.outputs.forEach { output ->
      val abi = output.filters
        .find { it.filterType == FilterConfiguration.FilterType.ABI }
        ?.identifier

      output.versionCode.set(
        (output.versionCode.orNull ?: 0) * 10 + (abiCodes[abi] ?: 0)
      )
    }
  }
}

kotlin {
  compilerOptions {
    freeCompilerArgs.addAll(
      "-Xwhen-guards",
      "-Xcontext-parameters",
      "-Xannotation-default-target=param-property",
      "-opt-in=com.google.accompanist.permissions.ExperimentalPermissionsApi",
      "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api"
    )
    jvmTarget.set(JvmTarget.JVM_17)
  }
}

composeCompiler {
  includeSourceInformation = true
}

room {
  schemaDirectory("$projectDir/schemas")
}

dependencies {
  constraints {
    // Raise vulnerable transitive versions from Media3, the Room compiler, and Android lint.
    implementation(libs.guava)
    ksp(libs.guava)
    "androidLintTool"(libs.guava)
    "androidLintTool"(libs.bouncycastle.bcprov)
    "androidLintTool"(libs.bouncycastle.bcpkix)
    "androidLintTool"(libs.bouncycastle.bcutil)
  }

  implementation(libs.androidx.activity.compose)
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.ui)
  implementation(libs.androidx.ui.graphics)
  implementation(libs.androidx.material3.android)
  implementation(libs.google.material)
  implementation(libs.androidx.compose.material)
  implementation(libs.androidx.ui.tooling.preview)
  debugImplementation(libs.androidx.ui.tooling)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  implementation(libs.bundles.compose.navigation3)
  implementation(libs.androidx.appcompat)
  implementation(libs.androidx.compose.constraintlayout)
  implementation(libs.androidx.preference.ktx)
  implementation(libs.androidx.constraintlayout)
  implementation(libs.androidx.material3.icons.extended)
  implementation(libs.androidx.compose.animation.graphics)
  implementation(libs.mediasession)
  implementation(libs.androidx.documentfile)
  implementation(libs.androidx.core.splashscreen)
  implementation(libs.androidx.palette)
  implementation(libs.saveable)

  implementation(platform(libs.koin.bom))
  implementation(libs.bundles.koin)

  implementation(libs.seeker)
  implementation(libs.compose.prefs)
  implementation(libs.androidx.work.runtime.ktx)

  implementation(libs.accompanist.permissions)

  implementation(libs.room.runtime)
  ksp(libs.room.compiler)
  implementation(libs.room.ktx)

  implementation(libs.kotlinx.immutable.collections)
  implementation(libs.kotlinx.serialization.json)
  implementation(libs.okhttp)

  implementation(libs.truetype.parser)
  implementation(libs.fsaf)
  implementation(libs.mediainfo.lib)
  implementation(libs.mpv.android.lib)

  // Media3 / ExoPlayer for native hardware Dolby Vision & HDR playback
  implementation(libs.androidx.media3.common)
  implementation(libs.androidx.media3.exoplayer)
  implementation(libs.androidx.media3.exoplayer.dash)
  implementation(libs.androidx.media3.exoplayer.hls)
  implementation(libs.androidx.media3.ui)
  implementation(libs.androidx.media3.datasource.okhttp)

  // Network protocol libraries
  implementation(libs.smbj)
  implementation(libs.commons.net)
  implementation(libs.sardine.android) {
    exclude(group = "xpp3", module = "xpp3")
  }
  implementation(libs.nanohttpd)
  "standardImplementation"(libs.newpipe.extractor)
  "githubImplementation"(libs.newpipe.extractor)
  implementation(libs.lazycolumnscrollbar)
  implementation(libs.reorderable)
  implementation(libs.backdrop)

  testImplementation(libs.junit)
  testImplementation(libs.robolectric)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.roborazzi)
  testImplementation(libs.roborazzi.compose)
  testImplementation(libs.roborazzi.junit.rule)
}

roborazzi {
  outputDir.set(file("build/outputs/roborazzi"))
}

/* ---------------- Git helpers ---------------- */

fun getCommitCount(): String =
  runCommand("git rev-list --count HEAD") ?: "0"

fun getCommitSha(): String =
  runCommand("git rev-parse --short HEAD") ?: "unknown"

fun runCommand(command: String): String? =
  try {
    val parts = command.split(' ')
    val process = ProcessBuilder(parts)
      .redirectErrorStream(true)
      .start()

    val output = process.inputStream
      .bufferedReader()
      .readText()
      .trim()

    process.waitFor()
    output.ifEmpty { null }
  } catch (e: Exception) {
    null
  }
