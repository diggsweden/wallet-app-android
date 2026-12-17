// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

import java.util.Properties

pluginManagement {
    includeBuild("build-logic")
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

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven {
            url = uri("https://central.sonatype.com/repository/maven-snapshots/")
            mavenContent { snapshotsOnly() }
        }
    }
}

val localProperties = Properties().apply {
    providers.fileContents(layout.settingsDirectory.file("local.properties")).asText.orNull?.let {
        load(it.reader())
    }
}
val walletDesignTokensBuild = localProperties.getProperty("walletDesignTokensBuild")
if (walletDesignTokensBuild != null) {
    includeBuild(walletDesignTokensBuild) {
        name = "wallet-design-tokens"
    }
} else {
    sourceControl {
        gitRepository(uri("ssh://git@github.com/diggsweden/wallet-design-tokens.git")) {
            producesModule("se.digg.wallet:wallet-design-tokens")
            rootDir = "android"
        }
    }
}

rootProject.name = "Wallet"
include(":app")
include(":core:designsystem")
include(":core:camera")
include(":core:common")
include(":core:navigation")
include(":core:model")
include(":core:database")
include(":core:network")
include(":core:crypto")
include(":core:trust")
include(":core:webauth")
include(":core:data")
include(":feature:dashboard")
include(":feature:credentialdetails")
include(":feature:qrscanner")
include(":feature:settings")
include(":feature:appsetup")
include(":feature:presentation")
include(":feature:issuance")
