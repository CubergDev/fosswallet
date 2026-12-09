pluginManagement {
    repositories {
        // Kotlin dev builds (pre-release toolchain, research/live-2026-12-09/toolchain.md).
        maven("https://packages.jetbrains.team/maven/p/kt/dev") { content { includeGroupByRegex("org\\.jetbrains\\.kotlin.*") } }
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google {
            mavenContent {
                includeGroupByRegex(".*google.*")
                includeGroupByRegex(".*android.*")
            }
        }
        // Kotlin dev builds (pre-release toolchain, research/live-2026-12-09/toolchain.md).
        maven("https://packages.jetbrains.team/maven/p/kt/dev") { content { includeGroupByRegex("org\\.jetbrains\\.kotlin.*") } }
        mavenCentral()
        maven {
            url = uri("https://jitpack.io")
        }
    }
}

buildCache {
    local {
        isEnabled = true
        directory = File(rootDir, "build-cache")
    }
}

rootProject.name = "FossWallet"
include(":app")
// Keeppu fork modules (research/ARCHITECTURE.md).
include(":fork:core")

val localComposeKitPath = providers.environmentVariable("LOCAL_COMPOSE_KIT").orNull?.takeIf { it.isNotBlank() }
if (localComposeKitPath != null) {
    includeBuild(localComposeKitPath) {
        dependencySubstitution {
            substitute(module("com.github.SeineEloquenz.compose-kit:lib-android")).using(project(":lib"))
        }
    }
}
