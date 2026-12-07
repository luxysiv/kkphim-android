package com.kkphim.app.data.remote

import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

/**
 * Xử lý quảng cáo trong luồng HLS của KKPhim.
 *
 * Nhà cung cấp chèn 2 kiểu quảng cáo:
 *
 *  1. Quảng cáo video thuần: segment dùng đường dẫn tuyệt đối
 *     (`/v9/<hash>/segment_0001.ts`, có thể là v10, v11... về sau). Không chứa nội
 *     dung phim -> xoá khỏi playlist; không hardcode số phiên bản.
 *
 *  2. Banner chữ ("Bộ phim này do i999.ai tài trợ..."): các segment nằm trong thư mục
 *     tên chứa "convert" (`convertv7/`, `convertv8/`, `convertv9/`, `convertv10/`...).
 *     Không hardcode số phiên bản. Thực tế server còn giữ **bản gốc không chữ** ở cùng
 *     thư mục cha (bỏ thư mục convert...), cùng thời lượng, cùng độ phân giải,
 *     cùng nội dung phim.
 *     Vì vậy không xoá segment và cũng không che hình; [AdFreeSegmentInterceptor] sẽ
 *     tự tải bản gốc sạch quảng cáo, nếu không có thì quay lại URL gốc.
 */
object HlsAdFilter {

    fun filter(playlist: String): String {
        val lines = playlist.split("\n").map { it.trimEnd('\r') }

        if (lines.none { it.trim().startsWith("#EXTM3U") }) return playlist

        // Playlist gốc (master) chứa nhiều biến thể chất lượng -> giữ nguyên.
        if (lines.any { it.trim().startsWith("#EXT-X-STREAM-INF") }) return playlist

        // Bỏ quảng cáo video thuần: mọi segment dùng đường dẫn tuyệt đối (/v9/, /v10/...).
        // Các segment convertv9/... vẫn được giữ vì vẫn là phim; phần chữ quảng cáo
        // được loại bỏ ở tầng tải segment (xem AdFreeSegmentInterceptor).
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

        return if (removed == 0) playlist else kept.joinToString("\n")
    }
}

/**
 * OkHttp interceptor dùng cho trình phát: đọc playlist m3u8 và xoá các segment
 * quảng cáo video thuần trước khi Media3 nhìn thấy.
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

/**
 * Với các segment nằm trong thư mục quảng cáo (tên thư mục chứa "convert", ví dụ
 * `convertv7/`, `convertv8/`, `convertv9/`, `convertv10/`...), thử tải bản gốc ở
 * thư mục cha trước, không phụ thuộc số phiên bản. Bản gốc không có banner chữ
 * nhưng giữ nguyên nội dung/thời lượng phim.
 *
 * Nếu server không có bản gốc (404, HTML, sai định dạng TS...) thì tự động tải lại
 * URL ban đầu để không làm hỏng việc phát phim. Các URL đã biết là không có bản gốc
 * được ghi nhớ để tránh request thừa.
 */
class AdFreeSegmentInterceptor : Interceptor {

    private val noCleanVariant: MutableSet<String> = ConcurrentHashMap.newKeySet<String>()

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val cleanUrl = cleanVariantUrl(original.url) ?: return chain.proceed(original)

        val key = cleanUrl.toString()
        if (noCleanVariant.contains(key)) return chain.proceed(original)

        val cleanRequest = original.newBuilder().url(cleanUrl).build()
        val cleanResponse = try {
            chain.proceed(cleanRequest)
        } catch (_: IOException) {
            return chain.proceed(original)
        }

        if (isUsableSegment(cleanResponse)) return cleanResponse

        cleanResponse.close()
        rememberMissing(key)
        return chain.proceed(original)
    }

    /** Bỏ thành phần thư mục chứa "convert" (v7, v8, v9, v10...) khỏi URL segment, ví dụ `.../convertv9/a.ts` -> `.../a.ts`. */
    private fun cleanVariantUrl(url: HttpUrl): HttpUrl? {
        if (!url.encodedPath.endsWith(".ts", ignoreCase = true)) return null

        val segments = url.pathSegments
        val index = segments.indexOfFirst { it.contains("convert", ignoreCase = true) }
        // Chỉ bỏ thư mục, không bao giờ bỏ chính tên file.
        if (index < 0 || index >= segments.size - 1) return null

        return url.newBuilder()
            .removePathSegment(index)
            .build()
    }

    /** Kiểm tra response có phải segment TS thật hay chỉ là trang lỗi của server. */
    private fun isUsableSegment(response: Response): Boolean {
        if (!response.isSuccessful) return false
        if (response.header("Content-Type").orEmpty().contains("html", ignoreCase = true)) return false

        val body = response.body ?: return false
        if (body.contentLength() == 0L) return false

        // Gói MPEG-TS luôn bắt đầu bằng byte đồng bộ 0x47. Dùng peek() để đọc thử
        // mà không tiêu thụ dữ liệu của response.
        return try {
            body.source().peek().readByte() == 0x47.toByte()
        } catch (_: IOException) {
            false
        }
    }

    private fun rememberMissing(key: String) {
        if (noCleanVariant.size > 2000) noCleanVariant.clear()
        noCleanVariant.add(key)
    }
}
