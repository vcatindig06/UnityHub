package com.unityhub.app.ui

import android.media.MediaPlayer
import android.media.AudioManager
import android.media.ToneGenerator
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.key
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import android.os.SystemClock
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.background
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import com.unityhub.app.data.SongDto
import com.unityhub.app.data.SongPracticeSection
import com.unityhub.app.data.SongPracticeRules
import com.unityhub.app.data.TapTempoRules
import com.unityhub.app.data.MetronomeTimingRules
import com.unityhub.app.domain.chordpro.ChordProDocument
import com.unityhub.app.domain.chordpro.ChordTransposer
import com.unityhub.app.data.SongRepository
import com.unityhub.app.data.SupabaseClientProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Locale
import kotlin.math.roundToInt
import com.unityhub.app.ui.components.UnityHubFeedbackTone
import com.unityhub.app.ui.components.UnityHubFilterChip
import com.unityhub.app.ui.components.UnityHubInlineFeedback
import com.unityhub.app.ui.components.UnityHubLabeledTextField
import com.unityhub.app.ui.components.UnityHubSectionChip
import com.unityhub.app.ui.components.UnityHubSectionTone
import com.unityhub.app.ui.components.UnityHubSurfaceCard

@Composable
fun SongPracticeModeDialog(
    song: SongDto,
    organizationId: String,
    userId: String,
    canManage: Boolean,
    sections: List<SongPracticeSection>,
    chartDocument: ChordProDocument?,
    transpose: Int,
    displayKey: String?,
    displayTimeSignature: String,
    chartScale: Float,
    onDismiss: () -> Unit,
    onSongUpdated: (SongDto) -> Unit,
    onTempoSaved: (Int) -> Unit,
    onJumpToSection: (Int) -> Unit
) {
    val context = LocalContext.current
    val repository = remember { SongRepository(SupabaseClientProvider.client) }
    val scope = rememberCoroutineScope()
    var audioPath by remember(song.id) { mutableStateOf(song.referenceAudioPath) }
    var youtubeUrl by remember(song.id) { mutableStateOf(song.referenceYoutubeUrl.orEmpty()) }
    var youtubeDraft by remember(song.id) { mutableStateOf(song.referenceYoutubeUrl.orEmpty()) }
    var signedAudioUrl by remember(song.id) { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf("") }
    var tapTimes by remember { mutableStateOf<List<Long>>(emptyList()) }
    var tappedBpm by rememberSaveable(song.id) { mutableIntStateOf(song.tempo ?: chartDocument?.tempo ?: 0) }
    var practiceTranspose by rememberSaveable(song.id) { mutableIntStateOf(transpose) }
    var practiceChartScale by rememberSaveable(song.id) { mutableFloatStateOf(chartScale) }
    // Audio playback is transient and must never be restored after process recreation.
    var metronomeRunning by remember(song.id) { mutableStateOf(false) }
    var metronomeBeat by remember { mutableIntStateOf(0) }
    var practiceHeaderVisible by rememberSaveable(song.id) { mutableStateOf(true) }
    var practiceEntryReady by remember(song.id) { mutableStateOf(false) }
    val practiceHeaderHeight by animateDpAsState(
        targetValue = if (practiceHeaderVisible) 340.dp else 0.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "practice-header"
    )
    val chartLineRequesters = remember(chartDocument) {
        chartDocument?.lines?.indices?.associateWith { BringIntoViewRequester() }.orEmpty()
    }
    LaunchedEffect(song.id) {
        withFrameNanos { }
        practiceEntryReady = true
    }
    val toneGenerator = remember(song.id) {
        runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 64) }.getOrNull()
    }
    val downbeatToneGenerator = remember(song.id) {
        runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 100) }.getOrNull()
    }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(toneGenerator, downbeatToneGenerator, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                metronomeRunning = false
                metronomeBeat = 0
                toneGenerator?.stopTone()
                downbeatToneGenerator?.stopTone()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            toneGenerator?.stopTone()
            toneGenerator?.release()
            downbeatToneGenerator?.stopTone()
            downbeatToneGenerator?.release()
        }
    }

    LaunchedEffect(metronomeRunning, tappedBpm, toneGenerator) {
        val generator = toneGenerator ?: return@LaunchedEffect
        if (!metronomeRunning) return@LaunchedEffect
        val intervalNanos = MetronomeTimingRules.intervalNanos(tappedBpm)
            ?: return@LaunchedEffect
        var beat = 0
        var nextTickNanos = SystemClock.elapsedRealtimeNanos()
        while (isActive) {
            val now = SystemClock.elapsedRealtimeNanos()
            if (now >= nextTickNanos) {
                val isDownbeat = beat % 4 == 0
                val tickGenerator = if (isDownbeat) downbeatToneGenerator ?: generator else generator
                tickGenerator.startTone(
                    if (isDownbeat) ToneGenerator.TONE_PROP_BEEP2 else ToneGenerator.TONE_PROP_BEEP,
                    65
                )
                metronomeBeat = (beat % 4) + 1
                beat += 1
                nextTickNanos += intervalNanos
                if (now - nextTickNanos > intervalNanos) {
                    nextTickNanos = now + intervalNanos
                }
            } else {
                val waitMillis = ((nextTickNanos - now) / 1_000_000L).coerceIn(1L, 25L)
                delay(waitMillis)
            }
        }
    }

    LaunchedEffect(audioPath) {
        signedAudioUrl = null
        if (!audioPath.isNullOrBlank()) {
            runCatching { repository.createReferenceAudioUrl(audioPath!!) }
                .onSuccess { signedAudioUrl = it }
                .onFailure { feedback = "The reference audio could not be loaded. Check your connection." }
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                busy = true
                feedback = ""
                try {
                    val mimeType = context.contentResolver.getType(uri)
                        ?: inferAudioMimeType(uri.lastPathSegment.orEmpty())
                    val bytes = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            val output = ByteArrayOutputStream()
                            val buffer = ByteArray(16 * 1024)
                            var total = 0
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                total += count
                                require(total <= 20 * 1024 * 1024) {
                                    "Reference MP3 must be 20 MB or smaller."
                                }
                                output.write(buffer, 0, count)
                            }
                            output.toByteArray()
                        } ?: error("The selected audio file could not be opened.")
                    }
                    val fileName = uri.lastPathSegment.orEmpty()
                        .substringAfterLast('/')
                        .substringAfterLast(':')
                        .ifBlank { "reference-audio.mp3" }
                    val path = repository.uploadReferenceAudio(
                        organizationId = organizationId,
                        songId = song.id,
                        fileName = fileName,
                        mimeType = mimeType,
                        bytes = bytes
                    )
                    repository.updatePracticeReference(
                        organizationId = organizationId,
                        songId = song.id,
                        userId = userId,
                        referenceAudioPath = path,
                        referenceYoutubeUrl = youtubeUrl.takeIf(String::isNotBlank)
                    )
                    audioPath = path
                    onSongUpdated(song.copy(
                        referenceAudioPath = path,
                        referenceYoutubeUrl = youtubeUrl.takeIf(String::isNotBlank)
                    ))
                    feedback = "Reference audio saved."
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (exception: Exception) {
                    feedback = exception.message ?: "The reference audio could not be uploaded."
                } finally {
                    busy = false
                }
            }
        }
    }

    Dialog(
        onDismissRequest = {
            metronomeRunning = false
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(0.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Box(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Practice Mode", style = MaterialTheme.typography.titleLarge)
                        Text(
                            listOf(song.title, song.artist.takeIf(String::isNotBlank))
                                .filterNotNull().joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = {
                        metronomeRunning = false
                        onDismiss()
                    }) { Text("Back to chart") }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = { practiceHeaderVisible = !practiceHeaderVisible }) {
                        Text(if (practiceHeaderVisible) "Hide controls" else "Show controls")
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(practiceHeaderHeight)
                        .clipToBounds()
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                UnityHubSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Performance settings", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text("Key", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    ChordTransposer.transposeKey(
                                        displayKey ?: song.keySignature,
                                        practiceTranspose - transpose
                                    ) ?: "—",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text("Time signature", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(displayTimeSignature.ifBlank { "—" }, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Transpose", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                            OutlinedButton(
                                onClick = { practiceTranspose = (practiceTranspose - 1).coerceAtLeast(-11) },
                                enabled = practiceTranspose > -11
                            ) { Text("−") }
                            Text(
                                if (practiceTranspose > 0) "+$practiceTranspose" else practiceTranspose.toString(),
                                style = MaterialTheme.typography.titleSmall
                            )
                            OutlinedButton(
                                onClick = { practiceTranspose = (practiceTranspose + 1).coerceAtMost(11) },
                                enabled = practiceTranspose < 11
                            ) { Text("+") }
                        }
                        Text("Chart text size · " + (practiceChartScale * 100).toInt() + "%", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = practiceChartScale,
                            onValueChange = { practiceChartScale = it.coerceIn(0.8f, 1.5f) },
                            valueRange = 0.8f..1.5f
                        )
                    }
                }

                Text("Reference recording", style = MaterialTheme.typography.titleMedium)
                when {
                    signedAudioUrl != null -> ReferenceAudioPlayer(
                        url = signedAudioUrl!!,
                        modifier = Modifier.fillMaxWidth()
                    )
                    !audioPath.isNullOrBlank() -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator()
                        Text("Preparing your saved audio…", modifier = Modifier.padding(start = 10.dp))
                    }
                    else -> Text(
                        "Upload an MP3 reference recording (up to 20 MB) to play and loop it alongside the chart.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (canManage) {
                    OutlinedButton(
                        onClick = { audioPicker.launch(arrayOf("audio/*")) },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (audioPath.isNullOrBlank()) "Upload reference audio" else "Replace reference audio")
                    }
                }

                Text("YouTube reference", style = MaterialTheme.typography.titleMedium)
                UnityHubLabeledTextField(
                    value = youtubeDraft,
                    onValueChange = { youtubeDraft = it.take(512) },
                    label = "YouTube video link",
                    enabled = canManage && !busy,
                    placeholder = "https://youtu.be/…"
                )
                if (canManage) {
                    Button(
                        onClick = {
                            val candidate = youtubeDraft.trim()
                            if (candidate.isNotBlank() && SongPracticeRules.youtubeVideoId(candidate) == null) {
                                feedback = "Enter a valid YouTube video link."
                            } else {
                                scope.launch {
                                    busy = true
                                    runCatching {
                                        repository.updatePracticeReference(
                                            organizationId, song.id, userId, audioPath,
                                            candidate.takeIf(String::isNotBlank)
                                        )
                                    }.onSuccess {
                                        youtubeUrl = candidate
                                        val updated = song.copy(
                                            referenceAudioPath = audioPath,
                                            referenceYoutubeUrl = candidate.takeIf(String::isNotBlank)
                                        )
                                        onSongUpdated(updated)
                                        feedback = "YouTube reference saved."
                                    }.onFailure {
                                        feedback = it.message ?: "YouTube reference could not be saved."
                                    }
                                    busy = false
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !busy && youtubeDraft.trim() != song.referenceYoutubeUrl.orEmpty()
                    ) { Text("Save YouTube link") }
                }
                SongPracticeYouTubePlayer(url = youtubeUrl)

                    }
                }
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                if (sections.isNotEmpty()) {
                    Text("Song sections", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        sections.forEach { section ->
                            val tone = when (section.label.substringBefore(' ').lowercase()) {
                                "verse", "intro", "outro" -> UnityHubSectionTone.Primary
                                "chorus", "pre-chorus" -> UnityHubSectionTone.Secondary
                                else -> UnityHubSectionTone.Tertiary
                            }
                            UnityHubSectionChip(
                                label = section.label,
                                tone = tone,
                                onClick = {
                                    chartLineRequesters[section.firstLineIndex]?.let { requester ->
                                        scope.launch { requester.bringIntoView() }
                                    }
                                }
                            )
                        }
                    }
                }

                UnityHubSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp),
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Song chart", style = MaterialTheme.typography.titleMedium)
                        if (chartDocument?.lines.isNullOrEmpty()) {
                            Text(
                                "The chart is not available yet. Return to the song chart and try again.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                        } else {
                            chartDocument!!.lines.forEachIndexed { index, line ->
                                val requester = chartLineRequesters[index]
                                key("practice-chart-line-$index") {
                                    if (requester != null) {
                                        Box(Modifier.bringIntoViewRequester(requester)) {
                                            ChordProChartLine(
                                                line = line,
                                                transpose = practiceTranspose,
                                                scale = practiceChartScale
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                UnityHubSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp),
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Tempo", style = MaterialTheme.typography.titleMedium)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (tappedBpm > 0) "$tappedBpm BPM" else "No tempo set",
                                    style = MaterialTheme.typography.headlineSmall
                                )
                                Text(
                                    if (tapTimes.size < 2) "Tap in time with the song" else "Tap tempo calculated from your last taps",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(onClick = {
                                val now = SystemClock.elapsedRealtime()
                                val updated = if (tapTimes.lastOrNull()?.let { now - it > 2_500L } == true) {
                                    listOf(now)
                                } else {
                                    (tapTimes + now).takeLast(7)
                                }
                                tapTimes = updated
                                TapTempoRules.calculateBpm(updated)?.let { tappedBpm = it }
                            }) { Text("Tap") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(onClick = {
                                tapTimes = emptyList()
                                tappedBpm = song.tempo ?: chartDocument?.tempo ?: 0
                            }) { Text("Reset taps") }
                            Button(
                                onClick = {
                                    val value = tappedBpm
                                    if (value in 20..300 && canManage) {
                                        scope.launch {
                                            busy = true
                                            runCatching { repository.updateSongTempo(organizationId, song.id, userId, value) }
                                                .onSuccess {
                                                    onTempoSaved(value)
                                                    feedback = "Song tempo updated to $value BPM."
                                                }
                                                .onFailure { feedback = it.message ?: "Tempo could not be saved." }
                                            busy = false
                                        }
                                    }
                                },
                                enabled = canManage && tappedBpm in 20..300 && tappedBpm != song.tempo && !busy
                            ) { Text("Save BPM") }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Metronome", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    when {
                                        toneGenerator == null -> "Audio is unavailable on this device"
                                        metronomeRunning -> "Playing · Beat $metronomeBeat of 4"
                                        tappedBpm !in 20..300 -> "Set a tempo from 20 to 300 BPM"
                                        else -> "Ready · $tappedBpm BPM"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = {
                                    if (metronomeRunning) {
                                        metronomeRunning = false
                                        metronomeBeat = 0
                                        toneGenerator?.stopTone()
                                        downbeatToneGenerator?.stopTone()
                                    } else if (tappedBpm in 20..300 && toneGenerator != null) {
                                        metronomeBeat = 0
                                        metronomeRunning = true
                                    }
                                },
                                enabled = metronomeRunning || (toneGenerator != null && tappedBpm in 20..300)
                            ) {
                                Text(if (metronomeRunning) "Stop" else "Start")
                            }
                        }
                    }
                }

                if (busy) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator()
                        Text("Saving…", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (feedback.isNotBlank()) {
                    UnityHubInlineFeedback(
                        message = feedback,
                        tone = if (feedback.contains("could not", ignoreCase = true) ||
                            feedback.contains("valid", ignoreCase = true) || feedback.contains("must be", ignoreCase = true)
                        ) UnityHubFeedbackTone.Error else UnityHubFeedbackTone.Success
                    )
                }                }
            }
            if (!practiceEntryReady) {
                Box(
                    modifier = Modifier.matchParentSize().background(MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator()
                        Text("Preparing practice mode", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            }
        }
    }
}
}

@Composable
private fun ReferenceAudioPlayer(url: String, modifier: Modifier = Modifier) {
    var player by remember(url) { mutableStateOf<MediaPlayer?>(null) }
    var prepared by remember(url) { mutableStateOf(false) }
    var playing by remember(url) { mutableStateOf(false) }
    var loading by remember(url) { mutableStateOf(true) }
    var durationMs by remember(url) { mutableIntStateOf(0) }
    var positionMs by remember(url) { mutableIntStateOf(0) }
    var loopEnabled by rememberSaveable(url) { mutableStateOf(true) }
    var loopStartMs by rememberSaveable(url) { mutableIntStateOf(0) }
    var loopEndMs by rememberSaveable(url) { mutableIntStateOf(0) }
    var hasLoopStart by rememberSaveable(url) { mutableStateOf(false) }
    var hasLoopEnd by rememberSaveable(url) { mutableStateOf(false) }
    var playerError by remember(url) { mutableStateOf("") }

    LaunchedEffect(url) {
        val nextPlayer = MediaPlayer()
        player = nextPlayer
        nextPlayer.setOnPreparedListener { readyPlayer ->
            durationMs = readyPlayer.duration.coerceAtLeast(0)
            loading = false
            prepared = true
            readyPlayer.isLooping = loopEnabled && !(hasLoopStart && hasLoopEnd && loopEndMs > loopStartMs)
        }
        nextPlayer.setOnCompletionListener {
            playing = false
            positionMs = durationMs
        }
        nextPlayer.setOnErrorListener { _, _, _ ->
            playerError = "This audio file could not be played. Try uploading the MP3 again."
            loading = false
            prepared = false
            playing = false
            true
        }
        try {
            nextPlayer.setDataSource(url)
            nextPlayer.prepareAsync()
        } catch (_: Exception) {
            playerError = "The reference recording could not be opened."
            loading = false
        }
    }

    DisposableEffect(url) {
        onDispose {
            runCatching { player?.stop() }
            runCatching { player?.release() }
            player = null
        }
    }

    LaunchedEffect(player, playing, loopEnabled, loopStartMs, loopEndMs, hasLoopStart, hasLoopEnd) {
        while (playing) {
            val current = runCatching { player?.currentPosition ?: 0 }.getOrDefault(0)
            positionMs = current
            if (loopEnabled && hasLoopStart && hasLoopEnd &&
                loopEndMs > loopStartMs && current >= loopEndMs
            ) {
                player?.seekTo(loopStartMs)
            }
            delay(200)
        }
    }

    LaunchedEffect(player, loopEnabled, hasLoopStart, hasLoopEnd, loopStartMs, loopEndMs, prepared) {
        if (prepared) {
            player?.isLooping = loopEnabled && !(hasLoopStart && hasLoopEnd && loopEndMs > loopStartMs)
        }
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when {
            loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator()
                Text("Loading reference audio…", modifier = Modifier.padding(start = 10.dp))
            }
            playerError.isNotBlank() -> Text(playerError, color = MaterialTheme.colorScheme.error)
            prepared -> {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val current = player ?: return@Button
                            if (playing) {
                                current.pause()
                                playing = false
                            } else {
                                if (positionMs >= durationMs) current.seekTo(
                                    if (loopEnabled && hasLoopStart && hasLoopEnd) loopStartMs else 0
                                )
                                current.start()
                                playing = true
                            }
                        }
                    ) { Text(if (playing) "Pause" else "Play") }
                    Text(
                        formatPracticeTime(positionMs) + " / " + formatPracticeTime(durationMs),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                Slider(
                    value = positionMs.toFloat().coerceIn(0f, durationMs.toFloat().coerceAtLeast(1f)),
                    onValueChange = { positionMs = it.toInt() },
                    onValueChangeFinished = { player?.seekTo(positionMs) },
                    valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
                    enabled = durationMs > 0
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    UnityHubFilterChip(label = if (loopEnabled) "Loop on" else "Loop off", selected = loopEnabled, onClick = { loopEnabled = !loopEnabled })
                    OutlinedButton(onClick = {
                        loopStartMs = positionMs
                        hasLoopStart = true
                        if (hasLoopEnd && loopEndMs <= loopStartMs) hasLoopEnd = false
                    }) { Text("Set A") }
                    OutlinedButton(onClick = {
                        loopEndMs = positionMs
                        hasLoopEnd = true
                        if (hasLoopStart && loopEndMs <= loopStartMs) hasLoopStart = false
                    }, enabled = hasLoopStart) { Text("Set B") }
                }
                if (hasLoopStart || hasLoopEnd) {
                    Text(
                        "Loop range · A " + (if (hasLoopStart) formatPracticeTime(loopStartMs) else "—") +
                            "  B " + (if (hasLoopEnd) formatPracticeTime(loopEndMs) else "—"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = {
                        hasLoopStart = false
                        hasLoopEnd = false
                        loopStartMs = 0
                        loopEndMs = 0
                    }) { Text("Clear A/B loop") }
                }
            }
        }
    }
}

