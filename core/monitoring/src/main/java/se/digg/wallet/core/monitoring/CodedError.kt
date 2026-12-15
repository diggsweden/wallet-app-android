// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.monitoring

interface CodedError {
    val code: Int
}

class GatewayRequestFailed(override val code: Int) :
    Exception(),
    CodedError
