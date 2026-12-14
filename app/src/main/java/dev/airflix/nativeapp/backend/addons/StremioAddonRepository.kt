package dev.airflix.nativeapp

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal data class InstalledStremioAddon(
    val descriptor: StremioAddonDescriptor,
    val enabled: Boolean,
    val installedAt: Long,
    val lastUpdated: Long,
)

/**
 * Local addon registry for Stremio-compatible manifest addons.
 *
 * The registry is intentionally separate from AirFlix's existing provider
 * repository so existing provider installations and settings are untouched.
 */
internal class StremioAddonRepository(
    context: Context,
    private val protocol: StremioAddonProtocol = StremioAddonProtocol(),
) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )
    private val mutex = Mutex()

    fun installedAddons(): List<InstalledStremioAddon> = synchronized(preferences) {
        val raw = preferences.getString(KEY_ADDONS, null) ?: return@synchronized emptyList()
        val array = runCatching { JSONArray(raw) }.getOrNull() ?: return@synchronized emptyList()
        (0 until array.length()).mapNotNull { index ->
            runCatching { parseInstalled(array.getJSONObject(index)) }.getOrNull()
        }.sortedBy { it.installedAt }
    }

    suspend fun install(manifestUrl: String): InstalledStremioAddon = mutex.withLock {
        withContext(Dispatchers.IO) {
            val descriptor = protocol.fetchManifest(manifestUrl)
            val existing = installedAddons().firstOrNull {
                it.descriptor.baseUrl == descriptor.baseUrl ||
                    it.descriptor.id == descriptor.id
            }
            val now = System.currentTimeMillis()
            val installed = InstalledStremioAddon(
                descriptor = descriptor,
                enabled = existing?.enabled ?: true,
                installedAt = existing?.installedAt ?: now,
                lastUpdated = now,
            )
            save(installed)
            installed
        }
    }

    /** Fetches compatible direct/torrent sources from every enabled addon in parallel. */
    suspend fun fetchStreams(type: String, videoId: String): List<Source> =
        withContext(Dispatchers.IO) {
            val enabled = installedAddons().filter { it.enabled }
            coroutineScope {
                enabled.map { installed ->
                    async {
                        try {
                            protocol.fetchStreams(installed.descriptor, type, videoId)
                                .mapNotNull { it.toAirFlixSource() }
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            emptyList()
                        }
                    }
                }.awaitAll().flatten().distinctBy { it.url }
            }
        }

    /** Always performs a network manifest fetch; this is the explicit Force Refresh path. */
    suspend fun forceRefresh(baseUrl: String): InstalledStremioAddon = mutex.withLock {
        withContext(Dispatchers.IO) {
            val current = installedAddons().firstOrNull {
                it.descriptor.baseUrl == baseUrl
            } ?: error("This addon is not installed.")
            val refreshed = protocol.fetchManifest(current.descriptor.baseUrl)
            require(refreshed.id == current.descriptor.id) {
                "The manifest identity changed. Remove the old addon before installing this one."
            }
            current.copy(descriptor = refreshed, lastUpdated = System.currentTimeMillis())
                .also(::save)
        }
    }

    fun setEnabled(baseUrl: String, enabled: Boolean): InstalledStremioAddon {
        val current = installedAddons().firstOrNull {
            it.descriptor.baseUrl == baseUrl
        } ?: error("This addon is not installed.")
        return current.copy(enabled = enabled).also(::save)
    }

    fun remove(baseUrl: String) {
        synchronized(preferences) {
            val remaining = installedAddons().filterNot {
                it.descriptor.baseUrl == baseUrl
            }
            persist(remaining)
        }
    }

    private fun save(addon: InstalledStremioAddon) {
        synchronized(preferences) {
            val updated = installedAddons()
                .filterNot { it.descriptor.baseUrl == addon.descriptor.baseUrl ||
                    it.descriptor.id == addon.descriptor.id }
                .plus(addon)
            persist(updated)
        }
    }

    private fun persist(addons: List<InstalledStremioAddon>) {
        val array = JSONArray()
        addons.forEach { array.put(serialize(it)) }
        check(preferences.edit().putString(KEY_ADDONS, array.toString()).commit()) {
            "Could not save addon settings."
        }
    }

    private fun serialize(addon: InstalledStremioAddon): JSONObject {
        val item = addon.descriptor
        return JSONObject()
            .put("baseUrl", item.baseUrl)
            .put("id", item.id)
            .put("name", item.name)
            .put("version", item.version)
            .put("description", item.description)
            .put("types", JSONArray(item.types))
            .put("resources", JSONArray(item.resources))
            .put("catalogs", JSONArray().apply {
                item.catalogs.forEach { catalog ->
                    put(JSONObject()
                        .put("type", catalog.type)
                        .put("id", catalog.id)
                        .put("name", catalog.name)
                        .put("extra", JSONArray(catalog.extra)))
                }
            })
            .put("configurable", item.configurable)
            .put("config", JSONArray().apply {
                item.config.forEach { field ->
                    put(JSONObject()
                        .put("key", field.key)
                        .put("type", field.type)
                        .put("title", field.title)
                        .put("required", field.required)
                        .put("options", JSONArray(field.options)))
                }
            })
            .put("enabled", addon.enabled)
            .put("installedAt", addon.installedAt)
            .put("lastUpdated", addon.lastUpdated)
    }

    private fun parseInstalled(json: JSONObject): InstalledStremioAddon {
        val catalogs = json.optJSONArray("catalogs") ?: JSONArray()
        val config = json.optJSONArray("config") ?: JSONArray()
        val descriptor = StremioAddonDescriptor(
            baseUrl = json.getString("baseUrl"),
            id = json.getString("id"),
            name = json.getString("name"),
            version = json.optString("version", "0"),
            description = json.optString("description"),
            types = json.optJSONArray("types").strings(),
            resources = json.optJSONArray("resources").strings(),
            catalogs = (0 until catalogs.length()).mapNotNull { index ->
                catalogs.optJSONObject(index)?.let {
                    StremioAddonCatalog(
                        type = it.optString("type"),
                        id = it.optString("id"),
                        name = it.optString("name"),
                        extra = it.optJSONArray("extra").strings(),
                    )
                }
            },
            configurable = json.optBoolean("configurable", false),
            config = (0 until config.length()).mapNotNull { index ->
                config.optJSONObject(index)?.let {
                    StremioAddonConfigField(
                        key = it.optString("key"),
                        type = it.optString("type"),
                        title = it.optString("title"),
                        required = it.optBoolean("required", false),
                        options = it.optJSONArray("options").strings(),
                    )
                }
            },
        )
        return InstalledStremioAddon(
            descriptor = descriptor,
            enabled = json.optBoolean("enabled", true),
            installedAt = json.optLong("installedAt", 0L),
            lastUpdated = json.optLong("lastUpdated", 0L),
        )
    }

    private fun JSONArray?.strings(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { index ->
            optString(index).takeIf { it.isNotBlank() }
        }
    }

    private companion object {
        const val PREFS_NAME = "stremio-addon-registry"
        const val KEY_ADDONS = "installed-addons"
    }
}
