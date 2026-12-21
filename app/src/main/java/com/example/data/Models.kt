package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.ceil

const val ONE_DAY_MILLIS = 86_400_000L

@Keep
@IgnoreExtraProperties
data class GymProfile(
    @DocumentId val id: String = "main",
    val gymName: String = "KO-GYM~",
    val tagline: String = "Train Smart. Grow Strong.",
    val phone: String = "",
    val address: String = "",
    val city: String = "",
    val currencySymbol: String = "$",
    val instagramHandle: String = "",
    val websiteUrl: String = "",
    val webhookUrl: String = "",
    val webhookSecret: String = "",
    val lastWebsiteSyncAt: Long? = null,
    val lastSyncStatus: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MembershipPlan(
    @DocumentId val id: String = "",
    val name: String = "",
    val price: Double = 0.0,
    val durationDays: Int = 30,
    val description: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Member(
    @DocumentId val id: String = "",
    val fullName: String = "",
    val phone: String = "",
    val email: String = "",
    val planId: String = "",
    val planName: String = "",
    val startDateMillis: Long = 0L,
    val expiryDateMillis: Long = 0L,
    val amountPaid: Double = 0.0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun daysRemaining(nowMillis: Long = System.currentTimeMillis()): Int {
        if (expiryDateMillis <= 0L) return -1
        val diff = expiryDateMillis - nowMillis
        return ceil(diff.toDouble() / ONE_DAY_MILLIS.toDouble()).toInt()
    }

    fun status(nowMillis: Long = System.currentTimeMillis()): MemberStatus {
        val days = daysRemaining(nowMillis)
        return when {
            days < 0 -> MemberStatus.EXPIRED
            days <= 7 -> MemberStatus.EXPIRING_SOON
            else -> MemberStatus.ACTIVE
        }
    }

    fun durationProgress(nowMillis: Long = System.currentTimeMillis()): Float {
        val total = (expiryDateMillis - startDateMillis).coerceAtLeast(ONE_DAY_MILLIS)
        val remaining = (expiryDateMillis - nowMillis).coerceIn(0L, total)
        return (remaining.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    }
}

enum class MemberStatus(val label: String) {
    ACTIVE("Active"),
    EXPIRING_SOON("Expiring Soon"),
    EXPIRED("Expired")
}

enum class MemberFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    EXPIRING_SOON("Expiring"),
    EXPIRED("Expired")
}

enum class PaymentMethod(val label: String) {
    CASH("Cash"),
    CARD("Card"),
    UPI("UPI"),
    TRANSFER("Transfer"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CASH
    }
}

@Keep
@IgnoreExtraProperties
data class Payment(
    @DocumentId val id: String = "",
    val memberId: String = "",
    val memberName: String = "",
    val planName: String = "",
    val amount: Double = 0.0,
    val method: String = PaymentMethod.CASH.name,
    val note: String = "",
    val paidAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun methodEnum(): PaymentMethod = PaymentMethod.fromRaw(method)
}

enum class ExpenseCategory(val label: String) {
    RENT("Rent"),
    SALARIES("Salaries"),
    EQUIPMENT("Equipment"),
    UTILITIES("Utilities"),
    MAINTENANCE("Maintenance"),
    MARKETING("Marketing"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String?): ExpenseCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OTHER
    }
}

@Keep
@IgnoreExtraProperties
data class Expense(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = ExpenseCategory.OTHER.name,
    val amount: Double = 0.0,
    val incurredAtMillis: Long = 0L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): ExpenseCategory = ExpenseCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class Attendance(
    @DocumentId val id: String = "",
    val memberId: String = "",
    val memberName: String = "",
    val dateKey: String = "",
    val checkedInAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class ReportRange(val label: String, val days: Long?) {
    WEEK("7 Days", 7L),
    MONTH("30 Days", 30L),
    ALL("All Time", null)
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

object Formatters {
    private val currencyFormat = DecimalFormat("#,##0.##")
    private val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    private val shortDateFormat = SimpleDateFormat("dd MMM", Locale.getDefault())
    private val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
    private val dateTimeFormat = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
    private val dateKeyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun money(amount: Double, symbol: String): String {
        val sign = if (amount < 0) "-" else ""
        return "$sign$symbol${currencyFormat.format(kotlin.math.abs(amount))}"
    }

    fun compactMoney(amount: Double, symbol: String): String {
        val abs = kotlin.math.abs(amount)
        val sign = if (amount < 0) "-" else ""
        return when {
            abs >= 1_000_000 -> "${sign}${symbol}${DecimalFormat("0.#").format(abs / 1_000_000)}M"
            abs >= 10_000 -> "${sign}${symbol}${DecimalFormat("0.#").format(abs / 1_000)}k"
            else -> money(amount, symbol)
        }
    }

    fun date(millis: Long): String = if (millis <= 0L) "—" else dateFormat.format(Date(millis))
    fun shortDate(millis: Long): String = if (millis <= 0L) "—" else shortDateFormat.format(Date(millis))
    fun time(millis: Long): String = if (millis <= 0L) "—" else timeFormat.format(Date(millis))
    fun dateTime(millis: Long): String = if (millis <= 0L) "—" else dateTimeFormat.format(Date(millis))
    fun todayKey(nowMillis: Long = System.currentTimeMillis()): String = dateKeyFormat.format(Date(nowMillis))
    fun dateKeyFor(millis: Long): String = dateKeyFormat.format(Date(millis))

    fun daysAgoLabel(millis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val days = TimeUnit.MILLISECONDS.toDays((nowMillis - millis).coerceAtLeast(0L))
        return when {
            days == 0L -> "Today"
            days == 1L -> "Yesterday"
            else -> "$days d ago"
        }
    }

    fun initials(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return when {
            parts.isEmpty() -> "G"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "${parts[0].first()}${parts.last().first()}".uppercase()
        }
    }
}
