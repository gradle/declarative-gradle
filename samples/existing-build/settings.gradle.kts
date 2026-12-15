pluginManagement {
    includeBuild("build-logic")
    repositories {
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

buildCache {
    local {
        directory = rootDir.resolve("build-cache")
    }
}

rootProject.name = "existing-build"
include("app", "lib")
