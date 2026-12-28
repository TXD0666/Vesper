plugins { id("com.android.application"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.plugin.compose") }
android {
 namespace = "io.vesper.cinema"
 compileSdk = 35
 defaultConfig { applicationId = "io.vesper.cinema"; minSdk = 24; targetSdk = 34; versionCode = 29; versionName = "0.23.0" }
 flavorDimensions += "screen"
 productFlavors {
    create("phone") { dimension = "screen" }
 }
 sourceSets.getByName("phone").apply {
    java.srcDir("src/tv/java")
    res.srcDir("src/tv/res")
 }
 buildTypes {
    getByName("release") {
        isMinifyEnabled=false
        // Release artifacts are signed separately with the original VESPER certificate.
        signingConfig = null
    }
 }
 buildToolsVersion = "35.0.0"
 buildFeatures { compose = true }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget = "17" }
}
dependencies {
 implementation(files("libs/tunnel-1.0.20230706.aar"))
 implementation(files("libs/zxing-core-3.5.3.jar"))
 testImplementation("org.json:json:20240303")
 testImplementation("junit:junit:4.13.2")
 implementation(platform("androidx.compose:compose-bom:2024.12.01"))
 implementation("androidx.activity:activity-compose:1.9.3")
 implementation("androidx.compose.material3:material3")
 implementation("androidx.compose.material:material-icons-core")
 implementation("io.coil-kt:coil-compose:2.7.0")
 implementation("com.squareup.okhttp3:okhttp:4.12.0")
 implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
 implementation("androidx.media3:media3-exoplayer:1.5.1")
 implementation("androidx.media3:media3-exoplayer-hls:1.5.1")
 implementation("androidx.media3:media3-exoplayer-dash:1.5.1")
 implementation("androidx.media3:media3-ui:1.5.1")
}
