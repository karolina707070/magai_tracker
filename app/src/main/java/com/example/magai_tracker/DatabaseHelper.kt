package com.example.magai_tracker

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.text.SimpleDateFormat
import java.util.*

class DatabaseHelper(context: Context) : SQLiteOpenHelper(context, "goals.db", null, 2) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE goal_steps (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                step_title TEXT NOT NULL,
                is_done INTEGER NOT NULL DEFAULT 0
            )
        """)

        db.execSQL("""
            CREATE TABLE goals (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                description TEXT,
                deadline INTEGER NOT NULL,
                total TEXT NOT NULL,
                progress INTEGER NOT NULL DEFAULT 0,
                is_completed INTEGER NOT NULL DEFAULT 0,
                step_id INTEGER,
                FOREIGN KEY (step_id) REFERENCES goal_steps(id) ON DELETE CASCADE
            )
        """)


        db.execSQL("DELETE FROM goals")

        val format = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())


        val g1 = ContentValues()
        g1.put("title", "практика по мдк 01.02")
        g1.put("description", "Выполнить все задания")
        g1.put("deadline", format.parse("29.05.2026")?.time ?: 0)
        g1.put("total", "100%")
        g1.put("progress", 100)
        g1.put("is_completed", 1)
        db.insert("goals", null, g1)


        val g2 = ContentValues()
        g2.put("title", "Сдать проект")
        g2.put("description", "Курсовая работа")
        g2.put("deadline", format.parse("30.04.2026")?.time ?: 0)
        g2.put("total", "100%")
        g2.put("progress", 70)
        g2.put("is_completed", 0)
        db.insert("goals", null, g2)


        val g3 = ContentValues()
        g3.put("title", "сдать долги по экономике")
        g3.put("description", "Все задолженности")
        g3.put("deadline", format.parse("01.07.2026")?.time ?: 0)
        g3.put("total", "100%")
        g3.put("progress", 30)
        g3.put("is_completed", 0)
        db.insert("goals", null, g3)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS goals")
        db.execSQL("DROP TABLE IF EXISTS goal_steps")
        onCreate(db)
    }

    fun getAllGoals(): List<Goal> {
        val list = mutableListOf<Goal>()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM goals", null)

        if (cursor.moveToFirst()) {
            do {
                val timestamp = cursor.getLong(3)
                val date = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(timestamp))

                val goal = Goal(
                    id = cursor.getInt(0),
                    title = cursor.getString(1),
                    description = cursor.getString(2) ?: "",
                    deadline = date,
                    total = cursor.getString(4),
                    progress = cursor.getInt(5),
                    isCompleted = cursor.getInt(6) == 1
                )
                list.add(goal)
            } while (cursor.moveToNext())
        }
        cursor.close()
        db.close()
        return list
    }

    fun addGoal(goal: Goal) {
        val db = writableDatabase
        val values = ContentValues()
        values.put("title", goal.title)
        values.put("description", goal.description)

        val date = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).parse(goal.deadline)
        values.put("deadline", date?.time ?: System.currentTimeMillis())

        values.put("total", goal.total)
        values.put("progress", goal.progress)
        values.put("is_completed", if (goal.isCompleted) 1 else 0)
        db.insert("goals", null, values)
        db.close()
    }

    fun updateGoal(goal: Goal) {
        val db = writableDatabase
        val values = ContentValues()
        values.put("title", goal.title)
        values.put("description", goal.description)

        val date = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).parse(goal.deadline)
        values.put("deadline", date?.time ?: System.currentTimeMillis())

        values.put("total", goal.total)
        values.put("progress", goal.progress)
        values.put("is_completed", if (goal.isCompleted) 1 else 0)
        db.update("goals", values, "id=?", arrayOf(goal.id.toString()))
        db.close()
    }

    fun deleteGoal(id: Int) {
        val db = writableDatabase
        db.delete("goals", "id=?", arrayOf(id.toString()))
        db.close()
    }
}