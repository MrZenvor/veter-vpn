package com.veter.vpn

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class IpInfo(val ip: String, val country: String, val city: String, val code: String)

object Net {
    suspend fun fetchIpInfo(): IpInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val conn = URL("https://ipwho.is/").openConnection() as HttpURLConnection
            conn.connectTimeout = 7000
            conn.readTimeout = 7000
            conn.setRequestProperty("User-Agent", "VeterVPN/1.0")
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val j = JSONObject(text)
            if (!j.optBoolean("success", true)) return@runCatching null
            IpInfo(
                ip = j.optString("ip"),
                country = j.optString("country"),
                city = j.optString("city"),
                code = j.optString("country_code")
            )
        }.getOrNull()
    }

    fun flag(code: String): String {
        if (code.length != 2) return ""
        val a = code.uppercase()
        return String(Character.toChars(0x1F1E6 + (a[0] - 'A'))) +
            String(Character.toChars(0x1F1E6 + (a[1] - 'A')))
    }
}
