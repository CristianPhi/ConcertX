package com.example.concertx

import androidx.appcompat.app.AppCompatActivity
import android.widget.*
import android.os.Bundle
import android.util.Patterns
import android.content.Intent

class RegisterPage : AppCompatActivity() {
    private lateinit var dbhelper: DatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        dbhelper = DatabaseHelper(this)

        val username = findViewById<EditText>(R.id.RegisterUsername)
        val email = findViewById<EditText>(R.id.RegisterEmail)
        val phone = findViewById<EditText>(R.id.RegisterPhoneNumber)
        val password = findViewById<EditText>(R.id.RegisterPassword)
        val registerButton = findViewById<Button>(R.id.RegisterButton)
        val GoToLogin = findViewById<TextView>(R.id.GoToLogin)

        registerButton.setOnClickListener {
            val Username = username.text.toString()
            val Email = email.text.toString()
            val Phone = phone.text.toString()
            val Password = password.text.toString()

            if (Username.isEmpty() || Email.isEmpty() || Phone.isEmpty() || Password.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if(dbhelper.isUsernameExists(Username)){
                Toast.makeText(this, "Username already exists", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if(password.length() < 5){
                Toast.makeText(this, "Password must be at least 5 characters", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if(!Patterns.EMAIL_ADDRESS.matcher(Email).matches()){
                Toast.makeText(this, "Invalid email address", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if(!Phone.all { it.isDigit() } || phone.length() !in 10..13){
                Toast.makeText(this, "Invalid phone number", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val isSuccess = dbhelper.registerUser(Email, Username, Phone, Password)
            if(isSuccess){
                Toast.makeText(this, "Registration successful", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, LoginPage::class.java))
                finish()
            }
            else{
                Toast.makeText(this, "Registration failed. Email may already exist", Toast.LENGTH_SHORT).show()
            }
        }
        GoToLogin.setOnClickListener {
            startActivity(Intent(this, LoginPage::class.java))
            finish()
        }
    }
}