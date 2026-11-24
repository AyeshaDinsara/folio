package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.Telephony
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.withContext

object SmsSyncManager {
    private val _incomingSmsTransactions = MutableSharedFlow<ParsedSmsTransaction>(extraBufferCapacity = 64)
    val incomingSmsTransactions: SharedFlow<ParsedSmsTransaction> = _incomingSmsTransactions.asSharedFlow()

    fun emitTransaction(transaction: ParsedSmsTransaction) {
        _incomingSmsTransactions.tryEmit(transaction)
    }

    suspend fun readRecentBankSms(
        context: Context,
        userCurrency: CurrencyOption = CurrencyOption.USD,
        limit: Int = 100,
    ): List<ParsedSmsTransaction> = withContext(Dispatchers.IO) {
        val results = mutableListOf<ParsedSmsTransaction>()
        try {
            val inboxUri: Uri = Telephony.Sms.Inbox.CONTENT_URI
            val projection = arrayOf(
                Telephony.Sms._ID,
                Telephony.Sms.ADDRESS,
                Telephony.Sms.BODY,
                Telephony.Sms.DATE,
            )
            val cursor = context.contentResolver.query(
                inboxUri,
                projection,
                null,
                null,
                "${Telephony.Sms.DATE} DESC LIMIT $limit"
            )

            cursor?.use { c ->
                val idIdx = c.getColumnIndex(Telephony.Sms._ID)
                val addressIdx = c.getColumnIndex(Telephony.Sms.ADDRESS)
                val bodyIdx = c.getColumnIndex(Telephony.Sms.BODY)
                val dateIdx = c.getColumnIndex(Telephony.Sms.DATE)

                while (c.moveToNext()) {
                    val id = if (idIdx >= 0) c.getString(idIdx) else ""
                    val sender = if (addressIdx >= 0) c.getString(addressIdx) else ""
                    val body = if (bodyIdx >= 0) c.getString(bodyIdx) else ""
                    val date = if (dateIdx >= 0) c.getLong(dateIdx) else System.currentTimeMillis()

                    val parsed = SmsTransactionParser.parse(
                        body = body,
                        sender = sender,
                        timestampMillis = date,
                        smsId = id,
                        userCurrency = userCurrency,
                    )
                    if (parsed != null) {
                        results.add(parsed)
                    }
                }
            }
        } catch (e: Exception) {
            // Gracefully handle SecurityException or lack of permission
        }
        results
    }
}
