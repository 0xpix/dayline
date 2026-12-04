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

@Composable
fun GestureFooter(
    leftLabel: String?,
    rightLabel: String?,
    onLeft: () -> Unit = {},
    onRight: () -> Unit = {},
    onAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.background, tonalElevation = 0.dp) {
        Column {
            Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha=.14f)))
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (leftLabel != null) GestureDestination(leftLabel, false, onLeft)
                }
                Surface(Modifier.size(50.dp).semantics { contentDescription = "Add activity" }.clickable(role = Role.Button, onClick = onAdd),
                    shape = CircleShape, color = MaterialTheme.colorScheme.onBackground, contentColor = MaterialTheme.colorScheme.background) {
                    Box(contentAlignment = Alignment.Center) { Text("+", fontSize = 30.sp, lineHeight = 32.sp) }
                }
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                    if (rightLabel != null) GestureDestination(rightLabel, true, onRight)
                }
            }
        }
    }
}

@Composable
private fun GestureDestination(label: String, right: Boolean, onClick: () -> Unit) {
    val ink = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.widthIn(min=64.dp).heightIn(min=48.dp)
        .semantics { contentDescription = "Open $label" }.clickable(role=Role.Button,onClick=onClick),
        horizontalAlignment = if (right) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.Center) {
        Text(label, style=MaterialTheme.typography.labelMedium, color=ink)
        Spacer(Modifier.height(5.dp))
        Canvas(Modifier.size(26.dp,12.dp)) {
            val cy=size.height/2f; val x=if(right)size.width-1.dp.toPx() else 1.dp.toPx()
            val tail=if(right) x-5.dp.toPx() else x+5.dp.toPx()
            val stroke=1.3.dp.toPx()
            drawLine(ink,Offset(1.dp.toPx(),cy),Offset(size.width-1.dp.toPx(),cy),stroke,StrokeCap.Round)
            drawLine(ink,Offset(x,cy),Offset(tail,cy-4.dp.toPx()),stroke,StrokeCap.Round)
            drawLine(ink,Offset(x,cy),Offset(tail,cy+4.dp.toPx()),stroke,StrokeCap.Round)
        }
    }
}
