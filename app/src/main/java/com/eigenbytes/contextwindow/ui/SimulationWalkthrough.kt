package com.eigenbytes.contextwindow.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eigenbytes.contextwindow.engine.Failure
import com.eigenbytes.contextwindow.engine.Level
import com.eigenbytes.contextwindow.engine.Result
import com.eigenbytes.contextwindow.engine.Step
import com.eigenbytes.contextwindow.engine.StepKind
import com.eigenbytes.contextwindow.engine.TraceBar
import com.eigenbytes.contextwindow.engine.TraceTone
import com.eigenbytes.contextwindow.engine.TraceSelection
import kotlinx.coroutines.delay

private fun toneColor(tone: TraceTone): Color = when (tone) {
    TraceTone.AMBER -> Ink.amber
    TraceTone.BLUE -> Ink.info
    TraceTone.GREEN -> Ink.success
    TraceTone.RED -> Ink.danger
    TraceTone.NEUTRAL -> Ink.muted
}

private fun kindLabel(kind: StepKind): String = when (kind) {
    StepKind.PROMPT -> "01 · PREPARE"
    StepKind.RETRIEVAL, StepKind.COMPRESSION, StepKind.CONTEXT -> "02 · SELECT & PACK"
    StepKind.TOOL, StepKind.REASONING, StepKind.COMPLETION -> "03 · GENERATE"
    StepKind.CHECK, StepKind.WARNING -> "CHECKPOINT"
}

@Composable
internal fun SimulationWalkthrough(level: Level, result: Result, onDone: () -> Unit, onBack: () -> Unit = {}) {
    var index by remember(level.number, result) { mutableIntStateOf(0) }
    var auto by remember(level.number, result) { mutableStateOf(false) }
    val frame = result.steps[index]
    val last = index == result.steps.lastIndex
    val subtotal = result.steps.take(index + 1).sumOf { it.tokens }
    val blocked = result.failure == Failure.OVERFLOW
    val scroll = rememberScrollState()
    LaunchedEffect(index) { scroll.scrollTo(0) }

    fun next() {
        if (last) onDone() else index++
    }

    // Manual first so a new learner can read at their own pace. Autoplay can be paused.
    LaunchedEffect(index, auto) {
        if (auto) { delay(7_500); next() }
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 22.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("← Pipeline", fontSize = 12.sp) }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onDone) { Text("Skip to result", fontSize = 12.sp, color = Ink.muted) }
        }
        Text("LEVEL ${level.number} · SIMULATION · ${index + 1} / ${result.steps.size}", color = Ink.amber, style = Mono)
        Spacer(Modifier.height(9.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
            result.steps.forEachIndexed { i, _ ->
                Box(Modifier.weight(1f).height(5.dp).clip(CircleShape)
                    .background(if (i <= index) Ink.amber else Ink.line))
            }
        }
        Spacer(Modifier.height(8.dp))
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll)) {
            FlowStrip(frame)
            if (blocked) {
                Spacer(Modifier.height(10.dp))
                Text("Projected run only: the request does not fit. No model output would be produced.",
                    color = Ink.danger, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(12.dp))
            SimulationFrame(frame, subtotal, level.budget)
            Spacer(Modifier.height(16.dp))
            Text("LEDGER SO FAR", style = Mono, color = Ink.muted)
            Spacer(Modifier.height(6.dp))
            result.steps.take(index + 1).filter { it.tokens > 0 }.forEach { step ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(step.label, style = MaterialTheme.typography.bodyMedium, color = Ink.soft,
                        modifier = Modifier.weight(1f))
                    Text("+${format(step.tokens)}", style = Mono, color = Ink.amber)
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { index--; auto = false }, enabled = index > 0) { Text("← Previous") }
            TextButton(onClick = { auto = !auto }) { Text(if (auto) "Pause autoplay" else "Autoplay") }
        }
        Button(onClick = { next() }, modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Ink.amber, contentColor = Color(0xFF15120C))) {
            Text(if (last) "See your verdict →" else "Next step →")
        }
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun FlowStrip(frame: Step) {
    val active = when (frame.label) {
        "System prompt" -> 0
        "Retrieval", "Chunk the documents", "Context", "Compaction", "Sub-agents", "Worked examples" -> 1
        "Window check" -> 2
        "Tool calls", "Reasoning", "Answer", "Re-sent history" -> 2
        else -> 3
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        listOf("INSTRUCT", "CONTEXT", "RUN", "CHECK").forEachIndexed { i, name ->
            val current = i == active
            Box(Modifier.weight(1f).height(37.dp).clip(RoundedCornerShape(7.dp))
                .background(if (current) Ink.amberDim else Ink.surface)
                .border(1.dp, if (current) Ink.amber else Ink.line, RoundedCornerShape(7.dp)),
                contentAlignment = Alignment.Center) {
                Text(name, style = Mono, fontSize = 9.sp, color = if (current) Ink.amber else Ink.muted)
            }
        }
    }
}

