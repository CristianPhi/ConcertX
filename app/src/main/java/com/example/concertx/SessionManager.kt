package com.example.concertx

import android.content.Context

class SessionManager(context: Context) {
    private val preferences = context.getSharedPreferences("Session", Context.MODE_PRIVATE)

    fun saveUserSession(user: User) {
        preferences.edit().apply {
            putBoolean("IS_LOGGED_IN", true)
            putInt("USERID", user.userId)
            putString("EMAIL", user.email)
            putString("USERNAME", user.username)
            putString("PHONENUMBER", user.phoneNumber)
            apply()
        }
    }

    fun isLoggedIn(): Boolean = preferences.getBoolean("IS_LOGGED_IN", false)
    fun getUserId(): Int = preferences.getInt("USER_ID", -1)
    fun getUsername(): String = preferences.getString("USERNAME", "") ?: ""
    fun getEmail(): String = preferences.getString("EMAIL", "") ?: ""
    fun getPhone(): String = preferences.getString("PHONE", "") ?: ""

    fun logout(){
        preferences.edit().clear().apply()
    }

}