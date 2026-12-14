package dev.airflix.nativeapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.airflix.nativeapp.Movie
import dev.airflix.nativeapp.NativeProviderManager
import dev.airflix.nativeapp.ProviderContentRef
import dev.airflix.nativeapp.StremioAddonRepository
import dev.airflix.nativeapp.Source
import kotlinx.coroutines.CancellationException
import dev.airflix.nativeapp.R

@Composable
internal fun StreamPicker(
    movie: Movie,
    manager: NativeProviderManager,
    addonRepository: StremioAddonRepository,
    onProviderSelect: (ProviderContentRef) -> Unit,
    palette: SynopsisPalette? = null,
) {
    var searchOpen by remember(movie.id) { mutableStateOf(false) }
    var addonSources by remember(movie.id) { mutableStateOf(emptyList<Source>()) }
    var addonDialogOpen by remember(movie.id) { mutableStateOf(false) }
    var addonLoading by remember(movie.id) { mutableStateOf(false) }
    var addonError by remember(movie.id) { mutableStateOf<String?>(null) }
    var selectedAddonSource by remember(movie.id) { mutableStateOf<Source?>(null) }
    val cardShape = RoundedCornerShape(16.dp)
    val glassBg = Color.White.copy(alpha = 0.08f).compositeOver(palette?.wash?.copy(alpha = 0.30f) ?: Color.Transparent)
    val glassBorder = Color.White.copy(alpha = 0.14f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(glassBg, cardShape)
            .border(1.dp, glassBorder, cardShape)
            .clickable { searchOpen = true }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f), CircleShape)
                .border(1.dp, Color.White.copy(alpha = 0.15f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.provider_search),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = "STREAM SOURCES / PROVIDERS",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                ),
                color = Color.White.copy(alpha = 0.55f),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Find stream links in providers",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                ),
                color = Color.White,
            )
        }
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f), CircleShape)
                .border(0.5.dp, Color.White.copy(alpha = 0.15f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.expand_more),
                contentDescription = "Search",
                tint = Color.White,
                modifier = Modifier.size(18.dp).rotate(-90f),
            )
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(glassBg, cardShape)
            .border(1.dp, glassBorder, cardShape)
            .clickable { addonDialogOpen = true; addonSources = emptyList(); addonError = null }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(painter = painterResource(R.drawable.play), contentDescription = null, tint = Color.White)
        Column(Modifier.weight(1f)) {
            Text("INSTALLED ADDON SOURCES", color = Color.White.copy(alpha = .55f),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
            Text("Search Hyper and other addons", color = Color.White, fontWeight = FontWeight.SemiBold)
        }
        Text("Search", color = Color.White)
    }
    if (addonDialogOpen) {
        Dialog(onDismissRequest = { addonDialogOpen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(18.dp)) {
                PageHeader("${movie.title} · Addon Sources", back = { addonDialogOpen = false })
                LaunchedEffect(movie.id, movie.type, addonDialogOpen) {
                    addonLoading = true
                    addonError = null
                    try {
                        addonSources = addonRepository.fetchStreams(movie.type, movie.id)
                        if (addonSources.isEmpty()) addonError = "No streams returned. Check that the addon is installed and enabled."
                    } catch (cancelled: CancellationException) { throw cancelled }
                    catch (failure: Exception) { addonError = failure.localizedMessage ?: "Addon search failed." }
                    finally { addonLoading = false }
                }
                if (addonLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
                addonError?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(vertical = 12.dp)) }
                LazyColumn(Modifier.weight(1f)) {
                    items(addonSources) { source ->
                        Column(Modifier.fillMaxWidth().clickable {
                            selectedAddonSource = source
                            addonDialogOpen = false
                        }.padding(vertical = 12.dp)) {
                            Text(source.label, color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text(source.type.ifBlank { "Stream" } + " · " + source.url.take(90),
                                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = .12f))
                    }
                }
            }
        }
    }
    selectedAddonSource?.let { source ->
        NativePlayerDialog(
            source = source.copy(mediaTitle = movie.title),
            onClose = { selectedAddonSource = null },
            title = movie.title,
            art = movie.backdrop.ifBlank { movie.poster },
            providerName = "Installed Addons",
        )
    }
    if (searchOpen) {
        Dialog(
            onDismissRequest = { searchOpen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(horizontal = 18.dp)) {
                PageHeader("${movie.title} · Providers", back = { searchOpen = false })
                ProviderSearchResults(
                    query = movie.title,
                    manager = manager,
                    onSelect = { item ->
                        searchOpen = false
                        onProviderSelect(item)
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