@Composable
private fun SongPracticeYouTubePlayer(url: String) {
    val videoId = remember(url) { SongPracticeRules.youtubeVideoId(url) }
    val context = LocalContext.current
    if (videoId != null) {
        // YouTube requires an HTTPS Referer containing the app ID. Supplying
        // YouTube's own host here does not identify UnityHub to the player.
        val appOrigin = remember(context.packageName) { "https://${context.packageName}" }
        val appReferer = remember(appOrigin) { "$appOrigin/" }
        val html = remember(videoId, appOrigin) {
            """
            <!doctype html>
            <html><head><meta name="viewport" content="width=device-width, initial-scale=1.0"></head>
            <body style="margin:0;background:#000;">
            <iframe width="100%" height="220"
              src="https://www.youtube.com/embed/$videoId?playsinline=1&loop=1&playlist=$videoId&enablejsapi=1&origin=${Uri.encode(appOrigin)}"
              title="YouTube reference recording" frameborder="0"
              allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share"
              referrerpolicy="strict-origin-when-cross-origin" allowfullscreen></iframe>
            </body></html>
            """.trimIndent()
        }
        AndroidView(
            modifier = Modifier.fillMaxWidth().height(220.dp),
            factory = { context ->
                WebView(context).apply {
                    webViewClient = WebViewClient()
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = true
                    tag = videoId
                    loadDataWithBaseURL(appReferer, html, "text/html", "UTF-8", null)
                }
            },
            update = { webView ->
                if (webView.tag != videoId) {
                    webView.tag = videoId
                    webView.loadDataWithBaseURL(appReferer, html, "text/html", "UTF-8", null)
                }
            }
        )
        TextButton(
            onClick = {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=$videoId"))
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Open in YouTube") }
    } else if (url.isNotBlank()) {
        Text("The saved YouTube link is not valid.", color = MaterialTheme.colorScheme.error)
    }
}

private fun inferAudioMimeType(fileName: String): String = when (
    fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
) {
    "mp3" -> "audio/mpeg"
    "m4a", "mp4" -> "audio/mp4"
    "aac" -> "audio/aac"
    "wav" -> "audio/wav"
    "ogg" -> "audio/ogg"
    else -> "application/octet-stream"
}

private fun formatPracticeTime(milliseconds: Int): String {
    val totalSeconds = (milliseconds / 1_000).coerceAtLeast(0)
    return "%d:%02d".format(Locale.ROOT, totalSeconds / 60, totalSeconds % 60)
}
