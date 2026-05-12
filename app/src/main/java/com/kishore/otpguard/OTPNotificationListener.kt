package com.kishore.otpguard

import android.app.Notification
import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class OTPNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val extras = sbn.notification.extras
        val title = extras.getString(Notification.EXTRA_TITLE) ?: ""
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""
        val full = "$title $text"

        if (OTPDetector.isOTP(full)) {
            cancelNotification(sbn.key)
            val intent = Intent(this, AuthActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                putExtra("OTP", OTPDetector.extract(full))
                putExtra("APP", sbn.packageName)
                putExtra("MSG", full)
            }
            startActivity(intent)
        }
    }
}