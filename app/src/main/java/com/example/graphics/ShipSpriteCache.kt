package com.example.graphics

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

object ShipSpriteCache {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _shipBitmap = MutableStateFlow<ImageBitmap?>(null)
    val shipBitmap: StateFlow<ImageBitmap?> = _shipBitmap.asStateFlow()

    @Volatile
    private var started = false

    fun ensureLoaded(context: Context) {
        if (started) return
        started = true
        val appContext = context.applicationContext
        scope.launch {
            val extracted = extractShipBitmap(appContext)
            if (extracted != null) {
                _shipBitmap.value = extracted.asImageBitmap()
            }
        }
    }

    private fun extractShipBitmap(context: Context): Bitmap? {
        return try {
            val opts = BitmapFactory.Options().apply {
                inMutable = true
                inScaled = false
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = BitmapFactory.decodeResource(context.resources, R.drawable.player_ship_cropped, opts)
                ?: return null
            val bmp = if (raw.isMutable) raw else raw.copy(Bitmap.Config.ARGB_8888, true)
            val w = bmp.width
            val h = bmp.height
            val total = w * h
            val pixels = IntArray(total)
            bmp.getPixels(pixels, 0, w, 0, 0, w, h)

            fun isSpaceBg(px: Int): Boolean {
                val r = (px ushr 16) and 0xFF
                val g = (px ushr 8) and 0xFF
                val b = px and 0xFF
                val lum = 0.299 * r + 0.587 * g + 0.114 * b
                return lum < 55.0 && g < 65 && r < 48
            }

            val visited = BooleanArray(total)
            val queue = IntArray(total)
            var head = 0
            var tail = 0

            fun enqueue(x: Int, y: Int) {
                val idx = y * w + x
                if (!visited[idx] && isSpaceBg(pixels[idx])) {
                    visited[idx] = true
                    queue[tail++] = idx
                }
            }

            for (x in 0 until w) {
                enqueue(x, 0)
                enqueue(x, h - 1)
            }
            for (y in 0 until h) {
                enqueue(0, y)
                enqueue(w - 1, y)
            }

            while (head < tail) {
                val idx = queue[head++]
                val x = idx % w
                val y = idx / w
                if (x > 0) enqueue(x - 1, y)
                if (x + 1 < w) enqueue(x + 1, y)
                if (y > 0) enqueue(x, y - 1)
                if (y + 1 < h) enqueue(x, y + 1)
            }

            val shipMask = BooleanArray(total)
            val compVisited = BooleanArray(total)
            val compQueue = IntArray(total)
            val minCompSize = 200

            for (i in 0 until total) {
                if (visited[i] || compVisited[i]) continue
                var cHead = 0
                var cTail = 0
                compVisited[i] = true
                compQueue[cTail++] = i
                while (cHead < cTail) {
                    val cur = compQueue[cHead++]
                    val cx = cur % w
                    val cy = cur / w
                    if (cx > 0) {
                        val n = cur - 1
                        if (!visited[n] && !compVisited[n]) {
                            compVisited[n] = true
                            compQueue[cTail++] = n
                        }
                    }
                    if (cx + 1 < w) {
                        val n = cur + 1
                        if (!visited[n] && !compVisited[n]) {
                            compVisited[n] = true
                            compQueue[cTail++] = n
                        }
                    }
                    if (cy > 0) {
                        val n = cur - w
                        if (!visited[n] && !compVisited[n]) {
                            compVisited[n] = true
                            compQueue[cTail++] = n
                        }
                    }
                    if (cy + 1 < h) {
                        val n = cur + w
                        if (!visited[n] && !compVisited[n]) {
                            compVisited[n] = true
                            compQueue[cTail++] = n
                        }
                    }
                }
                if (cTail > minCompSize) {
                    for (k in 0 until cTail) {
                        shipMask[compQueue[k]] = true
                    }
                }
            }

            for (y in 0 until h) {
                for (x in 0 until w) {
                    val idx = y * w + x
                    if (!shipMask[idx]) {
                        pixels[idx] = 0x00000000
                        continue
                    }
                    val px = pixels[idx]
                    var a = (px ushr 24) and 0xFF
                    val r = (px ushr 16) and 0xFF
                    val g = (px ushr 8) and 0xFF
                    val touchesVoid = (x > 0 && !shipMask[idx - 1]) ||
                        (x + 1 < w && !shipMask[idx + 1]) ||
                        (y > 0 && !shipMask[idx - w]) ||
                        (y + 1 < h && !shipMask[idx + w])
                    if (touchesVoid && r < 55 && g < 85) {
                        a = 110
                    }
                    if (x < 28) {
                        val fade = (x / 28f).coerceIn(0f, 1f)
                        a = (a * fade).toInt()
                    }
                    pixels[idx] = (a shl 24) or (px and 0x00FFFFFF)
                }
            }

            bmp.setPixels(pixels, 0, w, 0, 0, w, h)
            bmp
        } catch (_: Exception) {
            null
        }
    }
}
