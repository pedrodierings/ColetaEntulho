plugins {
    alias(libs.plugins.android.application)
}

// Evita travamentos do OneDrive em arquivos temporários (mergeLibDexDebug, etc.)
if (projectDir.absolutePath.contains("OneDrive", ignoreCase = true)) {
    layout.buildDirectory.set(
        File(System.getProperty("user.home"), "AndroidBuilds/${rootProject.name}/${project.name}")
    )
}

android {
    namespace = "com.example.coletaentulho"
    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = "com.example.coletaentulho"
        minSdk = 21
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.livedata)
    implementation(libs.room.runtime)
    annotationProcessor(libs.room.compiler)
    implementation(libs.room.ktx)
    implementation(libs.recyclerview)

    // Test libs
    testImplementation(libs.junit)
    testImplementation(libs.mockito.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.room.testing)
}
