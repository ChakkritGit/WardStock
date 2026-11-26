// Top-level build file where you can add configuration options common to all sub-projects/modules.

// AGP 9 has built-in Kotlin and depends on KGP 2.2.10 by default. Declaring a higher
// KGP here makes Gradle resolve this version for built-in Kotlin compilation.
buildscript {
  dependencies {
    classpath(libs.kotlin.gradle.plugin)
  }
}

plugins {
  alias(libs.plugins.android.application) apply false
  alias(libs.plugins.kotlin.compose) apply false
}
