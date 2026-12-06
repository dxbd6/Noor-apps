pluginManagement {
    repositories {
        // Local Maven mirror (offline): all plugins + deps were mirrored here.
        maven { url = uri("/home/hatch/workspace/android-build/maven-mirror") }
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven { url = uri("/home/hatch/workspace/android-build/maven-mirror") }
    }
}
rootProject.name = "noor-apps"
include(":app")
