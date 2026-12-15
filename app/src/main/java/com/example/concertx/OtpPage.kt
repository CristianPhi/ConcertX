package com.example.concertx

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.CountDownTimer
import android.telephony.SmsManager
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class OtpPage : AppCompatActivity() {

    private lateinit var sessionManager: SessionManager
    private var currentOtpCode: String = ""
    private var otpCreatedTimestamp: Long = 0L
    private var resendCount = 0
    private var cooldownTimer: CountDownTimer? = null
    private var isResendAvailable = false

    companion object {
        private const val OTP_EXPIRY_MS = 3 * 60 * 1000L
        private const val RESEND_COOLDOWN_MS = 30 * 1000L
        private const val MAX_RESEND = 3
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_otp)

        sessionManager = SessionManager(this)

        val userId = intent.getIntExtra("User_ID", -1)
        val username = intent.getStringExtra("Username") ?: ""
        val email = intent.getStringExtra("Email") ?: ""
        val phone = intent.getStringExtra("Phone") ?: ""
        currentOtpCode = intent.getStringExtra("OtpCode") ?: ""
        otpCreatedTimestamp = intent.getLongExtra("Otp_TimeLimit", System.currentTimeMillis())

        val otpTitle = findViewById<TextView>(R.id.OtpTitle)
        val otpCode = findViewById<EditText>(R.id.OtpCode)
        val otpButton = findViewById<Button>(R.id.OtpButton)
        val resendOtp = findViewById<TextView>(R.id.ResendOtp)

        otpTitle.text = "Enter the 6-digit OTP sent to $phone"

        startResendCooldown(resendOtp)

        otpButton.setOnClickListener {
            val inputCode = otpCode.text.toString().trim()

            if (inputCode.isEmpty()) {
                Toast.makeText(this, "Please enter the OTP code", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val elapsed = System.currentTimeMillis() - otpCreatedTimestamp
            if (elapsed > OTP_EXPIRY_MS) {
                Toast.makeText(
                    this,
                    "OTP has expired (over 3 minutes). Please resend code.",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }
            if (inputCode != currentOtpCode) {
                Toast.makeText(this, "Invalid OTP code", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val verifiedUser = User(userId, email, username, phone, "")
            sessionManager.saveUserSession(verifiedUser)

            Toast.makeText(this, "Verification successful! Welcome, $username", Toast.LENGTH_SHORT).show()
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            finish()
        }

        resendOtp.setOnClickListener {
            if (!isResendAvailable) {
                Toast.makeText(this, "Please wait for the cooldown to finish", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (resendCount >= MAX_RESEND) {
                Toast.makeText(this, "Maximum resend attempts (3) reached", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            resendCount++
            currentOtpCode = (100000..999999).random().toString()
            otpCreatedTimestamp = System.currentTimeMillis()
            val message = "Your ConcertX OTP code is: $currentOtpCode. Valid for 3 minutes."

            try {
                val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    getSystemService(SmsManager::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    SmsManager.getDefault()
                }
                smsManager.sendTextMessage(phone, null, message, null, null)
                Toast.makeText(this, "New OTP sent ($resendCount/$MAX_RESEND)", Toast.LENGTH_SHORT).show()
                startResendCooldown(resendOtp)
            } catch (e: Exception) {
                Toast.makeText(this, "Failed to resend OTP: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun startResendCooldown(tvResend: TextView) {
        if (resendCount >= MAX_RESEND) {
            isResendAvailable = false
            tvResend.text = "Resend limit reached (3/3)"
            return
        }

        isResendAvailable = false
        cooldownTimer?.cancel()
        cooldownTimer = object : CountDownTimer(RESEND_COOLDOWN_MS, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val secondsLeft = millisUntilFinished / 1000
                tvResend.text = "Resend Code (${secondsLeft}s)"
            }

            override fun onFinish() {
                isResendAvailable = true
                tvResend.text = "Resend Code (${MAX_RESEND - resendCount} left)"
            }
        }.start()
    }

    override fun onDestroy() {
        super.onDestroy()
        cooldownTimer?.cancel()
    }
}