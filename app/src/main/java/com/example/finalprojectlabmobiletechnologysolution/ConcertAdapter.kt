package com.example.finalprojectlabmobiletechnologysolution

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Locale

class ConcertAdapter(
    private val onConcertClick: (Concert) -> Unit
) : RecyclerView.Adapter<ConcertAdapter.ConcertViewHolder>() {

    private val concerts = mutableListOf<Concert>()

    fun submitList(items: List<Concert>) {
        concerts.clear()
        concerts.addAll(items)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ConcertViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_concert, parent, false)
        return ConcertViewHolder(view)
    }

    override fun onBindViewHolder(holder: ConcertViewHolder, position: Int) {
        holder.bind(concerts[position], onConcertClick)
    }

    override fun getItemCount(): Int = concerts.size

    class ConcertViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val posterImage: ImageView = itemView.findViewById(R.id.posterImage)
        private val posterFallback: TextView = itemView.findViewById(R.id.posterFallback)
        private val title: TextView = itemView.findViewById(R.id.concertTitle)
        private val venue: TextView = itemView.findViewById(R.id.concertVenue)
        private val date: TextView = itemView.findViewById(R.id.concertDate)

        fun bind(concert: Concert, onConcertClick: (Concert) -> Unit) {
            title.text = concert.title
            venue.text = itemView.context.getString(
                R.string.venue_and_city,
                concert.venue,
                concert.city
            )
            date.text = formatConcertDate(concert.date)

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

            itemView.setOnClickListener { onConcertClick(concert) }
        }

        private fun formatConcertDate(value: String): String {
            val sourceFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val dateFormat = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.forLanguageTag("id-ID"))
            return sourceFormat.parse(value)?.let(dateFormat::format) ?: value
        }
    }
}
