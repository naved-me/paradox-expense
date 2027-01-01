package com.expenseparadox.app.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

class SmsBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        // Concatenate multi-part SMS from the same sender
        val grouped = messages.groupBy { it.originatingAddress.orEmpty() }
        val workManager = WorkManager.getInstance(context)

        for ((address, parts) in grouped) {
            val fullBody = parts.joinToString(separator = "") { it.messageBody.orEmpty() }
            val timestamp = parts.firstOrNull()?.timestampMillis ?: System.currentTimeMillis()
            if (fullBody.isBlank()) continue

            val input = Data.Builder()
                .putString(SmsProcessWorker.KEY_ADDRESS, address)
                .putString(SmsProcessWorker.KEY_BODY, fullBody)
                .putLong(SmsProcessWorker.KEY_TIMESTAMP, timestamp)
                .build()

            val request = OneTimeWorkRequestBuilder<SmsProcessWorker>()
                .setInputData(input)
                .build()
            workManager.enqueue(request)
        }
    }
}
