import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

fun loadProperties(name: String) = Properties().apply {
    val file = rootProject.file(name)
    if (file.exists()) file.inputStream().use { load(it) }
}

val adIds = loadProperties("ads.properties")
val signing = loadProperties("keystore.properties")

/** Google's public test ids. Safe to tap, never earn money. */
val testAdIds = mapOf(
    "appId" to "ca-app-pub-3940256099942544~3347511713",
    "banner" to "ca-app-pub-3940256099942544/9214589741",
    "interstitial" to "ca-app-pub-3940256099942544/1033173712",
    "rewarded" to "ca-app-pub-3940256099942544/5224354917",
)

android {
    namespace = "com.easypuzzlebox.games"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        // Permanent once the app is on Google Play. Change it before the first upload or never.
        applicationId = "com.easypuzzlebox.games"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
    }

    signingConfigs {
        if (signing.containsKey("storeFile")) {
            create("release") {
                storeFile = rootProject.file(signing.getProperty("storeFile"))
                storePassword = signing.getProperty("storePassword")
                keyAlias = signing.getProperty("keyAlias")
                keyPassword = signing.getProperty("keyPassword")
            }
        }
    }

    fun com.android.build.api.dsl.ApplicationBuildType.useAdIds(id: (String) -> String) {
        manifestPlaceholders["admobAppId"] = id("appId")
        buildConfigField("String", "ADMOB_APP_ID", "\"${id("appId")}\"")
        buildConfigField("String", "AD_BANNER", "\"${id("banner")}\"")
        buildConfigField("String", "AD_INTERSTITIAL", "\"${id("interstitial")}\"")
        buildConfigField("String", "AD_REWARDED", "\"${id("rewarded")}\"")
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            useAdIds { testAdIds.getValue(it) }
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
            useAdIds { key ->
                adIds.getProperty(key)?.trim()?.takeIf { it.isNotEmpty() } ?: testAdIds.getValue(key)
            }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            it.maxHeapSize = "2g"
            it.maxParallelForks = (Runtime.getRuntime().availableProcessors() - 1).coerceIn(1, 3)
            it.systemProperty("robolectric.graphicsMode", "NATIVE")
            it.systemProperty("robolectric.pixelCopyRenderMode", "hardware")
            it.systemProperty("screenshots.dir", layout.buildDirectory.dir("screenshots").get().asFile.path)
        }
    }
}

// Stops you from publishing an app that can never earn anything.
val warnAboutTestAds = tasks.register("warnAboutTestAds") {
    val stillTest = testAdIds.filter { (key, value) -> (adIds.getProperty(key)?.trim() ?: value) == value }.keys.toList()
    doLast {
        if (stillTest.isNotEmpty()) {
            logger.warn("\nWARNING: ads.properties still has Google's test value for $stillTest.\n" +
                "This release build works, but it earns NO money. Do not publish it.\n")
        }
    }
}
tasks.matching { it.name == "preReleaseBuild" }.configureEach { dependsOn(warnAboutTestAds) }

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.core.ktx)
    implementation(libs.lifecycle.compose)
    implementation(libs.serialization.json)
    implementation(libs.coroutines.android)
    implementation(libs.ads)
    implementation(libs.ump)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test)
    debugImplementation(libs.compose.ui.test.manifest)
}
