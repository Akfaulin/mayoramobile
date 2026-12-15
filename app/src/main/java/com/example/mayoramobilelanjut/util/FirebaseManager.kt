package com.example.mayoramobilelanjut.util

import android.app.AlertDialog
import android.content.Context
import com.example.mayoramobilelanjut.api.ApiClient
import com.example.mayoramobilelanjut.model.ApiResponse
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.firebase.inappmessaging.FirebaseInAppMessaging
import com.google.firebase.messaging.FirebaseMessaging
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

/**
 * UAS #3, #4, #5, #6: Integrasi Native Firebase Platform
 * - #3 Firebase Authentication (signInWithEmailAndPassword / createUser / signInAnonymously)
 * - #4 Firebase Realtime Database (live GPS kurir, status pengiriman, & stream notifikasi realtime)
 * - #5 Firebase Cloud Messaging / FCM (token registration ke Laravel `/api/mobile/fcm-token`)
 * - #6 Firebase In-App Messaging (triggerEvent promo tier grosir & banner dalam aplikasi)
 *
 * Seluruh pemanggilan Firebase dicek dengan `isFirebaseReady(context)` agar aplikasi
 * tetap berjalan aman saat `google-services.json` belum dipasang, dan otomatis aktif
 * penuh secara native segera setelah `google-services.json` ditempatkan di folder `app/`.
 */
object FirebaseManager {

    private var activeNotifListener: ValueEventListener? = null

    fun isFirebaseReady(context: Context): Boolean {
        return try {
            FirebaseApp.getApps(context).isNotEmpty()
        } catch (_: Exception) {
            false
        }
    }

    /**
     * UAS #3: Firebase Authentication
     */
    fun signInWithEmail(
        context: Context,
        email: String,
        password: String,
        onComplete: (firebaseUid: String?, isNativeFirebase: Boolean) -> Unit
    ) {
        if (!isFirebaseReady(context)) {
            onComplete("local_uid_${email.hashCode()}", false)
            return
        }
        try {
            val auth = FirebaseAuth.getInstance()
            auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener { result ->
                    onComplete(result.user?.uid, true)
                }
                .addOnFailureListener {
                    // Coba daftar otomatis atau sign-in anonim agar sesi Firebase tetap aktif
                    auth.signInAnonymously()
                        .addOnSuccessListener { anon -> onComplete(anon.user?.uid, true) }
                        .addOnFailureListener { onComplete(null, false) }
                }
        } catch (_: Exception) {
            onComplete(null, false)
        }
    }

    fun signOut(context: Context) {
        if (!isFirebaseReady(context)) return
        try {
            FirebaseAuth.getInstance().signOut()
        } catch (_: Exception) {}
    }

    /**
     * UAS #5: Ambil FCM Device Token dan kirim ke Backend Laravel (`POST /api/mobile/fcm-token`)
     */
    fun syncFcmTokenToServer(context: Context) {
        val session = SessionManager(context)
        if (!isFirebaseReady(context)) return
        try {
            FirebaseMessaging.getInstance().token
                .addOnSuccessListener { token ->
                    if (!token.isNullOrBlank()) {
                        session.setFcmToken(token)
                        pushTokenToLaravel(context, token)
                    }
                }
        } catch (_: Exception) {}
    }

    fun pushTokenToLaravel(context: Context, token: String) {
        try {
            val session = SessionManager(context)
            if (!session.isLoggedIn()) return
            ApiClient.getService(context)
                .registerFcmToken(mapOf("fcm_token" to token))
                .enqueue(object : Callback<ApiResponse> {
                    override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {}
                    override fun onFailure(call: Call<ApiResponse>, t: Throwable) {}
                })
        } catch (_: Exception) {}
    }

