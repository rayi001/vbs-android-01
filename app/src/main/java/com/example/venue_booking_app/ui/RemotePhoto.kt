package com.example.venue_booking_app.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.example.venue_booking_app.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URI
import java.net.HttpURLConnection

internal fun apiMediaUrl(path: String): String {
    val uri = URI(BuildConfig.API_BASE_URL).resolve(path)
    require(uri.scheme in listOf("http", "https") && uri.userInfo == null && !uri.host.isNullOrBlank()) { "Invalid media URL." }
    return uri.toString()
}

@Composable
internal fun RemoteProfilePhoto(path: String?, fallback: @Composable () -> Unit) {
    val bitmap by produceState<android.graphics.Bitmap?>(null, path) {
        value = null
        if (!path.isNullOrBlank()) value = withContext(Dispatchers.IO) {
            try {
                val connection = java.net.URL(apiMediaUrl(path)).openConnection() as HttpURLConnection
                connection.connectTimeout = 10000; connection.readTimeout = 10000
                try {
                    val bytes = connection.inputStream.use { input ->
                        val output = java.io.ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            require(output.size() + count <= 10 * 1024 * 1024)
                            output.write(buffer, 0, count)
                        }
                        output.toByteArray()
                    }
                    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
                    options.inSampleSize = 1
                    while (maxOf(options.outWidth, options.outHeight) / options.inSampleSize > 256) options.inSampleSize *= 2
                    options.inJustDecodeBounds = false
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
                } finally { connection.disconnect() }
            } catch (e: Exception) { if (e is CancellationException) throw e; null }
        }
    }
    val photo = bitmap
    if (photo != null) Image(photo.asImageBitmap(), "Profile photo", Modifier.size(70.dp), contentScale = ContentScale.Crop)
    else fallback()
}
