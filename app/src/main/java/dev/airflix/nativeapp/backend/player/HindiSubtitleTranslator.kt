package dev.airflix.nativeapp

import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal data class TranslatedSubtitleCue(
    val startMs: Long,
    val endMs: Long,
    val text: String,
)

internal object HindiSubtitleTranslator {
    private val liveTranslators = ConcurrentHashMap<String, com.google.mlkit.nl.translate.Translator>()
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun translate(
        subtitle: SourceSubtitle,
    ): List<TranslatedSubtitleCue> = withContext(Dispatchers.IO) {
        val sourceLanguage = languageCode(subtitle.language)
            ?: error("This subtitle language is not supported for Hindi translation.")
        val request = Request.Builder().url(subtitle.url).get().build()
        val response = http.newCall(request).execute()
        val body = response.use {
            if (!it.isSuccessful) error("Subtitle download failed (HTTP ${it.code}).")
            it.body?.string() ?: error("The subtitle file is empty.")
        }
        val cues = parse(body)
        if (cues.isEmpty()) error("No readable subtitle cues were found.")

        val translator = Translation.getClient(
            TranslatorOptions.Builder()
                .setSourceLanguage(sourceLanguage)
                .setTargetLanguage(TranslateLanguage.HINDI)
                .build(),
        )
        try {
            translator.downloadModelIfNeeded(DownloadConditions.Builder().build()).await()
            cues.map { cue ->
                val translated = translator.translate(cue.text).await()
                TranslatedSubtitleCue(cue.startMs, cue.endMs, translated)
            }
        } finally {
            translator.close()
        }
    }

    suspend fun translateText(text: String, rawLanguage: String): String {
        val sourceLanguage = languageCode(rawLanguage)
            ?: error("Select an English, Korean, Chinese or Japanese subtitle track first.")
        val translator = liveTranslators.computeIfAbsent(sourceLanguage) {
            Translation.getClient(
                TranslatorOptions.Builder()
                    .setSourceLanguage(sourceLanguage)
                    .setTargetLanguage(TranslateLanguage.HINDI)
                    .build(),
            )
        }
        translator.downloadModelIfNeeded(DownloadConditions.Builder().build()).await()
        return translator.translate(text).await()
    }

    private fun languageCode(raw: String): String? {
        val value = raw.trim().lowercase().replace('_', '-')
        val code = when {
            value.startsWith("en") || value.contains("english") -> TranslateLanguage.ENGLISH
            value.startsWith("ko") || value == "kor" || value.contains("korean") || value.contains("한국어") -> TranslateLanguage.KOREAN
            value.startsWith("zh") || value == "chi" || value == "zho" || value.contains("chinese") || value.contains("中文") -> TranslateLanguage.CHINESE
            value.startsWith("ja") || value == "jpn" || value.contains("japanese") || value.contains("日本語") -> TranslateLanguage.JAPANESE
            value.startsWith("ar") || value == "ara" || value.contains("arabic") || value.contains("العربية") -> TranslateLanguage.ARABIC
            value.startsWith("bn") || value == "ben" || value.contains("bengali") || value.contains("বাংলা") -> TranslateLanguage.BENGALI
            value.startsWith("fr") || value == "fra" || value.contains("french") || value.contains("français") -> TranslateLanguage.FRENCH
            value.startsWith("fil") || value == "tl" || value.contains("filipino") -> TranslateLanguage.TAGALOG
            value.startsWith("id") || value == "ind" || value.contains("indonesian") -> TranslateLanguage.INDONESIAN
            value.startsWith("pt") || value == "por" || value.contains("portuguese") || value.contains("português") -> TranslateLanguage.PORTUGUESE
            value.startsWith("es") || value == "spa" || value.contains("spanish") || value.contains("español") -> TranslateLanguage.SPANISH
            value.startsWith("ru") || value == "rus" || value.contains("russian") || value.contains("русский") -> TranslateLanguage.RUSSIAN
            value.startsWith("de") || value == "deu" || value.contains("german") || value.contains("deutsch") -> TranslateLanguage.GERMAN
            else -> TranslateLanguage.fromLanguageTag(value)
        }
        return code?.takeIf { it != TranslateLanguage.HINDI }
    }

    private data class RawCue(val startMs: Long, val endMs: Long, val text: String)

    private fun parse(content: String): List<RawCue> {
        val normalized = content.removePrefix("\uFEFF").replace("\r\n", "\n").replace('\r', '\n')
        val blocks = normalized.split(Regex("\n\\s*\n"))
        val timestamp = Regex(
            "(?:(\\d{1,2}):)?(\\d{2}):(\\d{2})[,.](\\d{3})\\s*-->\\s*(?:(\\d{1,2}):)?(\\d{2}):(\\d{2})[,.](\\d{3})"
        )
        return blocks.mapNotNull { block ->
            val lines = block.lines()
            val timeIndex = lines.indexOfFirst { timestamp.containsMatchIn(it) }
            if (timeIndex < 0) return@mapNotNull null
            val match = timestamp.find(lines[timeIndex]) ?: return@mapNotNull null
            fun time(h: String?, m: String, s: String, ms: String): Long =
                (((h?.toLongOrNull() ?: 0L) * 60 + m.toLong()) * 60 + s.toLong()) * 1000 + ms.toLong()
            val start = time(match.groupValues[1].ifBlank { null }, match.groupValues[2], match.groupValues[3], match.groupValues[4])
            val end = time(match.groupValues[5].ifBlank { null }, match.groupValues[6], match.groupValues[7], match.groupValues[8])
            val text = lines.drop(timeIndex + 1)
                .joinToString("\n")
                .replace(Regex("<[^>]+>"), "")
                .replace("&nbsp;", " ")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .trim()
            if (text.isBlank() || end <= start) null else RawCue(start, end, text)
        }
    }

    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { continuation ->
        addOnSuccessListener { if (continuation.isActive) continuation.resume(it) }
        addOnFailureListener { if (continuation.isActive) continuation.resumeWithException(it) }
        addOnCanceledListener { continuation.cancel() }
    }
}
