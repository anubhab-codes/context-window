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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.eigenbytes.contextwindow.engine.Block
import com.eigenbytes.contextwindow.engine.Config
import com.eigenbytes.contextwindow.engine.Failure
import com.eigenbytes.contextwindow.engine.Level
import com.eigenbytes.contextwindow.engine.Result
import com.eigenbytes.contextwindow.engine.Step
import com.eigenbytes.contextwindow.engine.StepKind
import com.eigenbytes.contextwindow.engine.simulate
import kotlinx.coroutines.delay

enum class LevelPhase { BRIEF, BUILD, RUN, RESULT }

@Composable
fun LevelScreen(
    level: Level,
    best: Int,
    onBack: () -> Unit,
    onSolved: (Int, Int) -> Unit,
    onNext: () -> Unit,
    onIntro: () -> Unit = {},
    initialPhase: LevelPhase = LevelPhase.BRIEF,
    initialConfig: Config = Config(),
) {
    var config by remember(level.number) { mutableStateOf(initialConfig) }
    var phase by remember(level.number) { mutableStateOf(initialPhase) }
    val result = remember(level.number, config) { simulate(level, config) }
    val scroll = rememberScrollState()

    LaunchedEffect(phase, level.number) { scroll.scrollTo(0) }

    fun finishRun() {
        if (result.solved) onSolved(level.number, result.stars)
        phase = LevelPhase.RESULT
    }

    if (phase == LevelPhase.RUN) {
        SimulationWalkthrough(level, result, onDone = ::finishRun, onBack = { phase = LevelPhase.BUILD })
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .safeDrawingPadding()
            .padding(horizontal = 22.dp),
    ) {
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "←",
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onBack)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                color = Ink.muted,
                fontSize = 20.sp,
            )
            Spacer(Modifier.width(6.dp))
            Text("LEVEL ${level.number} · ${level.chapter.uppercase()}", style = Mono, color = Ink.muted)
            Spacer(Modifier.weight(1f))
            if (best > 0) Text("best ${"★".repeat(best)}", color = Ink.amber, fontSize = 12.sp)
        }

        Spacer(Modifier.height(16.dp))
        Text(level.title, style = MaterialTheme.typography.headlineSmall, color = Ink.text)
        Spacer(Modifier.height(14.dp))

        when (phase) {
            LevelPhase.BRIEF -> Brief(level, onIntro) { phase = LevelPhase.BUILD }

            LevelPhase.BUILD -> {
                Meters(result, level)
                Spacer(Modifier.height(12.dp))
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Ink.surface).padding(14.dp)) {
                    Text("WINDOW ≠ BUDGET", style = Mono, color = Ink.amber, fontSize = 11.sp)
                    Spacer(Modifier.height(4.dp))
                    Text("The window is how much input fits in one request. The budget is the projected bill for the whole task. A pipeline must pass both, then meet the quality target.", style = MaterialTheme.typography.bodyMedium, color = Ink.soft)
                }
                Spacer(Modifier.height(22.dp))
                Text("PIPELINE", style = Mono, color = Ink.muted)
                Spacer(Modifier.height(4.dp))
                Text("Try one change at a time. The meters show estimated context and cost; run to test quality.", style = MaterialTheme.typography.bodyMedium, color = Ink.muted)
                Spacer(Modifier.height(10.dp))
                Block.entries.filter { it in level.allowed }.forEach { block ->
                    BlockRow(block, config) { config = it }
                    Spacer(Modifier.height(8.dp))
                }
                if (level.allowed.isEmpty()) {
                    Text(
                        "This level has no pipeline to build. Run it as it stands.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Ink.muted,
                    )
                }
                Spacer(Modifier.height(20.dp))
                PrimaryButton("Run & explore the simulation →") { phase = LevelPhase.RUN }
                Spacer(Modifier.height(32.dp))
            }

            LevelPhase.RUN -> Unit
            LevelPhase.RESULT -> {
                Meters(result, level)
                Spacer(Modifier.height(20.dp))
                Text(if (result.failure == Failure.OVERFLOW) "PROJECTED LEDGER · REQUEST BLOCKED" else "SIMULATED TOKEN LEDGER",
                    style = Mono, color = Ink.muted)
                Spacer(Modifier.height(6.dp))
                result.steps.filter { it.tokens > 0 }.forEach { LedgerRow(it) }
                TotalRow(result, level)
                Spacer(Modifier.height(22.dp))
                Verdict(level, config, result)
                Spacer(Modifier.height(12.dp))
                CoachingCard(level, config, result)
                Spacer(Modifier.height(16.dp))
                ConceptCard(level)
                Spacer(Modifier.height(20.dp))
                PrimaryButton(if (result.solved) "Next level" else "Rebuild the pipeline") {
                    if (result.solved) onNext() else phase = LevelPhase.BUILD
                }
                Spacer(Modifier.height(10.dp))
                SecondaryButton("Replay step-by-step simulation") { phase = LevelPhase.RUN }
                Spacer(Modifier.height(10.dp))
                SecondaryButton("Show the par pipeline") {
                    config = level.solution
                    phase = LevelPhase.BUILD
                }
                Spacer(Modifier.height(10.dp))
                SecondaryButton("Back to the map", onBack)
                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun Brief(level: Level, onIntro: () -> Unit, onStart: () -> Unit) {
    Text(level.brief, style = MaterialTheme.typography.bodyMedium, color = Ink.soft)
    Spacer(Modifier.height(18.dp))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Ink.surface)
            .border(1.dp, Ink.line, RoundedCornerShape(14.dp))
            .padding(16.dp),
    ) {
        Text("THE TASK", style = Mono, color = Ink.amber)
        Spacer(Modifier.height(8.dp))
        Text(level.question, style = MaterialTheme.typography.titleMedium, color = Ink.text)
        Spacer(Modifier.height(12.dp))
        Text(level.corpus, style = Mono, color = Ink.muted)
    }
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Fact("Window", format(level.window))
        Fact("Budget", format(level.budget))
        Fact("Par", format(level.par))
    }
    Spacer(Modifier.height(24.dp))
    PrimaryButton("Assemble the pipeline", onStart)
    Spacer(Modifier.height(10.dp))
    SecondaryButton("How this works", onIntro)
    Spacer(Modifier.height(32.dp))
}

