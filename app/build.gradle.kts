import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        load(file.inputStream())
    }
}


android {
    namespace = "com.example.identityapplication"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.identityapplication"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"


        //testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField(
            "String",
            "TENCENT_SECRET_ID",
            "\"${localProperties["TENCENT_SECRET_ID"]}\""
        )

        buildConfigField(
            "String",
            "TENCENT_SECRET_KEY",
            "\"${localProperties["TENCENT_SECRET_KEY"]}\""
        )
        buildConfigField("String", "TEST", "\"OK\"")

    }

    buildFeatures {
        buildConfig = true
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

    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation ("com.google.code.gson:gson:2.10.1")


    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}