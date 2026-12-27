pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "ZusukiRideApp"
include(":app")
// Zusuki Dash Sim: a spare phone pretending to be the dash, for testing at home.
include(":dashsim")
