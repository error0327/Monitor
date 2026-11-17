plugins { id("com.android.application") }
android {
    namespace = "dev.sensor.monitor.fixture"
    compileSdk { version = release(37) { minorApiLevel = 0 } }
    defaultConfig { applicationId = "dev.sensor.monitor.fixture"; minSdk = 34; targetSdk = 37; versionCode = 1; versionName = "test-only" }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
