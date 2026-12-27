import java.util.Properties

plugins {
    id("com.android.application")
}

// The release key lives outside the repository. local.properties points to it with
// signing.properties=<path>; machines without it fall back to the debug key.
val signingProps: Properties? = rootProject.file("local.properties").takeIf { it.isFile }
    ?.let { f -> Properties().apply { f.inputStream().use { load(it) } } }
    ?.getProperty("signing.properties")
    ?.let { path -> Properties().apply { file(path).inputStream().use { load(it) } } }

if (signingProps == null) {
    logger.warn("No release key configured: release APKs will be signed with the debug key and cannot update an installed release.")
}

android {
    namespace = "com.example.vnwidget"
    compileSdk = 37
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "vn.lichnhaminh.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 10400
        versionName = "1.4.0"
    }

    signingConfigs {
        if (signingProps != null) {
            create("release") {
                storeFile = file(signingProps.getProperty("storeFile"))
                storePassword = signingProps.getProperty("storePassword")
                keyAlias = signingProps.getProperty("keyAlias")
                keyPassword = signingProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName(if (signingProps != null) "release" else "debug")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    // android.jar only ships org.json stubs for local unit tests
    testImplementation("org.json:json:20240303")
}
