plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.vodavodochka.osucore"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.vodavodochka.osucore"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)

    //kotlin-io for reading .osr files
    implementation("org.jetbrains.kotlinx:kotlinx-io-core:0.6.0")

    //lzma parser
    implementation("org.apache.commons:commons-compress:1.27.1")
    implementation("org.tukaani:xz:1.10")
}