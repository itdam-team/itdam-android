rootProject.name = "Itdam"

pluginManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        // 카카오 SDK만 받는 저장소, 다른 라이브러리는 여기서 찾지 않음
        exclusiveContent {
            forRepository {
                maven("https://devrepo.kakao.com/nexus/content/groups/public/")
            }
            filter {
                includeGroup("com.kakao.sdk")
            }
        }
    }
}

include(":androidApp")
include(":sharedLogic")
