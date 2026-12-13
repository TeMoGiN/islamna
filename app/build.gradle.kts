import java.io.File
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Release signing reads a properties file that lives OUTSIDE this repository
// (~/.nadi-signing.properties), so the upload keystore and its passwords are
// never committed. Without that file the release build is simply unsigned and
// the debug build still works, which keeps the tree buildable for anyone.
val signingPropsFile = File(System.getProperty("user.home"), ".nadi-signing.properties")
val signingProps = Properties().apply {
    if (signingPropsFile.exists()) signingPropsFile.inputStream().use { load(it) }
}

android {
    namespace = "com.temoogin.nadi"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.temoogin.islamna"
        minSdk = 24
        targetSdk = 34
        versionCode = 39
        versionName = "1.0.38"
    }

    signingConfigs {
        if (signingPropsFile.exists()) {
            create("release") {
                storeFile = File(signingProps.getProperty("storeFile"))
                storePassword = signingProps.getProperty("storePassword")
                keyAlias = signingProps.getProperty("keyAlias")
                keyPassword = signingProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (signingPropsFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
}

/**
 * Each test class gets its own JVM. Several render tests set the night mode at
 * runtime, and that is global state: run in one shared JVM, a class that builds an
 * activity after another class has switched the mode throws on setup, while the same
 * class passes on its own. A fresh JVM per class costs time and removes the class of
 * failure entirely.
 */
tasks.withType<Test>().configureEach {
    forkEvery = 1
    maxParallelForks = 1
}
