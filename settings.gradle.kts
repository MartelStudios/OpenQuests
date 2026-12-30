pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        maven {
            name = "AzureDoom Maven"
            url = uri("https://maven.azuredoom.com/mods")
        }
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "OpenQuests"
include("navigation", "settings", "menu", "notifications", "quests", "dialogues", "mods:mmoskilltree", "mods:openquestsdialogues", "mods:adventurequests", "mods:livingworldevents", "mods:cozytalesfishing", "mods:cinematic", "mods:neon")
