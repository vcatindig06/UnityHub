package com.unityhub.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

internal data class ChordQuality(
    val label: String,
    val suffix: String,
    val intervals: List<Int>
)

internal data class GuitarVoicing(
    val frets: List<Int>,
    val firstFret: Int
)

internal val studioRoots = listOf("C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B")
internal val studioFlatRoots = listOf("C", "D♭", "D", "E♭", "E", "F", "G♭", "G", "A♭", "A", "B♭", "B")
internal fun studioRootLabel(rootIndex: Int, preferFlats: Boolean): String =
    (if (preferFlats) studioFlatRoots else studioRoots)[rootIndex.coerceIn(0, 11)]

private val guitarFingerColors = listOf(
    Color(0xFFE6A23C),
    Color(0xFF2BA7D8),
    Color(0xFFC754C7),
    Color(0xFF8BBA62),
    Color(0xFFE07A55),
    Color(0xFF6F85D9)
)
internal val studioQualities = listOf(
    ChordQuality("Major", "", listOf(0, 4, 7)),
    ChordQuality("Minor", "m", listOf(0, 3, 7)),
    ChordQuality("5", "5", listOf(0, 7)),
    ChordQuality("sus2", "sus2", listOf(0, 2, 7)),
    ChordQuality("sus4", "sus4", listOf(0, 5, 7)),
    ChordQuality("dim", "dim", listOf(0, 3, 6)),
    ChordQuality("aug", "aug", listOf(0, 4, 8)),
    ChordQuality("6", "6", listOf(0, 4, 7, 9)),
    ChordQuality("m6", "m6", listOf(0, 3, 7, 9)),
    ChordQuality("7", "7", listOf(0, 4, 7, 10)),
    ChordQuality("maj7", "maj7", listOf(0, 4, 7, 11)),
    ChordQuality("m7", "m7", listOf(0, 3, 7, 10)),
    ChordQuality("mMaj7", "mMaj7", listOf(0, 3, 7, 11)),
    ChordQuality("dim7", "dim7", listOf(0, 3, 6, 9)),
    ChordQuality("m7♭5", "m7♭5", listOf(0, 3, 6, 10)),
    ChordQuality("add9", "add9", listOf(0, 4, 7, 14)),
    ChordQuality("9", "9", listOf(0, 4, 7, 10, 14)),
    ChordQuality("maj9", "maj9", listOf(0, 4, 7, 11, 14)),
    ChordQuality("m9", "m9", listOf(0, 3, 7, 10, 14)),
    ChordQuality("11", "11", listOf(0, 4, 7, 10, 14, 17)),
    ChordQuality("6/9", "6/9", listOf(0, 4, 7, 9, 14)),
    ChordQuality("add11", "add11", listOf(0, 4, 7, 17)),
    ChordQuality("add13", "add13", listOf(0, 4, 7, 21)),
    ChordQuality("9sus4", "9sus4", listOf(0, 5, 7, 10, 14)),
    ChordQuality("7♭5", "7♭5", listOf(0, 4, 6, 10)),
    ChordQuality("7♯5", "7♯5", listOf(0, 4, 8, 10)),
    ChordQuality("7♭9", "7♭9", listOf(0, 4, 7, 10, 13)),
    ChordQuality("7♯9", "7♯9", listOf(0, 4, 7, 10, 15)),
    ChordQuality("7♯11", "7♯11", listOf(0, 4, 7, 10, 18)),
    ChordQuality("7♭13", "7♭13", listOf(0, 4, 7, 10, 20)),
    ChordQuality("maj11", "maj11", listOf(0, 4, 7, 11, 14, 17)),
    ChordQuality("m11", "m11", listOf(0, 3, 7, 10, 14, 17)),
    ChordQuality("maj13", "maj13", listOf(0, 4, 7, 11, 14, 21)),
    ChordQuality("m13", "m13", listOf(0, 3, 7, 10, 14, 21)),
    ChordQuality("13", "13", listOf(0, 4, 7, 10, 14, 21)),
    ChordQuality("add2", "add2", listOf(0, 2, 4, 7)),
    ChordQuality("add4", "add4", listOf(0, 4, 5, 7)),
    ChordQuality("m(add9)", "m(add9)", listOf(0, 3, 7, 14)),
    ChordQuality("m(add11)", "m(add11)", listOf(0, 3, 7, 17)),
    ChordQuality("m(add13)", "m(add13)", listOf(0, 3, 7, 21)),
    ChordQuality("7sus2", "7sus2", listOf(0, 2, 7, 10)),
    ChordQuality("7sus4", "7sus4", listOf(0, 5, 7, 10)),
    ChordQuality("maj7♯5", "maj7♯5", listOf(0, 4, 8, 11)),
    ChordQuality("maj7♯11", "maj7♯11", listOf(0, 4, 7, 11, 18)),
    ChordQuality("mMaj9", "mMaj9", listOf(0, 3, 7, 11, 14)),
    ChordQuality("mMaj11", "mMaj11", listOf(0, 3, 7, 11, 14, 17)),
    ChordQuality("mMaj13", "mMaj13", listOf(0, 3, 7, 11, 14, 21)),
    ChordQuality("9♭5", "9♭5", listOf(0, 4, 6, 10, 14)),
    ChordQuality("9♯5", "9♯5", listOf(0, 4, 8, 10, 14)),
    ChordQuality("9♯11", "9♯11", listOf(0, 4, 7, 10, 14, 18)),
    ChordQuality("9♭13", "9♭13", listOf(0, 4, 7, 10, 14, 20)),
    ChordQuality("13♭9", "13♭9", listOf(0, 4, 7, 10, 13, 21)),
    ChordQuality("13♯11", "13♯11", listOf(0, 4, 7, 10, 18, 21)),
    ChordQuality("13♭13", "13♭13", listOf(0, 4, 7, 10, 14, 20))
)

