plugins {
    id("com.android.library")
}

fun longProp(name: String, default: Long): Long =
    (project.findProperty(name) as String?)?.toLong() ?: default

android {
    namespace = "dev.sumukh.hourly"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        minSdk = 26

        // Duty timings. The defaults are one hour, 15 minutes and 3 hours.
        buildConfigField("long", "DUTY_INTERVAL_MS", "${longProp("dutyIntervalMs", 3_600_000L)}L")
        buildConfigField("long", "DUTY_TOLERANCE_MS", "${longProp("dutyToleranceMs", 900_000L)}L")
        buildConfigField("long", "DUTY_DETECTION_MS", "${longProp("dutyDetectionMs", 10_800_000L)}L")
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}

dependencies {
    implementation(project(":core"))
    implementation("androidx.work:work-runtime-ktx:2.12.0")
    testImplementation("junit:junit:4.13.2")
}
