plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "app.siddu.aodkeeper"
    compileSdk = 35

    defaultConfig {
        applicationId = "app.siddu.aodkeeper"
        minSdk = 30 // Wireless debugging exists from Android 11 (API 30)
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    // Fixed debug key so new builds install over the old one (keeps the pairing data).
    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }

    packaging {
        resources {
            excludes += setOf(
                "META-INF/versions/9/OSGI-INF/MANIFEST.MF",
                "META-INF/DEPENDENCIES",
                "META-INF/AL2.0",
                "META-INF/LGPL2.1"
            )
        }
    }
}

dependencies {
    implementation("com.github.MuntashirAkon:libadb-android:3.1.1")
    implementation("org.conscrypt:conscrypt-android:2.5.3")
    // libadb-android ships bcprov-jdk15to18 at runtime only; compile against the same API.
    compileOnly("org.bouncycastle:bcprov-jdk18on:1.81")
    // Keep a single copy of bcprov at runtime.
    implementation("org.bouncycastle:bcpkix-jdk18on:1.81") {
        exclude(group = "org.bouncycastle", module = "bcprov-jdk18on")
        exclude(group = "org.bouncycastle", module = "bcutil-jdk18on")
    }
}
