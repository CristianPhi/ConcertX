package com.example.concertx

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class User(
    val userId: Int,
    val email: String,
    val username: String,
    val phoneNumber: String,
    val password: String
)

class DatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "ConcertX.db"
        private const val DATABASE_VERSION = 1
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE Users (
                UserID INTEGER PRIMARY KEY AUTOINCREMENT,
                Email TEXT NOT NULL UNIQUE,
                Username TEXT NOT NULL UNIQUE,
                PhoneNumber TEXT NOT NULL,
                Password TEXT NOT NULL
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE Concerts (
                ConcertID INTEGER PRIMARY KEY AUTOINCREMENT,
                Title TEXT NOT NULL,
                Artist TEXT NOT NULL,
                Venue TEXT NOT NULL,
                City TEXT NOT NULL,
                Latitude REAL NOT NULL,
                Longitude REAL NOT NULL,
                Date TEXT NOT NULL,
                Price INTEGER NOT NULL,
                Image TEXT NOT NULL,
                Description TEXT NOT NULL,
                Stock INTEGER NOT NULL
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE "Transaction" (
                TransactionID INTEGER PRIMARY KEY AUTOINCREMENT,
                UserId INTEGER NOT NULL,
                ConcertId INTEGER NOT NULL,
                Quantity INTEGER NOT NULL,
                FOREIGN KEY (UserId) REFERENCES Users(UserID),
                FOREIGN KEY (ConcertId) REFERENCES Concerts(ConcertID)
            )
        """.trimIndent())
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS \"Transaction\"")
        db.execSQL("DROP TABLE IF EXISTS Concerts")
        db.execSQL("DROP TABLE IF EXISTS Users")
        onCreate(db)
    }

    fun isUsernameExists(username: String): Boolean {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT UserID FROM Users WHERE Username = ?", arrayOf(username))
        val exists = cursor.moveToFirst()
        cursor.close()
        return exists
    }

    fun registerUser(email: String, username: String, phoneNumber: String, password: String): Boolean {
        val db = writableDatabase
        val values = ContentValues().apply {
            put("Email", email)
            put("Username", username)
            put("PhoneNumber", phoneNumber)
            put("Password", password)
        }
        val result = db.insert("Users", null, values)
        return result != -1L
    }

    fun loginUser(username: String, password: String): User? {
        val db = readableDatabase
        val cursor = db.rawQuery(
            "SELECT * FROM Users WHERE Username = ? AND Password = ?",
            arrayOf(username, password)
        )
        var user: User? = null
        if (cursor.moveToFirst()) {
            user = User(
                userId = cursor.getInt(cursor.getColumnIndexOrThrow("UserID")),
                email = cursor.getString(cursor.getColumnIndexOrThrow("Email")),
                username = cursor.getString(cursor.getColumnIndexOrThrow("Username")),
                phoneNumber = cursor.getString(cursor.getColumnIndexOrThrow("PhoneNumber")),
                password = cursor.getString(cursor.getColumnIndexOrThrow("Password"))
            )
        }
        cursor.close()
        return user
    }
}