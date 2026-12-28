package com.eigenbytes.contextwindow.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eigenbytes.contextwindow.engine.Tokenizer

private const val SAMPLE =
    "Reset the password for svc-orchestra-prod@eigenbytes.com before 2026-01-15T09:30:00Z, " +
        "then verify checksum 3f9a2b71c4e8 and close the ticket."

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SandboxScreen(onBack: () -> Unit) {
    var text by remember { mutableStateOf(SAMPLE) }
    val pieces = remember(text) { Tokenizer.pieces(text).filter { it.isNotBlank() } }
    val characters = text.length
    val words = remember(text) { text.split(Regex("\\s+")).count { it.isNotBlank() } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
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
            Text("TOKENIZER SANDBOX", style = Mono, color = Ink.muted)
        }

        Spacer(Modifier.height(18.dp))
        Text("What a token looks like", style = MaterialTheme.typography.headlineSmall, color = Ink.text)
        Spacer(Modifier.height(10.dp))
        Text(
            "Words are not tokens. Punctuation, emails and long identifiers all break apart, and " +
                "each piece is billed. Edit the text and watch the count move.",
            style = MaterialTheme.typography.bodyMedium,
            color = Ink.muted,
        )

        Spacer(Modifier.height(18.dp))
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.fillMaxWidth().height(150.dp),
            textStyle = TextStyle(fontSize = 14.sp, color = Ink.text),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Ink.amber,
                unfocusedBorderColor = Ink.line,
                cursorColor = Ink.amber,
                focusedContainerColor = Ink.surface,
                unfocusedContainerColor = Ink.surface,
            ),
        )

        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat("Tokens", format(pieces.size))
            Stat("Words", format(words))
            Stat("Characters", format(characters))
        }

        Spacer(Modifier.height(22.dp))
        Text("SPLIT", style = Mono, color = Ink.muted)
        Spacer(Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            pieces.forEachIndexed { index, piece ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(chipColor(index))
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                ) {
                    Text(piece, style = TextStyle(fontFamily = Mono.fontFamily, fontSize = 12.sp, color = Ink.text))
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, Ink.line, RoundedCornerShape(12.dp))
                .padding(14.dp),
        ) {
            Text(
                "Production tokenizers use byte-pair encoding over the whole vocabulary, so their " +
                    "counts differ from this one. The shape of the problem is the same: text is not " +
                    "free, and the cost of the same sentence varies by language and by content.",
                style = MaterialTheme.typography.bodyMedium,
                color = Ink.muted,
                fontSize = 12.5.sp,
            )
        }
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Ink.surface)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Text(label.uppercase(), style = Mono, color = Ink.muted, fontSize = 9.sp)
        Spacer(Modifier.height(4.dp))
        Text(value, style = Mono, color = Ink.amber)
    }
}

private fun chipColor(index: Int) = when (index % 3) {
    0 -> Ink.amber.copy(alpha = 0.16f)
    1 -> Ink.info.copy(alpha = 0.14f)
    else -> Ink.success.copy(alpha = 0.14f)
}
