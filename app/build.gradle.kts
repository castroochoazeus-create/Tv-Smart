plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.tvsmart"
    compileSdk = 37

    val githubOwner = providers.gradleProperty("github.owner")
        .orElse(providers.environmentVariable("GITHUB_REPOSITORY_OWNER"))
        .orElse("castroochoazeus-create")
        .get()
        .trim()
        .replace("\"", "")
    val githubRepo = providers.gradleProperty("github.repo")
        .orElse(providers.environmentVariable("GITHUB_REPOSITORY").map { it.substringAfter('/') })
        .orElse("Tv-Smart")
        .get()
        .trim()
        .replace("\"", "")
    val githubToken = providers.gradleProperty("github.token")
        .orElse(providers.environmentVariable("GITHUB_TOKEN"))
        .orElse("")
        .get()
        .trim()
        .replace("\"", "")

    defaultConfig {
        applicationId = "com.example.tvsmart"
        minSdk = 23
        targetSdk = 35
        versionCode = 9
        versionName = "1.2.6"
        buildConfigField("String", "GITHUB_OWNER", "\"$githubOwner\"")
        buildConfigField("String", "GITHUB_REPO", "\"$githubRepo\"")
        buildConfigField("String", "GITHUB_TOKEN", "\"$githubToken\"")
    }

    val keystorePath = providers.environmentVariable("ANDROID_KEYSTORE_PATH").orNull
    val keystorePassword = providers.environmentVariable("ANDROID_KEYSTORE_PASSWORD").orNull
    val keyAliasEnv = providers.environmentVariable("ANDROID_KEY_ALIAS").orNull
    val keyPasswordEnv = providers.environmentVariable("ANDROID_KEY_PASSWORD").orNull

    signingConfigs {
        if (!keystorePath.isNullOrBlank() &&
            !keystorePassword.isNullOrBlank() &&
            !keyAliasEnv.isNullOrBlank() &&
            !keyPasswordEnv.isNullOrBlank()
        ) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = keystorePassword
                keyAlias = keyAliasEnv
                keyPassword = keyPasswordEnv
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
    }
    buildFeatures {
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}



dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.leanback)
    implementation(libs.glide)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.ui)
    implementation(libs.media3.common)
    implementation(libs.media3.extractor)
    implementation(libs.media3.hls)

    // Networking for Xtream Codes API
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
}
