package com.example.domain.spam

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class SenderReputationResult(
    val flaggedAsSpam: Boolean,
    val label: String?
)

/**
 * Strictly opt-in online sender reputation lookup.
 * Privacy guarantee: Never transmits SMS message body or unhashed user data.
 * Only sends a one-way SHA-256 hash of the sender address over HTTPS when explicitly enabled.
 */
object OptionalSenderIntelligenceClient {

    suspend fun lookupSenderHash(
        sender: String,
        endpointUrl: String
    ): SenderReputationResult? = withContext(Dispatchers.IO) {
        if (!endpointUrl.startsWith("https://", ignoreCase = true)) return@withContext null
        val senderHash = sha256(sender.trim().lowercase())
        var connection: HttpURLConnection? = null
        try {
            val separator = if (endpointUrl.contains("?")) "&" else "?"
            val url = URL("${endpointUrl}${separator}senderHash=$senderHash")
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 2500
                readTimeout = 2500
                setRequestProperty("Accept", "application/json")
            }
            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                val payload = connection.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(payload)
                val isSpam = json.optBoolean("isSpam", false)
                val label = json.optString("label", "").takeIf { it.isNotBlank() }
                SenderReputationResult(isSpam, label)
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
