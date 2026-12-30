plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ktlint)
}

// To add a language: one word here, then translate values/strings.xml into its folder
val languages = listOf("en", "iw")

android {
    namespace = "com.wakit.app"
    compileSdk { version = release(37) { minorApiLevel = 2 } }

    defaultConfig {
        applicationId = "com.wakit.app"
        minSdk = 28
        targetSdk = 37
        versionCode = 19
        versionName = "1.1.0"
        // Phones, and the few computers with Android. The rest only makes the app bigger
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") }
        buildConfigField("String", "LANGUAGES", "\"${languages.joinToString(",")}\"")
    }
    androidResources {
        localeFilters += languages
        generateLocaleConfig = true
    }
    bundle { language { enableSplit = false } } // or Google Play leaves out the other languages
    dependenciesInfo {
        includeInApk = false // F-Droid does not accept Google's encrypted list
        includeInBundle = false
    }
    packaging { jniLibs { useLegacyPackaging = true } } // packed, so the download is half as big
    buildFeatures {
        compose = true
        buildConfig = true
    }
    flavorDimensions += "store"
    productFlavors {
        // why: Google Play may refuse an app that reads notifications, so Deleted messages is only in github.
        // Updates too: Google Play brings its own
        create("github") { isDefault = true }
        create("play")
    }
    signingConfigs {
        // why: this key is worth nothing, it only lets test builds update each other
        create("preview") {
            storeFile = rootProject.file("test.p12")
            storePassword = "testtest"
            keyAlias = "test"
            keyPassword = "testtest"
        }
    }
    buildTypes {
        // unsigned: only the workflow signs it
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        create("preview") {
            initWith(getByName("release"))
            applicationIdSuffix = ".test"
            versionNameSuffix = "-test"
            signingConfig = signingConfigs.getByName("preview")
        }
    }
    lint {
        warningsAsErrors = true
        // why: a new version somewhere must not turn our checks red. Dependabot tells about it
        disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion", "OldTargetApi")
        // why: we want the space that is free now. Media3 writes the file, and cannot ask Android to clear caches
        disable += "UsableSpace"
    }
    testOptions.unitTests {
        isIncludeAndroidResources = true
        all {
            it.maxParallelForks = 3
            it.maxHeapSize = "2g"
            it.systemProperty("pictures", rootProject.file("build/pictures").path)
            it.systemProperty("looks", providers.gradleProperty("looks").getOrElse(""))
        }
    }
}

kotlin {
    jvmToolchain(21)
    compilerOptions { allWarningsAsErrors = true }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.core.ktx)
    implementation(libs.lifecycle.compose)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.datastore)
    implementation(libs.glance.appwidget)
    implementation(libs.litert)
    implementation(libs.lottie)
    implementation(libs.media3.effect)
    implementation(libs.media3.transformer)
    implementation(libs.work)
    "githubImplementation"(libs.biometric)

    debugImplementation(libs.compose.test.manifest)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.test)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}
