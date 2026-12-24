plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "io.github.sammy1881.trellis.agentcontract"
    compileSdk = 37

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}
