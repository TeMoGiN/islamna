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
val useReleaseSigning = !providers.gradleProperty("skipReleaseSigning").isPresent && signingPropsFile.exists()
val signingProps = Properties().apply {
    if (useReleaseSigning) signingPropsFile.inputStream().use { load(it) }
}
// A build may override the file with -Psigner=..., so one tree can be signed by
// either key without touching this file.
val signer = ((findProperty("signer") as String?) ?: signingProps.getProperty("signer") ?: "debug")
    .trim().lowercase()

// The install identity, version and name are build parameters with the app's own
// values as defaults, so the same tree builds every identity:
//   gradle assembleRelease                      -> com.temoogin.nadi, the app
//   gradle assembleRelease -PappId=com.temoogin.islamna -PversionName=1.0.42   (old line, history)
val appId = (findProperty("appId") as String?) ?: "com.temoogin.nadi"
val buildVersionCode = (findProperty("versionCode") as String?)?.toInt() ?: 155
val buildVersionName = (findProperty("versionName") as String?) ?: "0.28.61"

android {
    namespace = "com.temoogin.nadi"
    compileSdk = 34

    defaultConfig {
        applicationId = appId
        minSdk = 24
        targetSdk = 34
        versionCode = buildVersionCode
        versionName = buildVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (useReleaseSigning) {
            create("release") {
                if (signer == "release") {
                    val passwordFile = providers.environmentVariable("ISLAMNA_VAULT_PASSWORD_FILE").orNull
                        ?: error("The Islamna release signer requires a temporary vault password file.")
                    val password = File(passwordFile).readText(Charsets.US_ASCII).trimEnd('\r', '\n')
                    check(password.isNotBlank()) { "The Islamna release signing password file is empty." }
                    storeFile = File(signingProps.getProperty("storeFile"))
                    storeType = "PKCS12"
                    storePassword = password
                    keyAlias = signingProps.getProperty("keyAlias")
                    keyPassword = password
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

    /**
     * Two editions of one app.
     *
     * full:     «إسلامنا» as it is published, following its own releases.
     * memorial: a standalone copy with its own package and name, so it installs
     *           beside the original and never touches its data. It carries no
     *           update code at all: nothing in it phones home for a version.
     */
    flavorDimensions += "edition"
    productFlavors {
        create("full") {
            dimension = "edition"
        }
        create("memorial") {
            dimension = "edition"
            applicationId = "com.temoogin.islamna.memorial"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (useReleaseSigning) {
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
        // The test JVM is sized so the build daemon and the tests fit the machine at
        // the same time; without this the daemon is killed for memory mid-run.
        unitTests.all { it.maxHeapSize = "384m" }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")

    // Instrumented: the foreground-service window, which Robolectric cannot see.
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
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
