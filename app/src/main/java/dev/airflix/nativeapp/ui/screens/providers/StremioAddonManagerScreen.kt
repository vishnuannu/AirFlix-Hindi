package dev.airflix.nativeapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.airflix.nativeapp.InstalledStremioAddon
import dev.airflix.nativeapp.StremioAddonRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun StremioAddonManagerScreen(
    repository: StremioAddonRepository,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var manifestUrl by remember { mutableStateOf("") }
    var addons by remember { mutableStateOf(repository.installedAddons()) }
    var busyKey by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    fun reportFailure(error: Exception) {
        message = error.localizedMessage ?: "Addon operation failed."
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onBack) { Text("‹ Back") }
                Text("Stremio Add-ons", style = MaterialTheme.typography.titleLarge)
            }
            Text(
                "Install Stremio-compatible addons with a manifest URL. Installed addons can provide movie and series streams; existing AirFlix providers remain separate.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = manifestUrl,
                onValueChange = { manifestUrl = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Addon manifest URL") },
                placeholder = { Text("https://example.org/manifest.json") },
                singleLine = true,
            )
            Button(
                onClick = {
                    val input = manifestUrl.trim()
                    if (input.isNotEmpty() && busyKey == null) {
                        busyKey = "install"
                        message = null
                        scope.launch {
                            try {
                                repository.install(input)
                                addons = repository.installedAddons()
                                manifestUrl = ""
                                message = "Addon installed."
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (failure: Exception) {
                                reportFailure(failure)
                            } finally {
                                busyKey = null
                            }
                        }
                    }
                },
                enabled = manifestUrl.isNotBlank() && busyKey == null,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            ) {
                if (busyKey == "install") CircularProgressIndicator()
                else Text("Install Addon")
            }
            message?.let {
                Text(it, Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.secondary)
            }
            Spacer(Modifier.height(12.dp))
            Text("INSTALLED STREMIO ADD-ONS", style = MaterialTheme.typography.labelLarge)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(addons, key = { it.descriptor.baseUrl }) { addon ->
                    AddonRow(
                        addon = addon,
                        busy = busyKey == addon.descriptor.baseUrl,
                        onEnabled = { enabled ->
                            repository.setEnabled(addon.descriptor.baseUrl, enabled)
                            addons = repository.installedAddons()
                        },
                        onRefresh = {
                            if (busyKey == null) {
                                busyKey = addon.descriptor.baseUrl
                                message = null
                                scope.launch {
                                    try {
                                        repository.forceRefresh(addon.descriptor.baseUrl)
                                        addons = repository.installedAddons()
                                        message = "Refreshed ${addon.descriptor.name}."
                                    } catch (cancelled: CancellationException) {
                                        throw cancelled
                                    } catch (failure: Exception) {
                                        reportFailure(failure)
                                    } finally {
                                        busyKey = null
                                    }
                                }
                            }
                        },
                        onRemove = {
                            repository.remove(addon.descriptor.baseUrl)
                            addons = repository.installedAddons()
                            message = "Addon removed."
                        },
                    )
                }
                if (addons.isEmpty()) {
                    item {
                        Text(
                            "No addons installed yet.",
                            Modifier.fillMaxWidth().padding(vertical = 24.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddonRow(
    addon: InstalledStremioAddon,
    busy: Boolean,
    onEnabled: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onRemove: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(addon.descriptor.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "v${addon.descriptor.version} · ${addon.descriptor.types.joinToString().ifBlank { "No types declared" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = addon.enabled, onCheckedChange = onEnabled)
            }
            if (addon.descriptor.description.isNotBlank()) {
                Text(
                    addon.descriptor.description,
                    Modifier.padding(top = 6.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                addon.descriptor.baseUrl,
                Modifier.padding(top = 6.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onRemove, enabled = !busy) { Text("Remove") }
                TextButton(onClick = onRefresh, enabled = !busy) {
                    if (busy) CircularProgressIndicator()
                    else Text("Force Refresh")
                }
            }
        }
    }
}
