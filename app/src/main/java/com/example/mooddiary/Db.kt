package com.example.mooddiary

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class Entry(val id: Long, val date: String, val mood: Int, val note: String)

class Db(context: Context) : SQLiteOpenHelper(context, "mood.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE entries (id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "date TEXT NOT NULL, mood INTEGER NOT NULL, note TEXT NOT NULL)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}

    fun add(date: String, mood: Int, note: String): Boolean {
        val v = ContentValues()
        v.put("date", date)
        v.put("mood", mood)
        v.put("note", note)
        return writableDatabase.insert("entries", null, v) != -1L
    }

    fun update(id: Long, mood: Int, note: String) {
        val v = ContentValues()
        v.put("mood", mood)
        v.put("note", note)
        writableDatabase.update("entries", v, "id = ?", arrayOf(id.toString()))
    }

    fun delete(id: Long) {
        writableDatabase.delete("entries", "id = ?", arrayOf(id.toString()))
    }

    fun all(): List<Entry> {
        val list = ArrayList<Entry>()
        val c = readableDatabase.query("entries", null, null, null, null, null, "date DESC, id DESC")
        while (c.moveToNext()) {
            list.add(
                Entry(
                    c.getLong(c.getColumnIndexOrThrow("id")),
                    c.getString(c.getColumnIndexOrThrow("date")),
                    c.getInt(c.getColumnIndexOrThrow("mood")),
                    c.getString(c.getColumnIndexOrThrow("note"))
                )
            )
        }
        c.close()
        return list
    }
}
