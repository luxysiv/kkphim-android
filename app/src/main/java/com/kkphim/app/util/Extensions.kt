package com.kkphim.app.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import com.kkphim.app.data.model.Episode
import com.kkphim.app.data.model.Movie

fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun Context.openUrl(url: String?) {
    if (url.isNullOrBlank()) return
    runCatching {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}

val Movie.playableServerIndex: Int?
    get() = episodes.indexOfFirst { it.serverData.isNotEmpty() }.takeIf { it >= 0 }

fun Movie.episodeAt(serverIndex: Int, episodeIndex: Int): Episode? =
    episodes.getOrNull(serverIndex)?.serverData?.getOrNull(episodeIndex)

fun Movie.firstPlayable(): Pair<Int, Int>? {
    episodes.forEachIndexed { serverIndex, server ->
        if (server.serverData.isNotEmpty()) return serverIndex to 0
    }
    return null
}