@Composable
private fun Fact(label: String, value: String) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Ink.surface)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Text(label.uppercase(), style = Mono, color = Ink.muted, fontSize = 9.sp)
        Spacer(Modifier.height(4.dp))
        Text(value, style = Mono, color = Ink.text)
    }
}

@Composable
private fun Meters(result: Result, level: Level) {
    Column(Modifier.fillMaxWidth()) {
        Meter("Context window", result.windowUsed, level.window)
        Spacer(Modifier.height(12.dp))
        Meter("Budget", result.total, level.budget)
    }
}

@Composable
private fun Meter(label: String, used: Int, limit: Int) {
    val over = used > limit
    val fraction by animateFloatAsState(
        targetValue = if (limit == 0) 0f else (used.toFloat() / limit).coerceIn(0f, 1f),
        animationSpec = tween(350), label = label,
    )
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = Mono, color = Ink.muted)
            Row {
                Text(format(used), style = Mono, color = if (over) Ink.danger else Ink.soft)
                Text(" / ${format(limit)}", style = Mono, color = Ink.muted)
            }
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape)
                .background(Ink.line),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(if (over) Ink.danger else Ink.amber),
            )
        }
    }
}

@Composable
private fun BlockRow(block: Block, config: Config, onChange: (Config) -> Unit) {
    val info = blockInfo.getValue(block)
    val enabled = config.uses(block)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Ink.surface)
            .border(1.dp, if (enabled) Ink.amber.copy(alpha = 0.45f) else Ink.line, RoundedCornerShape(12.dp))
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(info.title, style = MaterialTheme.typography.titleMedium, color = Ink.text)
                Text(info.cost, style = Mono, color = Ink.amber, fontSize = 11.sp)
            }
            when (block) {
                Block.EXAMPLES -> Stepper(config.examples, 0, 3) { onChange(config.copy(examples = it)) }
                Block.TOOL -> Stepper(config.tools, 0, 2) { onChange(config.copy(tools = it)) }
                Block.RETRIEVE -> Switch(
                    checked = config.retrieve,
                    onCheckedChange = {
                        onChange(config.copy(retrieve = it, k = if (it) maxOf(config.k, 3) else 0))
                    },
                    colors = switchColors(),
                )
                Block.CHUNK -> Switch(
                    checked = config.chunk,
                    onCheckedChange = { onChange(config.copy(chunk = it)) },
                    enabled = config.retrieve,
                    colors = switchColors(),
                )
                Block.COMPACT -> Switch(
                    checked = config.compact,
                    onCheckedChange = { onChange(config.copy(compact = it)) },
                    colors = switchColors(),
                )
                Block.COT -> Switch(
                    checked = config.cot,
                    onCheckedChange = { onChange(config.copy(cot = it)) },
                    colors = switchColors(),
                )
                Block.SUB_AGENTS -> Switch(
                    checked = config.subAgents,
                    onCheckedChange = { onChange(config.copy(subAgents = it)) },
                    colors = switchColors(),
                )
                Block.CACHE -> Switch(
                    checked = config.cache,
                    onCheckedChange = { onChange(config.copy(cache = it)) },
                    colors = switchColors(),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(info.blurb, style = MaterialTheme.typography.bodyMedium, color = Ink.muted, fontSize = 12.5.sp)
        if (block == Block.RETRIEVE && config.retrieve) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Top-k", style = Mono, color = Ink.muted)
                Spacer(Modifier.width(10.dp))
                Stepper(config.k, 1, 12) { onChange(config.copy(k = it)) }
            }
        }
    }
}

