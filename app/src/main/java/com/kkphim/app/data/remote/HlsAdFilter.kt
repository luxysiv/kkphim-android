package com.kkphim.app.data.remote

import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody

/**
 * KKPhim chèn quảng cáo ngay trong playlist HLS (m3u8) của phim:
 *
 *  - 6 đoạn nằm trong thư mục con, ví dụ `convertv9/xxxx.ts`, kèm banner chữ
 *    "Bộ phim này do i999.ai tài trợ..." (chữ quảng cáo nằm trong chính video).
 *  - 9 đoạn dùng đường dẫn tuyệt đối, ví dụ `/v9/<hash>/segment_0001.ts`.
 *
 * Các đoạn phim thật luôn là tên file nằm ngay trong cùng thư mục với playlist
 * (ví dụ `hNjlyrFZ.ts`). Vì vậy bộ lọc chỉ giữ những segment thuộc thư mục
 * chiếm đa số và loại bỏ phần còn lại. Nhờ đó cắt sạch cả video quảng cáo lẫn
 * dòng chữ quảng cáo mà không đụng tới nội dung phim.
 */
object HlsAdFilter {

    fun filter(playlist: String): String {
        val lines = playlist.split("\n").map { it.trimEnd('\r') }

        // Không phải playlist HLS hợp lệ.
        if (lines.none { it.trim().startsWith("#EXTM3U") }) return playlist

        // Playlist gốc (master) chứa nhiều biến thể chất lượng -> không lọc,
        // nếu không sẽ xoá mất chính các dòng chọn chất lượng.
        if (lines.any { it.trim().startsWith("#EXT-X-STREAM-INF") }) return playlist

        val uris = lines.filter { it.isNotBlank() && !it.trim().startsWith("#") }
        if (uris.size < 3) return playlist

        val dirCounts = HashMap<String, Int>()
        for (uri in uris) {
            val dir = directoryOf(uri.trim())
            dirCounts[dir] = (dirCounts[dir] ?: 0) + 1
        }
        val dominant = dirCounts.maxByOrNull { it.value } ?: return playlist

        // Chỉ lọc khi thư mục chính thực sự chiếm ưu thế, tránh phá playlist lạ.
        if (dominant.value * 2 <= uris.size) return playlist

        val out = ArrayList<String>(lines.size)
        var removed = 0
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isNotEmpty() && !trimmed.startsWith("#") &&
                directoryOf(trimmed) != dominant.key
            ) {
                removed++
                continue
            }
            out.add(line)
        }

        return if (removed == 0) playlist else out.joinToString("\n")
    }

    private fun directoryOf(uri: String): String {
        val clean = uri.substringBefore('#').substringBefore('?')
        val slash = clean.lastIndexOf('/')
        return if (slash >= 0) clean.substring(0, slash + 1) else ""
    }
}

/**
 * OkHttp interceptor dùng cho trình phát: tự động đọc playlist m3u8 và loại bỏ
 * các segment quảng cáo trước khi Media3/ExoPlayer nhìn thấy.
 */
class HlsAdFilterInterceptor : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        val url = chain.request().url.toString()

        if (!url.contains(".m3u8", ignoreCase = true)) return response
        val body = response.body ?: return response

        val original = body.string()
        val filtered = HlsAdFilter.filter(original)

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
