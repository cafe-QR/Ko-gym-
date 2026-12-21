package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Locale

data class CsvMemberRow(
    val rowNumber: Int,
    val fullName: String,
    val phone: String = "",
    val email: String = "",
    val planName: String = "Monthly",
    val startDateMillis: Long = System.currentTimeMillis(),
    val expiryDateMillis: Long = System.currentTimeMillis() + 30 * ONE_DAY_MILLIS,
    val amountPaid: Double = 0.0,
    val notes: String = "",
    val error: String? = null
)

data class CsvImportPreview(
    val fileName: String,
    val rows: List<CsvMemberRow>
) {
    val validCount: Int get() = rows.count { it.error == null && it.fullName.isNotBlank() }
    val skippedCount: Int get() = rows.size - validCount
}

object CsvHelper {

    private val dateFormats = listOf(
        "yyyy-MM-dd",
        "dd/MM/yyyy",
        "MM/dd/yyyy",
        "dd-MM-yyyy",
        "dd MMM yyyy",
        "d/M/yyyy",
        "M/d/yyyy"
    ).map { pattern ->
        SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }
    }

    suspend fun parseMembersFromUri(context: Context, uri: Uri, displayName: String): CsvImportPreview =
        withContext(Dispatchers.IO) {
            val content = context.contentResolver.openInputStream(uri)?.use { stream ->
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
            } ?: throw IllegalStateException("Could not open the selected file.")
            parseMembersFromCsvText(content, displayName)
        }

    fun parseMembersFromCsvText(csvText: String, fileName: String = "members.csv"): CsvImportPreview {
        val cleaned = csvText.removePrefix("\uFEFF")
        val lines = cleaned.lineSequence()
            .map { it.trimEnd('\r') }
            .filter { it.isNotBlank() }
            .toList()
        if (lines.isEmpty()) {
            return CsvImportPreview(fileName = fileName, rows = emptyList())
        }

        val firstRow = splitCsvLine(lines.first())
        val normalizedHeaders = firstRow.map { it.trim().lowercase().replace(Regex("[^a-z0-9]"), "") }

        val hasHeader = normalizedHeaders.any {
            it in setOf("name", "fullname", "membername", "member", "phone", "mobile", "contact", "email", "plan")
        }

        val dataLines = if (hasHeader) lines.drop(1) else lines
        val nameIdx = if (hasHeader) findColumn(normalizedHeaders, "fullname", "membername", "name", "member") else 0
        val phoneIdx = if (hasHeader) findColumn(normalizedHeaders, "phone", "mobile", "contact", "phonenumber", "whatsapp") else 1
        val emailIdx = if (hasHeader) findColumn(normalizedHeaders, "email", "mail", "emailaddress") else 2
        val planIdx = if (hasHeader) findColumn(normalizedHeaders, "plan", "planname", "membership", "membershipplan", "package") else 3
        val startIdx = if (hasHeader) findColumn(normalizedHeaders, "startdate", "joindate", "joined", "fromdate", "start") else 4
        val expiryIdx = if (hasHeader) findColumn(normalizedHeaders, "expirydate", "expiry", "enddate", "validuntil", "expires", "duedate") else 5
        val amountIdx = if (hasHeader) findColumn(normalizedHeaders, "amountpaid", "amount", "fee", "price", "paid", "total") else 6
        val notesIdx = if (hasHeader) findColumn(normalizedHeaders, "notes", "note", "remarks", "comment") else 7

        val now = System.currentTimeMillis()
        val parsed = dataLines.mapIndexed { idx, line ->
            val cols = splitCsvLine(line)
            val fullName = cols.getOrNull(nameIdx)?.trim().orEmpty()
            val phone = cols.getOrNull(phoneIdx)?.trim().orEmpty()
            val email = cols.getOrNull(emailIdx)?.trim().orEmpty()
            val plan = cols.getOrNull(planIdx)?.trim().orEmpty().ifEmpty { "Monthly" }
            val startRaw = cols.getOrNull(startIdx)?.trim().orEmpty()
            val expiryRaw = cols.getOrNull(expiryIdx)?.trim().orEmpty()
            val amountRaw = cols.getOrNull(amountIdx)?.trim().orEmpty()
            val notes = cols.getOrNull(notesIdx)?.trim().orEmpty()

            val startMillis = parseDateMillis(startRaw) ?: now
            val expiryMillis = parseDateMillis(expiryRaw) ?: (startMillis + 30 * ONE_DAY_MILLIS)
            val amount = amountRaw.replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: 0.0

            val error = when {
                fullName.isBlank() -> "Missing member name"
                else -> null
            }

            CsvMemberRow(
                rowNumber = idx + if (hasHeader) 2 else 1,
                fullName = fullName,
                phone = phone,
                email = email,
                planName = plan,
                startDateMillis = startMillis,
                expiryDateMillis = expiryMillis,
                amountPaid = amount,
                notes = notes,
                error = error
            )
        }
        return CsvImportPreview(fileName = fileName, rows = parsed)
    }

    private fun findColumn(headers: List<String>, vararg aliases: String): Int {
        for (alias in aliases) {
            val idx = headers.indexOfFirst { it == alias || it.contains(alias) }
            if (idx >= 0) return idx
        }
        return -1
    }

    private fun List<String>.getOrNull(index: Int): String? =
        if (index in indices) this[index] else null

    private fun parseDateMillis(raw: String): Long? {
        if (raw.isBlank()) return null
        val epoch = raw.toLongOrNull()
        if (epoch != null && epoch > 1_000_000_000L) {
            return if (epoch < 10_000_000_000L) epoch * 1000L else epoch
        }
        for (fmt in dateFormats) {
            try {
                val parsed = synchronized(fmt) { fmt.parse(raw) }
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
                // try next format
            }
        }
        return null
    }

    private fun splitCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                c == ',' && !inQuotes -> {
                    result.add(current.toString())
                    current.clear()
                }
                else -> current.append(c)
            }
            i++
        }
        result.add(current.toString())
        return result
    }

    private fun csvEscape(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\n")) {
            "\"$escaped\""
        } else {
            escaped
        }
    }

    fun sampleTemplateCsv(): String = buildString {
        appendLine("Full Name,Phone,Email,Plan,Join Date,Expiry Date,Amount Paid,Notes")
        appendLine("Alex Rivera,+15551234567,alex@example.com,Monthly,2026-12-01,2026-12-31,49,Morning batch")
        appendLine("Priya Nair,+15559876543,priya@example.com,Quarterly,2026-11-15,2027-02-13,129,Prefers strength zone")
    }

    fun exportMembersCsv(members: List<Member>): String = buildString {
        appendLine("Full Name,Phone,Email,Plan,Status,Start Date,Expiry Date,Amount Paid,Notes")
        val now = System.currentTimeMillis()
        members.forEach { m ->
            appendLine(
                listOf(
                    m.fullName,
                    m.phone,
                    m.email,
                    m.planName,
                    m.status(now).label,
                    Formatters.dateKeyFor(m.startDateMillis),
                    Formatters.dateKeyFor(m.expiryDateMillis),
                    m.amountPaid.toString(),
                    m.notes
                ).joinToString(",") { csvEscape(it) }
            )
        }
    }

    fun exportFinanceReportCsv(
        payments: List<Payment>,
        expenses: List<Expense>,
        currencySymbol: String
    ): String = buildString {
        appendLine("Type,Title / Member,Category / Plan,Method,Amount ($currencySymbol),Date,Notes")
        payments.forEach { p ->
            appendLine(
                listOf(
                    "SALE",
                    p.memberName,
                    p.planName,
                    p.methodEnum().label,
                    p.amount.toString(),
                    Formatters.dateKeyFor(p.paidAtMillis),
                    p.note
                ).joinToString(",") { csvEscape(it) }
            )
        }
        expenses.forEach { e ->
            appendLine(
                listOf(
                    "EXPENSE",
                    e.title,
                    e.categoryEnum().label,
                    "-",
                    "-${e.amount}",
                    Formatters.dateKeyFor(e.incurredAtMillis),
                    e.notes
                ).joinToString(",") { csvEscape(it) }
            )
        }
    }

    suspend fun writeCsvToUri(context: Context, uri: Uri, content: String): Unit =
        withContext(Dispatchers.IO) {
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(content.toByteArray(Charsets.UTF_8))
                stream.flush()
            } ?: throw IllegalStateException("Could not write to destination file.")
        }
}
