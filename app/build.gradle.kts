plugins { id("com.android.application") }

android {
    namespace = "com.serverroom.rescue"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.serverroom.rescue"
        minSdk = 30
        targetSdk = 36
        versionCode = 1
        versionName = "0.0.1"
    }
    signingConfigs {
        // Test key shared by every debug build, so a new APK installs over the old one.
        // Use your own upload key for Google Play.
        getByName("debug") {
            storeFile = file("test.keystore")
            storePassword = "android"
            keyAlias = "test"
            keyPassword = "android"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}
