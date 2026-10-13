package com.example.mayoramobilelanjut.util

import android.content.Context
import android.content.SharedPreferences

class SessionManager(context: Context) {
    private val pref: SharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    private val editor: SharedPreferences.Editor = pref.edit()

    companion object {
        private const val PREF_NAME = "mayora_mobile_lanjut_pref"
        private const val KEY_TOKEN = "auth_token"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_NAME = "user_name"
        private const val KEY_EMAIL = "user_email"
        private const val KEY_ROLE = "user_role"
        private const val KEY_PHONE = "user_phone"
        private const val KEY_STORE_NAME = "store_name"
        private const val KEY_BASE_URL = "api_base_url"
        private const val KEY_SUPABASE_URL = "supabase_url"
        private const val KEY_SUPABASE_KEY = "supabase_key"
        private const val KEY_SUPABASE_BUCKET = "supabase_bucket"
        private const val KEY_CHANNEL_PREF = "channel_discount_pref"

        const val DEFAULT_BASE_URL = "http://192.168.100.110:8000/api/"
        const val DEFAULT_SUPABASE_URL = "https://bbpvnhnfwpmjslxedsfg.supabase.co"
        const val DEFAULT_SUPABASE_KEY = "sb_publishable_4yoX6q6Ax9_JIePsFPKgHQ_HStA8NYu"
        const val DEFAULT_SUPABASE_BUCKET = "mayora-storage"
    }

    fun saveAuth(token: String, userId: Long, name: String, email: String, role: String, phone: String? = null, storeName: String? = null) {
        editor.putString(KEY_TOKEN, token)
        editor.putLong(KEY_USER_ID, userId)
        editor.putString(KEY_NAME, name)
        editor.putString(KEY_EMAIL, email)
        editor.putString(KEY_ROLE, role)
        phone?.let { editor.putString(KEY_PHONE, it) }
        storeName?.let { editor.putString(KEY_STORE_NAME, it) }
        editor.apply()
    }

    fun isLoggedIn(): Boolean = pref.getString(KEY_TOKEN, null) != null

    fun getToken(): String = pref.getString(KEY_TOKEN, "demo_token_uts_2026") ?: "demo_token_uts_2026"

    fun getUserId(): Long = pref.getLong(KEY_USER_ID, 1L)

    fun getUserName(): String = pref.getString(KEY_NAME, "Budi Grosir Kediri") ?: "Budi Grosir Kediri"

    fun getUserEmail(): String = pref.getString(KEY_EMAIL, "reseller@mayora.com") ?: "reseller@mayora.com"

    fun getUserRole(): String = pref.getString(KEY_ROLE, "reseller") ?: "reseller"

    fun setUserRole(role: String) {
        editor.putString(KEY_ROLE, role)
        editor.apply()
    }

    fun getUserPhone(): String = pref.getString(KEY_PHONE, "081335974917") ?: "081335974917"

    fun setUserPhone(phone: String) {
        editor.putString(KEY_PHONE, phone)
        editor.apply()
    }

    fun getStoreName(): String = pref.getString(KEY_STORE_NAME, "Toko Berkah Mayora Kediri") ?: "Toko Berkah Mayora Kediri"

    fun getBaseUrl(): String {
        val saved = pref.getString(KEY_BASE_URL, null)
        if (saved.isNullOrEmpty() || saved.contains("10.0.2.2")) {
            return DEFAULT_BASE_URL
        }
        return saved
    }

    fun setBaseUrl(url: String) {
        var cleanUrl = url.trim()
        if (!cleanUrl.endsWith("/")) {
            cleanUrl += "/"
        }
        editor.putString(KEY_BASE_URL, cleanUrl)
        editor.apply()
    }

    // Supabase Configuration
    fun getSupabaseUrl(): String = pref.getString(KEY_SUPABASE_URL, DEFAULT_SUPABASE_URL) ?: DEFAULT_SUPABASE_URL

    fun setSupabaseUrl(url: String) {
        editor.putString(KEY_SUPABASE_URL, url.trim().removeSuffix("/"))
        editor.apply()
    }

    fun getSupabaseKey(): String = pref.getString(KEY_SUPABASE_KEY, DEFAULT_SUPABASE_KEY) ?: DEFAULT_SUPABASE_KEY

    fun setSupabaseKey(key: String) {
        editor.putString(KEY_SUPABASE_KEY, key.trim())
        editor.apply()
    }

    fun getSupabaseBucket(): String = pref.getString(KEY_SUPABASE_BUCKET, DEFAULT_SUPABASE_BUCKET) ?: DEFAULT_SUPABASE_BUCKET

    fun setSupabaseBucket(bucket: String) {
        editor.putString(KEY_SUPABASE_BUCKET, bucket.trim())
        editor.apply()
    }

    fun getChannelDiscountPref(): String = pref.getString(KEY_CHANNEL_PREF, "Grosir") ?: "Grosir"

    fun setChannelDiscountPref(channel: String) {
        editor.putString(KEY_CHANNEL_PREF, channel)
        editor.apply()
    }

    fun logout() {
        editor.remove(KEY_TOKEN)
        editor.remove(KEY_USER_ID)
        editor.remove(KEY_NAME)
        editor.remove(KEY_EMAIL)
        editor.remove(KEY_ROLE)
        editor.apply()
    }
}
