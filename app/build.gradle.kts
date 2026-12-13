import java.io.File
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Release signing reads a properties file that lives OUTSIDE this repository
// (~/.nadi-signing.properties), so the keystore and its passwords are never
// committed. Without that file the release build is simply unsigned and the
// debug build still works, which keeps the tree buildable for anyone.
//
// WHICH key signs is one line in that file: `signer=debug` or `signer=release`.
// - debug: the original debug key, the one every install up to 1.0.38 carries, so
//   those phones update in place. Its password is public, which is the price.
// - release: the key in the vault (islamna-release-2026), which nothing older can
//   update over. Moving between them is that one word, never a code change.
val signingPropsFile = File(System.getProperty("user.home"), ".nadi-signing.properties")
val signingProps = Properties().apply {
    if (signingPropsFile.exists()) signingPropsFile.inputStream().use { load(it) }
}
val signer = (signingProps.getProperty("signer") ?: "debug").trim().lowercase()

android {
    namespace = "com.temoogin.nadi"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.temoogin.islamna"
        minSdk = 24
        targetSdk = 34
        versionCode = 41
        versionName = "1.0.40"
    }

    signingConfigs {
        if (signingPropsFile.exists()) {
            create("release") {
                if (signer == "release") {
                    storeFile = File(signingProps.getProperty("storeFile"))
                    storePassword = signingProps.getProperty("storePassword")
                    keyAlias = signingProps.getProperty("keyAlias")
                    keyPassword = signingProps.getProperty("keyPassword")
                } else {
                    storeFile = File(
                        signingProps.getProperty("debugStoreFile")
                            ?: File(System.getProperty("user.home"), ".android/debug.keystore").absolutePath
                    )
                    storePassword = signingProps.getProperty("debugStorePassword") ?: "android"
                    keyAlias = signingProps.getProperty("debugKeyAlias") ?: "androiddebugkey"
                    keyPassword = signingProps.getProperty("debugKeyPassword") ?: "android"
                }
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
