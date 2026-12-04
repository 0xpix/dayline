package com.pix.dayline.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow

@Composable
fun GestureHeading(
    title: String,
    subtitle: String,
    onHeading: (() -> Unit)? = null,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    canUndo: Boolean = false,
    onUndo: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f).then(
                    if (onHeading == null) Modifier else Modifier
                        .semantics { contentDescription = "$title, open calendar" }
                        .clickable(role = Role.Button, onClick = onHeading)
                ).heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val titleSize = when { title.length >= 9 -> 31.sp; title.length >= 7 -> 35.sp; else -> 39.sp }
                Text(title, style = MaterialTheme.typography.displayMedium.copy(fontSize = titleSize, lineHeight = 45.sp),
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (onHeading != null) {
                    Spacer(Modifier.width(6.dp))
                    val ink = MaterialTheme.colorScheme.onSurfaceVariant
                    Canvas(Modifier.size(12.dp)) {
                        drawLine(ink, Offset(size.width*.15f,size.height*.36f), Offset(size.width*.5f,size.height*.7f),1.5.dp.toPx(),StrokeCap.Round)
                        drawLine(ink, Offset(size.width*.5f,size.height*.7f), Offset(size.width*.85f,size.height*.36f),1.5.dp.toPx(),StrokeCap.Round)
                    }
                }
            }
            if (canUndo) HeaderAction("Undo last change", "undo", onUndo)
            HeaderAction("Search", "search", onSearch)
            HeaderAction("Settings", "settings", onSettings)
        }
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = if (onHeading == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onHeading))
    }
}

@Composable
private fun HeaderAction(description: String, kind: String, onClick: () -> Unit) {
    val ink = MaterialTheme.colorScheme.onBackground
    Box(Modifier.size(48.dp).semantics { contentDescription = description }.clickable(role = Role.Button,onClick = onClick),
        contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(21.dp)) {
            val w = size.width; val h = size.height; val stroke = 1.65.dp.toPx()
            when (kind) {
                "search" -> {
                    drawCircle(ink, w*.28f, Offset(w*.43f,h*.43f),style=Stroke(stroke))
                    drawLine(ink,Offset(w*.63f,h*.63f),Offset(w*.86f,h*.86f),stroke,StrokeCap.Round)
                }
                "undo" -> {
                    drawArc(ink, 205f, 245f, false, topLeft=Offset(w*.20f,h*.18f),
                        size=androidx.compose.ui.geometry.Size(w*.66f,h*.66f), style=Stroke(stroke,cap=StrokeCap.Round))
                    drawLine(ink, Offset(w*.18f,h*.20f), Offset(w*.18f,h*.48f),stroke,StrokeCap.Round)
                    drawLine(ink, Offset(w*.18f,h*.48f), Offset(w*.44f,h*.48f),stroke,StrokeCap.Round)
                }
                else -> {
                    listOf(.25f,.5f,.75f).forEachIndexed { index, y ->
                        val knob = listOf(.37f,.66f,.44f)[index]
                        drawLine(ink,Offset(w*.12f,h*y),Offset(w*.88f,h*y),stroke,StrokeCap.Round)
                        drawCircle(ink,w*.105f,Offset(w*knob,h*y))
                    }
                }
            }
        }
    }
}

/** A single floating action. The content remains visible behind the tinted circle. */
@Composable
fun FloatingAddButton(onAdd: () -> Unit, modifier: Modifier = Modifier) {
    val ink = MaterialTheme.colorScheme.onBackground
    Surface(
        modifier = modifier.size(58.dp)
            .semantics { contentDescription = "Add activity" }
            .clickable(role = Role.Button, onClick = onAdd),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = .78f),
        contentColor = ink,
        border = androidx.compose.foundation.BorderStroke(1.dp, ink.copy(alpha = .18f)),
        tonalElevation = 0.dp,
        shadowElevation = 3.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(24.dp)) {
                val stroke = 1.8.dp.toPx()
                drawLine(ink, Offset(size.width*.15f,size.height*.5f), Offset(size.width*.85f,size.height*.5f), stroke, StrokeCap.Round)
                drawLine(ink, Offset(size.width*.5f,size.height*.15f), Offset(size.width*.5f,size.height*.85f), stroke, StrokeCap.Round)
            }
        }
    }
}
