pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/")
        maven("https://maven.kikugie.dev/releases")
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.9.6"
}

rootProject.name = "strawgolem_haylo"

stonecutter {
    create(rootProject) {
        versions("26.1", "26.2", "26.3", "26.4")
        vcsVersion = "26.3"
    }
}
