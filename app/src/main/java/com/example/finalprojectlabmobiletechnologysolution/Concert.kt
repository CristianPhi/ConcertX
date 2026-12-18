package com.example.finalprojectlabmobiletechnologysolution

data class Concert(
    val id: Int,
    val title: String,
    val artist: String,
    val venue: String,
    val city: String,
    val latitude: Double,
    val longitude: Double,
    val date: String,
    val price: Int,
    val image: String,
    val description: String,
    val stock: Int
)

data class TicketTransaction(
    val transactionId: Int,
    val quantity: Int,
    val concert: Concert
)

enum class PurchaseResult {
    SUCCESS,
    INSUFFICIENT_STOCK,
    CONCERT_NOT_FOUND,
    INVALID_QUANTITY,
    FAILED
}
