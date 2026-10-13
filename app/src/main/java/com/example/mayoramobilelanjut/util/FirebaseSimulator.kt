package com.example.mayoramobilelanjut.util

import android.app.Activity
import android.app.AlertDialog
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.example.mayoramobilelanjut.R

object FirebaseSimulator {

    private const val CHANNEL_ID = "mayora_fcm_notifications"
    private const val CHANNEL_NAME = "Mayora Cloud Messaging (FCM)"

    // 29. Firebase Authentication Simulation
    fun simulateFirebaseAuth(
        email: String,
        pass: String,
        onSuccess: (userId: String, email: String) -> Unit,
        onError: (message: String) -> Unit
    ) {
        Handler(Looper.getMainLooper()).postDelayed({
            if (email.contains("@") && pass.isNotEmpty()) {
                val mockUid = "firebase_uid_" + Math.abs(email.hashCode())
                onSuccess(mockUid, email)
            } else {
                onError("Firebase Auth: Email atau password tidak valid!")
            }
        }, 600)
    }

    // 30. Firebase Realtime / Firestore Simulation
    fun simulateRealtimeSync(orderId: Long, onUpdate: (status: String, timestamp: String) -> Unit) {
        Handler(Looper.getMainLooper()).postDelayed({
            onUpdate("in_transit", FormatUtils.getCurrentTimestamp())
        }, 1200)
    }

    // 31. Firebase Cloud Messaging (FCM) - System Notification
    fun sendPushNotification(context: Context, title: String, message: String) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifikasi Tugas & Pembaruan Sistem Mayora Integrasi"
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.logo_mayora)
            .setContentTitle("Ÿ”” $title")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        notificationManager.notify((System.currentTimeMillis() % 10000).toInt(), builder.build())
        AudioNotificationHelper.playAlertChime()
    }

    // 32. Firebase In-App Messaging
    fun showInAppMessage(activity: Activity, title: String, body: String, actionText: String = "Gunakan Promo", onAction: (() -> Unit)? = null) {
        AlertDialog.Builder(activity)
            .setTitle("ŸŽ‰ $title")
            .setMessage(body)
            .setIcon(R.drawable.logo_mayora)
            .setPositiveButton(actionText) { dialog, _ ->
                dialog.dismiss()
                onAction?.invoke()
            }
            .setNegativeButton("Tutup") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }
}
