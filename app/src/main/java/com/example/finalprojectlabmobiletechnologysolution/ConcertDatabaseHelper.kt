package com.example.finalprojectlabmobiletechnologysolution

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class ConcertDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        createConcertTable(db)
        createTransactionTable(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            createTransactionTable(db)
        }
    }

    private fun createConcertTable(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_CONCERTS (
                id INTEGER PRIMARY KEY,
                title TEXT NOT NULL,
                artist TEXT NOT NULL,
                venue TEXT NOT NULL,
                city TEXT NOT NULL,
                latitude REAL NOT NULL,
                longitude REAL NOT NULL,
                date TEXT NOT NULL,
                price INTEGER NOT NULL,
                image TEXT NOT NULL,
                description TEXT NOT NULL,
                stock INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    private fun createTransactionTable(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_TRANSACTIONS (
                transaction_id INTEGER PRIMARY KEY AUTOINCREMENT,
                user_id INTEGER NOT NULL,
                concert_id INTEGER NOT NULL,
                quantity INTEGER NOT NULL CHECK(quantity > 0)
            )
            """.trimIndent()
        )
    }

    fun replaceConcerts(concerts: List<Concert>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            concerts.forEach { concert ->
                val existingStock = db.rawQuery(
                    "SELECT stock FROM $TABLE_CONCERTS WHERE id = ?",
                    arrayOf(concert.id.toString())
                ).use { cursor ->
                    if (cursor.moveToFirst()) cursor.getInt(0) else concert.stock
                }
                val values = ContentValues().apply {
                    put("id", concert.id)
                    put("title", concert.title)
                    put("artist", concert.artist)
                    put("venue", concert.venue)
                    put("city", concert.city)
                    put("latitude", concert.latitude)
                    put("longitude", concert.longitude)
                    put("date", concert.date)
                    put("price", concert.price)
                    put("image", concert.image)
                    put("description", concert.description)
                    put("stock", existingStock)
                }
                db.insertWithOnConflict(
                    TABLE_CONCERTS,
                    null,
                    values,
                    SQLiteDatabase.CONFLICT_REPLACE
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getConcerts(): List<Concert> {
        val concerts = mutableListOf<Concert>()
        readableDatabase.query(
            TABLE_CONCERTS,
            null,
            null,
            null,
            null,
            null,
            "date ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                concerts += Concert(
                    id = cursor.getInt(cursor.getColumnIndexOrThrow("id")),
                    title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
                    artist = cursor.getString(cursor.getColumnIndexOrThrow("artist")),
                    venue = cursor.getString(cursor.getColumnIndexOrThrow("venue")),
                    city = cursor.getString(cursor.getColumnIndexOrThrow("city")),
                    latitude = cursor.getDouble(cursor.getColumnIndexOrThrow("latitude")),
                    longitude = cursor.getDouble(cursor.getColumnIndexOrThrow("longitude")),
                    date = cursor.getString(cursor.getColumnIndexOrThrow("date")),
                    price = cursor.getInt(cursor.getColumnIndexOrThrow("price")),
                    image = cursor.getString(cursor.getColumnIndexOrThrow("image")),
                    description = cursor.getString(cursor.getColumnIndexOrThrow("description")),
                    stock = cursor.getInt(cursor.getColumnIndexOrThrow("stock"))
                )
            }
        }
        return concerts
    }

    fun getConcert(id: Int): Concert? {
        return readableDatabase.query(
            TABLE_CONCERTS,
            null,
            "id = ?",
            arrayOf(id.toString()),
            null,
            null,
            null
        ).use { cursor ->
            if (cursor.moveToFirst()) cursorToConcert(cursor) else null
        }
    }

    fun searchConcerts(keyword: String): List<Concert> {
        val query = keyword.trim()
        if (query.isEmpty()) return getConcerts()
        val pattern = "%$query%"
        val results = mutableListOf<Concert>()
        readableDatabase.query(
            TABLE_CONCERTS,
            null,
            "title LIKE ? COLLATE NOCASE OR artist LIKE ? COLLATE NOCASE OR city LIKE ? COLLATE NOCASE",
            arrayOf(pattern, pattern, pattern),
            null,
            null,
            "date ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) results += cursorToConcert(cursor)
        }
        return results
    }

    fun purchaseTickets(userId: Int, concertId: Int, quantity: Int): PurchaseResult {
        if (quantity <= 0) return PurchaseResult.INVALID_QUANTITY
        val db = writableDatabase
        db.beginTransaction()
        try {
            val stock = db.rawQuery(
                "SELECT stock FROM $TABLE_CONCERTS WHERE id = ?",
                arrayOf(concertId.toString())
            ).use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) else return PurchaseResult.CONCERT_NOT_FOUND
            }
            if (quantity > stock) return PurchaseResult.INSUFFICIENT_STOCK

            db.execSQL(
                "UPDATE $TABLE_CONCERTS SET stock = stock - ? WHERE id = ? AND stock >= ?",
                arrayOf(quantity, concertId, quantity)
            )
            val values = ContentValues().apply {
                put("user_id", userId)
                put("concert_id", concertId)
                put("quantity", quantity)
            }
            if (db.insert(TABLE_TRANSACTIONS, null, values) == -1L) {
                return PurchaseResult.FAILED
            }
            db.setTransactionSuccessful()
            return PurchaseResult.SUCCESS
        } finally {
            db.endTransaction()
        }
    }

    fun getTransactions(userId: Int): List<TicketTransaction> {
        val transactions = mutableListOf<TicketTransaction>()
        readableDatabase.rawQuery(
            """
            SELECT t.transaction_id, t.quantity, c.id, c.title, c.artist, c.venue,
                   c.city, c.latitude, c.longitude, c.date, c.price, c.image,
                   c.description, c.stock
            FROM $TABLE_TRANSACTIONS t
            INNER JOIN $TABLE_CONCERTS c ON c.id = t.concert_id
            WHERE t.user_id = ?
            ORDER BY c.date ASC, t.transaction_id DESC
            """.trimIndent(),
            arrayOf(userId.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                transactions += TicketTransaction(
                    transactionId = cursor.getInt(cursor.getColumnIndexOrThrow("transaction_id")),
                    quantity = cursor.getInt(cursor.getColumnIndexOrThrow("quantity")),
                    concert = cursorToConcert(cursor)
                )
            }
        }
        return transactions
    }

    fun updateTransactionQuantity(userId: Int, transactionId: Int, quantity: Int): Boolean {
        if (quantity <= 0) return false
        val values = ContentValues().apply { put("quantity", quantity) }
        return writableDatabase.update(
            TABLE_TRANSACTIONS,
            values,
            "transaction_id = ? AND user_id = ?",
            arrayOf(transactionId.toString(), userId.toString())
        ) == 1
    }

    fun deleteTransaction(userId: Int, transactionId: Int): Boolean {
        return writableDatabase.delete(
            TABLE_TRANSACTIONS,
            "transaction_id = ? AND user_id = ?",
            arrayOf(transactionId.toString(), userId.toString())
        ) == 1
    }

    private fun cursorToConcert(cursor: android.database.Cursor): Concert {
        return Concert(
            id = cursor.getInt(cursor.getColumnIndexOrThrow("id")),
            title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
            artist = cursor.getString(cursor.getColumnIndexOrThrow("artist")),
            venue = cursor.getString(cursor.getColumnIndexOrThrow("venue")),
            city = cursor.getString(cursor.getColumnIndexOrThrow("city")),
            latitude = cursor.getDouble(cursor.getColumnIndexOrThrow("latitude")),
            longitude = cursor.getDouble(cursor.getColumnIndexOrThrow("longitude")),
            date = cursor.getString(cursor.getColumnIndexOrThrow("date")),
            price = cursor.getInt(cursor.getColumnIndexOrThrow("price")),
            image = cursor.getString(cursor.getColumnIndexOrThrow("image")),
            description = cursor.getString(cursor.getColumnIndexOrThrow("description")),
            stock = cursor.getInt(cursor.getColumnIndexOrThrow("stock"))
        )
    }

    companion object {
        private const val DATABASE_NAME = "concertx.db"
        private const val DATABASE_VERSION = 2
        private const val TABLE_CONCERTS = "concerts"
        private const val TABLE_TRANSACTIONS = "transactions"
    }
}
