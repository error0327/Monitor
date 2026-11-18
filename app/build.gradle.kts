plugins { id("com.android.application") }
android {
    namespace = "dev.sensor.monitor"
    compileSdk { version = release(37) { minorApiLevel = 0 } }
    defaultConfig {
        applicationId = "dev.sensor.monitor"
        minSdk = 34
        targetSdk = 37
        versionCode = 3
        versionName = "0.3"
        testInstrumentationRunner = "dev.sensor.monitor.MonitorChecks"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
dependencies { testImplementation("junit:junit:4.13.2") }
