package com.kkphim.app.util

/**
 * API trả về nhiều dạng URL ảnh:
 * - https://phimimg.com/upload/vod/...
 * - uploads/movies/2026/... (tương đối, phimapi.com)
 * - upload/vod/... (tương đối, phimimg.com)
 * - tên-file.jpg (dữ liệu cũ + pathImage)
 */
object ImageUrl {

    fun of(raw: String?): String? {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty()) return null

        return when {
            value.startsWith("http://") || value.startsWith("https://") -> value
            value.startsWith("//") -> "https:$value"
            value.startsWith("uploads/") -> "https://phimapi.com/$value"
            value.startsWith("upload/") -> "https://phimimg.com/$value"
            value.startsWith("/") -> "https://phimapi.com$value"
            else -> "https://phimapi.com/uploads/movies/$value"
        }
    }
}
