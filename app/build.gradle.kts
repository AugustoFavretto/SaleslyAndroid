plugins {
    alias(libs.plugins.android.application)
    id("com.google.gms.google-services")
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.10"
}

// Keep the upload key and passwords outside the project and version control.
val uploadKeystore = providers.environmentVariable("SALESLY_UPLOAD_KEYSTORE").orNull
val uploadStorePassword = providers.environmentVariable("SALESLY_UPLOAD_STORE_PASSWORD").orNull
val uploadKeyAlias = providers.environmentVariable("SALESLY_UPLOAD_KEY_ALIAS").orNull
val uploadKeyPassword = providers.environmentVariable("SALESLY_UPLOAD_KEY_PASSWORD").orNull
val uploadSigningValues = listOf(uploadKeystore, uploadStorePassword, uploadKeyAlias, uploadKeyPassword)
require(uploadSigningValues.all { it.isNullOrBlank() } || uploadSigningValues.all { !it.isNullOrBlank() }) {
    "Set all four SALESLY_UPLOAD_* environment variables, or none of them."
}
val hasUploadSigning = uploadSigningValues.all { !it.isNullOrBlank() }

android {
    namespace = "com.br.salesly"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.br.salesly"
        minSdk = 24
        targetSdk = 36
        versionCode = 7
        versionName = "2.3"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (hasUploadSigning) {
            create("upload") {
                storeFile = file(uploadKeystore!!)
                storePassword = uploadStorePassword
                keyAlias = uploadKeyAlias
                keyPassword = uploadKeyPassword
            }
        }
    }

    buildTypes {
        release {
            isDebuggable = false
            if (hasUploadSigning) signingConfig = signingConfigs.getByName("upload")
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    implementation(platform("com.google.firebase:firebase-bom:35.2.0"))
    implementation("com.google.firebase:firebase-analytics")
    implementation("com.google.firebase:firebase-messaging")
    implementation("androidx.webkit:webkit:1.18.0")
    implementation("androidx.browser:browser:1.10.0")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.ui:ui-android:1.11.2")
    implementation("androidx.compose.foundation:foundation-android:1.11.2")
    implementation("androidx.compose.animation:animation-android:1.11.2")
    implementation("androidx.compose.material3:material3-android:1.4.0")
    implementation("androidx.compose.material:material-icons-extended-android:1.7.8")
    implementation("androidx.navigation:navigation-compose:2.9.6")
    testImplementation(libs.junit)
    testImplementation("org.json:json:20240303")
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}
