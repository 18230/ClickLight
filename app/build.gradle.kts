import java.util.Properties

plugins { id("com.android.application") }

// Release signing key lives outside the repo: ~/.clicklight/keystore.properties
val ksProps = Properties().apply {
    val f = File(System.getProperty("user.home"), ".clicklight/keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "com.gaoqi.clicklight"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.gaoqi.clicklight"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }
    signingConfigs {
        if (ksProps.containsKey("storeFile")) create("release") {
            storeFile = File(ksProps.getProperty("storeFile"))
            storePassword = ksProps.getProperty("storePassword")
            keyAlias = ksProps.getProperty("keyAlias")
            keyPassword = ksProps.getProperty("keyPassword")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
