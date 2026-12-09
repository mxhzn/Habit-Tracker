pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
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

rootProject.name = "HabitTracker"

include(":iris-core")
include(":iris-effects")
include(":iris-navigation")
include(":iris-buttons")
include(":iris-inputs")
include(":iris-content")
include(":iris-popups")
include(":iris-ui")
include(":app")
