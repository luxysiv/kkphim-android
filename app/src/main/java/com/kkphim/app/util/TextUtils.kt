package com.kkphim.app.util

fun String?.stripHtml(): String {
    if (this.isNullOrBlank()) return ""
    return this
        .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("</p\\s*>", RegexOption.IGNORE_CASE), "\n\n")
        .replace(Regex("<[^>]+>"), "")
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace(Regex("[ \\t]+"), " ")
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()
}

fun Throwable.readableMessage(): String = when (this) {
    is java.net.UnknownHostException -> "Không có kết nối mạng. Vui lòng kiểm tra Wi-Fi/4G."
    is java.net.SocketTimeoutException -> "Máy chủ phản hồi quá chậm. Vui lòng thử lại."
    is java.net.ConnectException -> "Không thể kết nối tới máy chủ."
    is retrofit2.HttpException -> "Máy chủ trả về lỗi ${code()}."
    else -> message ?: "Đã có lỗi xảy ra. Vui lòng thử lại."
}
