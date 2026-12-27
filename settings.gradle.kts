pluginManagement {
    // the build setup that my mods share
    if (!file("traben-mod-gradle/settings.gradle.kts").exists()) {
        error("The traben-mod-gradle folder is empty, run: git submodule update --init")
    }
    includeBuild("traben-mod-gradle")

    repositories {
        gradlePluginPortal()
        mavenCentral()
        maven("https://repo.essential.gg/repository/maven-public")
        maven("https://maven.architectury.dev")
        maven("https://maven.fabricmc.net")
        maven("https://maven.minecraftforge.net")
        maven("https://maven.neoforged.net/releases/")
    }
}

plugins {
    id("traben.mod-versions")
}

// Newest to oldest. The number is the one in the name of its access widener
modVersions {
    version(26_04_00, 17, forge = false)
    version(26_03_00, 16)
    version(26_02_00, 15)
    version(26_01_00, 14, alsoRuns = listOf("26.1.1", "26.1.2"))
    version(1_21_11, 13)
    version(1_21_09, 12, alsoRuns = listOf("1.21.10"))
    version(1_21_06, 11, alsoRuns = listOf("1.21.7", "1.21.8"))
    version(1_21_05, 10)
    version(1_21_04, 9)
    version(1_21_03, 8, alsoRuns = listOf("1.21.2")) // not 1.21.2, the lowest compatible version, as Forge 1.21.2 doesn't exist
    version(1_21_00, 7, alsoRuns = listOf("1.21.1"))
    version(1_20_01, 3, neoforge = false, alsoRuns = listOf("1.20"))
}

// see the launch tests region in root.gradle.kts
if (file("../launch_test").exists()) includeBuild("../launch_test")
