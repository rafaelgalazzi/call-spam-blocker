package com.callspamblocker.app.data

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HistoryStoreTest {
    private lateinit var context: Context
    private lateinit var store: HistoryStore
    private val now = 1800000000000L

    @Before fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase("history-test.db")
        store = HistoryStore(context, "history-test.db")
    }

    @After fun tearDown() {
        store.close()
        context.deleteDatabase("history-test.db")
    }

    @Test fun repeatedNumbersRemainDistinctAndDeletionIsScoped() {
        store.record("+5511999998888", now, now)
        store.record("+5511999998888", now, now)
        val entries = store.recent(now)
        assertEquals(2, entries.size)
        assertNotEquals(entries[0].id, entries[1].id)
        store.delete(entries[0].id)
        assertEquals(listOf(entries[1]), store.recent(now))
        store.clear()
        assertTrue(store.recent(now).isEmpty())
    }

    @Test fun expiresOldRowsOnReadAndInsertion() {
        store.record("old", now - HistoryStore.RETENTION_MS - 1, now)
        store.record("boundary", now - HistoryStore.RETENTION_MS, now)
        store.record("new", now, now)
        assertEquals(listOf("new", "boundary"), store.recent(now).map { it.number })
        assertEquals(listOf("new"), store.recent(now + 1).map { it.number })
    }

    @Test fun capsHistoryAndKeepsNewestEvenWhenInsertionOrderDiffers() {
        repeat(1005) { store.record("$it", now + it, now + 1005) }
        store.record("late-old-event", now - 1, now + 1005)
        val entries = store.recent(now + 1005)
        assertEquals(1000, entries.size)
        assertEquals("1004", entries.first().number)
        assertEquals("5", entries.last().number)
    }

    @Test fun survivesDatabaseReopen() {
        store.record("123", now, now)
        store.close()
        store = HistoryStore(context, "history-test.db")
        assertEquals("123", store.recent(now).single().number)
    }
}
