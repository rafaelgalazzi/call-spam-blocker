package com.callspamblocker.app.screening

import android.os.Handler
import android.os.Looper
import android.telecom.Call
import android.telecom.CallScreeningService
import android.util.Log
import com.callspamblocker.app.BlockerApplication

class ContactScreeningService : CallScreeningService() {
    private val main = Handler(Looper.getMainLooper())

    override fun onScreenCall(callDetails: Call.Details) {
        if (callDetails.callDirection != Call.Details.DIRECTION_INCOMING) return
        val app = application as BlockerApplication
        val observedAt = System.currentTimeMillis()
        val number = callDetails.handle?.schemeSpecificPart
        val scheme = callDetails.handle?.scheme
        lateinit var deadline: Runnable
        val request = ScreeningRequest(
            respond = { reject ->
                main.removeCallbacks(deadline)
                respondToCall(callDetails, CallResponse.Builder()
                    .setDisallowCall(reject)
                    .setRejectCall(reject)
                    .setSkipNotification(reject)
                    .setSkipCallLog(false)
                    .build())
            },
            record = {
                app.storageExecutor.execute {
                    try {
                        app.history.record(requireNotNull(number), observedAt)
                        app.historyChanged()
                    } catch (_: RuntimeException) {
                        // Never put a caller number or an exception containing it in logs.
                        Log.w(TAG, "Could not persist rejection request")
                    }
                }
            },
            failed = { Log.w(TAG, "Screening response or history scheduling failed") }
        )
        // Storage work cannot prevent an allow fallback well before Android's five-second limit.
        deadline = Runnable {
            Log.w(TAG, "Settings deadline exceeded; allowing call")
            request.finish(false)
        }
        main.postDelayed(deadline, SETTINGS_DEADLINE_MS)
        app.screeningExecutor.execute {
            val enabled = try {
                app.settings.isEnabled()
            } catch (_: RuntimeException) {
                Log.w(TAG, "Settings unavailable; allowing call")
                false
            }
            main.post {
                request.finish(ScreeningDecision.shouldReject(enabled, true, scheme, number))
            }
        }
    }

    companion object {
        private const val TAG = "CallSpamBlocker"
        private const val SETTINGS_DEADLINE_MS = 1000L
    }
}
