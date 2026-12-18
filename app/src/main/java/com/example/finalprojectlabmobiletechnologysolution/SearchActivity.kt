package com.example.finalprojectlabmobiletechnologysolution

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class SearchActivity : AppCompatActivity() {
    private lateinit var database: ConcertDatabaseHelper
    private lateinit var adapter: ConcertAdapter
    private lateinit var searchInput: EditText
    private lateinit var emptyState: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_search)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.searchRoot)) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        database = ConcertDatabaseHelper(this)
        searchInput = findViewById(R.id.searchInput)
        emptyState = findViewById(R.id.searchEmptyState)
        adapter = ConcertAdapter(::openConcert)

        findViewById<RecyclerView>(R.id.searchRecyclerView).apply {
            layoutManager = LinearLayoutManager(this@SearchActivity)
            adapter = this@SearchActivity.adapter
        }
        findViewById<TextView>(R.id.searchBackButton).setOnClickListener { finish() }
        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterConcerts(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
        filterConcerts("")
    }

    override fun onDestroy() {
        database.close()
        super.onDestroy()
    }

    private fun filterConcerts(keyword: String) {
        val results = database.searchConcerts(keyword)
        adapter.submitList(results)
        emptyState.visibility = if (results.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun openConcert(concert: Concert) {
        startActivity(
            Intent(this, ConcertDetailActivity::class.java)
                .putExtra(ConcertDetailActivity.EXTRA_CONCERT_ID, concert.id)
        )
    }
}
