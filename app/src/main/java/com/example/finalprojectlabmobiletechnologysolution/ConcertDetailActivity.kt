package com.example.finalprojectlabmobiletechnologysolution

import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

class ConcertDetailActivity : AppCompatActivity(), OnMapReadyCallback {
    private lateinit var database: ConcertDatabaseHelper
    private lateinit var concert: Concert
    private lateinit var mapView: MapView
    private lateinit var mapMessage: TextView
    private lateinit var quantityInput: EditText
    private lateinit var buyButton: Button
    private val session by lazy { SessionManager(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_concert_detail)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.detailRoot)) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        database = ConcertDatabaseHelper(this)
        val concertId = intent.getIntExtra(EXTRA_CONCERT_ID, INVALID_CONCERT_ID)
        concert = database.getConcert(concertId) ?: run {
            Toast.makeText(this, R.string.concert_not_found, Toast.LENGTH_LONG).show()
            finish()
            return
        }

        findViewById<TextView>(R.id.detailBackButton).setOnClickListener { finish() }
        bindConcert()
        mapView = findViewById(R.id.concertMap)
        mapMessage = findViewById(R.id.mapMessage)
        mapView.onCreate(savedInstanceState)
        if (hasMapsApiKey()) {
            mapView.getMapAsync(this)
        } else {
            mapView.visibility = View.GONE
            mapMessage.visibility = View.VISIBLE
        }

        quantityInput = findViewById(R.id.ticketQuantityInput)
        buyButton = findViewById(R.id.buyTicketsButton)
        quantityInput.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                validateLiveQuantity(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: android.text.Editable?) = Unit
        })
        buyButton.setOnClickListener { buyTickets() }
    }

    override fun onResume() {
        super.onResume()
        if (::mapView.isInitialized) mapView.onResume()
    }

    override fun onStart() {
        super.onStart()
        if (::mapView.isInitialized) mapView.onStart()
    }

    override fun onStop() {
        if (::mapView.isInitialized) mapView.onStop()
        super.onStop()
    }

    override fun onPause() {
        if (::mapView.isInitialized) mapView.onPause()
        super.onPause()
    }

    override fun onDestroy() {
        if (::mapView.isInitialized) mapView.onDestroy()
        if (::database.isInitialized) database.close()
        super.onDestroy()
    }

    override fun onLowMemory() {
        super.onLowMemory()
        if (::mapView.isInitialized) mapView.onLowMemory()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (::mapView.isInitialized) mapView.onSaveInstanceState(outState)
    }

    override fun onMapReady(map: com.google.android.gms.maps.GoogleMap) {
        val location = LatLng(concert.latitude, concert.longitude)
        map.addMarker(MarkerOptions().position(location).title(concert.venue))
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(location, 15f))
    }

    private fun bindConcert() {
        findViewById<TextView>(R.id.detailTitle).text = concert.title
        findViewById<TextView>(R.id.detailVenue).text =
            getString(R.string.venue_and_city, concert.venue, concert.city)
        findViewById<TextView>(R.id.detailDate).text = formatConcertDate(concert.date)
        findViewById<TextView>(R.id.detailPrice).text = getString(
            R.string.ticket_price,
            NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID")).format(concert.price)
        )
        findViewById<TextView>(R.id.detailStock).text =
            getString(R.string.tickets_available, concert.stock)
        findViewById<TextView>(R.id.detailDescription).text = concert.description

        val poster = findViewById<ImageView>(R.id.detailPosterImage)
        val fallback = findViewById<TextView>(R.id.detailPosterFallback)
        val posterId = resources.getIdentifier(concert.image, "drawable", packageName)
        if (posterId != 0) {
            poster.setImageResource(posterId)
            fallback.visibility = View.GONE
        } else {
            poster.visibility = View.GONE
            fallback.text = concert.artist.uppercase(Locale.getDefault())
            fallback.visibility = View.VISIBLE
        }
    }

    private fun validateLiveQuantity(value: String) {
        val quantity = value.toIntOrNull()
        val valid = quantity != null && quantity > 0 && quantity <= concert.stock
        buyButton.isEnabled = valid
        quantityInput.error = when {
            value.isBlank() || quantity != null && quantity > 0 && quantity <= concert.stock -> null
            quantity == null -> getString(R.string.quantity_must_be_number)
            quantity <= 0 -> getString(R.string.quantity_must_be_positive)
            else -> getString(R.string.quantity_exceeds_stock, concert.stock)
        }
    }

    private fun buyTickets() {
        val quantityText = quantityInput.text.toString()
        if (quantityText.isBlank()) {
            quantityInput.error = getString(R.string.quantity_required)
            return
        }
        val quantity = quantityText.toIntOrNull()
        if (quantity == null) {
            quantityInput.error = getString(R.string.quantity_must_be_number)
            return
        }
        if (quantity <= 0) {
            quantityInput.error = getString(R.string.quantity_must_be_positive)
            return
        }

        when (database.purchaseTickets(session.userId, concert.id, quantity)) {
            PurchaseResult.SUCCESS -> {
                Toast.makeText(this, R.string.purchase_success, Toast.LENGTH_LONG).show()
                concert = database.getConcert(concert.id) ?: concert
                findViewById<TextView>(R.id.detailStock).text =
                    getString(R.string.tickets_available, concert.stock)
                quantityInput.text?.clear()
                quantityInput.error = null
                buyButton.isEnabled = false
            }
            PurchaseResult.INSUFFICIENT_STOCK -> {
                quantityInput.error = getString(R.string.quantity_exceeds_stock, concert.stock)
            }
            PurchaseResult.CONCERT_NOT_FOUND -> {
                Toast.makeText(this, R.string.concert_not_found, Toast.LENGTH_LONG).show()
            }
            PurchaseResult.INVALID_QUANTITY -> {
                quantityInput.error = getString(R.string.quantity_must_be_positive)
            }
            PurchaseResult.FAILED -> {
                Toast.makeText(this, R.string.purchase_failed, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun hasMapsApiKey(): Boolean {
        val info = packageManager.getApplicationInfo(packageName, PackageManager.GET_META_DATA)
        return !info.metaData?.getString(MAPS_API_KEY_METADATA).isNullOrBlank()
    }

    private fun formatConcertDate(value: String): String {
        val sourceFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dateFormat = SimpleDateFormat(
            "EEEE, d MMMM yyyy",
            Locale.forLanguageTag("id-ID")
        )
        return sourceFormat.parse(value)?.let(dateFormat::format) ?: value
    }

    companion object {
        const val EXTRA_CONCERT_ID = "concert_id"
        private const val INVALID_CONCERT_ID = -1
        private const val MAPS_API_KEY_METADATA = "com.google.android.geo.API_KEY"
    }
}
