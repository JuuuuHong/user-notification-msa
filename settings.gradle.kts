plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "user-notification-msa"

include(
    "user-service",
    "notification-service"
)
