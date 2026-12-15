// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

plugins {
    id("wallet.android.library")
    id("wallet.android.hilt")
}

android {
    namespace = "se.digg.wallet.core.monitoring"
}

dependencies {
    implementation(project(":core:network"))

    implementation(libs.sentry.android.core)
    implementation(libs.sentry.ktor.client)

    testImplementation(libs.junit)
}

tasks.withType<Test> {
    testLogging {
        events("passed", "skipped", "failed")
    }
}
