package com.example.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony

class SmsTransactionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        try {
            val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
            for (sms in messages) {
                val body = sms.displayMessageBody ?: continue
                val sender = sms.displayOriginatingAddress ?: ""
                val timestamp = sms.timestampMillis

                val parsed = SmsTransactionParser.parse(
                    body = body,
                    sender = sender,
                    timestampMillis = timestamp,
                )
                if (parsed != null) {
                    SmsSyncManager.emitTransaction(parsed)
                }
            }
        } catch (_: Exception) {
            // Ignore parse or retrieval errors gracefully
        }
    }
}
