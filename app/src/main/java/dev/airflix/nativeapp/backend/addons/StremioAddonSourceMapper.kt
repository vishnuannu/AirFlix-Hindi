package dev.airflix.nativeapp

import org.json.JSONObject

/** Converts compatible addon stream records into the existing AirFlix player model. */
internal fun StremioAddonStream.toAirFlixSource(): Source? {
    val playableUrl = url.ifBlank {
        infoHash?.let { hash -> "magnet:?xt=urn:btih:$hash" }.orEmpty()
    }
    if (playableUrl.isBlank()) return null

    val requestHeaders = JSONObject()
    headers.keys().forEach { key ->
        headers.optString(key).takeIf { it.isNotBlank() }?.let { requestHeaders.put(key, it) }
    }
    val headerMap = buildMap {
        requestHeaders.keys().forEach { key -> put(key, requestHeaders.optString(key)) }
    }

    val subtitleItems = (0 until subtitles.length()).mapNotNull { index ->
        val item = subtitles.optJSONObject(index) ?: return@mapNotNull null
        val subtitleUrl = item.optString("url").trim()
        if (subtitleUrl.isBlank()) return@mapNotNull null
        SourceSubtitle(
            title = item.optString("label").ifBlank {
                item.optString("lang").ifBlank { "Subtitle" }
            },
            language = item.optString("lang"),
            mimeType = item.optString("mimeType").ifBlank { "application/x-subrip" },
            url = subtitleUrl,
        )
    }

    val displayLabel = listOf(name, title)
        .filter { it.isNotBlank() }
        .distinct()
        .joinToString(" · ")
        .ifBlank { addonName }

    return Source(
        label = displayLabel,
        url = playableUrl,
        headers = headerMap,
        subtitles = subtitleItems,
        type = if (infoHash != null && url.isBlank()) "torrent" else "stremio",
        torrentHash = infoHash,
        originalUrl = playableUrl,
        resumeKey = playableUrl,
        mediaTitle = title.ifBlank { displayLabel },
    )
}
