package com.callspamblocker.app.screening

import java.util.concurrent.atomic.AtomicBoolean

/** Only Telecom-delivered, incoming, visible tel numbers enter this policy.
 * Without READ_CONTACTS, Android excludes saved contacts before invoking us.
 */
object ScreeningDecision {
    fun shouldReject(enabled: Boolean, incoming: Boolean, scheme: String?, number: String?): Boolean =
        enabled && incoming && scheme == "tel" && !number.isNullOrBlank()
}

/** Coordinates a settings result and a deadline: exactly one response, log only after submission. */
class ScreeningRequest(
    private val respond: (Boolean) -> Unit,
    private val record: () -> Unit,
    private val failed: () -> Unit
) {
    private val completed = AtomicBoolean(false)

    fun finish(reject: Boolean) {
        if (!completed.compareAndSet(false, true)) return
        try {
            respond(reject)
        } catch (_: RuntimeException) {
            failed()
            return
        }
        if (reject) {
            try {
                record()
            } catch (_: RuntimeException) {
                failed()
            }
        }
    }
}
