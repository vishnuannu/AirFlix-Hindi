package dev.airflix.nativeapp.ui.screens

import android.content.res.Configuration
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.Tracks
import androidx.media3.ui.AspectRatioFrameLayout
import dev.airflix.nativeapp.R
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val glass = Color(0xff15171c).copy(alpha = .58f)

@Composable
internal fun BlackGlassSurface(
    shape: Shape = CircleShape,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String = "",
    click: () -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(glass)
            .pressAction(enabled = enabled, onClick = click)
            .then(if (label.isNotEmpty()) Modifier.semantics { contentDescription = label } else Modifier),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** Untouched center transport icon styling (Play / Pause / Next / Previous). */
@Composable
private fun TransportWatchIcon(
    icon: Int,
    label: String,
    size: Int,
    enabled: Boolean = true,
    strong: Boolean = false,
    click: () -> Unit,
) {
    Box(
        Modifier.size(size.dp)
            .clip(CircleShape)
            .background(if (strong) Color(0xff111318).copy(alpha = .78f) else glass)
            .pressAction(enabled = enabled, onClick = click)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(icon),
            null,
            Modifier.size((size * .48f).dp),
            tint = Color.White.copy(alpha = if (enabled) 1f else .32f),
        )
    }
}

@Composable
internal fun WatchIcon(
    icon: Int,
    label: String,
    size: Int,
    enabled: Boolean = true,
    strong: Boolean = false,
    click: () -> Unit,
) {
    BlackGlassSurface(
        shape = CircleShape,
        modifier = Modifier.size(size.dp),
        enabled = enabled,
        label = label,
        click = click,
    ) {
        Icon(
            painterResource(icon),
            null,
            Modifier.size((size * .48f).dp),
            tint = Color.White.copy(alpha = if (enabled) 1f else .32f),
        )
    }
}

@Composable
private fun BlackGlassVectorIcon(
    name: String,
    label: String,
    size: Int,
    enabled: Boolean = true,
    click: () -> Unit,
) {
    BlackGlassSurface(
        shape = CircleShape,
        modifier = Modifier.size(size.dp),
        enabled = enabled,
        label = label,
        click = click,
    ) {
        AirFlixIcon(
            name = name,
            size = (size * .48f).dp,
            color = Color.White.copy(alpha = if (enabled) 1f else .32f),
        )
    }
}

@Composable
internal fun ToolPill(text: String, label: String, click: () -> Unit) {
    BlackGlassSurface(
        shape = CircleShape,
        modifier = Modifier.height(36.dp),
        label = label,
        click = click,
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 11.dp),
        )
    }
}

@Composable
private fun PlainPlayerIcon(icon: Int, label: String, click: () -> Unit) {
    Box(
        modifier = Modifier.size(34.dp).clickable(onClick = click)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(21.dp), tint = Color.White)
    }
}

@Composable
private fun PlainPlayerIcon(iconName: String, label: String, click: () -> Unit) {
    Box(
        modifier = Modifier.size(34.dp).clickable(onClick = click)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        AirFlixIcon(name = iconName, size = 21.dp, color = Color.White)
    }
}

