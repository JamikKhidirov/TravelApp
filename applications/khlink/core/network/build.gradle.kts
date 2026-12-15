plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    id("dagger.hilt.android.plugin")
    kotlin("kapt")
}

android {
    namespace = "com.example.khlink.core.network"
    compileSdk {
        version = release(36)
    }

    defaultConfig {
        minSdk = 24
        // Адрес khLink API. Переопределяется через -Pkhlink.baseUrl=http://...
        buildConfigField(
            "String",
            "KH_LINK_BASE_URL",
            "\"${project.findProperty("khlink.baseUrl") ?: "http://192.168.31.15:8080/"}\""
        )
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation(project(":applications:khlink:core:common"))
    implementation(project(":applications:khlink:core:domain"))
    implementation(libs.hilt.android)
    kapt(libs.hilt.compiler)
    implementation(libs.retrofit)
    implementation(libs.converter.gson)
    implementation(libs.gson)
    implementation(libs.okhttp)
    implementation(libs.logging.interceptor)
    implementation(libs.kotlinx.coroutines.android)
}
