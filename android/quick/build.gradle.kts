plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Share Grod's native views without linking the launcher or its permissions.
val grodUi = layout.buildDirectory.dir("generated/grodUi")
val prepareGrodUi by tasks.registering(Sync::class) {
    into(grodUi)
    from("../app/src/main/kotlin/dev/grod/Ui.kt") {
        into("kotlin")
        filter { line -> if (line == "package dev.grod") "package dev.grod.quick" else line }
    }
    from("../app/src/main/res/values-night/grod_colors.xml") { into("res/values") }
    from("../app/src/main/res/drawable") {
        include("grod_mark.xml", "lucide_x.xml", "lucide_layout_grid.xml")
        into("res/drawable")
    }
}
tasks.named("preBuild") { dependsOn(prepareGrodUi) }

android {
    sourceSets.getByName("main") {
        java.srcDir(grodUi.map { it.dir("kotlin") })
        res.srcDir(grodUi.map { it.dir("res") })
    }
    namespace = "dev.grod.quick"
    compileSdk = 35
    defaultConfig {
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
