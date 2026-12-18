package com.example.finalprojectlabmobiletechnologysolution

import android.content.Context

class SessionManager(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    val userId: Int
        get() = preferences.getInt(KEY_USER_ID, DEFAULT_USER_ID)

    fun saveUserId(userId: Int) {
        preferences.edit().putInt(KEY_USER_ID, userId).apply()
    }

    fun clear() {
        preferences.edit().remove(KEY_USER_ID).apply()
    }

    companion object {
        private const val PREFERENCES_NAME = "concertx_session"
        private const val KEY_USER_ID = "user_id"
        private const val DEFAULT_USER_ID = 1
    }
}
