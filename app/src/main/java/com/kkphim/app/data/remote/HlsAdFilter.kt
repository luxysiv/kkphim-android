package com.kkphim.app.data.remote

import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody

/**
 * Xử lý quảng cáo trong playlist HLS của KKPhim.
 *
 * Qua kiểm tra thực tế, nhà cung cấp chèn 2 kiểu quảng cáo khác nhau:
 *
 *  1. Quảng cáo video thuần: các segment dùng đường dẫn tuyệt đối
 *     `/v9/<hash>/segment_0001.ts`... Không chứa nội dung phim -> xoá segment.
 *
 *  2. Banner chữ quảng cáo ("Bộ phim này do i999.ai tài trợ..."): nằm trong
 *     các segment `convertv9/xxxx.ts`. Các segment này VẪN LÀ PHIM (phía dưới
 *     vẫn có phụ đề thoại), chỉ bị phủ dòng chữ ở phía trên. Vì vậy KHÔNG xoá
 *     segment; thay vào đó ghi lại khoảng thời gian xuất hiện banner để UI che
 *     đúng vùng chữ khi phát.
 */
object HlsAdFilter {

    /**
     * Các khoảng thời gian (mili giây, theo timeline của phim) có banner chữ
     * quảng cáo. UI đọc giá trị này để che vùng chữ mà vẫn giữ nguyên nội dung.
     */
    @Volatile
    var bannerRangesMs: List<LongRange> = emptyList()
        private set

    fun clear() {
        bannerRangesMs = emptyList()
    }

    fun filter(playlist: String): String {
        val lines = playlist.split("\n").map { it.trimEnd('\r') }

        if (lines.none { it.trim().startsWith("#EXTM3U") }) return playlist

        // Playlist gốc (master) chứa nhiều biến thể chất lượng -> giữ nguyên.
        if (lines.any { it.trim().startsWith("#EXT-X-STREAM-INF") }) return playlist

        bannerRangesMs = emptyList()

        // Bỏ quảng cáo video thuần: segment dùng đường dẫn tuyệt đối (/v9/...).
        // Giữ lại các segment convertv9/... vì chúng vẫn chứa nội dung phim.
        val kept = ArrayList<String>(lines.size)
        var removed = 0
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isNotEmpty() && !trimmed.startsWith("#") && trimmed.startsWith("/")) {
                removed++
                continue
            }
            kept.add(line)
        }

        bannerRangesMs = computeBannerRanges(kept)

        return if (removed == 0) playlist else kept.joinToString("\n")
    }

    private fun computeBannerRanges(lines: List<String>): List<LongRange> {
        val ranges = ArrayList<LongRange>()
        var timeMs = 0L
        var durationMs = 0L

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.startsWith("#EXTINF:")) {
                durationMs = parseDurationMs(trimmed)
            } else if (trimmed.isNotEmpty() && !trimmed.startsWith("#")) {
                if (trimmed.contains("convert", ignoreCase = true)) {
                    // Nới rộng 1,2 giây mỗi bên để bù sai lệch timeline/discontinuity.
                    val start = (timeMs - 1_200L).coerceAtLeast(0L)
                    val end = timeMs + durationMs + 1_200L
                    ranges.add(start..end)
                }
                timeMs += durationMs
                durationMs = 0L
            }
        }
        return mergeRanges(ranges)
    }

    private fun parseDurationMs(tag: String): Long {
        val value = tag.substringAfter(':').substringBefore(',').trim().toDoubleOrNull() ?: 0.0
        return (value * 1000.0).toLong()
    }

    private fun mergeRanges(ranges: List<LongRange>): List<LongRange> {
        if (ranges.isEmpty()) return emptyList()
        val sorted = ranges.sortedBy { it.first }
        val out = ArrayList<LongRange>()
        var current = sorted.first()
        for (range in sorted.drop(1)) {
            current = if (range.first <= current.last + 500L) {
                current.first..maxOf(current.last, range.last)
            } else {
                out.add(current)
                range
            }
        }
        out.add(current)
        return out
    }
}

/**
 * OkHttp interceptor dùng cho trình phát: đọc playlist m3u8, xoá quảng cáo video
 * thuần và ghi lại các khoảng có banner chữ quảng cáo trước khi Media3 nhìn thấy.
 */
class HlsAdFilterInterceptor : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        val url = chain.request().url.toString()

        if (!url.contains(".m3u8", ignoreCase = true)) return response
        val body = response.body ?: return response

        val original = body.string()
        val filtered = try {
            HlsAdFilter.filter(original)
        } catch (_: Exception) {
            original
        }

        val mediaType = "application/vnd.apple.mpegurl".toMediaTypeOrNull()
        val newBody = filtered.toResponseBody(mediaType)

        return response.newBuilder()
            .body(newBody)
            .removeHeader("Content-Encoding")
            .removeHeader("Content-Length")
            .header("Content-Length", newBody.contentLength().toString())
            .build()
    }
}
