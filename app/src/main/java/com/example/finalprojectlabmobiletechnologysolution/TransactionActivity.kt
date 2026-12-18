package com.example.finalprojectlabmobiletechnologysolution

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView

class TransactionActivity : AppCompatActivity() {
    private lateinit var database: ConcertDatabaseHelper
    private lateinit var adapter: TransactionAdapter
    private lateinit var emptyState: TextView
    private val session by lazy { SessionManager(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_transactions)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.transactionsRoot)) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        database = ConcertDatabaseHelper(this)
        emptyState = findViewById(R.id.transactionsEmptyState)
        adapter = TransactionAdapter(::updateQuantity, ::confirmDelete)

        findViewById<RecyclerView>(R.id.transactionsRecyclerView).apply {
            layoutManager = LinearLayoutManager(this@TransactionActivity)
            adapter = this@TransactionActivity.adapter
        }
        findViewById<TextView>(R.id.transactionsBackButton).setOnClickListener { finish() }
        findViewById<BottomNavigationView>(R.id.transactionsBottomNavigation).apply {
            selectedItemId = R.id.navigation_transactions
            setOnItemSelectedListener { item ->
                when (item.itemId) {
                    R.id.navigation_home -> {
                        startActivity(
                            Intent(this@TransactionActivity, MainActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        )
                        finish()
                        true
                    }
                    R.id.navigation_transactions -> true
                    R.id.navigation_profile -> {
                        Toast.makeText(
                            this@TransactionActivity,
                            R.string.profile_coming_soon,
                            Toast.LENGTH_SHORT
                        ).show()
                        false
                    }
                    else -> false
                }
            }
        }
        loadTransactions()
    }

    override fun onResume() {
        super.onResume()
        if (::database.isInitialized && ::adapter.isInitialized) loadTransactions()
    }

    override fun onDestroy() {
        database.close()
        super.onDestroy()
    }

    private fun updateQuantity(
        transaction: TicketTransaction,
        value: String,
        input: EditText
    ) {
        val quantity = value.toIntOrNull()
        if (value.isBlank()) {
            input.error = getString(R.string.quantity_required)
            return
        }
        if (quantity == null) {
            input.error = getString(R.string.quantity_must_be_number)
            return
        }
        if (quantity <= 0) {
            input.error = getString(R.string.quantity_must_be_positive)
            return
        }
        input.error = null
        if (database.updateTransactionQuantity(session.userId, transaction.transactionId, quantity)) {
            Toast.makeText(this, R.string.transaction_updated, Toast.LENGTH_SHORT).show()
            loadTransactions()
        } else {
            Toast.makeText(this, R.string.transaction_update_failed, Toast.LENGTH_SHORT).show()
        }
    }

    private fun confirmDelete(transaction: TicketTransaction) {
        AlertDialog.Builder(this)
            .setTitle(R.string.delete_transaction_title)
            .setMessage(getString(R.string.delete_transaction_message, transaction.concert.title))
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete) { _, _ ->
                if (database.deleteTransaction(session.userId, transaction.transactionId)) {
                    Toast.makeText(this, R.string.transaction_deleted, Toast.LENGTH_SHORT).show()
                    loadTransactions()
                } else {
                    Toast.makeText(this, R.string.transaction_delete_failed, Toast.LENGTH_SHORT).show()
                }
            }
            .show()
    }

    private fun loadTransactions() {
        val transactions = database.getTransactions(session.userId)
        adapter.submitList(transactions)
        emptyState.visibility = if (transactions.isEmpty()) View.VISIBLE else View.GONE
    }
}
