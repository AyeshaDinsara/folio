package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class SavingsGoal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val targetAmountCents: Long = 0L,
    val savedAmountCents: Long = 0L,
    val categoryIconName: String = "car",
    val isCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val progressPercent: Int
        get() {
            if (targetAmountCents <= 0L) return 0
            return ((savedAmountCents * 100.0) / targetAmountCents).toInt().coerceIn(0, 100)
        }

    val remainingCents: Long
        get() = (targetAmountCents - savedAmountCents).coerceAtLeast(0L)
}