@Composable
private fun switchColors() = SwitchDefaults.colors(
    checkedThumbColor = Ink.base,
    checkedTrackColor = Ink.amber,
    uncheckedThumbColor = Ink.muted,
    uncheckedTrackColor = Ink.line,
    uncheckedBorderColor = Ink.lineStrong,
)

@Composable
private fun Stepper(value: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        StepButton("−", value > min) { onChange(value - 1) }
        Text(
            "$value",
            style = Mono,
            color = Ink.text,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 30.dp),
        )
        StepButton("+", value < max) { onChange(value + 1) }
    }
}

@Composable
private fun StepButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(if (enabled) Ink.raised else Ink.line.copy(alpha = 0.35f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (enabled) Ink.soft else Ink.lineStrong, fontSize = 15.sp)
    }
}

@Composable
private fun LedgerRow(step: Step) {
    val warning = step.kind == StepKind.WARNING
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                step.label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (warning) Ink.danger else Ink.soft,
            )
            Text(step.detail, style = MaterialTheme.typography.bodyMedium, color = Ink.muted, fontSize = 12.sp)
            if (step.calculation.isNotBlank()) Text(step.calculation, style = Mono, color = Ink.muted, fontSize = 10.sp)
        }
        Spacer(Modifier.width(12.dp))
        Text(
            if (warning) "!" else "+${format(step.tokens)}",
            style = Mono,
            color = if (warning) Ink.danger else Ink.amber,
        )
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(Ink.line.copy(alpha = 0.6f)))
}

@Composable
private fun TotalRow(result: Result, level: Level) {
    Spacer(Modifier.height(10.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(if (result.failure == Failure.OVERFLOW) "Projected total" else "Simulated total", style = MaterialTheme.typography.titleMedium, color = Ink.text)
        Text(
            "${format(result.total)} / ${format(level.budget)}",
            style = Mono,
            color = if (result.total > level.budget) Ink.danger else Ink.amber,
        )
    }
    Spacer(Modifier.height(4.dp))
    Text(
        "par ${format(level.par)} · quality ${pct(result.quality)}",
        style = Mono,
        color = Ink.muted,
        fontSize = 11.sp,
    )
}

@Composable
private fun Verdict(level: Level, config: Config, result: Result) {
    val solved = result.solved
    val accent = when {
        solved -> Ink.success
        result.failure == Failure.OVERFLOW -> Ink.violet
        else -> Ink.danger
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.10f))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(16.dp),
    ) {
        Text(
            when {
                solved -> "Solved"
                result.failure == Failure.OVERFLOW -> "Overflow"
                result.failure == Failure.BUDGET -> "Over budget"
                else -> "Wrong answer"
            },
            style = MaterialTheme.typography.headlineSmall,
            color = accent,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            if (solved) summary(level, result) else diagnosis(level, config, result),
            style = MaterialTheme.typography.bodyMedium,
            color = Ink.soft,
        )
        if (solved) {
            Spacer(Modifier.height(10.dp))
            var revealedStars by remember(result) { androidx.compose.runtime.mutableIntStateOf(0) }
            LaunchedEffect(result) {
                repeat(result.stars) {
                    delay(160)
                    revealedStars = it + 1
                }
            }
            Text(
                "★".repeat(revealedStars) + "☆".repeat(3 - revealedStars),
                color = Ink.amber,
                fontSize = 24.sp,
            )
        }
    }
}

