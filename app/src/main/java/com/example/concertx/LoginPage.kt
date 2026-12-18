package com.example.concertx

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.telephony.SmsManager
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat

class LoginPage : AppCompatActivity() {
    private lateinit var dbhelper: DatabaseHelper
    private var pendingUser: User? = null

    companion object {
        private const val SMS_PERMISSION_CODE = 100
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)
        dbhelper = DatabaseHelper(this)

        val etUsername = findViewById<EditText>(R.id.UsernameLogin)
        val etPassword = findViewById<EditText>(R.id.PasswordLogin)
        val loginButton = findViewById<Button>(R.id.LoginButton)
        val goToRegister = findViewById<TextView>(R.id.GoToRegister)

        loginButton.setOnClickListener {
            val username = etUsername.text.toString().trim()
            val password = etPassword.text.toString()

            if (username.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val user = dbhelper.loginUser(username, password)
            if (user == null) {
                Toast.makeText(this, "Invalid Username or Password", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            pendingUser = user
            checkPermissionAndSendOTP(user)
        }

        goToRegister.setOnClickListener {
            startActivity(Intent(this, RegisterPage::class.java))
            finish()
        }
    }

    private fun checkPermissionAndSendOTP(user: User) {
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.SEND_SMS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.SEND_SMS),
                SMS_PERMISSION_CODE
            )
        } else {
            sendOtpAndNavigate(user)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == SMS_PERMISSION_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                pendingUser?.let { sendOtpAndNavigate(it) }
            } else {
                Toast.makeText(this, "SMS permission is required to send OTP", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun sendOtpAndNavigate(user: User) {
        val otpCode = (100000..999999).random().toString()
        val message = "Your ConcertX OTP code is: $otpCode. Valid for 3 minutes."

        try {
            val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }
            smsManager.sendTextMessage(user.phoneNumber, null, message, null, null)
            Toast.makeText(this, "OTP sent successfully to ${user.phoneNumber}", Toast.LENGTH_SHORT).show()

            val intent = Intent(this, OtpPage::class.java).apply {
                putExtra("User_ID", user.userId)
                putExtra("Username", user.username)
                putExtra("Email", user.email)
                putExtra("Phone", user.phoneNumber)
                putExtra("OtpCode", otpCode)
                putExtra("Otp_TimeLimit", System.currentTimeMillis())
            }
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Failed to send OTP: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}