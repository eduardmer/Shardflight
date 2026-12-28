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

rootProject.name = "Shardflight"

include(
    ":app",
    ":engine:core",
    ":engine:compose",
    ":mode:echo",
    ":mode:ember",
    ":mode:tick",
    ":story",
    ":core:designsystem",
    ":core:progress",
    ":screenshots",
)
