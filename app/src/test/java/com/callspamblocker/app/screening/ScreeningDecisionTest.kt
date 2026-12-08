package com.callspamblocker.app.screening

import org.junit.Assert.*
import org.junit.Test

class ScreeningDecisionTest {
    @Test fun rejectsVisibleNonContactRegardlessOfReputation() {
        assertTrue(ScreeningDecision.shouldReject(true, true, "tel", "+5511999998888"))
    }

    @Test fun pausedOutgoingAndUnsupportedCallsAreNeverRejected() {
        assertFalse(ScreeningDecision.shouldReject(false, true, "tel", "123"))
        assertFalse(ScreeningDecision.shouldReject(true, false, "tel", "123"))
        assertFalse(ScreeningDecision.shouldReject(true, true, "sip", "123"))
        assertFalse(ScreeningDecision.shouldReject(true, true, "tel", null))
        assertFalse(ScreeningDecision.shouldReject(true, true, "tel", " "))
    }

    @Test fun deadlineWinsOverLateSettingsWithoutFalseLog() {
        val responses = mutableListOf<Boolean>()
        var records = 0
        val request = ScreeningRequest({ responses.add(it) }, { records++ }, { fail() })
        request.finish(false)
        request.finish(true)
        assertEquals(listOf(false), responses)
        assertEquals(0, records)
    }

    @Test fun successfulRejectionIsRecordedExactlyOnceAfterResponse() {
        val events = mutableListOf<String>()
        val request = ScreeningRequest({ events.add("response:$it") }, { events.add("record") }, { fail() })
        request.finish(true)
        request.finish(false)
        request.finish(true)
        assertEquals(listOf("response:true", "record"), events)
    }

    @Test fun failedResponseDoesNotProduceHistory() {
        var records = 0
        var failures = 0
        val request = ScreeningRequest({ throw IllegalStateException() }, { records++ }, { failures++ })
        request.finish(true)
        assertEquals(0, records)
        assertEquals(1, failures)
    }

    @Test fun historyFailureDoesNotRetryOrUndoResponse() {
        val responses = mutableListOf<Boolean>()
        var failures = 0
        val request = ScreeningRequest({ responses.add(it) }, { throw IllegalStateException() }, { failures++ })
        request.finish(true)
        request.finish(false)
        assertEquals(listOf(true), responses)
        assertEquals(1, failures)
    }
}
