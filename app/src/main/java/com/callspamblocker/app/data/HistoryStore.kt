package com.callspamblocker.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class Rejection(val id: Long, val number: String, val observedAt: Long)

class HistoryStore(context: Context, name: String = "rejections.db") :
    SQLiteOpenHelper(context, name, null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE rejections (id INTEGER PRIMARY KEY AUTOINCREMENT, number TEXT NOT NULL, observed_at INTEGER NOT NULL)")
        db.execSQL("CREATE INDEX rejections_time ON rejections(observed_at DESC, id DESC)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        error("A non-destructive migration is required for version $newVersion")
    }

    fun record(number: String, observedAt: Long, now: Long = System.currentTimeMillis()) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.insertOrThrow("rejections", null, ContentValues().apply {
                put("number", number)
                put("observed_at", observedAt)
            })
            prune(db, now)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun recent(now: Long = System.currentTimeMillis()): List<Rejection> {
        val db = writableDatabase
        prune(db, now)
        return db.rawQuery(
            "SELECT id, number, observed_at FROM rejections ORDER BY observed_at DESC, id DESC LIMIT $MAX_ENTRIES", null
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(Rejection(cursor.getLong(0), cursor.getString(1), cursor.getLong(2)))
            }
        }
    }

    fun delete(id: Long) {
        writableDatabase.delete("rejections", "id = ?", arrayOf(id.toString()))
    }

    fun clear() {
        writableDatabase.delete("rejections", null, null)
    }

    private fun prune(db: SQLiteDatabase, now: Long) {
        db.delete("rejections", "observed_at < ?", arrayOf((now - RETENTION_MS).toString()))
        db.execSQL("DELETE FROM rejections WHERE id IN (SELECT id FROM rejections ORDER BY observed_at DESC, id DESC LIMIT -1 OFFSET $MAX_ENTRIES)")
    }

    companion object {
        const val MAX_ENTRIES = 1000
        const val RETENTION_MS = 30L * 24 * 60 * 60 * 1000
    }
}