private val guitarOpenMidi = listOf(40, 45, 50, 55, 59, 64)
private val noteNames = listOf("C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B")

@Composable
fun StudioScreen(
    organizationId: String,
    userId: String,
    role: String?,
    openFilesRequestId: Int = 0,
    modifier: Modifier = Modifier
) {
    var selectedDestination by rememberSaveable(organizationId) { mutableStateOf("chords") }

    LaunchedEffect(openFilesRequestId) {
        if (openFilesRequestId > 0) selectedDestination = "files"
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedDestination == "chords",
                onClick = { selectedDestination = "chords" },
                label = { Text("Chord charts") }
            )
            FilterChip(
                selected = selectedDestination == "files",
                onClick = { selectedDestination = "files" },
                label = { Text("Files") }
            )
        }
        when (selectedDestination) {
            "files" -> SharedFilesScreen(
                organizationId = organizationId,
                userId = userId,
                role = role,
                modifier = Modifier.fillMaxSize()
            )
            else -> ChordChartWorkspace(modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun ChordChartWorkspace(modifier: Modifier = Modifier) {
    var rootIndex by rememberSaveable { mutableIntStateOf(0) }
    var qualityIndex by rememberSaveable { mutableIntStateOf(0) }
    var instrument by rememberSaveable { mutableStateOf("guitar") }
    var variation by rememberSaveable { mutableIntStateOf(0) }
    var preferFlats by rememberSaveable { mutableStateOf(false) }

    val quality = studioQualities[qualityIndex]
    val selectedRootName = studioRootLabel(rootIndex, preferFlats)
    val chordName = selectedRootName + quality.suffix
    val pitchClasses = remember(rootIndex, qualityIndex) {
        quality.intervals.map { (rootIndex + it) % 12 }.toSet()
    }
    val guitarVoicings = remember(rootIndex, qualityIndex) {
        generateGuitarVoicings(rootIndex, quality.intervals)
    }
    val availableVoicings = guitarVoicings.take(6)
    val safeVariation = variation.coerceIn(0, (availableVoicings.size - 1).coerceAtLeast(0))

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(selected = instrument == "guitar", onClick = { instrument = "guitar"; variation = 0 }, label = { Text("Guitar") })
            FilterChip(selected = instrument == "piano", onClick = { instrument = "piano"; variation = 0 }, label = { Text("Piano") })
        }

        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                studioRoots.forEachIndexed { index, _ ->
                    FilterChip(
                        selected = rootIndex == index,
                        onClick = { rootIndex = index; variation = 0 },
                        label = { Text(studioRootLabel(index, preferFlats)) }
                    )
                }
                TextButton(
                    onClick = { preferFlats = !preferFlats },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Text(if (preferFlats) "♯" else "♭")
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            studioQualities.forEachIndexed { index, item ->
                FilterChip(
                    selected = qualityIndex == index,
                    onClick = { qualityIndex = index; variation = 0 },
                    label = { Text(item.label) }
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(chordName, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    if (instrument == "guitar") "Guitar · standard tuning" else "Piano · two-octave voicing",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (instrument == "guitar") {
                if (availableVoicings.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableVoicings.forEachIndexed { index, _ ->
                            FilterChip(
                                selected = safeVariation == index,
                                onClick = { variation = index },
                                label = { Text("Variation ${index + 1}") }
                            )
                        }
                    }
                    GuitarChordDiagram(
                        voicing = availableVoicings[safeVariation],
                        chordName = chordName,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp)
                    )
                } else {
                    Text(
                        "No playable guitar voicing was found for this chord.",
                        modifier = Modifier.padding(horizontal = 20.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (0 until pitchClasses.size.coerceIn(1, 6)).forEach { index ->
                        FilterChip(
                            selected = variation == index,
                            onClick = { variation = index },
                            label = {
                                Text(
                                    when (index) {
                                        0 -> "Root"
                                        1 -> "1st inv"
                                        2 -> "2nd inv"
                                        3 -> "3rd inv"
                                        4 -> "4th inv"
                                        else -> "5th inv"
                                    }
                                )
                            }
                        )
                    }
                }
                PianoChordDiagram(
                    intervals = quality.intervals,
                    rootIndex = rootIndex,
                    inversion = variation,
                    preferFlats = preferFlats,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)
                )
            }
        }
    }
}

@Composable
private fun GuitarChordDiagram(
    voicing: GuitarVoicing,
    chordName: String,
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.outlineVariant
    val activeColor = MaterialTheme.colorScheme.primary
    val textColor = MaterialTheme.colorScheme.onSurfaceVariant
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            "Variation shown · low E to high E",
            modifier = Modifier.align(Alignment.CenterHorizontally),
            style = MaterialTheme.typography.labelSmall,
            color = textColor
        )
        BoxWithConstraints(Modifier.fillMaxWidth().height(278.dp)) {
            val width = maxWidth
            val left = 34.dp
            val usableWidth = width - left - 12.dp
            val top = 40.dp
            val boardHeight = 206.dp
            val stringGap = usableWidth / 5
            val fretGap = boardHeight / 5
            val first = voicing.firstFret

            Canvas(Modifier.fillMaxSize()) {
                val x0 = left.toPx()
                val x1 = (left + usableWidth).toPx()
                val y0 = top.toPx()
                val y1 = (top + boardHeight).toPx()
                for (string in 0..5) {
                    val x = x0 + stringGap.toPx() * string
                    drawLine(lineColor, Offset(x, y0), Offset(x, y1), strokeWidth = if (string == 0) 4.dp.toPx() else 2.dp.toPx())
                }
                for (fret in 0..5) {
                    val y = y0 + fretGap.toPx() * fret
                    drawLine(lineColor, Offset(x0, y), Offset(x1, y), strokeWidth = if (fret == 0 && first == 1) 6.dp.toPx() else 2.dp.toPx())
                }
                voicing.frets.forEachIndexed { string, fret ->
                    if (fret >= first && fret < first + 5) {
                        val x = x0 + stringGap.toPx() * string
                        val y = y0 + fretGap.toPx() * (fret - first + 0.5f)
                        drawCircle(guitarFingerColors[string], radius = 10.dp.toPx(), center = Offset(x, y))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(start = left, end = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                voicing.frets.forEach { fret ->
                    Text(
                        when (fret) {
                            -1 -> "×"
                            0 -> "○"
                            else -> ""
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = textColor,
                        modifier = Modifier.width(stringGap)
                    )
                }
            }
            Column(
                modifier = Modifier.padding(top = top + 2.dp, start = 1.dp),
                verticalArrangement = Arrangement.spacedBy(fretGap - 15.dp)
            ) {
                (0..4).forEach { offset ->
                    Text(
                        (first + offset).toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = textColor
                    )
                }
            }
            voicing.frets.forEachIndexed { string, fret ->
                if (fret >= first && fret < first + 5) {
                    val x = left + stringGap * string
                    val y = top + fretGap * (fret - first + 0.5f)
                    Box(
                        modifier = Modifier.padding(start = x - 12.dp, top = y - 12.dp)
                            .size(24.dp).clip(CircleShape)
                            .background(guitarFingerColors[string])
                    )
                }
            }
        }
        Text(
            chordName,
            modifier = Modifier.align(Alignment.CenterHorizontally),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

internal fun pianoInversionMidiNotes(
    rootIndex: Int,
    intervals: List<Int>,
    inversion: Int
): List<Int> {
    val normalized = intervals.distinct().sorted()
    if (normalized.isEmpty()) return emptyList()
    val rotation = inversion.coerceIn(0, normalized.size - 1)
    val inverted = normalized.drop(rotation) + normalized.take(rotation).map { it + 12 }
    return inverted.map { 36 + rootIndex.coerceIn(0, 11) + it }.sorted()
}

@Composable
private fun PianoChordDiagram(
    intervals: List<Int>,
    rootIndex: Int,
    inversion: Int,
    preferFlats: Boolean,
    modifier: Modifier = Modifier
) {
    val naturalNotes = listOf(0, 2, 4, 5, 7, 9, 11)
    val whiteMidiNotes = remember {
        (0 until 21).map { key ->
            36 + (key / 7) * 12 + naturalNotes[key % 7]
        }
    }
    val selectedMidiNotes = remember(intervals, rootIndex, inversion) {
        pianoInversionMidiNotes(rootIndex, intervals, inversion)
    }.toSet()
    val allPitchClasses = remember(intervals, rootIndex) {
        intervals.map { (rootIndex + it) % 12 }.toSet()
    }
    val displayNotes = if (preferFlats) studioFlatRoots else noteNames
    val primary = MaterialTheme.colorScheme.primary
    val surface = MaterialTheme.colorScheme.surface
    val outline = MaterialTheme.colorScheme.outlineVariant

    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(190.dp)) {
            val whiteCount = whiteMidiNotes.size
            val whiteWidth = maxWidth / whiteCount
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width / whiteCount
                for (key in 0 until whiteCount) {
                    val midi = whiteMidiNotes[key]
                    val color = if (midi in selectedMidiNotes) primary.copy(alpha = 0.62f) else surface
                    drawRect(
                        color = color,
                        topLeft = Offset(key * w, 0f),
                        size = Size(w, size.height)
                    )
                    drawRect(
                        color = outline,
                        topLeft = Offset(key * w, 0f),
                        size = Size(w, size.height),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }

                val blackAfter = mapOf(0 to 1, 1 to 3, 3 to 6, 4 to 8, 5 to 10)
                for (white in 0 until whiteCount) {
                    val offset = blackAfter[white % 7] ?: continue
                    val midi = whiteMidiNotes[white] + 1
                    val color = if (midi in selectedMidiNotes) primary else Color(0xFF292929)
                    drawRect(
                        color = color,
                        topLeft = Offset((white + 1) * w - w * 0.31f, 0f),
                        size = Size(w * 0.62f, size.height * 0.62f)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter)
                    .padding(bottom = 5.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                whiteMidiNotes.forEach { midi ->
                    Text(
                        displayNotes[midi % 12],
                        style = MaterialTheme.typography.labelSmall,
                        color = if (midi in selectedMidiNotes) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Text(
            "Selected voicing · ${selectedMidiNotes.sorted().joinToString(" – ") { displayNotes[it % 12] }}",
            modifier = Modifier.align(Alignment.CenterHorizontally),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

internal fun requiredGuitarPitchClasses(root: Int, intervals: List<Int>): Set<Int> {
    val allChordTones = intervals.map { (root + it) % 12 }.toSet()
    if (allChordTones.size <= 4) return allChordTones

    val intervalClasses = intervals.map { it % 12 }
    val required = linkedSetOf(root % 12)
    intervalClasses.firstOrNull { it in setOf(2, 3, 4, 5) }?.let {
        required += (root + it) % 12
    }
    intervalClasses.firstOrNull { it == 10 || it == 11 }?.let {
        required += (root + it) % 12
    }

    val extensions = intervals.filter { it > 7 }.sortedDescending()
    extensions.firstOrNull()?.let { required += (root + it) % 12 }
    extensions.drop(1).forEach { extension ->
        if (required.size < 4) required += (root + extension) % 12
    }
    intervalClasses.forEach { interval ->
        if (required.size < 4 && interval !in setOf(6, 7, 8)) {
            required += (root + interval) % 12
        }
    }
    return required
}

internal fun generateGuitarVoicings(root: Int, intervals: List<Int>): List<GuitarVoicing> {
    val target = intervals.map { (root + it) % 12 }.toSet()
    val required = requiredGuitarPitchClasses(root, intervals)
    val candidatesByString = guitarOpenMidi.map { open ->
        buildList {
            add(-1)
            for (fret in 0..12) {
                if ((open + fret) % 12 in target) add(fret)
            }
        }
    }
    val candidates = mutableListOf<Pair<Int, List<Int>>>()
    val current = MutableList(6) { -1 }

    fun search(string: Int) {
        if (string == 6) {
            val sounded = current.filter { it >= 0 }
            if (sounded.isEmpty() || current.count { it == -1 } > (6 - required.size)) return
            val notes = current.mapIndexedNotNull { index, fret ->
                if (fret < 0) null else (guitarOpenMidi[index] + fret) % 12
            }.toSet()
            if (!notes.containsAll(required)) return
            val fretted = sounded.filter { it > 0 }
            val uniqueFrets = fretted.toSet()
            if (uniqueFrets.size > 4) return
            if (fretted.isNotEmpty() && fretted.max() - fretted.min() > 4) return
            val minFret = fretted.minOrNull() ?: 1
            val firstFret = if (minFret <= 4) 1 else minFret
            if (current.any { it > 0 && it !in firstFret..(firstFret + 4) }) return
            val score = (fretted.maxOrNull() ?: 0) * 5 + uniqueFrets.size * 9 + current.count { it == -1 } * 18 +
                if (current.first() >= 0 && (guitarOpenMidi[0] + current.first()) % 12 == root) 0 else 8
            candidates += score to current.toList()
            return
        }
        candidatesByString[string].forEach { fret ->
            current[string] = fret
            search(string + 1)
        }
    }

    search(0)
    return candidates.distinctBy { it.second }.sortedBy { it.first }.take(6).map { (_, frets) ->
        val positive = frets.filter { it > 0 }
        val minFret = positive.minOrNull() ?: 1
        GuitarVoicing(frets = frets, firstFret = if (minFret <= 4) 1 else minFret)
    }
}
