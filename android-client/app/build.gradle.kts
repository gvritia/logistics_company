plugins {
    alias(libs.plugins.android.application)
}

val debugApiUrl = providers.gradleProperty("LOGISTICS_DEBUG_API_URL")
    .orElse("http://10.0.2.2:8080/api/")
val releaseApiUrl = providers.gradleProperty("LOGISTICS_API_URL")
    .orElse("https://example.invalid/api/")

android {
    namespace = "com.lcorp.android"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.lcorp.android"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            buildConfigField("String", "API_BASE_URL", "\"${debugApiUrl.get()}\"")
        }
        release {
            val apiUrl = releaseApiUrl.get()
            require(apiUrl.startsWith("https://")) {
                "LOGISTICS_API_URL must use HTTPS."
            }
            buildConfigField("String", "API_BASE_URL", "\"$apiUrl\"")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.lifecycle.livedata)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.material)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.swiperefreshlayout)
    implementation(libs.retrofit.core)
    implementation(libs.retrofit.gson)
    implementation(libs.okhttp)
    implementation(libs.gson)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}
