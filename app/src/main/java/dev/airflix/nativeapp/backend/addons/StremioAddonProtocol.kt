package dev.airflix.nativeapp

import android.util.Base64
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONArray
import org.json.JSONObject

/**
 * Minimal Stremio-compatible addon protocol adapter.
 *
 * This deliberately lives beside (rather than replacing) AirFlix's existing
 * JavaScript provider runtime. It allows the app to add compatible manifest
 * addons incrementally while preserving the current AirFlix UI/provider flow.
 */
internal data class StremioAddonDescriptor(
    val baseUrl: String,
    val id: String,
    val name: String,
    val version: String,
    val description: String,
    val types: List<String>,
    val resources: List<String>,
    val catalogs: List<StremioAddonCatalog>,
    val configurable: Boolean,
    val config: List<StremioAddonConfigField>,
)

internal data class StremioAddonCatalog(
    val type: String,
    val id: String,
    val name: String,
    val extra: List<String>,
)

internal data class StremioAddonConfigField(
    val key: String,
    val type: String,
    val title: String,
    val required: Boolean,
    val options: List<String>,
)

internal data class StremioAddonStream(
    val addonId: String,
    val addonName: String,
    val name: String,
    val title: String,
    val url: String,
    val infoHash: String?,
    val fileIndex: Int?,
    val behaviorHints: JSONObject,
    val headers: JSONObject,
    val subtitles: JSONArray,
)

/**
 * Stremio manifest and stream protocol client.
 *
 * Network requests go through ProviderHttp so the same public-destination,
 * redirect, response-size, timeout and cookie protections used by AirFlix
 * providers also apply to addon URLs.
 */
internal class StremioAddonProtocol {

    suspend fun fetchManifest(input: String): StremioAddonDescriptor {
        val baseUrl = normalizeBaseUrl(input)
        val manifestUrl = baseUrl.toHttpUrlOrNull()!!
            .newBuilder()
            .addPathSegment("manifest.json")
            .build()
            .toString()
        val json = requestJson(manifestUrl, ownerFor(baseUrl))
        val id = json.optString("id").trim()
        val name = json.optString("name").trim()
        require(id.isNotEmpty()) { "Addon manifest is missing its id." }
        require(name.isNotEmpty()) { "Addon manifest is missing its name." }

        val types = json.optJSONArray("types").asStringList()
        val resources = parseResources(json.optJSONArray("resources"))
        val catalogs = parseCatalogs(json.optJSONArray("catalogs"))
        val config = parseConfig(json.optJSONArray("config"))
        return StremioAddonDescriptor(
            baseUrl = baseUrl,
            id = id,
            name = name,
            version = json.optString("version", "0"),
            description = json.optString("description"),
            types = types,
            resources = resources,
            catalogs = catalogs,
            configurable = json.optBoolean("behaviorHints", false) ||
                json.optJSONArray("config")?.length()?.let { it > 0 } == true,
            config = config,
        )
    }

    suspend fun fetchStreams(
        addon: StremioAddonDescriptor,
        type: String,
        videoId: String,
    ): List<StremioAddonStream> {
        require(type.isNotBlank()) { "Content type is required." }
        require(videoId.isNotBlank()) { "Video id is required." }
        val endpoint = addon.baseUrl.toHttpUrlOrNull()!!
            .newBuilder()
            .addPathSegment("stream")
            .addPathSegment(type)
            .addPathSegment("$videoId.json")
            .build()
            .toString()
        val response = requestJson(endpoint, ownerFor(addon.baseUrl))
        val streams = response.optJSONArray("streams") ?: JSONArray()
        return (0 until streams.length()).mapNotNull { index ->
            val item = streams.optJSONObject(index) ?: return@mapNotNull null
            val url = item.optString("url").trim()
            val infoHash = item.optString("infoHash").trim().ifEmpty { null }
            // The native AirFlix player accepts direct URLs. Torrent and
            // external-player handoffs are intentionally handled in a later
            // integration step, rather than pretending they are playable URLs.
            if (url.isEmpty() && infoHash == null) return@mapNotNull null
            StremioAddonStream(
                addonId = addon.id,
                addonName = addon.name,
                name = item.optString("name"),
                title = item.optString("title"),
                url = url,
                infoHash = infoHash,
                fileIndex = if (item.has("fileIdx")) item.optInt("fileIdx") else null,
                behaviorHints = item.optJSONObject("behaviorHints") ?: JSONObject(),
                headers = item.optJSONObject("behaviorHints")?.optJSONObject("proxyHeaders")
                    ?.optJSONObject("request") ?: JSONObject(),
                subtitles = item.optJSONArray("subtitles") ?: JSONArray(),
            )
        }
    }

