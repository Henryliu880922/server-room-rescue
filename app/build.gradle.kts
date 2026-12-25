import java.util.Properties
import org.gradle.api.tasks.testing.logging.TestExceptionFormat

plugins { id("com.android.application") }

// 上架金鑰的位置和密碼放在 keystore.properties，這個檔案不進版本庫。
val releaseKey = Properties().apply {
    rootProject.file("keystore.properties").takeIf { it.exists() }?.reader()?.use { load(it) }
}
fun key(name: String) = releaseKey.getProperty(name).orEmpty().trim()
val hasReleaseKey = listOf("storeFile", "storePassword", "keyAlias", "keyPassword").all { key(it).isNotEmpty() }

android {
    namespace = "com.serverroom.rescue"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.serverroom.rescue"
        minSdk = 30
        targetSdk = 36
        versionCode = 2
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
        if (hasReleaseKey) create("release") {
            storeFile = file(key("storeFile").replaceFirst("~", System.getProperty("user.home")))
            storePassword = key("storePassword")
            keyAlias = key("keyAlias")
            keyPassword = key("keyPassword")
        }
    }
    buildTypes {
        release {
            isDefault = true
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.findByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    // 單元測試也測 release 版
    testBuildType = "release"
    testOptions {
        unitTests.all {
            it.testLogging {
                events("passed", "failed", "skipped")
                exceptionFormat = TestExceptionFormat.FULL
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    // 只用在單元測試，不會包進 App
    testImplementation("junit:junit:4.13.2")
}
