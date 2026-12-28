package com.eigenbytes.contextwindow.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eigenbytes.contextwindow.engine.INTRO_BEAT_MILLIS
import com.eigenbytes.contextwindow.engine.Level
import com.eigenbytes.contextwindow.engine.LessonCheck
import com.eigenbytes.contextwindow.engine.lessonChecks
import com.eigenbytes.contextwindow.engine.Visual
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun IntroScreen(level: Level, onDone: () -> Unit) {
    var index by remember(level.number) { mutableIntStateOf(0) }
    var elapsed by remember(level.number) { mutableIntStateOf(0) }
    var paused by remember(level.number) { mutableStateOf(false) }
    var chosen by remember(level.number) { mutableIntStateOf(-1) }
    val checking = index == level.intro.size
    val beat = level.intro.getOrNull(index)
    val scroll = rememberScrollState()

    fun move(target: Int) {
        index = target.coerceIn(0, level.intro.size)
        elapsed = 0
        chosen = -1
    }

    // Time belongs to the current beat; navigation cancels the old clock.
    LaunchedEffect(index, paused) {
        if (paused || checking) return@LaunchedEffect
        while (elapsed < INTRO_BEAT_MILLIS) {
            delay(100)
            elapsed += 100
        }
        move(index + 1)
    }
    LaunchedEffect(index) { scroll.scrollTo(0) }

    val lineProgress = (elapsed.toFloat() / INTRO_BEAT_MILLIS).coerceIn(0f, 1f)
    val visualProgress = (elapsed.toFloat() / 5_000f).coerceIn(0f, 1f)

    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 22.dp),
    ) {
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("LEVEL ${level.number} · ${level.chapter.uppercase()}", style = Mono,
                color = Ink.muted, modifier = Modifier.weight(1f))
            TextButton(onClick = onDone) { Text("Skip lesson", color = Ink.muted) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (checking) "YOUR PREDICTION" else "LESSON ${index + 1} / ${level.intro.size}",
                style = Mono, color = Ink.amber, modifier = Modifier.weight(1f))
            if (!checking) Text("${((INTRO_BEAT_MILLIS - elapsed + 999) / 1000).coerceAtLeast(0)}s",
                color = Ink.muted, style = Mono)
        }
        Spacer(Modifier.height(8.dp))
        LessonProgress(level.intro.size, index, lineProgress)
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll),
        ) {
            Spacer(Modifier.height(22.dp))
            if (beat != null) {
                Text(beat.title, style = MaterialTheme.typography.headlineSmall, color = Ink.text)
                Spacer(Modifier.height(12.dp))
                Text(beat.body, style = MaterialTheme.typography.bodyMedium, color = Ink.soft)
                Spacer(Modifier.height(24.dp))
                BeatVisual(beat.visual, visualProgress)
                Spacer(Modifier.height(8.dp))
                Text("Illustrative diagram · game rules are simplified", style = MaterialTheme.typography.labelSmall,
                    color = Ink.muted)
                Spacer(Modifier.height(12.dp))
            } else {
                PredictionCard(lessonChecks.getValue(level.number), chosen) { chosen = it }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = { move(index - 1) }, enabled = index > 0) { Text("← Back") }
            if (!checking) {
                TextButton(onClick = { elapsed = 0 }) { Text("Replay") }
                TextButton(onClick = { paused = !paused }) { Text(if (paused) "Resume" else "Pause") }
            } else {
                Text("No penalty for guessing", style = MaterialTheme.typography.labelSmall, color = Ink.muted)
            }
        }
        Box(
            modifier = Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(12.dp))
                .background(Ink.amber).clickable { if (checking) onDone() else move(index + 1) },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                when {
                    checking -> "Start the level"
                    index == level.intro.lastIndex -> "Try a prediction →"
                    else -> "Next →"
                },
                color = Color(0xFF15120C), fontSize = 15.sp,
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun LessonProgress(count: Int, current: Int, progress: Float) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(count) { i ->
            Box(Modifier.weight(1f).height(5.dp).clip(CircleShape).background(Ink.line)) {
                val fraction = when {
                    i < current -> 1f
                    i == current -> progress
                    else -> 0f
                }
                Box(Modifier.fillMaxWidth(fraction).height(5.dp).background(Ink.amber))
            }
        }
    }
}

