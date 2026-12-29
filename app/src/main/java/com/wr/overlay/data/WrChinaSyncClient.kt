package com.wr.overlay.data

import android.content.Context
import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

class WrChinaSyncClient(private val context: Context) {

    private val cacheFile = File(context.filesDir, "wrchina_snapshot.json")
    private val mainHandler = Handler(Looper.getMainLooper())

    fun fetchAsync(snapshotUrl: String, onResult: (JSONObject?) -> Unit) {
        Thread {
            val result = fetchAndCache(snapshotUrl)
            mainHandler.post { onResult(result) }
        }.start()
    }

    fun fetchAndCache(snapshotUrl: String): JSONObject? {
        return try {
            val conn = (URL(snapshotUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 8000
                requestMethod = "GET"
            }
            if (conn.responseCode in 200..299) {
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                cacheFile.writeText(body)
                json
            } else {
                loadCached()
            }
        } catch (_: Exception) {
            loadCached()
        }
    }

    fun loadCached(): JSONObject? {
        if (!cacheFile.exists()) return null
        return try {
            JSONObject(cacheFile.readText())
        } catch (_: Exception) {
            null
        }
    }
}
