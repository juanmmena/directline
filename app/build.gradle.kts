import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.ksp)
  alias(libs.plugins.hilt)
}

// Official Google AdMob test IDs used for debug builds and safe CI fallback
val testAdmobAppId = "ca-app-pub-3940256099942544~3347511713"
val testAdmobBannerUnitId = "ca-app-pub-3940256099942544/9214589741"
val testAdmobInterstitialUnitId = "ca-app-pub-3940256099942544/1033173712"

fun resolveEnvProp(name: String, fallback: String): String =
  providers.gradleProperty(name)
    .orElse(providers.environmentVariable(name))
    .orNull
    ?.takeIf { it.isNotBlank() }
    ?: fallback

fun escapeXmlResValue(value: String): String =
  value
    .replace("&", "&amp;")
    .replace("<", "&lt;")
    .replace(">", "&gt;")
    .replace("\"", "\\\"")
    .replace("'", "\\'")

val keystoreProperties = Properties().apply {
  val file = rootProject.file("keystore.properties")
  if (file.isFile) {
    file.inputStream().use { load(it) }
  }
}

fun resolveSigningProp(propKey: String, envKey: String): String? =
  keystoreProperties.getProperty(propKey)?.takeIf { it.isNotBlank() }
    ?: (project.findProperty(envKey) as String?)?.takeIf { it.isNotBlank() }
    ?: System.getenv(envKey)?.takeIf { it.isNotBlank() }

val releaseKeystorePath = resolveSigningProp("storeFile", "KEYSTORE_FILE")
val releaseKeystorePassword = resolveSigningProp("storePassword", "KEYSTORE_PASSWORD")
val releaseKeyAlias = resolveSigningProp("keyAlias", "KEY_ALIAS")
val releaseKeyPassword = resolveSigningProp("keyPassword", "KEY_PASSWORD")
val hasReleaseSigning =
  releaseKeystorePath != null &&
    releaseKeystorePassword != null &&
    releaseKeyAlias != null &&
    releaseKeyPassword != null

android {
  namespace = "com.directline"
  compileSdk = 37

  defaultConfig {
    applicationId = "com.juanmanuel.directline"
    minSdk = 24
    targetSdk = 37
    versionCode = 8
    versionName = "1.0.1"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

    val playStorePackageName = resolveEnvProp("PLAY_STORE_PACKAGE_NAME", applicationId.orEmpty())
    val kofiUrl = resolveEnvProp("KOFI_URL", "")
    resValue("string", "play_store_package_name", escapeXmlResValue(playStorePackageName))
    resValue("string", "kofi_url", escapeXmlResValue(kofiUrl))
  }

  signingConfigs {
    if (hasReleaseSigning) {
      create("release") {
        storeFile = rootProject.file(releaseKeystorePath!!)
        storePassword = releaseKeystorePassword
        keyAlias = releaseKeyAlias
        keyPassword = releaseKeyPassword
      }
    }
  }

  flavorDimensions += "environment"

  productFlavors {
    create("dev") {
      dimension = "environment"
      applicationIdSuffix = ".dev"
      versionNameSuffix = "-dev"
      resValue("string", "app_name", "Directline Dev")
      buildConfigField("String", "ENVIRONMENT", "\"dev\"")
      buildConfigField("Boolean", "ADS_ENABLED", "true")
      manifestPlaceholders["admobAppId"] = testAdmobAppId
      buildConfigField("String", "ADMOB_BANNER_AD_UNIT_ID", "\"$testAdmobBannerUnitId\"")
      buildConfigField("String", "ADMOB_INTERSTITIAL_AD_UNIT_ID", "\"$testAdmobInterstitialUnitId\"")
    }
    create("prod") {
      dimension = "environment"
      resValue("string", "app_name", "Directline")
      buildConfigField("String", "ENVIRONMENT", "\"prod\"")
      // Mock ads are dev-only; uncomment real prod AdMob configuration below when ready:
      buildConfigField("Boolean", "ADS_ENABLED", "false")
      manifestPlaceholders["admobAppId"] = testAdmobAppId
      buildConfigField("String", "ADMOB_BANNER_AD_UNIT_ID", "\"\"")
      buildConfigField("String", "ADMOB_INTERSTITIAL_AD_UNIT_ID", "\"\"")

      // val prodAppId = resolveEnvProp("ADMOB_APP_ID", testAdmobAppId)
      // val prodBannerId = resolveEnvProp("ADMOB_BANNER_AD_UNIT_ID", testAdmobBannerUnitId)
      // val prodInterstitialId = resolveEnvProp("ADMOB_INTERSTITIAL_AD_UNIT_ID", testAdmobInterstitialUnitId)
      //
      // manifestPlaceholders["admobAppId"] = prodAppId
      // buildConfigField("String", "ADMOB_BANNER_AD_UNIT_ID", "\"$prodBannerId\"")
      // buildConfigField("String", "ADMOB_INTERSTITIAL_AD_UNIT_ID", "\"$prodInterstitialId\"")
    }
  }

  buildTypes {
    debug {
      // Test AdMob IDs are configured on the dev flavor only so prodDebug never shows mock ads:
      // manifestPlaceholders["admobAppId"] = testAdmobAppId
      // buildConfigField("String", "ADMOB_BANNER_AD_UNIT_ID", "\"$testAdmobBannerUnitId\"")
      // buildConfigField("String", "ADMOB_INTERSTITIAL_AD_UNIT_ID", "\"$testAdmobInterstitialUnitId\"")
    }
    release {
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      ndk {
        debugSymbolLevel = "FULL"
      }
      if (hasReleaseSigning) {
        signingConfig = signingConfigs.getByName("release")
      }
    }
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }

  buildFeatures {
    compose = true
    aidl = false
    buildConfig = true
    resValues = true
    shaders = false
  }

  packaging {
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
  }
}

kotlin {
  jvmToolchain(17)
}

ksp {
  arg("room.schemaLocation", "$projectDir/schemas")
  arg("room.incremental", "true")
}

dependencies {
  val composeBom = platform(libs.androidx.compose.bom)
  implementation(composeBom)
  androidTestImplementation(composeBom)

  // Core Android
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.biometric)
  implementation(libs.kotlinx.coroutines.android)

  // Lifecycle & ViewModel
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)

  // Compose & Material 3
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.material.icons.extended)
  debugImplementation(libs.androidx.compose.ui.tooling)

  // Navigation
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.hilt.navigation.compose)

  // Dependency Injection (Hilt)
  implementation(libs.hilt.android)
  ksp(libs.hilt.compiler)

  // Local Persistence (Room & DataStore)
  implementation(libs.androidx.room.runtime)
  implementation(libs.androidx.room.ktx)
  ksp(libs.androidx.room.compiler)
  implementation(libs.androidx.datastore.preferences)

  // Phone number parsing & validation
  implementation(libs.libphonenumber)

  // Google AdMob
  implementation(libs.google.play.services.ads)

  // Local unit tests
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.androidx.room.testing)

  // Instrumented tests
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  androidTestImplementation(libs.androidx.test.core)
  androidTestImplementation(libs.androidx.test.ext.junit)
  androidTestImplementation(libs.androidx.test.runner)
  androidTestImplementation(libs.androidx.test.espresso.core)
}