@Composable
internal fun PredictionCard(check: LessonCheck, chosen: Int, onChoose: (Int) -> Unit) {
    Text("Predict the outcome", style = MaterialTheme.typography.headlineSmall, color = Ink.text)
    Spacer(Modifier.height(12.dp))
    Text(check.question, style = MaterialTheme.typography.bodyMedium, color = Ink.soft)
    Spacer(Modifier.height(18.dp))
    check.options.forEachIndexed { i, option ->
        val selected = chosen == i
        val accent = when {
            !selected -> Ink.line
            i == check.correct -> Ink.success
            else -> Ink.danger
        }
        Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent.copy(alpha = 0.12f) else Ink.surface)
            .border(1.dp, accent, RoundedCornerShape(12.dp))
            .clickable { onChoose(i) }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (selected && i == check.correct) "✓" else if (selected) "×" else "${i + 1}",
                color = if (selected) accent else Ink.amber, style = Mono)
            Spacer(Modifier.width(12.dp))
            Text(option, style = MaterialTheme.typography.bodyMedium, color = Ink.text)
        }
        Spacer(Modifier.height(10.dp))
    }
    if (chosen >= 0) {
        val correct = chosen == check.correct
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Ink.raised).padding(16.dp)) {
            Text(if (correct) "Exactly right" else "Good try · here's why",
                style = MaterialTheme.typography.titleMedium, color = if (correct) Ink.success else Ink.amber)
            Spacer(Modifier.height(5.dp))
            Text(check.explanation, style = MaterialTheme.typography.bodyMedium, color = Ink.soft)
        }
    }
    Spacer(Modifier.height(12.dp))
}

@Composable
internal fun BeatVisual(visual: Visual, progress: Float) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Ink.surface)
            .border(1.dp, Ink.line, RoundedCornerShape(16.dp))
            .padding(18.dp),
    ) {
        when (visual) {
            Visual.TOKENIZE -> TokenizeVisual(progress)
            Visual.RECALL -> RecallVisual(progress)
            Visual.CHUNK_COMPARE -> ChunkCompareVisual(progress)
            Visual.WINDOW -> WindowVisual(progress)
            Visual.RETRIEVE -> RetrieveVisual(progress)
            Visual.CHUNK -> ChunkVisual(progress)
            Visual.EXAMPLES -> ExamplesVisual(progress)
            Visual.SHRINK -> ShrinkVisual(progress)
            Visual.TOOL -> ToolVisual(progress)
            Visual.THINK -> ThinkVisual(progress)
            Visual.TURNS -> TurnsVisual(progress)
            Visual.SPLIT -> SplitVisual(progress)
            Visual.LEDGER -> LedgerVisual(progress)
        }
    }
}

@Composable
private fun VisualLabel(text: String) {
    Text(text, style = Mono, color = Ink.muted, fontSize = 9.sp)
}

@Composable
private fun VisualCaption(text: String, accent: Color = Ink.muted) {
    Text(text, style = Mono, color = accent, fontSize = 11.sp)
}

