import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    kotlin("jvm") version "2.1.0"
    kotlin("plugin.serialization") version "2.1.0"
    id("org.jetbrains.kotlin.plugin.compose") version "2.1.0"
    id("org.jetbrains.compose") version "1.7.3"
}

val appVersion = "1.0.0"

group = "com.badboda.iptv"
version = appVersion

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("io.coil-kt.coil3:coil-compose:3.0.4")
    implementation("io.coil-kt.coil3:coil-network-okhttp:3.0.4")
    implementation("uk.co.caprica:vlcj:4.8.3")
}

// Build-time values (TMDB token from the CI secret, app version) as a Kotlin source file.
val generateBuildInfo by tasks.registering {
    val out = layout.buildDirectory.dir("generated/buildinfo")
    val token = System.getenv("TMDB_TOKEN") ?: ""
    inputs.property("version", appVersion)
    inputs.property("tmdb", token)
    outputs.dir(out)
    doLast {
        val f = out.get().file("com/badboda/iptv/BuildInfo.kt").asFile
        f.parentFile.mkdirs()
        val esc = token.replace("\\", "\\\\").replace("\"", "\\\"")
        f.writeText(
            """
            |package com.badboda.iptv
            |
            |object BuildInfo {
            |    const val VERSION = "$appVersion"
            |    const val TMDB_TOKEN = "$esc"
            |}
            |""".trimMargin(),
        )
    }
}
kotlin.sourceSets.main { kotlin.srcDir(generateBuildInfo) }

compose.desktop {
    application {
        mainClass = "com.badboda.iptv.MainKt"
        jvmArgs += listOf("-Dfile.encoding=UTF-8", "-Dsun.java2d.uiScale.enabled=true")
        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Exe)
            packageName = "Badboda IPTV"
            packageVersion = appVersion
            description = "Badboda IPTV for Windows"
            vendor = "Badboda"
            copyright = "Badboda"
            // Bundled VLC (libvlc + plugins), put in vlc/windows by CI. Shipped next to the app.
            appResourcesRootDir.set(project.layout.projectDirectory.dir("vlc"))
            modules("java.naming", "java.sql", "jdk.unsupported", "java.net.http", "jdk.crypto.ec")
            windows {
                iconFile.set(project.file("icons/icon.ico"))
                menuGroup = "Badboda"
                shortcut = true
                dirChooser = true
                perUserInstall = true
                // Fixed id so a new version installs over the old one.
                upgradeUuid = "6f1d1c43-7a8e-4f43-9b7e-8c2b1a7d5e21"
            }
            linux {
                iconFile.set(project.file("icons/icon.png"))
            }
        }
        buildTypes.release.proguard {
            isEnabled.set(false)
        }
    }
}

// Screenshots of the main screens, rendered off screen with the demo playlist (see Shots.kt).
val shots by tasks.registering(JavaExec::class) {
    dependsOn("testClasses")
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.badboda.iptv.ShotsKt")
    val outDir = layout.projectDirectory.dir("shots").asFile
    val home = layout.buildDirectory.dir("shots-home").get().asFile
    doFirst {
        home.deleteRecursively()
        outDir.deleteRecursively()
    }
    args(outDir.absolutePath, System.getenv("SHOTS_VIDEO") ?: "")
    systemProperty("badboda.home", home.absolutePath)
    systemProperty("skiko.renderApi", "SOFTWARE")
    systemProperty("badboda.vlcArgs", "--verbose=1 --aout=dummy")
}
