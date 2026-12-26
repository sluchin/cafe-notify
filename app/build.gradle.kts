import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
}

// 接続の設定 (SSID と, ポータルのドメイン) は, local.properties (コミットしない) か,
// Gradle のプロパティ (-Pstarbuckswifi.ssid=...) で変えられる. どちらもなければ既定値を使う.
val localProperties =
    Properties().apply {
        val file = rootProject.file("local.properties")
        if (file.exists()) {
            file.reader(Charsets.UTF_8).use { load(it) }
        }
    }

/** 設定の値を, local.properties, Gradle のプロパティ, 既定値の順に探す. */
fun configValue(
    name: String,
    default: String,
): String = localProperties.getProperty(name) ?: providers.gradleProperty(name).orNull ?: default

/** BuildConfig に書く, 文字列の値 (引用符を付ける). */
fun configString(
    name: String,
    default: String,
): String = "\"" + configValue(name, default).replace("\\", "\\\\").replace("\"", "\\\"") + "\""

// Kotlin の警告が出たら, ビルドを失敗させる (core と同じ)
kotlin {
    compilerOptions {
        allWarningsAsErrors.set(true)
    }
}

android {
    namespace = "io.github.sluchin.cafenotify"
    // build-tools は, Docker のイメージに入っている版に固定する (SDK は読み取り専用)
    compileSdk = 37
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "io.github.sluchin.cafenotify"
        // WifiNetworkSuggestion と Network.fromNetworkHandle は, Android 10 (API 29) から
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"

        // 接続の設定 (README の「設定」を参照. 店で確かめて変える)
        buildConfigField("String", "SSID", configString("starbuckswifi.ssid", "at_STARBUCKS_Wi2"))
        buildConfigField(
            "String",
            "PORTAL_DOMAINS",
            configString("starbuckswifi.portalDomains", "wi2.ne.jp"),
        )
    }

    // リリース版の署名の鍵は, 環境変数で渡す (リポジトリに置かない). なければ, 署名しない APK になる
    val keystore = providers.environmentVariable("RELEASE_KEYSTORE").orNull
    if (keystore != null) {
        signingConfigs.create("release") {
            storeFile = file(keystore)
            storePassword = providers.environmentVariable("RELEASE_KEYSTORE_PASSWORD").get()
            keyAlias = providers.environmentVariable("RELEASE_KEY_ALIAS").get()
            keyPassword = providers.environmentVariable("RELEASE_KEY_PASSWORD").get()
        }
    }
    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
        }
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.all {
            it.useJUnitPlatform()
        }
    }

    // 警告も, エラーにする
    lint {
        warningsAsErrors = true
        abortOnError = true
    }
}

// APK の名前を, アプリの名前と版にする (例: cafe-notify-0.1.0-debug.apk)
base {
    archivesName = "cafe-notify-${android.defaultConfig.versionName}"
}

dependencies {
    implementation(project(":core"))
    implementation(libs.androidx.work)
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.kotlin.test)
    testRuntimeOnly(libs.junit.launcher)
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
}
