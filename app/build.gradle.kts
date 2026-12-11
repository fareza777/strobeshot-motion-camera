import java.io.File
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

fun configValue(name: String): String {
    providers.gradleProperty(name).orNull?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
    return providers.environmentVariable(name).orNull?.trim().orEmpty()
}

fun buildConfigString(value: String): String =
    "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

val productionAdmobAppId = configValue("STROBESHOT_ADMOB_APP_ID")
val productionAdmobBannerId = configValue("STROBESHOT_ADMOB_BANNER_ID")
val productionAdmobInterstitialId = configValue("STROBESHOT_ADMOB_INTERSTITIAL_ID")
val productionAdmobRewardedId = configValue("STROBESHOT_ADMOB_REWARDED_ID")
val hasProductionAdUnits = listOf(
    productionAdmobBannerId,
    productionAdmobInterstitialId,
    productionAdmobRewardedId
).any { it.isNotBlank() }

if (hasProductionAdUnits && productionAdmobAppId.isBlank()) {
    throw GradleException("STROBESHOT_ADMOB_APP_ID is required when production ad unit IDs are configured.")
}

android {
    namespace = "com.f7developer.strobeshot"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.f7developer.strobeshot"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "PRODUCTION_ADMOB_BANNER_ID", buildConfigString(productionAdmobBannerId))
        buildConfigField("String", "PRODUCTION_ADMOB_INTERSTITIAL_ID", buildConfigString(productionAdmobInterstitialId))
        buildConfigField("String", "PRODUCTION_ADMOB_REWARDED_ID", buildConfigString(productionAdmobRewardedId))
    }

    signingConfigs {
        create("release") {
            val props = Properties()
            val propsFile = rootProject.file("keystore.properties")
            if (propsFile.exists()) {
                propsFile.inputStream().use(props::load)
                storeFile = props.getProperty("storeFile")?.let { rootProject.file(it) }
                storePassword = props.getProperty("storePassword")
                keyAlias = props.getProperty("keyAlias")
                keyPassword = props.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            manifestPlaceholders["admobAppId"] = "ca-app-pub-3940256099942544~3347511713"
        }
        release {
            // The SDK requires a syntactically valid app ID even when live ad units are not configured.
            // Supply STROBESHOT_ADMOB_APP_ID for a commercial release build.
            manifestPlaceholders["admobAppId"] = productionAdmobAppId.ifBlank {
                "ca-app-pub-3940256099942544~3347511713"
            }
            isMinifyEnabled = true
            isShrinkResources = true
            if (rootProject.file("keystore.properties").exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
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

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.play.services.ads)
    implementation(libs.billing)
    implementation(libs.play.review)
    implementation(libs.play.review.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