    /**
     * UAS #4: Push lokasi GPS & status pesanan live ke Firebase Realtime Database
     */
    fun pushLiveTrackingEvent(
        context: Context,
        orderCode: String,
        status: String,
        latitude: Double,
        longitude: Double,
        courierName: String
    ) {
        if (!isFirebaseReady(context)) return
        try {
            val session = SessionManager(context)
            val db = getRealtimeDb(session)
            val safeKey = orderCode.replace(Regex("[^A-Za-z0-9_-]"), "_")
            val payload = mapOf(
                "order_code" to orderCode,
                "status" to status,
                "lat" to latitude,
                "lng" to longitude,
                "courier" to courierName,
                "updated_at" to FormatUtils.getCurrentTimestamp()
            )
            db.reference.child("live_tracking").child(safeKey).setValue(payload)
        } catch (_: Exception) {}
    }

    /**
     * UAS #4: Push notifikasi real-time ke node Firebase Realtime Database `/realtime_notifications`
     * + kirim notifikasi lokal agar langsung tampil di status bar perangkat.
     */
    fun broadcastRealtimeNotification(
        context: Context,
        targetRole: String,
        title: String,
        message: String
    ) {
        FirebaseSimulator.sendPushNotification(context, title, message)
        if (!isFirebaseReady(context)) return
        try {
            val session = SessionManager(context)
            val db = getRealtimeDb(session)
            val payload = mapOf(
                "title" to title,
                "message" to message,
                "role" to targetRole,
                "sender" to session.getUserName(),
                "timestamp" to System.currentTimeMillis()
            )
            db.reference.child("realtime_notifications").child(targetRole).setValue(payload)
        } catch (_: Exception) {}
    }

    /**
     * UAS #4: Subscribe listener Firebase Realtime Database agar notifikasi dari role lain masuk live
     */
    fun listenRealtimeNotifications(context: Context, role: String) {
        if (!isFirebaseReady(context)) return
        try {
            val session = SessionManager(context)
            val db = getRealtimeDb(session)
            val ref = db.reference.child("realtime_notifications").child(role.lowercase())
            activeNotifListener?.let { ref.removeEventListener(it) }

            var initialSkip = true
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (initialSkip) {
                        initialSkip = false
                        return
                    }
                    val title = snapshot.child("title").getValue(String::class.java) ?: return
                    val msg = snapshot.child("message").getValue(String::class.java) ?: return
                    FirebaseSimulator.sendPushNotification(context, "🔔 $title", msg)
                }

                override fun onCancelled(error: DatabaseError) {}
            }
            activeNotifListener = listener
            ref.addValueEventListener(listener)
        } catch (_: Exception) {}
    }

    /**
     * UAS #6: Firebase In-App Messaging trigger + banner dialog in-app promosi tier Mayora
     */
    fun triggerInAppPromoEvent(context: Context, eventName: String, showFallbackBanner: Boolean = false) {
        if (isFirebaseReady(context)) {
            try {
                FirebaseInAppMessaging.getInstance().isAutomaticDataCollectionEnabled = true
                FirebaseInAppMessaging.getInstance().triggerEvent(eventName)
                if (!showFallbackBanner) return
            } catch (_: Exception) {}
        }
        if (showFallbackBanner) {
            try {
                AlertDialog.Builder(context)
                    .setTitle("🎉 Promo Tier Grosir Mayora (In-App Message)")
                    .setMessage(
                        "Tingkatkan pesanan bulan ini untuk menikmati potongan bertingkat:\n\n" +
                            "• Semi Grosir (≥ Rp 4 Jt): Diskon Tier 1.75% + Channel 0.25%\n" +
                            "• Big Grosir (≥ Rp 16 Jt): Diskon Tier 2.25% + Channel 0.75%\n\n" +
                            "Gunakan Asisten AI Mayora di toolbar untuk meracik paket belanja optimal!"
                    )
                    .setPositiveButton("Mengerti", null)
                    .show()
            } catch (_: Exception) {}
        }
    }

    private fun getRealtimeDb(session: SessionManager): FirebaseDatabase {
        val url = session.getFirebaseDbUrl()
        return if (url.startsWith("https://")) {
            FirebaseDatabase.getInstance(url)
        } else {
            FirebaseDatabase.getInstance()
        }
    }
}