@Composable
private fun PlainPlayerControl(icon: Int, text: String, label: String, click: () -> Unit) {
    Row(
        modifier = Modifier.heightIn(min = 36.dp).clickable(onClick = click).padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Icon(painterResource(icon), contentDescription = label, modifier = Modifier.size(19.dp), tint = Color.White)
        Text(text = text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun PlainPlayerControl(iconName: String, text: String, label: String, click: () -> Unit) {
    Row(
        modifier = Modifier.heightIn(min = 36.dp).clickable(onClick = click).padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        AirFlixIcon(name = iconName, size = 19.dp, color = Color.White)
        Text(text = text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun BlackGlassDrawablePill(
    @DrawableRes icon: Int,
    text: String,
    label: String,
    click: () -> Unit,
) {
    BlackGlassSurface(
        shape = RoundedCornerShape(50),
        modifier = Modifier.height(38.dp),
        label = label,
        click = click,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(
                painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = Color.White,
            )
            Text(
                text = text,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun BlackGlassVectorPill(
    iconName: String,
    text: String,
    label: String,
    click: () -> Unit,
) {
    BlackGlassSurface(
        shape = RoundedCornerShape(50),
        modifier = Modifier.height(38.dp),
        label = label,
        click = click,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            AirFlixIcon(
                name = iconName,
                size = 16.dp,
                color = Color.White,
            )
            Text(
                text = text,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

/**
 * Custom dot-free seekbar:
 * - Pure white for played segment
 * - Dim white for buffered / loaded segment
 * - Subtle dark track behind
 * - Shimmer sweep during loading when duration is unknown
 * - Zero scrubber dot at all times
 */
@Composable
internal fun AirFlixSeekBar(
    position: Long,
    duration: Long,
    buffered: Long,
    seekable: Boolean,
    barHeight: Dp = 3.5.dp,
    drawAtBottom: Boolean = false,
    isLoading: Boolean = false,
    onScrubStart: (Long) -> Unit,
    onScrubMove: (Long) -> Unit,
    onScrubStop: (Long, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragging by remember { mutableStateOf(false) }
    var dragMs by remember { mutableLongStateOf(0L) }

    val activeMs = if (dragging) dragMs else position
    val playedFraction = if (duration > 0L) (activeMs.toFloat() / duration).coerceIn(0f, 1f) else 0f
    val bufferedFraction = if (duration > 0L) (buffered.toFloat() / duration).coerceIn(playedFraction, 1f) else 0f

    val infiniteTransition = rememberInfiniteTransition(label = "seek_loading")
    val loadingSweep by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "loadingSweep",
    )

    val density = LocalDensity.current
    val currentHeightPx = with(density) { (if (dragging) barHeight + 1.5.dp else barHeight).toPx() }

    val currentDuration by rememberUpdatedState(duration)
    val isSeekable by rememberUpdatedState(seekable)

    Canvas(
        modifier = modifier
            .semantics { contentDescription = "Playback position" }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!isSeekable || currentDuration <= 0L) return@awaitEachGesture
                    down.consume()
                    fun xToMs(x: Float) = ((x / size.width.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f) * currentDuration).toLong()
                    var latest = xToMs(down.position.x)
                    dragging = true
                    dragMs = latest
                    onScrubStart(latest)
                    var cancelled = false
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed) {
                                change?.consume()
                                break
                            }
                            change.consume()
                            latest = xToMs(change.position.x)
                            dragMs = latest
                            onScrubMove(latest)
                        }
                    } catch (_: Exception) {
                        cancelled = true
                    } finally {
                        dragging = false
                        onScrubStop(latest, cancelled)
                    }
                }
            },
    ) {
        val top = if (drawAtBottom) size.height - currentHeightPx else (size.height - currentHeightPx) / 2f
        val corner = CornerRadius(currentHeightPx / 2f, currentHeightPx / 2f)

        // Unplayed track
        drawRoundRect(
            color = Color.White.copy(alpha = 0.20f),
            topLeft = Offset(0f, top),
            size = Size(size.width, currentHeightPx),
            cornerRadius = corner,
        )

        // Loading shimmer sweep when loading / buffering
        if (isLoading && duration <= 0L) {
            val sweepWidth = size.width * 0.45f
            val sweepStart = (size.width + sweepWidth) * loadingSweep - sweepWidth
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.05f),
                        Color.White.copy(alpha = 0.65f),
                        Color.White.copy(alpha = 0.05f),
                    ),
                    startX = sweepStart,
                    endX = sweepStart + sweepWidth,
                ),
                topLeft = Offset(0f, top),
                size = Size(size.width, currentHeightPx),
                cornerRadius = corner,
            )
        }

        // Loaded / buffered part: Dim white
        val bufW = size.width * bufferedFraction
        if (bufW > 0f) {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.45f),
                topLeft = Offset(0f, top),
                size = Size(bufW, currentHeightPx),
                cornerRadius = corner,
            )
        }

        // Played part: Pure white (NO dot!)
        val playW = size.width * playedFraction
        if (playW > 0f) {
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(0f, top),
                size = Size(playW, currentHeightPx),
                cornerRadius = corner,
            )
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun VideoOverlay(
    player: Player?,
    playing: Boolean,
    buffering: Boolean,
    fullscreen: Boolean,
    speed: Float,
    resize: Int,
    position: Long,
    duration: Long,
    buffered: Long,
    boost: Boolean,
    menuOpen: Boolean,
    error: String,
    status: String,
    canPip: Boolean,
    title: String,
    subtitle: String = "",
    hasQueue: Boolean,
    audioOnly: Boolean,
    onAudioOnly: () -> Unit,
    onBoost: (Boolean) -> Unit,
    onMenu: (WatchMenu) -> Unit,
    onPrevious: (() -> Unit)?,
    onNext: (() -> Unit)?,
    onClose: () -> Unit,
    onFullscreen: () -> Unit,
    onPip: () -> Unit,
    onCast: () -> Unit = {},
    onCycleResize: () -> Unit = {},
    onRetry: () -> Unit,
    onZoom: (Boolean) -> Unit = {},
    onLockChanged: (Boolean) -> Unit = {},
    portraitFullscreen: Boolean = false,
) {
    val isPortrait = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT
    var visible by remember(player) { mutableStateOf(true) }
    var touch by remember { mutableIntStateOf(0) }
    var preview by remember(player) { mutableStateOf<Long?>(null) }
    var seekFeedback by remember { mutableStateOf("") }
    var locked by remember(player, fullscreen) { mutableStateOf(false) }

    LaunchedEffect(locked) { onLockChanged(locked) }

    var tracks by remember(player) { mutableStateOf(player?.currentTracks ?: Tracks.EMPTY) }
    var trackParams by remember(player) { mutableStateOf<TrackSelectionParameters?>(player?.trackSelectionParameters) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onTracksChanged(newTracks: Tracks) {
                tracks = newTracks
            }
            override fun onTrackSelectionParametersChanged(parameters: TrackSelectionParameters) {
                trackParams = parameters
            }
        }
        player?.addListener(listener)
        player?.let {
            tracks = it.currentTracks
            trackParams = it.trackSelectionParameters
        }
        onDispose { player?.removeListener(listener) }
    }

    fun flagForLanguage(language: String): String {
        val normalized = language.trim().lowercase().replace('_', '-')
        val explicitRegion = normalized.substringAfterLast('-', "").uppercase()
        val country = if (explicitRegion.length == 2) explicitRegion else when (normalized.substringBefore('-')) {
            "hi", "hin" -> "IN"
            "en", "eng" -> "GB"
            "ja", "jpn" -> "JP"
            "ko", "kor" -> "KR"
            "zh", "zho", "chi" -> "CN"
            "es", "spa" -> "ES"
            "fr", "fra", "fre" -> "FR"
            "de", "deu", "ger" -> "DE"
            "pt", "por" -> "PT"
            "ru", "rus" -> "RU"
            "ar", "ara" -> "SA"
            "it", "ita" -> "IT"
            "tr", "tur" -> "TR"
            "th", "tha" -> "TH"
            "vi", "vie" -> "VN"
            "id", "ind" -> "ID"
            else -> ""
        }
        if (country.length != 2) return ""
        return country.map { char ->
            String(Character.toChars(0x1F1E6 + char.code - 'A'.code))
        }.joinToString("")
    }

    fun shortTrackLabel(type: Int, fallback: String): String {
        if (type == C.TRACK_TYPE_TEXT && trackParams?.disabledTrackTypes?.contains(C.TRACK_TYPE_TEXT) == true) {
            return "Off"
        }
        val selectedGroup = tracks.groups.firstOrNull { group ->
            group.type == type && (0 until group.length).any { idx -> group.isTrackSelected(idx) }
        }
        if (selectedGroup != null) {
            val idx = (0 until selectedGroup.length).firstOrNull { selectedGroup.isTrackSelected(it) } ?: 0
            val fmt = selectedGroup.getTrackFormat(idx)
            val lang = fmt.language?.trim().orEmpty()
            if (lang.isNotEmpty() && !lang.equals("und", true)) {
                val shortName = when (lang.substringBefore('-').lowercase()) {
                    "eng" -> "En"
                    "jpn" -> "Ja"
                    "spa" -> "Es"
                    "fra", "fre" -> "Fr"
                    "deu", "ger" -> "De"
                    "hin" -> "Hi"
                    "kor" -> "Ko"
                    "zho", "chi" -> "Zh"
                    else -> lang.take(2).replaceFirstChar { it.uppercase() }
                }
                val flag = flagForLanguage(lang)
                return if (flag.isNotEmpty()) "$flag $shortName" else shortName
            }
            val lbl = fmt.label?.trim().orEmpty()
            if (lbl.isNotEmpty()) return lbl.take(8)
        }
        return fallback
    }

    val audioLabel = remember(tracks, trackParams) { shortTrackLabel(C.TRACK_TYPE_AUDIO, "Auto") }
    val captionLabel = remember(tracks, trackParams) { shortTrackLabel(C.TRACK_TYPE_TEXT, "Off") }

    val headerTitle = remember(title) {
        val technicalInfo = Regex("(?i)\\s*(?:\\(\\s*season\\b|\\bseason\\s+\\d+|\\bS\\d{1,2}\\s*E\\d{1,2}\\b|\\b(?:480|540|576|720|1080|1440|2160)\\s*p\\b|\\b(?:WEB[- .]?DL|WEBRip|BluRay|HDRip|HEVC|H\\.?264|H\\.?265|DD\\s*5\\.1|DDP?\\s*5\\.1|Dolby|Paramount\\+|Netflix|Amazon\\s*Prime)\\b).*")
        title.substring(0, technicalInfo.find(title)?.range?.first ?: title.length).trim().ifBlank { title.trim() }
    }
    val episodeLabel = remember(subtitle) {
        Regex("(?i)\\bEpisode\\s*0*(\\d+)\\b").find(subtitle)
            ?.groupValues?.get(1)?.toIntOrNull()?.let { "Episode %02d".format(it) }
            ?: Regex("(?i)\\b(S\\d{1,2}\\s*E\\d{1,2})\\b").find(subtitle)?.groupValues?.get(1)?.uppercase()
    }
    val headerQuality = player?.videoSize?.height?.takeIf { it > 0 }?.let { "${it}p" }
    val headerAudioFormat = remember(tracks) {
        val selectedAudio = tracks.groups.firstOrNull { group ->
            group.type == C.TRACK_TYPE_AUDIO && (0 until group.length).any { group.isTrackSelected(it) }
        }?.let { group ->
            (0 until group.length).firstOrNull { group.isTrackSelected(it) }?.let { group.getTrackFormat(it) }
        }
        val mime = selectedAudio?.sampleMimeType.orEmpty().lowercase()
        val codecs = selectedAudio?.codecs.orEmpty().lowercase()
        when {
            mime.contains("eac3") || mime.contains("e-ac3") || codecs.contains("ec-3") || codecs.contains("eac3") -> "Dolby Digital Plus"
            mime.contains("ac3") || mime.contains("ac-3") || codecs.contains("ac-3") || codecs.contains("ac3") -> "Dolby Digital"
            else -> null
        }
    }
    var clockNow by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(fullscreen, visible) {
        while (fullscreen && visible) {
            clockNow = System.currentTimeMillis()
            delay(30_000L)
        }
    }
    val remainingMs = (duration - position).coerceAtLeast(0L)
    val clockFormat = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }
    val currentClock = remember(clockNow) { clockFormat.format(Date(clockNow)) }
    val endClock = remember(clockNow, remainingMs) {
        clockFormat.format(Date(clockNow + remainingMs))
    }
    val speedText = if (speed % 1f == 0f) "${speed.toInt()}.0x" else "${speed}x"
    val resizeText = when (resize) {
        AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> "Cover"
        AspectRatioFrameLayout.RESIZE_MODE_FILL -> "Fill"
        else -> "Fit"
    }
    val qualityText = player?.videoSize?.height?.takeIf { it > 0 }?.let { "${it}p" } ?: "Auto"

    fun touched() {
        touch++
        visible = true
    }

    LaunchedEffect(touch, playing, preview != null, menuOpen, error, buffering, locked) {
        if ((playing || locked) && preview == null && !menuOpen && error.isEmpty() && !buffering) {
            delay(if (locked) 2500L else 3500L)
            visible = false
        }
    }
    LaunchedEffect(seekFeedback, touch) {
        if (seekFeedback.isNotEmpty()) {
            delay(850)
            seekFeedback = ""
        }
    }

    val sliders = if (fullscreen && !locked) rememberFullscreenSliders() else null
    val latestBoost by rememberUpdatedState(onBoost)
    val latestFullscreen by rememberUpdatedState(onFullscreen)
    val zoom by rememberUpdatedState(onZoom)
    val canBoost = player != null && playing && !locked
    val boostAllowed by rememberUpdatedState(canBoost)
    val isLocked by rememberUpdatedState(locked)

    val gesture =
        Modifier.fillMaxSize()
            .then(
                if (sliders != null)
                    Modifier.fullscreenGestures(sliders, {}, { latestFullscreen() }, handleCenter = !portraitFullscreen)
                else Modifier
            )
            .pointerInput(player, locked) {
                detectTapGestures(
                    onTap = {
                        visible = !visible
                        touch++
                    },
                    onDoubleTap = { point ->
                        if (!isLocked && player?.isCurrentMediaItemSeekable == true) {
                            val step = if (point.x < size.width / 2) -10000L else 10000L
                            player.seekTo(
                                (player.currentPosition + step).coerceIn(
                                    0,
                                    player.duration.coerceAtLeast(0),
                                )
                            )
                            seekFeedback = if (step < 0) "−10 s" else "+10 s"
                            touch++
                        }
                    },
                    onLongPress = {
                        if (boostAllowed) {
                            latestBoost(true)
                            visible = false
                        }
                    },
                    onPress = {
                        try {
                            tryAwaitRelease()
                        } finally {
                            latestBoost(false)
                        }
                    },
                )
            }
            .then(
                if (locked) Modifier else Modifier.pointerInput(fullscreen) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        var scale = 1f
                        do {
                            val event = awaitPointerEvent()
                            if (event.changes.count { it.pressed } >= 2) {
                                scale *= event.calculateZoom()
                                if (scale > 1.15f || scale < .85f) {
                                    zoom(scale > 1f)
                                    scale = 1f
                                }
                                event.changes.forEach { it.consume() }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                }
            )

    Box(Modifier.fillMaxSize()) {
        Box(gesture)

        val portraitTopInset = if (portraitFullscreen) {
            val statusBar = WindowInsets.statusBarsIgnoringVisibility.asPaddingValues().calculateTopPadding()
            val cutout = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
            maxOf(statusBar, cutout, 72.dp)
        } else 0.dp

        val portraitBottomInset = if (portraitFullscreen) {
            val navBar = WindowInsets.navigationBarsIgnoringVisibility.asPaddingValues().calculateBottomPadding()
            val cutout = WindowInsets.displayCutout.asPaddingValues().calculateBottomPadding()
            maxOf(navBar, cutout, 24.dp)
        } else 0.dp

        // Locked Screen Overlay -> Unlock Pill
        AnimatedVisibility(
            visible = locked && visible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .then(
                    if (portraitFullscreen) Modifier.padding(bottom = portraitBottomInset)
                    else Modifier.displayCutoutPadding()
                )
                .padding(bottom = 28.dp),
        ) {
            BlackGlassVectorPill("unlock", "Unlock", "Unlock controls") {
                locked = false
                touched()
            }
        }

        // Main Controls Overlay: visible when touched, while buffering/loading, or on error
        AnimatedVisibility(
            visible = !locked && (visible || buffering || error.isNotEmpty()) && !boost,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                Modifier.fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = .5f),
                            .32f to Color.Black.copy(alpha = .08f),
                            .58f to Color.Black.copy(alpha = .08f),
                            1f to Color.Black.copy(alpha = .66f),
                        )
                    )
            ) {
                if (fullscreen) {
                    // --- FULLSCREEN HEADER (Landscape & Portrait Fullscreen) ---
                    Row(
                        Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .then(
                                if (portraitFullscreen) Modifier.padding(top = portraitTopInset)
                                else Modifier.displayCutoutPadding()
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        BlackGlassVectorIcon("chevron_left", "Back", 40, click = onClose)
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = headerTitle,
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (episodeLabel != null || headerQuality != null || headerAudioFormat != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    episodeLabel?.let {
                                        Text(it, color = Color.White.copy(alpha = 0.68f), fontSize = 12.sp, maxLines = 1)
                                    }
                                    headerQuality?.let {
                                        Text(it, color = Color.White.copy(alpha = 0.82f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    }
                                    headerAudioFormat?.let {
                                        Text(it, color = Color.White.copy(alpha = 0.82f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    }
                                }
                            } else if (subtitle.isNotBlank()) {
                                Text(
                                    text = subtitle,
                                    color = Color.White.copy(alpha = 0.68f),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (hasQueue) {
                            WatchIcon(R.drawable.queue_music, "Up next", 40) {
                                touched()
                                onMenu(WatchMenu.QUEUE)
                            }
                        }
                        BlackGlassVectorIcon("lock", "Lock controls", 40) {
                            locked = true
                            touched()
                        }
                        BlackGlassVectorIcon("cast", "Cast", 40) {
                            touched()
                            onCast()
                        }
                        WatchIcon(R.drawable.ic_settings_nav, "Player settings", 40) {
                            touched()
                            onMenu(WatchMenu.SETTINGS)
                        }
                    }
                    if (!isPortrait && duration > 0L) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(end = 16.dp)
                                .offset(y = 124.dp),
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                currentClock,
                                color = Color.White,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                            Text(
                                "Ends at $endClock",
                                color = Color.White.copy(alpha = 0.82f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                            Text(
                                "-${watchTime(remainingMs)}",
                                color = Color.White.copy(alpha = 0.65f),
                                fontSize = 11.sp,
                                maxLines = 1,
                            )
                        }
                    }
                } else {
                    // --- SIMPLE INLINE SCREEN HEADER (Container is already below status bar) ---
                    Row(
                        Modifier.align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        WatchIcon(R.drawable.expand_more, "Close player", 36, click = onClose)
                        Spacer(Modifier.weight(1f))
                        if (player != null) {
                            WatchIcon(
                                R.drawable.watch_headphones,
                                if (audioOnly) "Restore video" else "Audio only",
                                36,
                                click = onAudioOnly,
                            )
                            ToolPill("${speed}×", "Playback speed") {
                                touched()
                                onMenu(WatchMenu.SPEED)
                            }
                            WatchIcon(R.drawable.settings_captions, "Captions", 36) {
                                touched()
                                onMenu(WatchMenu.CAPTIONS)
                            }
                            ToolPill(
                                if (player.videoSize.height > 0) "${player.videoSize.height}p"
                                else "Auto",
                                "Video quality",
                            ) {
                                touched()
                                onMenu(WatchMenu.QUALITY)
                            }
                            if (canPip)
                                WatchIcon(R.drawable.watch_pip, "Picture-in-picture", 36, click = onPip)
                        }
                        WatchIcon(R.drawable.ic_more_vert, "Player settings", 36) {
                            touched()
                            onMenu(WatchMenu.SETTINGS)
                        }
                    }
                }

                // Transport controls are placed below the seek bar; no previous/next buttons.
                if (error.isNotEmpty()) {
                    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(error, Modifier.padding(horizontal = 28.dp), color = Color.White, maxLines = 2, fontSize = 13.sp)
                        TextButton(onClick = onRetry) { Text("Retry") }
                    }
                }

                if (fullscreen) {
                    // --- FULLSCREEN BOTTOM SECTION (Seekbar + Screenshot Action Bar; hides together when !visible!) ---
                    Column(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .then(
                                if (portraitFullscreen) Modifier.padding(bottom = portraitBottomInset)
                                else Modifier.displayCutoutPadding()
                            )
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (error.isEmpty()) {
                            val activePlayer by rememberUpdatedState(player)
                            val currentDuration = if (duration > 0L) duration else 0L
                            Row(
                                Modifier.fillMaxWidth().offset(y = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = watchTime(preview ?: position),
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                AirFlixSeekBar(
                                    position = preview ?: position,
                                    duration = currentDuration,
                                    buffered = buffered,
                                    seekable = currentDuration > 0L,
                                    barHeight = 2.5.dp,
                                    isLoading = buffering,
                                    onScrubStart = { p ->
                                        touched()
                                        preview = p
                                    },
                                    onScrubMove = { p ->
                                        preview = p
                                    },
                                    onScrubStop = { p, canceled ->
                                        if (!canceled) activePlayer?.seekTo(p)
                                        preview = null
                                        touched()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                        .padding(horizontal = 12.dp),
                                )
                                Text(
                                    text = if (currentDuration > 0L) watchTime(currentDuration) else "--:--",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }

                        if (error.isEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                // Left: audio with language flag, captions icon and PiP.
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    if (player != null) {
                                        Row(
                                            modifier = Modifier.heightIn(min = 38.dp).clickable { touched(); onMenu(WatchMenu.AUDIO) },
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        ) {
                                            Icon(painterResource(R.drawable.graphic_eq), null, Modifier.size(21.dp), tint = Color.White)
                                            val audioFlag = audioLabel.trim().split(Regex("\\s+")).firstOrNull().orEmpty()
                                            if (audioFlag.contains("🇮") || audioFlag.contains("🇬") || audioFlag.contains("🇯") || audioFlag.contains("🇰") || audioFlag.contains("🇨") || audioFlag.contains("🇪") || audioFlag.contains("🇫") || audioFlag.contains("🇩") || audioFlag.contains("🇸") || audioFlag.contains("🇵") || audioFlag.contains("🇷") || audioFlag.contains("🇹") || audioFlag.contains("🇦") || audioFlag.contains("🇻")) {
                                                Text(audioFlag, fontSize = 17.sp, color = Color.White)
                                            }
                                        }
                                        PlainPlayerIcon("captions_card", "Captions") { touched(); onMenu(WatchMenu.CAPTIONS) }
                                        if (canPip) PlainPlayerIcon(R.drawable.watch_pip, "Picture-in-picture") { touched(); onPip() }
                                    }
                                }

                                // Play/pause stays centered on the same bottom control line.
                                if (buffering) {
                                    Box(Modifier.size(46.dp), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                                    }
                                } else {
                                    TransportWatchIcon(
                                        if (playing) R.drawable.flow_pause else if (player?.playbackState == Player.STATE_ENDED) R.drawable.replay else R.drawable.flow_play,
                                        if (playing) "Pause" else "Play",
                                        46, player != null, strong = true,
                                    ) {
                                        touched()
                                        player?.let {
                                            if (it.playbackState == Player.STATE_ENDED) it.seekToDefaultPosition()
                                            if (it.playWhenReady && it.playbackState != Player.STATE_ENDED && playing) it.pause() else it.play()
                                        }
                                    }
                                }

                                // Right: icon-only controls, no labels.
                                Row(
                                    modifier = Modifier.weight(1f).offset(x = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.End,
                                ) {
                                    if (player != null) {
                                        PlainPlayerIcon("speed", "Playback speed") { touched(); onMenu(WatchMenu.SPEED) }
                                        PlainPlayerIcon(R.drawable.provider_sources, "Choose stream source") {
                                            touched()
                                            onMenu(WatchMenu.SOURCES)
                                        }
                                        PlainPlayerIcon("resize_cover", "Resize mode") {
                                            touched()
                                            seekFeedback = when (resize) {
                                                AspectRatioFrameLayout.RESIZE_MODE_FIT -> "Cover"
                                                AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> "Fill"
                                                else -> "Fit"
                                            }
                                            onCycleResize()
                                        }
                                        PlainPlayerIcon("hd_badge", "Video quality") { touched(); onMenu(WatchMenu.QUALITY) }
                                    }
                                    WatchIcon(icon = R.drawable.watch_exit_fullscreen, label = "Exit fullscreen", size = 34, click = onFullscreen)
                                }
                            }
                        }
                    }
                } else {
                    // --- SIMPLE INLINE SCREEN BOTTOM SECTION ---
                    Column(
                        Modifier.align(Alignment.BottomCenter)
                            .fillMaxWidth(),
                    ) {
                        Row(
                            Modifier.fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            val durText = if (duration > 0L) watchTime(duration) else "--:--"
                            Text(
                                "${watchTime(preview ?: position)} / $durText",
                                Modifier.weight(1f),
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            WatchIcon(
                                R.drawable.watch_fullscreen,
                                "Fullscreen",
                                34,
                                click = onFullscreen,
                            )
                        }
                        if (error.isEmpty()) {
                            val activePlayer by rememberUpdatedState(player)
                            val currentDuration = if (duration > 0L) duration else 0L
                            AirFlixSeekBar(
                                position = preview ?: position,
                                duration = currentDuration,
                                buffered = buffered,
                                seekable = currentDuration > 0L,
                                barHeight = 3.dp,
                                drawAtBottom = true,
                                isLoading = buffering,
                                onScrubStart = { p ->
                                    touched()
                                    preview = p
                                },
                                onScrubMove = { p ->
                                    preview = p
                                },
                                onScrubStop = { p, canceled ->
                                    if (!canceled) activePlayer?.seekTo(p)
                                    preview = null
                                    touched()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(16.dp),
                            )
                        }
                        if (error.isEmpty()) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                                if (buffering) {
                                    Box(Modifier.size(42.dp).background(glass, CircleShape), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                                    }
                                } else {
                                    TransportWatchIcon(
                                        if (playing) R.drawable.flow_pause else if (player?.playbackState == Player.STATE_ENDED) R.drawable.replay else R.drawable.flow_play,
                                        if (playing) "Pause" else "Play",
                                        42, player != null, strong = true,
                                    ) {
                                        touched()
                                        player?.let {
                                            if (it.playbackState == Player.STATE_ENDED) it.seekToDefaultPosition()
                                            if (it.playWhenReady && it.playbackState != Player.STATE_ENDED && playing) it.pause() else it.play()
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!visible && !fullscreen && !locked && error.isEmpty() && duration > 0L) {
            AirFlixSeekBar(
                position = position,
                duration = duration,
                buffered = buffered,
                seekable = false,
                barHeight = 2.5.dp,
                drawAtBottom = true,
                isLoading = buffering,
                onScrubStart = {},
                onScrubMove = {},
                onScrubStop = { _, _ -> },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(10.dp),
            )
        }

        if (!visible && buffering && error.isEmpty())
            CircularProgressIndicator(
                Modifier.size(32.dp).align(Alignment.Center),
                color = Color.White,
            )

        val hint =
            when {
                boost -> "2×"
                sliders?.shown != null -> "${sliders.shown}  ${(sliders.level * 100).roundToInt()}%"
                else -> seekFeedback
            }
        if (hint.isNotEmpty())
            Text(
                hint,
                Modifier.align(Alignment.TopCenter)
                    .padding(top = 46.dp)
                    .background(glass, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                color = Color.White,
            )
    }
}

internal fun watchTime(ms: Long): String {
    val seconds = ms.coerceAtLeast(0) / 1000
    return if (seconds >= 3600)
        "%d:%02d:%02d".format(seconds / 3600, seconds / 60 % 60, seconds % 60)
    else "%d:%02d".format(seconds / 60, seconds % 60)
}
