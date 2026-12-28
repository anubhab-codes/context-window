package com.eigenbytes.contextwindow.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eigenbytes.contextwindow.engine.Level
import com.eigenbytes.contextwindow.engine.Visual
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun IntroScreen(level: Level, onDone: () -> Unit) {
    var index by remember(level.number) { mutableIntStateOf(0) }
    val beat = level.intro[index]
    val last = level.intro.lastIndex
    val progress = remember(beat) { Animatable(0f) }

    fun advance() {
        if (index < last) index += 1 else onDone()
    }

    LaunchedEffect(beat) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 2600, easing = LinearOutSlowInEasing))
    }
    LaunchedEffect(beat) {
        delay(5800)
        advance()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 22.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("LEVEL ${level.number} · ${level.chapter.uppercase()}", style = Mono, color = Ink.muted)
            Spacer(Modifier.weight(1f))
            Text(
                "Skip",
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onDone)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                color = Ink.muted,
                fontSize = 13.sp,
            )
        }

        Spacer(Modifier.height(28.dp))
        Text(beat.title, style = MaterialTheme.typography.headlineSmall, color = Ink.text)
        Spacer(Modifier.height(10.dp))
        Text(beat.body, style = MaterialTheme.typography.bodyMedium, color = Ink.soft)

        Spacer(Modifier.weight(1f))
        Box(modifier = Modifier.clickable { advance() }) {
            BeatVisual(beat.visual, progress.value)
        }
        Spacer(Modifier.weight(1f))
        BeatDots(count = level.intro.size, current = index)
        Spacer(Modifier.height(16.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Ink.amber)
                .clickable { advance() },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (index < last) "Next" else "Start the level",
                color = Color(0xFF15120C),
                fontSize = 15.sp,
            )
        }
        Spacer(Modifier.height(26.dp))
    }
}

@Composable
private fun BeatDots(count: Int, current: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(count) { index ->
            Box(
                Modifier
                    .width(if (index == current) 22.dp else 8.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(if (index <= current) Ink.amber else Ink.line),
            )
        }
    }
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
private fun LedgerLine(label: String, value: Int, progress: Float, color: Color) {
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
                    .fillMaxWidth((value / 7_492f) * progress)
                    .height(12.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color),
            )
        }
    }
}
