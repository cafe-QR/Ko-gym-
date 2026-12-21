package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

data class WebsiteSyncResult(
    val success: Boolean,
    val statusCode: Int?,
    val message: String,
    val payloadJson: String
)

object WebsiteSyncClient {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    fun buildPayloadJson(
        profile: GymProfile,
        plans: List<MembershipPlan>,
        activeMembersCount: Int,
        totalMembersCount: Int,
        todayCheckInsCount: Int
    ): String {
        val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())

        val plansArray = JSONArray()
        plans.filter { it.active }.forEach { plan ->
            plansArray.put(
                JSONObject().apply {
                    put("name", plan.name)
                    put("price", plan.price)
                    put("currency", profile.currencySymbol)
                    put("durationDays", plan.durationDays)
                    put("description", plan.description)
                }
            )
        }

        val instagramUrl = profile.instagramHandle.trim().let { raw ->
            when {
                raw.isEmpty() -> ""
                raw.startsWith("http://") || raw.startsWith("https://") -> raw
                else -> "https://instagram.com/${raw.removePrefix("@")}"
            }
        }

        return JSONObject().apply {
            put("source", "KO_GYM_ANDROID")
            put("event", "gym.profile.updated")
            put("syncedAt", iso)
            put("gym", JSONObject().apply {
                put("name", profile.gymName)
                put("tagline", profile.tagline)
                put("phone", profile.phone)
                put("address", profile.address)
                put("city", profile.city)
                put("currencySymbol", profile.currencySymbol)
                put("websiteUrl", profile.websiteUrl)
                put("instagramHandle", profile.instagramHandle)
                put("instagramUrl", instagramUrl)
            })
            put("membershipPlans", plansArray)
            put("stats", JSONObject().apply {
                put("activeMembers", activeMembersCount)
                put("totalMembers", totalMembersCount)
                put("checkedInToday", todayCheckInsCount)
            })
        }.toString(2)
    }

    suspend fun pushToWebhook(
        profile: GymProfile,
        plans: List<MembershipPlan>,
        activeMembersCount: Int,
        totalMembersCount: Int,
        todayCheckInsCount: Int
    ): WebsiteSyncResult = withContext(Dispatchers.IO) {
        val payload = buildPayloadJson(
            profile = profile,
            plans = plans,
            activeMembersCount = activeMembersCount,
            totalMembersCount = totalMembersCount,
            todayCheckInsCount = todayCheckInsCount
        )
        val rawUrl = profile.webhookUrl.trim()
        if (rawUrl.isEmpty()) {
            return@withContext WebsiteSyncResult(
                success = false,
                statusCode = null,
                message = "Enter your HTTPS webhook URL in Connect Website first.",
                payloadJson = payload
            )
        }
        if (!rawUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext WebsiteSyncResult(
                success = false,
                statusCode = null,
                message = "Webhook URL must start with https:// for secure sync.",
                payloadJson = payload
            )
        }

        try {
            val requestBuilder = Request.Builder()
                .url(rawUrl)
                .post(payload.toRequestBody(jsonMediaType))
                .header("Content-Type", "application/json")
                .header("X-KoGym-Event", "gym.profile.updated")

            val secret = profile.webhookSecret.trim()
            if (secret.isNotEmpty()) {
                requestBuilder.header("Authorization", "Bearer $secret")
                requestBuilder.header("X-Webhook-Secret", secret)
            }

            client.newCall(requestBuilder.build()).execute().use { response ->
                val code = response.code
                val ok = response.isSuccessful
                val msg = if (ok) {
                    "Synced to website (HTTP $code)"
                } else {
                    "Webhook returned HTTP $code"
                }
                WebsiteSyncResult(
                    success = ok,
                    statusCode = code,
                    message = msg,
                    payloadJson = payload
                )
            }
        } catch (e: Exception) {
            WebsiteSyncResult(
                success = false,
                statusCode = null,
                message = "Sync failed: ${e.localizedMessage ?: "Network error"}",
                payloadJson = payload
            )
        }
    }
}
