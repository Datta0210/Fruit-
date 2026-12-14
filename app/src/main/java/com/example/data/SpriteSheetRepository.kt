package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

data class LoadedSheet(
    val imageBitmap: ImageBitmap,
    val pixelWidth: Int,
    val pixelHeight: Int
) {
    val scaleX: Float get() = pixelWidth / BlendyCatalog.SHEET_SIZE
    val scaleY: Float get() = pixelHeight / BlendyCatalog.SHEET_SIZE
}

class SpriteSheetRepository(context: Context) {
    private val appContext = context.applicationContext

    private val client: OkHttpClient by lazy {
        val cacheDir = File(appContext.cacheDir, "blendy_sprite_sheets")
        OkHttpClient.Builder()
            .cache(Cache(cacheDir, 48L * 1024L * 1024L))
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    suspend fun loadSheet(flavour: FlavourSpec): Result<LoadedSheet> = withContext(Dispatchers.IO) {
        // Attempt primary images.higgs.ai WebP proxy with a fast retry on transient hiccups
        repeat(2) { attempt ->
            val primary = fetchAndDecode(flavour.proxiedSheetUrl)
            if (primary.isSuccess) return@withContext primary
            if (attempt == 0) delay(500L)
        }
        // Fallback to direct CloudFront PNG sheet if proxy is unreachable
        fetchAndDecode(flavour.originalSheetUrl)
    }

    private fun fetchAndDecode(url: String): Result<LoadedSheet> = runCatching {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "image/webp,image/png,image/*;q=0.8")
            .build()

        val bytes = client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code} loading $url")
            }
            response.body?.bytes() ?: throw IOException("Empty response body for $url")
        }

        val bitmap = decodeSafely(bytes)
            ?: throw IOException("Unable to decode image bytes for $url")

        LoadedSheet(
            imageBitmap = bitmap.asImageBitmap(),
            pixelWidth = bitmap.width,
            pixelHeight = bitmap.height
        )
    }

    private fun decodeSafely(bytes: ByteArray): Bitmap? {
        val lowMemoryDevice = Runtime.getRuntime().maxMemory() < 256L * 1024L * 1024L
        val preferredSampleSize = if (lowMemoryDevice) 2 else 1

        return try {
            BitmapFactory.decodeByteArray(
                bytes,
                0,
                bytes.size,
                BitmapFactory.Options().apply {
                    inScaled = false
                    inSampleSize = preferredSampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
            )
        } catch (_: OutOfMemoryError) {
            BitmapFactory.decodeByteArray(
                bytes,
                0,
                bytes.size,
                BitmapFactory.Options().apply {
                    inScaled = false
                    inSampleSize = 2
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
            )
        }
    }
}
