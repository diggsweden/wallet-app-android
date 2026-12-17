// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

plugins {
    id("wallet.android.library.compose")
}

android {
    namespace = "se.digg.wallet.core.designsystem"
}

dependencies {
    api(libs.wallet.design.tokens) { version { branch = "main" } }
    implementation(project(":core:common"))
    implementation(project(":core:model"))
    implementation(libs.bundles.images)
}
