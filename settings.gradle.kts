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
        // SoftGlass 柔光玻璃引擎（与参考项目 NexioSchedule 同一份库、同一坐标）
        maven("https://jitpack.io") {
            content {
                includeGroup("com.github.HaoZai000.SoftGlass")
                includeGroup("com.github.HaoZai000")
            }
        }
    }
}

rootProject.name = "Shuangxu"
include(":app")
