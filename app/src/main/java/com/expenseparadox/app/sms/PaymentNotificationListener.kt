package com.expenseparadox.app.sms

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.expenseparadox.app.data.TransactionRepository
import com.expenseparadox.app.data.TxSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PaymentNotificationListener : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val pkg = sbn.packageName ?: return
        val appLabel = SUPPORTED_PACKAGES[pkg] ?: return

        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().trim()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty().trim()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty().trim()

        val bodyPart = if (bigText.length > text.length) bigText else text
        val combined = listOf(title, bodyPart).filter { it.isNotBlank() }.joinToString(" • ")
        if (combined.isBlank()) return

        val ts = if (sbn.postTime > 0L) sbn.postTime else System.currentTimeMillis()
        scope.launch {
            TransactionRepository(applicationContext).ingestSingleSms(
                address = appLabel,
                body = combined,
                timestamp = ts,
                source = TxSource.NOTIFICATION
            )
        }
    }

    companion object {
        private val SUPPORTED_PACKAGES = mapOf(
            "com.google.android.apps.nbu.paisa.user" to "GPay",
            "com.phonepe.app" to "PhonePe",
            "net.one97.paytm" to "Paytm",
            "in.org.npci.upiapp" to "BHIM",
            "com.axis.mobile" to "Axis Mobile",
            "com.snapwork.hdfc" to "HDFC Mobile"
        )
    }
}
