import java.io.FileInputStream
import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
}

// Signing secrets live in the untracked keystore.properties (see keystore.properties.example).
val keystoreProperties = Properties()
val keystorePropertiesFile = rootProject.file("keystore.properties")
if (keystorePropertiesFile.exists()) {
  FileInputStream(keystorePropertiesFile).use { keystoreProperties.load(it) }
}

val releaseStoreFilePath = keystoreProperties.getProperty("MYAPP_RELEASE_STORE_FILE")
val releaseStorePassword = keystoreProperties.getProperty("MYAPP_RELEASE_STORE_PASSWORD")
val releaseKeyAlias = keystoreProperties.getProperty("MYAPP_RELEASE_KEY_ALIAS")
val releaseKeyPassword = keystoreProperties.getProperty("MYAPP_RELEASE_KEY_PASSWORD")
val releaseStoreFile = releaseStoreFilePath?.let { file(it) }

val canSignRelease = !releaseStoreFilePath.isNullOrBlank() &&
  !releaseStorePassword.isNullOrBlank() &&
  !releaseKeyAlias.isNullOrBlank() &&
  !releaseKeyPassword.isNullOrBlank() &&
  releaseStoreFile != null &&
  releaseStoreFile.exists()

if (!canSignRelease) {
  logger.warn(
    "Release signing is disabled, so the release APK will be UNSIGNED: " +
      "keystore.properties is missing/incomplete (needs MYAPP_RELEASE_STORE_FILE, " +
      "MYAPP_RELEASE_STORE_PASSWORD, MYAPP_RELEASE_KEY_ALIAS, MYAPP_RELEASE_KEY_PASSWORD) " +
      "or the keystore file does not exist. See keystore.properties.example."
  )
}

android {
  lint {
    // Pre-existing findings (resource lookups through the language-switch context, form
    // lambdas) are recorded in lint-baseline.xml. Any new issue still fails lint.
    baseline = file("lint-baseline.xml")
  }

  namespace = "com.thanes.wardstock"
  // Compose 1.13 (BOM 2026.11.01) requires compileSdk 37.1+.
  compileSdk {
    version = release(37) {
      minorApiLevel = 1
    }
  }

  defaultConfig {
    applicationId = "com.thanes.wardstock"
    minSdk = 28
    targetSdk = 36
    versionCode = 1
    versionName = "1.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

    externalNativeBuild {
      cmake {
        cppFlags("-std=c++11")
      }
    }
  }

  externalNativeBuild {
    cmake {
      path("src/main/cpp/CMakeLists.txt")
    }
  }

  if (canSignRelease) {
    signingConfigs {
      create("release") {
        keyAlias = releaseKeyAlias
        keyPassword = releaseKeyPassword
        storeFile = releaseStoreFile
        storePassword = releaseStorePassword
      }
    }
  }

  buildTypes {
    debug {
      // All ABIs for emulator use.
      ndk {
        abiFilters += listOf("armeabi-v7a", "arm64-v8a", "x86", "x86_64")
      }
    }
    release {
      // The vendor finger-vein libs in jniLibs exist only for armeabi-v7a. Shipping any other
      // ABI would make those devices skip them, so release contains armeabi-v7a only.
      ndk {
        abiFilters += "armeabi-v7a"
      }
      isMinifyEnabled = false
      isShrinkResources = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      if (canSignRelease) {
        signingConfig = signingConfigs.getByName("release")
      }
    }
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }

  testOptions {
    unitTests {
      // android.util.Log is used by production code; make it a no-op in JVM unit tests.
      isReturnDefaultValues = true
    }
  }

  buildFeatures {
    compose = true
  }

  // src/main/jniLibs is the default location, so no explicit sourceSets entry is needed.

  packaging {
    // JNA needs the .so files extracted to disk.
    jniLibs {
      useLegacyPackaging = true
      pickFirsts += "**/libjnidispatch.so"
    }

    resources.excludes += "META-INF/AL2.0"
    resources.excludes += "META-INF/LGPL2.1"
  }
}

kotlin {
  compilerOptions {
    jvmTarget.set(JvmTarget.JVM_17)
    freeCompilerArgs.add("-XXLanguage:+PropertyParamAnnotationDefaultTargetMode")
  }
}

dependencies {
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.activity.compose)
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.ui)
  implementation(libs.androidx.ui.graphics)
  implementation(libs.androidx.ui.tooling.preview)
  implementation(libs.androidx.material3)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.retrofit)
  implementation(libs.converter.gson)
  implementation(libs.amqp.client)
  implementation(libs.coil.compose)
  implementation(libs.coil.gif)
  implementation(libs.coil.network.okhttp)
  implementation(libs.androidx.foundation)
  implementation(libs.androidx.appcompat)
  implementation(libs.androidx.appcompat.resources)
  implementation(libs.androidx.material)
  implementation(libs.androidx.material.icons.core)
  implementation(libs.androidx.core.splashscreen)
  implementation(libs.androidx.datastore.preferences)

  // Must match the bundled libjnidispatch.so; do not replace with the Maven JNA artifact.
  implementation(files("libs/jna.jar"))

  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.ui.test.junit4)
  debugImplementation(libs.androidx.ui.tooling)
  debugImplementation(libs.androidx.ui.test.manifest)
}
