package com.ishtahsoft.groovelab.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/** YouTube's public thumbnail for a video (i.ytimg.com), kept in memory while the app runs. */
object YtThumbs {
    private val cache = HashMap<String, Bitmap?>()

    suspend fun load(id: String): Bitmap? {
        synchronized(cache) { if (cache.containsKey(id)) return cache[id] }
        val bmp = withContext(Dispatchers.IO) {
            runCatching {
                val c = URL("https://i.ytimg.com/vi/$id/mqdefault.jpg").openConnection() as HttpURLConnection
                c.connectTimeout = 8000; c.readTimeout = 8000
                c.inputStream.use { BitmapFactory.decodeStream(it) }.also { c.disconnect() }
            }.getOrNull()
        }
        synchronized(cache) { cache[id] = bmp }
        return bmp
    }
}
