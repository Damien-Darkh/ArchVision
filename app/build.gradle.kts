plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.damien.archvision"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.damien.archvision"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}



dependencies {

    // AndroidX
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.graphics.core)
    implementation(libs.material)

    // Firebase
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.firestore)

    // ARCore
    implementation(libs.core)

    // Filament 1.68.0
    implementation(libs.filament.android)
    implementation(libs.filament.gltfio.android)
    implementation(libs.google.filament.utils.android)


    // CameraX
    implementation(libs.androidx.camera.view)
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera.camera22)
    implementation(libs.camera.lifecycle)

    // Local unit testing
    testImplementation(libs.junit)
    testImplementation(libs.mockito.core)
    testImplementation(libs.mockito.kotlin)
    testImplementation(libs.bytebuddy)

    // Android instrumentation testing
    androidTestImplementation(libs.androidx.junit.v121)
    androidTestImplementation(libs.androidx.runner)
    androidTestImplementation(libs.androidx.rules)
    androidTestImplementation(libs.androidx.espresso.core.v361)
}

