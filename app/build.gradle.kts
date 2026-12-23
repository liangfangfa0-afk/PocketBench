plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "com.ljj.PocketBench"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }
    defaultConfig {
        applicationId = "com.ljj.PocketBench.beta"
        minSdk = 34
        targetSdk = 36
        versionCode = 33
        versionName = "1.0.0.33 BETA1"
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
dependencies {
    implementation("com.github.itoseo.coui-kit:coui:17.0.3-alpha2")
    implementation("com.github.itoseo.coui-kit:coui-icons:17.0.3-alpha2")
    implementation("top.yukonga.miuix.kmp:miuix-ui-android:0.9.4")
    implementation("com.github.skydoves:cloudy:1.0.0-alpha01")
    implementation(platform("androidx.compose:compose-bom-alpha:2026.08.01"))
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.activity:activity-compose:1.13.0")
}
