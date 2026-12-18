package com.example.finalprojectlabmobiletechnologysolution

import android.os.Bundle
import android.content.Intent
import android.view.View
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.android.volley.Request
import com.android.volley.RequestQueue
import com.android.volley.toolbox.JsonArrayRequest
import com.android.volley.toolbox.Volley
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {
    private lateinit var database: ConcertDatabaseHelper
    private lateinit var requestQueue: RequestQueue
    private lateinit var concertAdapter: ConcertAdapter
    private lateinit var concertCount: TextView
    private lateinit var emptyState: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )
            insets
        }

        database = ConcertDatabaseHelper(this)
        requestQueue = Volley.newRequestQueue(applicationContext)
        concertCount = findViewById(R.id.concertCount)
        emptyState = findViewById(R.id.emptyState)
        concertAdapter = ConcertAdapter { concert ->
            openConcert(concert)
        }

        findViewById<RecyclerView>(R.id.concertRecyclerView).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = concertAdapter
        }

        findViewById<ImageButton>(R.id.searchButton).setOnClickListener {
            startActivity(Intent(this, SearchActivity::class.java))
        }

        findViewById<BottomNavigationView>(R.id.bottomNavigation)
            .setOnItemSelectedListener { item ->
                when (item.itemId) {
                    R.id.navigation_home -> true
                    R.id.navigation_transactions -> {
                        startActivity(Intent(this, TransactionActivity::class.java))
                        false
                    }
                    R.id.navigation_profile -> {
                        Toast.makeText(
                            this,
                            R.string.profile_coming_soon,
                            Toast.LENGTH_SHORT
                        ).show()
                        false
                    }
                    else -> false
                }
            }

        val cachedConcerts = database.getConcerts()
        showConcerts(cachedConcerts)
        if (cachedConcerts.isEmpty()) {
            emptyState.visibility = View.VISIBLE
            emptyState.text = getString(R.string.loading_concerts)
        }
        fetchConcerts()
    }

    override fun onDestroy() {
        requestQueue.cancelAll(this)
        database.close()
        super.onDestroy()
    }

    private fun fetchConcerts() {
        val request = JsonArrayRequest(
            Request.Method.GET,
            CONCERT_API_URL,
            null,
            { response ->
                val concerts = buildList {
                    for (index in 0 until response.length()) {
                        val item = response.getJSONObject(index)
                        add(
                            Concert(
                                id = item.getInt("concertId"),
                                title = item.getString("title"),
                                artist = item.getString("artist"),
                                venue = item.getString("venue"),
                                city = item.getString("city"),
                                latitude = item.getDouble("latitude"),
                                longitude = item.getDouble("longitude"),
                                date = item.getString("date"),
                                price = item.getInt("price"),
                                image = item.getString("image"),
                                description = item.getString("description"),
                                stock = item.getInt("stock")
                            )
                        )
                    }
                }
                database.replaceConcerts(concerts)
                showConcerts(database.getConcerts())
            },
            { error ->
                if (database.getConcerts().isEmpty()) {
                    emptyState.text = getString(R.string.concert_load_failed)
                    emptyState.visibility = View.VISIBLE
                }
                Toast.makeText(
                    this,
                    getString(R.string.concert_load_error, error.localizedMessage.orEmpty()),
                    Toast.LENGTH_LONG
                ).show()
            }
        ).apply {
            tag = this@MainActivity
        }
        requestQueue.add(request)
    }

    private fun showConcerts(concerts: List<Concert>) {
        concertAdapter.submitList(concerts)
        concertCount.text = resources.getQuantityString(
            R.plurals.concert_count,
            concerts.size,
            concerts.size
        )
        emptyState.visibility = if (concerts.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun openConcert(concert: Concert) {
        startActivity(
            Intent(this, ConcertDetailActivity::class.java)
                .putExtra(ConcertDetailActivity.EXTRA_CONCERT_ID, concert.id)
        )
    }

    companion object {
        private const val CONCERT_API_URL =
            "https://gist.githubusercontent.com/axelkrnwn/31139c9cfee4aca4acee3a36907a8c7e/raw/f4be1d6783d4331363e92b1bc450bf77259ea07c/concertx.json"
    }
}
