package com.benson.colortool.data.local

import android.content.Context
import com.benson.colortool.data.model.OnlineColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 在线色卡数据仓库
 * 从 colortell.com 拉取 DULUX / PANTONE 全部色号并解析。
 * 首次拉取后缓存到本地文件，之后秒开离线可用；刷新可强制重新拉取。
 */
class ColorLibraryRepository(private val context: Context) {

    companion object {
        private const val CACHE_FILE = "color_library_cache.txt"
        private const val CONNECT_TIMEOUT = 15000
        private const val READ_TIMEOUT = 30000
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36"

        /** 数据源：品牌、系列、URL */
        private val SOURCES = listOf(
            Source("DULUX", "CP5调色系统", "https://www.colortell.com/colorbook/?callbook=a6"),
            Source("DULUX", "哑光系列", "https://www.colortell.com/colorbook/?callbook=a7"),
            Source("PANTONE", "TPG", "https://www.colortell.com/colorbook/?callbook=a3"),
            Source("PANTONE", "TPX", "https://www.colortell.com/colorbook/?callbook=a4"),
            Source("PANTONE", "XG", "https://www.colortell.com/colorbook/?callbook=i"),
            Source("立邦", "标准色", "https://www.colortell.com/colorbook/?callbook=a9"),
            Source("RGB", "常用RGB", "https://www.colortell.com/colorbook/?callbook=w")
        )

        private data class Source(val brand: String, val series: String, val url: String)
    }

    private val cacheFile: File get() = File(context.filesDir, CACHE_FILE)

    /** 数据源指纹：当品牌/系列清单变化时，旧缓存失效需重新拉取 */
    private val sourcesFingerprint: String
        get() = SOURCES.joinToString("|") { "${it.brand}/${it.series}" }

    /** 当前是否正在拉取中（防重入） */
    private val fetching = AtomicBoolean(false)

    /**
     * 获取全部色卡颜色。
     * @param forceRefresh true 时忽略缓存强制重新拉取；false 时优先读缓存
     * @return 全部颜色列表（失败时返回空列表）
     */
    suspend fun fetchAll(forceRefresh: Boolean = false): List<OnlineColor> {
        // 不强制刷新时，优先读缓存
        if (!forceRefresh) {
            loadCache()?.let { return it }
        }

        // 防止并发重复拉取
        if (!fetching.compareAndSet(false, true)) {
            // 有人在拉，稍等后读缓存
            delay(500)
            loadCache()?.let { return it }
            return emptyList()
        }

        try {
            val result = withContext(Dispatchers.IO) {
                val all = linkedMapOf<String, OnlineColor>()
                for (source in SOURCES) {
                    try {
                        val html = fetchHtml(source.url)
                        parseHtml(html, source.brand, source.series, all)
                    } catch (e: Exception) {
                        // 单个源失败不阻塞整体
                        android.util.Log.w("ColorLibrary", "拉取 ${source.url} 失败: ${e.message}")
                    }
                }
                all.values.toList()
            }
            saveCache(result)
            return result
        } finally {
            fetching.set(false)
        }
    }

    /** 清除本地缓存 */
    fun clearCache() {
        try {
            if (cacheFile.exists()) cacheFile.delete()
        } catch (_: Exception) {
        }
    }

    private suspend fun delay(ms: Long) {
        kotlinx.coroutines.delay(ms)
    }

    private fun fetchHtml(urlStr: String): String {
        val connection = URL(urlStr).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.setRequestProperty("User-Agent", USER_AGENT)
            connection.setRequestProperty("Accept", "text/html,application/xhtml+xml")
            connection.connectTimeout = CONNECT_TIMEOUT
            connection.readTimeout = READ_TIMEOUT
            connection.instanceFollowRedirects = true
            val code = connection.responseCode
            if (code != 200) {
                throw RuntimeException("HTTP $code")
            }
            return connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    /**
     * 解析 colortell 页面 HTML。
     * 每行格式: show('book','色号','#HEX','uid','品牌')
     */
    private fun parseHtml(
        html: String,
        brand: String,
        series: String,
        out: MutableMap<String, OnlineColor>
    ) {
        // 兼容单引号与可能的大小写变化
        val regex = Regex(
            """show\('[^']*' ?,'([^']+)' ?,'#([0-9A-Fa-f]{6})' ?,'(\d+)' ?,'[^']*'\)"""
        )
        for (match in regex.findAll(html)) {
            val code = match.groupValues[1].trim()
            val hex = match.groupValues[2].uppercase()
            val uid = match.groupValues[3]
            if (code.isEmpty() || hex.length != 6) continue
            // 以 uid 去重
            val key = uid
            if (!out.containsKey(key)) {
                out[key] = OnlineColor(brand, series, code, hex, uid)
            }
        }
    }

    /** 从本地缓存读取（校验数据源指纹，不一致视为无效） */
    private fun loadCache(): List<OnlineColor>? {
        try {
            if (!cacheFile.exists()) return null
            val lines = cacheFile.readLines()
            if (lines.size < 2) return null
            // 第一行是指纹
            if (lines[0].trim() != sourcesFingerprint) return null
            val list = lines.drop(1).mapNotNull { line ->
                val parts = line.split('|')
                if (parts.size == 5) {
                    OnlineColor(parts[0], parts[1], parts[2], parts[3], parts[4])
                } else null
            }
            return list.takeIf { it.isNotEmpty() }
        } catch (_: Exception) {
            return null
        }
    }

    /** 保存到本地缓存（第一行写入数据源指纹） */
    private fun saveCache(colors: List<OnlineColor>) {
        try {
            val sb = StringBuilder()
            sb.append(sourcesFingerprint).append('\n')
            colors.forEach { c ->
                sb.append(c.brand).append('|').append(c.series).append('|')
                    .append(c.code).append('|').append(c.hex).append('|').append(c.uid).append('\n')
            }
            cacheFile.writeText(sb.toString())
        } catch (_: Exception) {
        }
    }
}
