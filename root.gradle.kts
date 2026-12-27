buildscript {
    // see the launch tests region below
    if (file("../launch_test").exists()) dependencies { classpath("traben:launch-test") }
}

plugins {
    // Links the versions in settings.gradle.kts for the preprocessor, newest to oldest. The build of each version is in
    // build.gradle.kts
    id("traben.mod-root")
}

//region LAUNCH TESTS

// ./gradlew launchTest opens the dev client of every version, and checks that all mixins apply. This is a plugin in a folder
// next to this one, see the README there. Without that folder, like on GitHub, only these tests are missing
if (file("../launch_test").exists()) apply(plugin = "traben.launch-test")
//endregion