private fun summary(level: Level, result: Result): String {
    val gap = level.par - result.total
    val money = if (gap >= 0) {
        "${format(gap)} tokens under par"
    } else {
        "${format(-gap)} tokens over par — it works, but it is not cheap"
    }
    return "Quality ${pct(result.quality)} against a ${pct(level.threshold)} bar. " +
        "${format(result.total)} tokens spent, $money."
}

private fun diagnosis(level: Level, config: Config, result: Result): String {
    if (result.failure == Failure.OVERFLOW) {
        return "The window filled before the model could answer: ${format(result.windowUsed)} tokens " +
            "against a ${format(level.window)} window. Nothing was sent."
    }
    val reasons = mutableListOf<String>()
    if (result.failure == Failure.BUDGET) {
        reasons += "It answered, but the run cost ${format(result.total)} against a " +
            "${format(level.budget)} budget."
    }
    if (result.coverage < 1.0) {
        reasons += "Only ${pct(result.coverage)} of the evidence reached the window, so the answer " +
            "was built on part of the story."
    }
    if (level.needsExactFigure && config.tools == 0 && (config.retrieve || config.compact)) {
        reasons += "Nothing checked the figure, so the model produced a confident guess."
    }
    if (level.needsReasoning && !config.cot) {
        reasons += "The question needed documents combined and no thinking budget was spent."
    }
    if (level.noise > 0 && config.examples == 0) {
        reasons += "The corpus is noisy and nothing anchored the answer."
    }
    if (reasons.isEmpty()) {
        reasons += "Quality came in at ${pct(result.quality)} against a ${pct(level.threshold)} bar."
    }
    return reasons.joinToString(" ")
}

@Composable
private fun CoachingCard(level: Level, config: Config, result: Result) {
    val hint = when (result.failure) {
        Failure.OVERFLOW -> when {
            Block.SUB_AGENTS in level.allowed && !config.subAgents -> "Explore isolated windows if the documents need to stay whole."
            Block.CHUNK in level.allowed && config.retrieve && !config.chunk -> "Try smaller retrieved chunks and compare window usage."
            Block.RETRIEVE in level.allowed && !config.retrieve -> "Turn on retrieval instead of sending the entire corpus."
            else -> "Inspect how much text enters each request. Reduce the selected context carefully without missing evidence."
        }
        Failure.BUDGET -> "Find the largest line in the ledger. Can you reduce that cost without removing necessary evidence or lowering quality? Change one block and rerun."
        Failure.QUALITY -> when {
            result.coverage < 1.0 -> "Check the evidence retained in the context step. Raising top-k may recover missing material; compaction may have removed it."
            level.needsExactFigure && config.tools == 0 -> "The task needs a verified number. Consider whether a source lookup could help."
            level.needsReasoning && !config.cot -> "The task combines several facts. Try reasoning after confirming evidence coverage."
            level.noise > 0 && config.examples < 3 -> "Consider using a worked example to anchor the answer, and check the new bill."
            else -> "Review the quality calculation to identify the shortfall. Adjust one setting and compare the score."
        }
        null -> if (result.stars < 3) "You met all three constraints. Explore whether another design can use fewer tokens while still passing quality."
        else "You found an efficient pipeline. Use the ledger to explain why each cost is necessary."
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Ink.surface)
        .border(1.dp, Ink.line, RoundedCornerShape(14.dp)).padding(16.dp)) {
        Text(if (result.solved) "TRY ANOTHER DESIGN" else "YOUR NEXT MOVE", style = Mono, color = Ink.amber)
        Spacer(Modifier.height(6.dp))
        Text(hint, style = MaterialTheme.typography.bodyMedium, color = Ink.soft)
    }
}

@Composable
private fun ConceptCard(level: Level) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Ink.surface)
            .border(1.dp, Ink.line, RoundedCornerShape(14.dp))
            .padding(16.dp),
    ) {
        Text("WHAT THIS TEACHES", style = Mono, color = Ink.muted, fontSize = 9.sp)
        Spacer(Modifier.height(8.dp))
        Text(level.concept.name, style = MaterialTheme.typography.titleMedium, color = Ink.text)
        Spacer(Modifier.height(6.dp))
        Text(level.concept.body, style = MaterialTheme.typography.bodyMedium, color = Ink.muted)
    }
}

@Composable
private fun PrimaryButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(48.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Ink.amber, contentColor = Color(0xFF15120C)),
    ) {
        Text(label, fontSize = 15.sp)
    }
}

@Composable
private fun SecondaryButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, Ink.lineStrong, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Ink.soft, fontSize = 14.sp)
    }
}
