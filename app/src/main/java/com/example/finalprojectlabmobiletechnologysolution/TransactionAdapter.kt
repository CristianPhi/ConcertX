package com.example.finalprojectlabmobiletechnologysolution

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Locale

class TransactionAdapter(
    private val onUpdate: (TicketTransaction, String, EditText) -> Unit,
    private val onDelete: (TicketTransaction) -> Unit
) : RecyclerView.Adapter<TransactionAdapter.TransactionViewHolder>() {

    private val transactions = mutableListOf<TicketTransaction>()

    fun submitList(items: List<TicketTransaction>) {
        transactions.clear()
        transactions.addAll(items)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TransactionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_transaction, parent, false)
        return TransactionViewHolder(view)
    }

    override fun onBindViewHolder(holder: TransactionViewHolder, position: Int) {
        holder.bind(transactions[position], onUpdate, onDelete)
    }

    override fun getItemCount(): Int = transactions.size

    class TransactionViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val posterImage: ImageView = itemView.findViewById(R.id.transactionPoster)
        private val posterFallback: TextView = itemView.findViewById(R.id.transactionPosterFallback)
        private val title: TextView = itemView.findViewById(R.id.transactionTitle)
        private val venue: TextView = itemView.findViewById(R.id.transactionVenue)
        private val date: TextView = itemView.findViewById(R.id.transactionDate)
        private val quantity: TextView = itemView.findViewById(R.id.transactionQuantity)
        private val quantityInput: EditText = itemView.findViewById(R.id.quantityInput)
        private val updateButton: Button = itemView.findViewById(R.id.updateTransactionButton)
        private val deleteButton: Button = itemView.findViewById(R.id.deleteTransactionButton)

        fun bind(
            transaction: TicketTransaction,
            onUpdate: (TicketTransaction, String, EditText) -> Unit,
            onDelete: (TicketTransaction) -> Unit
        ) {
            val concert = transaction.concert
            title.text = concert.title
            venue.text = itemView.context.getString(
                R.string.venue_and_city,
                concert.venue,
                concert.city
            )
            date.text = formatConcertDate(concert.date)
            quantity.text = itemView.context.getString(
                R.string.ticket_quantity,
                transaction.quantity
            )
            quantityInput.setText(transaction.quantity.toString())

            val posterId = itemView.resources.getIdentifier(
                concert.image,
                "drawable",
                itemView.context.packageName
            )
            if (posterId != 0) {
                posterImage.setImageResource(posterId)
                posterImage.visibility = View.VISIBLE
                posterFallback.visibility = View.GONE
            } else {
                posterImage.setImageDrawable(null)
                posterImage.visibility = View.GONE
                posterFallback.text = concert.artist.uppercase(Locale.getDefault())
                posterFallback.visibility = View.VISIBLE
            }

            updateButton.setOnClickListener {
                onUpdate(transaction, quantityInput.text.toString(), quantityInput)
            }
            deleteButton.setOnClickListener { onDelete(transaction) }
        }

        private fun formatConcertDate(value: String): String {
            val sourceFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val dateFormat = SimpleDateFormat(
                "EEEE, d MMMM yyyy",
                Locale.forLanguageTag("id-ID")
            )
            return sourceFormat.parse(value)?.let(dateFormat::format) ?: value
        }
    }
}
