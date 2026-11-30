package com.unityhub.app.ui

import android.media.AudioManager
import android.media.MediaPlayer
import android.media.ToneGenerator
import android.os.SystemClock
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.unityhub.app.data.SongPracticeRules
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.concurrent.atomic.AtomicReference

@Composable
internal fun SongPracticePanel(
    songId: String,
    audioUrl: String?,
    audioLoading: Boolean,
    audioLoadFailed: Boolean,
    youtubeUrl: String?,
    initialBpm: Int?
) {
    val youtubeId = remember(youtubeUrl) { youtubeUrl?.let(SongPracticeRules::youtubeVideoId) }
    var selectedSource by remember(songId) {
        mutableStateOf(if (audioUrl != null) "mp3" else "youtube")
    }
    var loopEnabled by remember(songId) { mutableStateOf(false) }
    var isPrepared by remember(songId) { mutableStateOf(false) }
    var isPlaying by remember(songId) { mutableStateOf(false) }
    var playerDuration by remember(songId) { mutableIntStateOf(0) }
    var playerPosition by remember(songId) { mutableIntStateOf(0) }
    var loopStart by remember(songId) { mutableIntStateOf(0) }
    var loopEnd by remember(songId) { mutableIntStateOf(0) }
    var loopMessage by remember(songId) { mutableStateOf("") }
    val playerRef = remember(songId) { AtomicReference<MediaPlayer?>(null) }
    var bpm by remember(songId) {
        mutableIntStateOf((initialBpm ?: 72).coerceIn(30, 240))
    }
    var metronomeEnabled by remember(songId) { mutableStateOf(false) }
    val tapTimes = remember(songId) { mutableStateListOf<Long>() }
    val toneGenerator = remember(songId) { ToneGenerator(AudioManager.STREAM_MUSIC, 80) }
    var youtubeWebView by remember(songId) { mutableStateOf<WebView?>(null) }
    val currentYoutubeWebView by rememberUpdatedState(youtubeWebView)

    LaunchedEffect(audioUrl, youtubeId) {
        if (audioUrl != null && youtubeId == null && selectedSource == "youtube") {
            selectedSource = "mp3"
        }
    }

    DisposableEffect(songId) {
        onDispose {
            playerRef.getAndSet(null)?.let { player ->
                runCatching { player.stop() }
                runCatching { player.release() }
            }
            currentYoutubeWebView?.let { view ->
                runCatching { view.stopLoading() }
                runCatching { view.loadUrl("about:blank") }
                runCatching { view.destroy() }
            }
            runCatching { toneGenerator.release() }
        }
    }

    LaunchedEffect(audioUrl, selectedSource, songId) {
        playerRef.getAndSet(null)?.let { player ->
            runCatching { player.stop() }
            runCatching { player.release() }
        }
        isPrepared = false
        isPlaying = false
        playerDuration = 0
        playerPosition = 0
        if (selectedSource == "mp3" && !audioUrl.isNullOrBlank()) {
            runCatching {
                MediaPlayer().also { player ->
                    playerRef.set(player)
                    player.setOnPreparedListener { readyPlayer ->
                        playerDuration = readyPlayer.duration.coerceAtLeast(0)
                        isPrepared = true
                    }
                    player.setOnCompletionListener {
                        isPlaying = false
                        playerPosition = playerDuration
                    }
                    player.setOnErrorListener { _, _, _ ->
                        isPrepared = false
                        isPlaying = false
                        loopMessage = "The MP3 could not be played. Check the connection and try again."
                        true
                    }
                    player.setDataSource(audioUrl)
                    player.prepareAsync()
                }
            }.onFailure {
                isPrepared = false
                loopMessage = "The MP3 could not be opened. Check the connection and try again."
            }
        }
    }

    LaunchedEffect(isPlaying, isPrepared, loopEnabled, loopStart, loopEnd, songId) {
        while (isActive && isPlaying && isPrepared) {
            val player = playerRef.get()
            if (player != null) {
                val position = runCatching { player.currentPosition }.getOrDefault(playerPosition)
                if (loopEnabled && loopEnd > loopStart && position >= loopEnd) {
                    runCatching { player.seekTo(loopStart) }
                    playerPosition = loopStart
                } else {
                    playerPosition = position
                }
            }
            delay(180)
        }
    }

    LaunchedEffect(metronomeEnabled, bpm, songId) {
        while (isActive && metronomeEnabled) {
            runCatching { toneGenerator.startTone(ToneGenerator.TONE_PROP_BEEP, 70) }
            delay((60_000L / bpm.coerceIn(30, 240)).coerceAtLeast(1L))
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Practice mode", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Play a reference, jump between song sections, and rehearse at a steady tempo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (audioUrl != null && youtubeId != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = selectedSource == "mp3", onClick = { selectedSource = "mp3" }, label = { Text("MP3") })
                    FilterChip(selected = selectedSource == "youtube", onClick = { selectedSource = "youtube" }, label = { Text("YouTube") })
                }
            }

            when (selectedSource) {
                "mp3" -> {
                    when {
                        audioLoading -> Text("Preparing reference MP3…", style = MaterialTheme.typography.bodySmall)
                        audioLoadFailed -> Text(
                            "The private MP3 could not be opened. Refresh the song or ask an editor to upload it again.",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                        audioUrl.isNullOrBlank() -> Text(
                            "No MP3 attached. Edit this song to upload a reference recording.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                        else -> {
                            Text("${formatAudioTime(playerPosition)} / ${formatAudioTime(playerDuration)}", style = MaterialTheme.typography.labelMedium)
                            Slider(
                                value = if (playerDuration > 0) playerPosition.toFloat().coerceIn(0f, playerDuration.toFloat()) else 0f,
                                onValueChange = { playerPosition = it.toInt() },
                                onValueChangeFinished = {
                                    if (isPrepared) runCatching { playerRef.get()?.seekTo(playerPosition) }
                                },
                                valueRange = 0f..playerDuration.coerceAtLeast(1).toFloat(),
                                enabled = isPrepared && playerDuration > 0
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        val player = playerRef.get()
                                        if (player != null && isPrepared) runCatching {
                                            if (isPlaying) { player.pause(); isPlaying = false }
                                            else { player.start(); isPlaying = true }
                                        }
                                    },
                                    enabled = isPrepared
                                ) {
                                    androidx.compose.material3.Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null)
                                    Text(if (isPlaying) "Pause" else "Play")
                                }
                                FilterChip(
                                    selected = loopEnabled,
                                    onClick = {
                                        val enableLoop = !loopEnabled
                                        loopEnabled = enableLoop
                                        runCatching { playerRef.get()?.isLooping = enableLoop && loopEnd <= loopStart }
                                        loopMessage = if (!enableLoop) "" else "Set A and B points to repeat a section, or repeat the full track."
                                    },
                                    label = { Text(if (loopEnabled) "A/B loop on" else "Loop") },
                                    enabled = isPrepared
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = {
                                    loopStart = playerPosition.coerceIn(0, playerDuration)
                                    loopMessage = "Loop start set at ${formatAudioTime(loopStart)}."
                                }, enabled = isPrepared) { Text("Set A") }
                                TextButton(onClick = {
                                    if (playerPosition > loopStart) {
                                        loopEnd = playerPosition
                                        loopEnabled = true
                                        runCatching { playerRef.get()?.isLooping = false }
                                        loopMessage = "Repeating ${formatAudioTime(loopStart)}–${formatAudioTime(loopEnd)}."
                                    } else loopMessage = "Set B after A to create a valid loop."
                                }, enabled = isPrepared) { Text("Set B") }
                                TextButton(onClick = {
                                    loopStart = 0
                                    loopEnd = 0
                                    loopEnabled = false
                                    runCatching { playerRef.get()?.isLooping = false }
                                    loopMessage = "Loop points cleared."
                                }, enabled = loopStart != 0 || loopEnd != 0 || loopEnabled) { Text("Clear") }
                            }
                            if (loopMessage.isNotBlank()) {
                                Text(loopMessage, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                else -> {
                    if (youtubeId == null) {
                        Text("No valid YouTube reference is attached. Add a YouTube link in Edit Song.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    } else {
                        AndroidView(
                            modifier = Modifier.fillMaxWidth().height(220.dp),
                            factory = { context ->
                                WebView(context).apply {
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.mediaPlaybackRequiresUserGesture = true
                                    webChromeClient = WebChromeClient()
                                    webViewClient = WebViewClient()
                                    setBackgroundColor(android.graphics.Color.BLACK)
                                    youtubeWebView = this
                                    tag = loopEnabled
                                    loadDataWithBaseURL("https://www.youtube.com", youtubeEmbedHtml(youtubeId, loopEnabled), "text/html", "UTF-8", null)
                                }
                            },
                            update = { view ->
                                if (view.tag != loopEnabled) {
                                    view.tag = loopEnabled
                                    view.loadDataWithBaseURL(
                                        "https://www.youtube.com",
                                        youtubeEmbedHtml(youtubeId, loopEnabled),
                                        "text/html",
                                        "UTF-8",
                                        null
                                    )
                                }
                            }
                        )
                        FilterChip(selected = loopEnabled, onClick = { loopEnabled = !loopEnabled }, label = { Text(if (loopEnabled) "Repeat video on" else "Repeat video off") })
                        Text("YouTube video plays inside its official player. UnityHub does not extract its audio.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            androidx.compose.material3.HorizontalDivider()
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Metronome", style = MaterialTheme.typography.titleSmall)
                    Text("$bpm BPM", style = MaterialTheme.typography.headlineSmall)
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Button(onClick = { metronomeEnabled = !metronomeEnabled }) { Text(if (metronomeEnabled) "Stop" else "Start") }
                    TextButton(onClick = {
                        val now = SystemClock.elapsedRealtime()
                        if (tapTimes.isNotEmpty() && now - tapTimes.last() > 2_000L) tapTimes.clear()
                        tapTimes.add(now)
                        while (tapTimes.size > 5) tapTimes.removeAt(0)
                        val intervals = tapTimes.zipWithNext { first, second -> second - first }
                        SongPracticeRules.bpmFromTapIntervals(intervals)?.let { bpm = it }
                    }) { Text("Tap tempo") }
                }
            }
            Slider(value = bpm.toFloat(), onValueChange = { bpm = it.toInt().coerceIn(30, 240) }, valueRange = 30f..240f)
            Text("Tap a steady beat three or more times to calculate tempo.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun formatAudioTime(milliseconds: Int): String {
    val totalSeconds = (milliseconds / 1_000).coerceAtLeast(0)
    return "${totalSeconds / 60}:${(totalSeconds % 60).toString().padStart(2, '0')}"
}

private fun youtubeEmbedHtml(videoId: String, loopEnabled: Boolean): String = """
    <!doctype html>
    <html>
    <head>
      <meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1">
      <style>html, body { margin: 0; padding: 0; background: #000; overflow: hidden; } #player { width: 100%; height: 220px; }</style>
    </head>
    <body>
      <div id="player"></div>
      <script>
        var tag = document.createElement('script');
        tag.src = "https://www.youtube.com/iframe_api";
        document.getElementsByTagName('script')[0].parentNode.insertBefore(tag, document.getElementsByTagName('script')[0]);
        var practicePlayer;
        function onYouTubeIframeAPIReady() {
          practicePlayer = new YT.Player('player', {
            height: '220', width: '100%', videoId: '$videoId',
            playerVars: { playsinline: 1, rel: 0, controls: 1, loop: ${if (loopEnabled) 1 else 0}, playlist: '$videoId' }
          });
        }
      </script>
    </body>
    </html>
""".trimIndent()
