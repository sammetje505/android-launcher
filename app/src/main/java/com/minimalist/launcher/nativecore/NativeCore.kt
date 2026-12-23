package com.minimalist.launcher.nativecore

import android.util.Log

/**
 * JNI bridge to the Rust `launcher-core` library.
 * Every method has a safe Kotlin fallback so the launcher still runs if the native
 * library cannot be loaded on an unusual ABI/device.
 */
object NativeCore {

    private const val TAG = "NativeCore"

    val isAvailable: Boolean = runCatching {
        System.loadLibrary("launcher_core")
        true
    }.onFailure { Log.w(TAG, "Rust native core unavailable, using Kotlin fallback", it) }
        .getOrDefault(false)

    @JvmStatic
    private external fun nativeMonochromePixels(pixels: IntArray): IntArray

    @JvmStatic
    private external fun nativeSearchIndices(
        query: String,
        items: Array<String>,
        limit: Int
    ): IntArray

    @JvmStatic
    private external fun nativeSortIndicesByLabel(labels: Array<String>): IntArray

    fun monochromePixels(pixels: IntArray): IntArray {
        if (isAvailable) {
            runCatching { return nativeMonochromePixels(pixels) }
        }
        return fallbackMonochromePixels(pixels)
    }

    fun searchIndices(query: String, items: List<String>, limit: Int): List<Int> {
        if (items.isEmpty() || limit <= 0) return emptyList()
        if (isAvailable) {
            runCatching {
                return nativeSearchIndices(query, items.toTypedArray(), limit).toList()
            }
        }
        return fallbackSearchIndices(query, items, limit)
    }

    fun sortIndicesByLabel(labels: List<String>): List<Int> {
        if (labels.isEmpty()) return emptyList()
        if (isAvailable) {
            runCatching {
                return nativeSortIndicesByLabel(labels.toTypedArray()).toList()
            }
        }
        return labels.indices.sortedWith(
            compareBy<Int> { labels[it].lowercase() }.thenBy { it }
        )
    }

    private fun fallbackMonochromePixels(pixels: IntArray): IntArray {
        val out = IntArray(pixels.size)
        for (i in pixels.indices) {
            val p = pixels[i]
            val a = (p ushr 24) and 0xff
            if (a == 0) {
                out[i] = 0
                continue
            }
            val r = ((p ushr 16) and 0xff).toFloat()
            val g = ((p ushr 8) and 0xff).toFloat()
            val b = (p and 0xff).toFloat()
            val gray = 0.213f * r + 0.715f * g + 0.072f * b
            val v = (1.6f * gray - 77f).coerceIn(0f, 255f).toInt()
            out[i] = (a shl 24) or (v shl 16) or (v shl 8) or v
        }
        return out
    }

    private fun isSubsequence(query: String, text: String): Boolean {
        var qi = 0
        for (c in text) {
            if (qi < query.length && c == query[qi]) qi++
        }
        return qi == query.length
    }

    private fun fallbackSearchIndices(query: String, items: List<String>, limit: Int): List<Int> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        val scored = mutableListOf<Pair<Int, Int>>()
        items.forEachIndexed { idx, item ->
            val s = item.lowercase()
            val score = when {
                s == q -> 1000
                s.startsWith(q) -> 700 - (s.length - q.length).coerceAtMost(200)
                else -> {
                    val pos = s.indexOf(q)
                    if (pos >= 0) 400 - pos.coerceAtMost(150)
                    else if (isSubsequence(q, s)) 120
                    else return@forEachIndexed
                }
            }
            scored.add(score to idx)
        }
        return scored.sortedWith(
            compareByDescending<Pair<Int, Int>> { it.first }.thenBy { it.second }
        ).take(limit).map { it.second }
    }
}
