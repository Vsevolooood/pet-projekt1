package com.example.myfirstapp

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DBHell(context: Context) : SQLiteOpenHelper(context, "shopping_list.db", null, 2) {

    companion object {
        const val TABLE_NAME = "food"
        const val COLUMN_NAME = "name"
        const val COLUMN_COMPLETED = "is_completed"
    }

    override fun onCreate(db: SQLiteDatabase?) {
        val createTable = """
            CREATE TABLE $TABLE_NAME (
                $COLUMN_NAME TEXT NOT NULL,
                $COLUMN_COMPLETED INTEGER DEFAULT 0
            )
        """.trimIndent()
        db?.execSQL(createTable)
    }

    override fun onUpgrade(db: SQLiteDatabase?, oldVersion: Int, newVersion: Int) {
        db?.execSQL("DROP TABLE IF EXISTS $TABLE_NAME")
        onCreate(db)
    }

    fun addFoodItem(todoItem: TodoItem) {
        val values = ContentValues().apply {
            put(COLUMN_NAME, todoItem.text)
            put(COLUMN_COMPLETED, if (todoItem.isCompleted) 1 else 0)
        }

        val db = this.writableDatabase
        db.insert(TABLE_NAME, null, values)
        db.close()
    }

    fun getAllFoodItems(): MutableList<TodoItem> {
        val list = mutableListOf<TodoItem>()
        val db = this.readableDatabase

        // Используем rowid для сортировки (последние добавленные - сверху)
        val cursor = db.rawQuery("SELECT rowid, * FROM $TABLE_NAME ORDER BY rowid DESC", null)

        with(cursor) {
            while (moveToNext()) {
                val item = TodoItem(
                    text = getString(getColumnIndexOrThrow(COLUMN_NAME)),
                    isCompleted = getInt(getColumnIndexOrThrow(COLUMN_COMPLETED)) == 1
                )
                list.add(item)
            }
        }
        cursor.close()
        db.close()
        return list
    }

    fun updateFoodItem(todoItem: TodoItem, rowId: Long) {
        val values = ContentValues().apply {
            put(COLUMN_COMPLETED, if (todoItem.isCompleted) 1 else 0)
        }

        val db = this.writableDatabase
        db.update(
            TABLE_NAME,
            values,
            "rowid = ?",
            arrayOf(rowId.toString())
        )
        db.close()
    }

    fun deleteFoodItem(rowId: Long) {
        val db = this.writableDatabase
        db.delete(
            TABLE_NAME,
            "rowid = ?",
            arrayOf(rowId.toString())
        )
        db.close()
    }

    fun deleteAllFoodItems() {
        val db = this.writableDatabase
        db.delete(TABLE_NAME, null, null)
        db.close()
    }
}