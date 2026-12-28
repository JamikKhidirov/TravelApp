import java.net.URI

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    id("dagger.hilt.android.plugin")
    kotlin("kapt")
}

// Хост и порт deep link берутся из того же адреса сервера, что и API.
val gotravelBaseUrl = project.findProperty("gotravel.baseUrl")?.toString()
    ?: "http://10.0.2.2:8080/"
val gotravelBaseUri = runCatching { URI(gotravelBaseUrl) }.getOrNull()
val gotravelDeepLinkHost = gotravelBaseUri?.host ?: "10.0.2.2"
val gotravelDeepLinkPort = when {
    gotravelBaseUri?.port != null && gotravelBaseUri.port > 0 -> gotravelBaseUri.port
    gotravelBaseUrl.startsWith("https", ignoreCase = true) -> 443
    else -> 80
}

android {
    namespace = "com.example.gotravel.app"
    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = "com.example.gotravel"
        minSdk = 24
        targetSdk = 34
        versionCode = project.findProperty("versionCode")?.toString()?.toInt() ?: 1
        versionName = project.findProperty("versionName")?.toString() ?: "1.0.0"

        manifestPlaceholders["gotravelDeepLinkHost"] = gotravelDeepLinkHost
        manifestPlaceholders["gotravelDeepLinkPort"] = gotravelDeepLinkPort.toString()

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // Как и в TravelApp, release подписывается debug-ключом,
            // чтобы APK из CI можно было сразу установить на устройство.
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)

    implementation(libs.hilt.android)
    kapt(libs.hilt.compiler)

    // Вся логика, экраны, ресурсы (иконка, тема, splash) GoTravel живут
    // в feature-модуле, а этот модуль собирает из них самостоятельное
    // приложение со своим applicationId и манифестом.
    implementation(project(":applications:TravelApp:feature:gotravel"))
    implementation(project(":applications:TravelApp:core:network"))
    implementation(project(":core:common"))
    implementation(project(":core:uikit"))

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