@Composable
private fun TokenizeVisual(progress: Float) {
    val parts = listOf("auth", "enti", "cation")
    Column {
        VisualLabel("TEXT → TOKEN PIECES (ILLUSTRATIVE)")
        Spacer(Modifier.height(12.dp))
        Text("authentication", color = Ink.text, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            parts.forEachIndexed { i, part ->
                Box(Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(6.dp))
                    .background(if (progress >= (i + 1) / 4f) Ink.amberDim else Ink.line),
                    contentAlignment = Alignment.Center) {
                    Text(part, style = Mono,
                        color = if (progress >= (i + 1) / 4f) Ink.amber else Ink.muted)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        VisualCaption(if (progress < 0.75f) "breaking text into smaller units" else "3 illustrative pieces · actual tokenizers differ")
    }
}

@Composable
private fun RecallVisual(progress: Float) {
    val k = if (progress > 0.5f) 6 else 5
    Column {
        VisualLabel("RETRIEVAL RANKS · TOP $k")
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(7) { i ->
                val rank = i + 1
                val evidence = rank == 6
                val retrieved = rank <= k
                val color = when {
                    evidence && retrieved -> Ink.success
                    evidence -> Ink.danger
                    retrieved -> Ink.amber
                    else -> Ink.line
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(5.dp))
                        .background(color.copy(alpha = 0.22f)).border(1.dp, color, RoundedCornerShape(5.dp)),
                        contentAlignment = Alignment.Center) {
                        Text("$rank", style = Mono, color = color)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(if (evidence) "need" else "", color = if (retrieved) Ink.success else Ink.danger, fontSize = 9.sp)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        VisualCaption(if (k == 5) "rank 6 omitted · missing evidence" else "rank 6 included · +700 context tokens",
            if (k == 5) Ink.danger else Ink.success)
    }
}

@Composable
private fun ChunkCompareVisual(progress: Float) {
    Column {
        VisualLabel("SAME SIX RESULTS · CONTEXT TOKENS")
        Spacer(Modifier.height(14.dp))
        LedgerLine("whole documents", 4_200, progress, Ink.danger, 4_200)
        Spacer(Modifier.height(10.dp))
        LedgerLine("chunks", 1_536, progress, Ink.amber, 4_200)
        Spacer(Modifier.height(12.dp))
        VisualCaption("2,664 fewer context tokens", Ink.success)
    }
}

@Composable
private fun WindowVisual(progress: Float) {
    val slots = 10
    val arriving = (4f + progress * 12f).roundToInt()
    val overflow = (arriving - slots).coerceAtLeast(0)
    Column {
        VisualLabel("WINDOW · 10 BLOCKS")
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(slots) { index ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (index < arriving) Ink.amber else Ink.line),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(6) { index ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            if (index < overflow) Ink.danger else Ink.line.copy(alpha = 0.35f),
                        ),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        VisualCaption(
            if (overflow > 0) "$overflow blocks have nowhere to go" else "everything fits",
            if (overflow > 0) Ink.danger else Ink.muted,
        )
    }
}

@Composable
private fun RetrieveVisual(progress: Float) {
    val lit = progress > 0.45f
    Column {
        VisualLabel("QUERY → TOP 3 OF 12")
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(3) { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(4) { column ->
                        val index = row * 4 + column
                        val selected = index < 3
                        Box(
                            Modifier
                                .weight(1f)
                                .height(26.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    when {
                                        selected && lit -> Ink.amber
                                        selected -> Ink.lineStrong
                                        else -> Ink.line
                                    },
                                ),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        VisualCaption(
            if (lit) "3 entered the window, 9 stayed on disk" else "every document is a candidate",
        )
    }
}

@Composable
private fun ChunkVisual(progress: Float) {
    val lit = progress > 0.4f
    Column {
        VisualLabel("ONE DOCUMENT · 700 TOKENS")
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(3) { index ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(32.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (index == 1 && lit) Ink.amber else Ink.line),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        VisualCaption(
            if (lit) "one 256-token chunk retrieved" else "the whole document is the unit",
        )
    }
}

@Composable
private fun ExamplesVisual(progress: Float) {
    val count = (progress * 3.4f).toInt().coerceIn(0, 3)
    val quality = 0.72f + count * 0.034f
    val passing = quality >= 0.8f
    Column {
        VisualLabel("QUALITY · BAR AT 80%")
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(3) { index ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(30.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (index < count) Ink.info.copy(alpha = 0.22f) else Ink.line.copy(alpha = 0.4f),
                        )
                        .border(
                            1.dp,
                            if (index < count) Ink.info else Ink.line,
                            RoundedCornerShape(6.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (index < count) "ex ${index + 1}" else "—",
                        style = Mono,
                        fontSize = 10.sp,
                        color = if (index < count) Ink.soft else Ink.lineStrong,
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape)
                .background(Ink.line),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(quality)
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(if (passing) Ink.success else Ink.danger),
            )
        }
        Spacer(Modifier.height(8.dp))
        VisualCaption(
            "quality ${(quality * 100).roundToInt()}%",
            if (passing) Ink.success else Ink.danger,
        )
    }
}

@Composable
private fun ShrinkVisual(progress: Float) {
    val width = 1f - progress * 0.75f
    val dropped = progress > 0.5f
    Column {
        VisualLabel("COMPACTION · 4:1")
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Ink.line),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(width)
                    .height(34.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Ink.amber),
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            VisualCaption("context kept")
            VisualCaption("${(width * 100).roundToInt()}%", Ink.amber)
        }
        Spacer(Modifier.height(12.dp))
        VisualCaption(
            if (dropped) "dropped: the Q3 figure" else "nothing lost yet",
            if (dropped) Ink.danger else Ink.muted,
        )
    }
}

@Composable
private fun ToolVisual(progress: Float) {
    val verified = progress > 0.55f
    Column {
        VisualLabel("GUESS → LOOKUP")
        Spacer(Modifier.height(14.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Ink.raised)
                    .border(1.dp, Ink.line, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (verified) "£2,480" else "£2,4??",
                    style = Mono,
                    color = if (verified) Ink.success else Ink.danger,
                )
            }
            Text("→", color = Ink.muted)
            Box(
                Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Ink.raised)
                    .border(1.dp, if (verified) Ink.amber else Ink.line, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (verified) "verified" else "48 tokens",
                    style = Mono,
                    color = if (verified) Ink.amber else Ink.muted,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        VisualCaption(
            if (verified) "a checked figure instead of a confident one" else "the model is about to guess",
            if (verified) Ink.success else Ink.muted,
        )
    }
}

@Composable
private fun ThinkVisual(progress: Float) {
    val shown = progress > 0.3f
    val thinkWeight by animateFloatAsState(
        targetValue = if (shown) 1f else 0.02f,
        animationSpec = tween(600),
        label = "thinking",
    )
    Column {
        VisualLabel("OUTPUT · 384 TOKENS")
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
                Modifier
                    .weight(thinkWeight)
                    .height(30.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Ink.violet),
            )
            Box(
                Modifier
                    .weight(2f)
                    .height(30.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Ink.amber),
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            VisualCaption("thinking 128", Ink.violet)
            VisualCaption("answer 256", Ink.amber)
        }
        Spacer(Modifier.height(12.dp))
        VisualCaption(if (shown) "worth it on a multi-hop question" else "answer only")
    }
}

@Composable
private fun TurnsVisual(progress: Float) {
    val cached = progress > 0.5f
    Column {
        VisualLabel(if (cached) "CACHE ON" else "CACHE OFF")
        Spacer(Modifier.height(12.dp))
        repeat(4) { turn ->
            val fraction = when {
                turn == 0 -> 1f
                cached -> 0.1f
                else -> 1f
            }
            val color = when {
                turn == 0 -> Ink.amber
                cached -> Ink.success
                else -> Ink.danger.copy(alpha = 0.55f)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 3.dp),
            ) {
                Text("t${turn + 1}", style = Mono, color = Ink.muted, fontSize = 10.sp)
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier
                        .weight(1f)
                        .height(16.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Ink.line),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(fraction)
                            .height(16.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(color),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    if (turn == 0) "2,800" else if (cached) "280" else "2,800",
                    style = Mono,
                    color = if (turn == 0) Ink.amber else if (cached) Ink.success else Ink.danger,
                    fontSize = 10.sp,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(44.dp),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        VisualCaption(
            if (cached) "re-sent history: 8,400 → 840" else "the same prefix, paid for four times",
            if (cached) Ink.success else Ink.danger,
        )
    }
}

@Composable
private fun SplitVisual(progress: Float) {
    val split = progress > 0.5f
    Column {
        VisualLabel(if (split) "TWO WINDOWS · 4,096 EACH" else "ONE WINDOW · 4,096")
        Spacer(Modifier.height(12.dp))
        if (!split) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Ink.line),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(0.9f)
                        .height(34.dp)
                        .background(Ink.amber),
                )
                Box(
                    Modifier
                        .fillMaxWidth(0.25f)
                        .height(34.dp)
                        .align(Alignment.CenterEnd)
                        .background(Ink.danger),
                )
            }
            Spacer(Modifier.height(12.dp))
            VisualCaption("5,624 tokens · overflow", Ink.danger)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(2) { index ->
                    Column(Modifier.weight(1f)) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Ink.line),
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth(0.69f)
                                    .height(34.dp)
                                    .background(Ink.amber),
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        VisualCaption(if (index == 0) "2,812 / 4,096" else "2,812 / 4,096")
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            VisualCaption("the limit applies per agent", Ink.success)
        }
    }
}

@Composable
private fun LedgerVisual(progress: Float) {
    Column {
        VisualLabel("TWO PIPELINES · SAME ANSWER")
        Spacer(Modifier.height(14.dp))
        LedgerLine("chunked + tool", 2_984, progress, Ink.amber)
        Spacer(Modifier.height(10.dp))
        LedgerLine("no chunking", 7_492, progress, Ink.danger)
        Spacer(Modifier.height(14.dp))
        VisualCaption("2.5× the bill for the same sentence", Ink.muted)
    }
}

@Composable
private fun LedgerLine(label: String, value: Int, progress: Float, color: Color, max: Int = 7_492) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = Mono, color = Ink.soft, fontSize = 11.sp)
            Text("${format(value)}", style = Mono, color = color, fontSize = 11.sp)
        }
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Ink.line),
        ) {
            Box(
                Modifier
                    .fillMaxWidth((value.toFloat() / max) * progress)
                    .height(12.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color),
            )
        }
    }
}
