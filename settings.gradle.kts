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
        maven("https://jitpack.io")
    }
}

rootProject.name = "TravelApp"
include(":applications:TravelApp")
include(":applications:GoTravel")
include(":core")
include(":fastlane")
include(":applications:TravelApp:core:network")
include(":applications:TravelApp:core:cache")
include(":core:location")
include(":applications:TravelApp:feature:home")
include(":applications:TravelApp:feature:search")
include(":applications:TravelApp:feature:favorites")
include(":applications:TravelApp:feature:gotravel")
include(":core:common")
include(":core:uikit")
include(":core:sync")
include(":core:worker")
include(":applications")
include(":applications:TravelAdmin")
include(":applications:TravelApp:feature")
include(":applications:TravelApp:navigation")
include(":applications:TravelApp:core")
include(":applications:TravelAdmin:core")
include(":applications:TravelAdmin:feature")

include(":applications:TravelAdmin:feature:notification")
include(":applications:TravelAdmin:core:pushing")
include(":applications:TravelAdmin:core:uikit")
include(":core:wifi")
include(":core:camera")
include(":core:bluetooth")
include(":core:storage")
include(":core:contacts")
include(":core:device")
include(":core:battery")
include(":core:sensors")
include(":core:network-info")
include(":core:network")
include(":core:network:apis")
include(":core:network:firebase")
include(":core:network:supabase")

include(":core:network:telegram")
include(":applications:khlink")
include(":applications:khlink:core:common")
include(":applications:khlink:core:domain")
include(":applications:khlink:core:network")
include(":applications:khlink:core:data")
include(":applications:khlink:core:designsystem")
include(":applications:khlink:core:media")
include(":applications:khlink:core:navigation")
include(":applications:khlink:feature:splash")
include(":applications:khlink:feature:auth")
include(":applications:khlink:feature:chats")
include(":applications:khlink:feature:chat")
include(":applications:khlink:feature:contacts")
include(":applications:khlink:feature:calls")
include(":applications:khlink:feature:profile")
