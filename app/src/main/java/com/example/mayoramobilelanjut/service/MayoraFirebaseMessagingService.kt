package com.example.mayoramobilelanjut.service

import com.example.mayoramobilelanjut.util.AudioNotificationHelper
import com.example.mayoramobilelanjut.util.FirebaseManager
import com.example.mayoramobilelanjut.util.FirebaseSimulator
import com.example.mayoramobilelanjut.util.SessionManager
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * UAS #5: Service Resmi Firebase Cloud Messaging (FCM)
 * Menerima push notification real-time dari Firebase Console / Laravel Backend
 * serta menyimpan FCM token baru ke Laravel `/api/mobile/fcm-token`.
 */
class MayoraFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val session = SessionManager(applicationContext)
        session.setFcmToken(token)
        FirebaseManager.pushTokenToLaravel(applicationContext, token)
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val title = remoteMessage.notification?.title
            ?: remoteMessage.data["title"]
            ?: "Notifikasi Mayora SI-PRODIS"
        val body = remoteMessage.notification?.body
            ?: remoteMessage.data["body"]
            ?: remoteMessage.data["message"]
            ?: "Ada pembaruan status pesanan/pengiriman terbaru."

        AudioNotificationHelper.playDoubleBeep()
        FirebaseSimulator.sendPushNotification(applicationContext, title, body)
    }
}
