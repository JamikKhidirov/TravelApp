plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    id("com.google.gms.google-services") version "4.4.4" // плагин Firebase


    id("dagger.hilt.android.plugin")
    kotlin("kapt")
}

android {
    namespace = "com.example.travelapp"
    compileSdk {
        version = release(36)
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }



    // 1. Создаем конфиг для подписи
    signingConfigs {
        create("release") {
            // GitLab подставит эти значения сам
            storeFile = file(System.getenv("KEYSTORE_PATH") ?: "debug.keystore")
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = System.getenv("KEY_ALIAS")
            keyPassword = System.getenv("KEY_PASSWORD")
        }
    }

    defaultConfig {
        applicationId = "com.example.travelapp"
        minSdk = 24
        targetSdk = 34
        versionCode = project.findProperty("versionCode")?.toString()?.toInt() ?: 1
        versionName = project.findProperty("versionName")?.toString() ?: "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }



    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources= false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )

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
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    implementation("androidx.core:core-splashscreen:1.2.0")



    implementation(project(":applications:TravelApp:core:cache"))
    implementation(project(":core:common"))
    implementation(project(":applications:TravelApp:core:network"))
    implementation(project(":core:location"))
    implementation(project(":core:uikit"))
    implementation(project(":applications:TravelApp:feature:home"))
    implementation(project(":applications:TravelApp:feature:search"))
    implementation(project(":applications:TravelApp:feature:favorites"))
    implementation(project(":applications:TravelApp:feature:gotravel"))
    implementation(project(":applications:TravelApp:navigation"))



    implementation(platform("com.google.firebase:firebase-bom:34.11.0"))
    implementation("com.google.firebase:firebase-messaging-ktx:24.1.2")
    implementation("androidx.core:core-ktx:1.18.0")
    implementation("androidx.compose.ui:ui:1.10.5")
    implementation("androidx.compose.material3:material3:1.4.0")
    implementation("androidx.activity:activity-compose:1.13.0")


    // build.gradle.kts (module)
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.0")
    testImplementation("io.mockk:mockk:1.13.10")
    testImplementation("com.google.truth:truth:1.4.2") // опционально, для ассертов
    testImplementation("app.cash.turbine:turbine:1.1.0") // для тестов Flow


    testImplementation("org.robolectric:robolectric:4.13")
    // ... ваши зависимости
    implementation(libs.hilt.android)
    debugImplementation(libs.leakcanary)
    kapt(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)

    
}