    private suspend fun requestJson(url: String, owner: String): JSONObject {
        val response = ProviderHttp.fetch(
            JSONObject()
                .put("url", url)
                .put(
                    "init",
                    JSONObject().put(
                        "headers",
                        JSONArray()
                            .put(JSONArray().put("Accept").put("application/json"))
                            .put(JSONArray().put("Cache-Control").put("no-cache"))
                    )
                ),
            owner,
        )
        val status = response.optInt("status", 0)
        require(status in 200..299) { "Addon request failed (HTTP $status)." }
        val encoded = response.optString("bodyBase64")
        val body = Base64.decode(encoded, Base64.DEFAULT).toString(Charsets.UTF_8)
        return runCatching { JSONObject(body) }
            .getOrElse { throw IllegalStateException("Addon returned invalid JSON.", it) }
    }

    private fun normalizeBaseUrl(input: String): String {
        var candidate = input.trim()
        require(candidate.isNotEmpty()) { "Enter an addon manifest URL." }
        if (!candidate.startsWith("https://", true) &&
            !candidate.startsWith("http://", true)
        ) candidate = "https://$candidate"

        val parsed = candidate.toHttpUrlOrNull()
            ?: throw IllegalArgumentException("That is not a valid addon URL.")
        require(parsed.username.isEmpty() && parsed.password.isEmpty()) {
            "Addon URLs cannot contain embedded credentials."
        }
        val path = parsed.pathSegments.filter { it.isNotEmpty() }
        val stripped = if (path.lastOrNull() == "manifest.json") path.dropLast(1) else path
        val normalized = parsed.newBuilder().apply {
            encodedPath("/")
            stripped.forEach(::addPathSegment)
        }.build()
        // ProviderHttp performs DNS/IP validation again immediately before
        // connecting, including for redirects.
        ProviderHttp.url(normalized.toString())
        return normalized.toString().trimEnd('/')
    }

    private fun parseResources(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            when (val value = array.opt(index)) {
                is String -> value
                is JSONObject -> value.optString("name").ifBlank { null }
                else -> null
            }
        }.distinct()
    }

    private fun parseCatalogs(array: JSONArray?): List<StremioAddonCatalog> {
        if (array == null) return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val type = item.optString("type")
            val id = item.optString("id")
            if (type.isBlank() || id.isBlank()) return@mapNotNull null
            val extra = item.optJSONArray("extra").asStringList()
            StremioAddonCatalog(type, id, item.optString("name", id), extra)
        }
    }

    private fun parseConfig(array: JSONArray?): List<StremioAddonConfigField> {
        if (array == null) return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val key = item.optString("key")
            if (key.isBlank()) return@mapNotNull null
            StremioAddonConfigField(
                key = key,
                type = item.optString("type", "text"),
                title = item.optString("title", key),
                required = item.optBoolean("required", false),
                options = item.optJSONArray("options").asStringList(),
            )
        }
    }

    private fun JSONArray?.asStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { index ->
            optString(index).takeIf { it.isNotBlank() }
        }
    }

    private fun ownerFor(baseUrl: String): String =
        "stremio-addon:" + baseUrl.hashCode().toUInt().toString(16)
}