@Composable
internal fun SimulationFrame(frame: Step, subtotal: Int, budget: Int) {
    val accent = if (frame.kind == StepKind.WARNING) Ink.danger else Ink.amber
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Ink.surface)
        .border(1.dp, Ink.line, RoundedCornerShape(16.dp)).padding(18.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Text(kindLabel(frame.kind), color = Ink.muted, style = Mono,
                modifier = Modifier.weight(1f), fontSize = 10.sp)
            Text(if (frame.tokens == 0) "CHECK · +0" else "+${format(frame.tokens)} TOKENS",
                style = Mono, fontSize = 12.sp, color = accent)
        }
        Spacer(Modifier.height(10.dp))
        Text(frame.label, style = MaterialTheme.typography.headlineSmall, color = Ink.text)
        Spacer(Modifier.height(5.dp))
        Text(frame.detail, style = MaterialTheme.typography.bodyMedium, color = accent)
        Spacer(Modifier.height(14.dp))
        frame.bars.forEach { bar ->
            TraceGauge(bar)
            Spacer(Modifier.height(10.dp))
        }
        frame.selection?.let {
            SelectionMap(it)
            Spacer(Modifier.height(14.dp))
        }
        if (frame.calculation.isNotBlank()) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Ink.base).padding(12.dp)) {
                Text("THE MATH", style = Mono, fontSize = 10.sp, color = Ink.muted)
                Spacer(Modifier.height(5.dp))
                Text(frame.calculation, style = Mono, fontSize = 12.sp, color = Ink.amber)
            }
            Spacer(Modifier.height(14.dp))
        }
        Text("WHY IT MATTERS", style = Mono, fontSize = 10.sp, color = Ink.muted)
        Spacer(Modifier.height(6.dp))
        Text(frame.explanation, style = MaterialTheme.typography.bodyMedium, color = Ink.soft)
        Spacer(Modifier.height(14.dp))
        TraceGauge(TraceBar("Running projected spend", subtotal, budget,
            if (subtotal > budget) TraceTone.RED else TraceTone.AMBER))
    }
}

@Composable
private fun SelectionMap(selection: TraceSelection) {
    Text("EVIDENCE MAP · RANKED DOCUMENTS", style = Mono, fontSize = 10.sp, color = Ink.muted)
    Spacer(Modifier.height(6.dp))
    selection.tiles.chunked(4).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            row.forEach { tile ->
                val (color, label) = when {
                    tile.needed && tile.retained -> Ink.success to "needed ✓"
                    tile.needed && !tile.retained -> Ink.danger to "missing"
                    tile.selected -> Ink.amber to "selected"
                    else -> Ink.muted to "outside"
                }
                Column(Modifier.weight(1f).clip(RoundedCornerShape(7.dp))
                    .background(color.copy(alpha = 0.10f))
                    .border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(7.dp))
                    .padding(vertical = 7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("#${tile.rank}", color = color, style = Mono)
                    Text(label, color = color, fontSize = 10.sp)
                }
            }
            repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
        }
        Spacer(Modifier.height(5.dp))
    }
    Text("Showing ${selection.tiles.size} of ${selection.corpusSize} ranked documents. Green = required evidence retained; red = missing required evidence.", color = Ink.muted,
        style = MaterialTheme.typography.bodyMedium, fontSize = 11.sp)
}

@Composable
internal fun TraceGauge(bar: TraceBar) {
    val tint = toneColor(bar.tone)
    // Values interpolate when you advance to a different calculation.
    val fraction by animateFloatAsState(
        targetValue = if (bar.limit <= 0) 0f else (bar.value.toFloat() / bar.limit).coerceIn(0f, 1f),
        animationSpec = tween(550), label = bar.label,
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(bar.label, style = MaterialTheme.typography.bodyMedium, color = Ink.soft, modifier = Modifier.weight(1f), fontSize = 12.sp)
        Text("${format(bar.value)} / ${format(bar.limit)}", style = Mono, color = tint, fontSize = 11.sp)
    }
    Spacer(Modifier.height(5.dp))
    val blocks = bar.label.contains("evidence", true) || bar.label.contains("docs", true) ||
        bar.label.contains("window", true) || bar.label.contains("context", true) || bar.label == "Text sent"
    if (blocks) {
        val count = if (bar.limit in 1..12) bar.limit else 12
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(count) { index ->
                val cell = (fraction * count - index).coerceIn(0f, 1f)
                Box(Modifier.weight(1f).height(18.dp).clip(RoundedCornerShape(3.dp)).background(Ink.line)) {
                    Box(Modifier.fillMaxWidth(cell).height(18.dp).background(tint))
                }
            }
        }
    } else {
        Box(Modifier.fillMaxWidth().height(9.dp).clip(CircleShape).background(Ink.line)) {
            Box(Modifier.fillMaxWidth(fraction).height(9.dp).clip(CircleShape).background(tint))
        }
    }
}
