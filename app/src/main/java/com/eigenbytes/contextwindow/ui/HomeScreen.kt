package com.eigenbytes.contextwindow.ui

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eigenbytes.contextwindow.engine.levels

@Composable
fun HomeScreen(
    stars: Map<Int, Int>,
    isUnlocked: (Int) -> Boolean,
    onOpen: (Int) -> Unit,
    onSandbox: () -> Unit,
) {
    val total = levels.size * 3
    val earned = stars.values.sum()
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .safeDrawingPadding()
            .padding(horizontal = 22.dp),
    ) {
        Spacer(Modifier.height(36.dp))
        Text("context window", style = Mono, color = Ink.amber)
        Spacer(Modifier.height(14.dp))
        Text(
            "Ten levels.\nOne token budget.",
            style = MaterialTheme.typography.headlineLarge,
            color = Ink.text,
        )
        Spacer(Modifier.height(14.dp))
        Text(
            "Build a pipeline, run it, and read the ledger. Every level costs tokens you do not " +
                "have, and the bill tells you which decision was expensive.",
            style = MaterialTheme.typography.bodyMedium,
            color = Ink.muted,
        )

        Spacer(Modifier.height(26.dp))
        ProgressBar(earned = earned, total = total)

        Spacer(Modifier.height(30.dp))
        levels.groupBy { it.chapter }.forEach { (chapter, group) ->
            Text(chapter.uppercase(), style = Mono, color = Ink.muted)
            Spacer(Modifier.height(10.dp))
            group.forEach { level ->
                LevelCard(
                    number = level.number,
                    title = level.title,
                    corpus = level.corpus,
                    stars = stars[level.number] ?: 0,
                    unlocked = isUnlocked(level.number),
                    onClick = { onOpen(level.number) },
                )
                Spacer(Modifier.height(10.dp))
            }
            Spacer(Modifier.height(22.dp))
        }

        SandboxCard(onClick = onSandbox)
        Spacer(Modifier.height(28.dp))
        Text(
            "An experiment by Anubhab Ghosh · eigenbytes.com",
            style = MaterialTheme.typography.labelSmall,
            color = Ink.lineStrong,
        )
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun ProgressBar(earned: Int, total: Int) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Progress", style = Mono, color = Ink.muted)
            Text("$earned / $total stars", style = Mono, color = Ink.amber)
        }
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(Ink.line),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(if (total == 0) 0f else earned.toFloat() / total)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Ink.amber),
            )
        }
    }
}

@Composable
private fun LevelCard(
    number: Int,
    title: String,
    corpus: String,
    stars: Int,
    unlocked: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (unlocked) Ink.surface else Ink.base)
            .border(1.dp, if (unlocked) Ink.line else Ink.line.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            .clickable(enabled = unlocked, onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (unlocked) Ink.amberDim else Ink.line.copy(alpha = 0.4f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "$number",
                style = Mono,
                color = if (unlocked) Ink.amber else Ink.lineStrong,
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = if (unlocked) Ink.text else Ink.muted,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                if (unlocked) corpus else "Locked",
                style = MaterialTheme.typography.labelSmall,
                color = Ink.muted,
            )
        }
        if (unlocked) {
            Text(
                "★".repeat(stars) + "☆".repeat(3 - stars),
                color = if (stars > 0) Ink.amber else Ink.lineStrong,
                fontSize = 15.sp,
            )
        }
    }
}

@Composable
private fun SandboxCard(onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Ink.surface)
            .border(1.dp, Ink.line, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
    ) {
        Text("Tokenizer sandbox", style = MaterialTheme.typography.titleMedium, color = Ink.text)
        Spacer(Modifier.height(4.dp))
        Text(
            "Paste any text and watch it split into tokens. No budget, no scoring.",
            style = MaterialTheme.typography.bodyMedium,
            color = Ink.muted,
        )
    }
}
