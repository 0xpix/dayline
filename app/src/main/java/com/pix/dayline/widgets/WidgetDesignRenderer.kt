package com.pix.dayline.widgets

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.DashPathEffect
import android.text.TextUtils
import android.text.TextPaint
import com.pix.dayline.model.ItemColor
import com.pix.dayline.model.WidgetDesign

/** One renderer for home-screen and configuration previews. All data stays local. */
internal fun renderDesign(
    design: WidgetDesign, state: DesignSnapshot, widthDp: Int, heightDp: Int, dark: Boolean
): Bitmap {
    val width = widthDp.coerceIn(1, 640)
    val height = heightDp.coerceIn(1, 400)
    val bitmap = Bitmap.createBitmap(width * 2, height * 2, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.scale(2f, 2f)
    val w = width.toFloat()
    val h = height.toFloat()
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
    fun color(hex: String) = Color.parseColor(hex)
    fun rect(x: Float, y: Float, right: Float, bottom: Float, radius: Float, fill: Int) {
        if (right <= x || bottom <= y) return
        paint.color = fill
        canvas.drawRoundRect(x, y, right, bottom, radius, radius, paint)
    }
    fun text(value: String, x: Float, baseline: Float, size: Float, fill: Int, maxWidth: Float, bold: Boolean = false) {
        if (maxWidth <= 0f || size <= 0f) return
        textPaint.color = fill
        textPaint.textSize = size
        textPaint.typeface = if (bold) Typeface.create("sans-serif-medium", Typeface.NORMAL) else Typeface.create("sans-serif", Typeface.NORMAL)
        val fitted = TextUtils.ellipsize(value, textPaint, maxWidth, TextUtils.TruncateAt.END)
        canvas.drawText(fitted.toString(), x, baseline, textPaint)
    }
    fun line(x: Float, y: Float, right: Float, bottom: Float, fill: Int, dashed: Boolean = false) {
        paint.color = fill
        paint.strokeWidth = 1f
        paint.pathEffect = if (dashed) DashPathEffect(floatArrayOf(3f, 3f), 0f) else null
        canvas.drawLine(x, y, right, bottom, paint)
        paint.pathEffect = null
    }
    val ticket = design == WidgetDesign.ACTIVITY_TICKET
    val background = color(if (ticket) { if (dark) "#292925" else "#DEDCD0" } else { if (dark) "#18191B" else "#F1F0EB" })
    val surface = color(if (ticket) { if (dark) "#D3D5C9" else "#FAF7E9" } else { if (dark) "#18191B" else "#F1F0EB" })
    val foreground = color(if (ticket) "#30352E" else if (dark) "#F4F3ED" else "#222322")
    val muted = color(if (ticket) "#62675C" else if (dark) "#A0A3A5" else "#686C66")
    val track = color(if (ticket) "#B9BDB0" else if (dark) "#343639" else "#D9DAD4")
    val accent = color(if (ticket) "#486743" else if (dark) "#C4D6AB" else "#486743")
    rect(0f, 0f, w, h, 22f, background)
    if (ticket) rect(4f, 4f, w-4f, h-4f, 17f, surface)
    val pad = if (w < 130f) 9f else 13f
    val content = (w-2*pad).coerceAtLeast(1f)
    // The launcher can allocate only 40dp of height for compact/keyguard
    // widgets. Use a separate dense layout instead of clipping the wide card.
    if (h < 90f) {
        val scale = (h / 40f).coerceIn(.75f, 1.65f)
        if (ticket) {
            val seam = h * .65f
            text("DAYLINE / " + state.status, pad, 10f * scale, 7f * scale, muted, content, true)
            text(state.title, pad, seam - 3f, 11f * scale, foreground, content, true)
            line(4f, seam, w-4f, seam, muted, true)
            paint.color = background
            canvas.drawCircle(4f, seam, 3f, paint)
            canvas.drawCircle(w-4f, seam, 3f, paint)
            text(listOf(state.timing, state.next).filter { it.isNotBlank() }.joinToString(" · "), pad,
                h-4f, 7f * scale, foreground, content)
        } else {
            val barY = 5f
            val barH = 6f * scale
            rect(pad,barY,w-pad,barY+barH,2f,track)
            state.blocks.forEach { block ->
                val left = pad+content*block.start/1440f
                val right = pad+content*block.end/1440f
                rect(left,barY,right,barY+barH,1f,rhythmColor(block.color,dark))
            }
            val marker = pad+content*state.minute/1440f
            line(marker,barY-2f,marker,barY+barH+2f,foreground)
            text(state.title,pad,h*.62f,11f*scale,foreground,content,true)
            text(listOf(state.status,state.timing,state.next).filter { it.isNotBlank() }.joinToString(" · "),
                pad,h-4f,7f*scale,muted,content)
        }
        return bitmap
    }
    val compact = false
    val header = 20f
    val font = if (compact) 16f else if (w < 180f) 19f else 25f
    val dateLabel = if (ticket) "DAYLINE / " + state.status else state.date + " · " + state.clock
    text(dateLabel, pad, header, if (compact) 8f else 10f, muted, content, true)
    if (ticket) {
        val seam = if (compact) h*.67f else h*.57f
        text(state.title, pad, header+font+3f, font, foreground, content, true)
        if (!compact) text(state.range, pad, (header+font+18f).coerceAtMost(seam-4f), 10f, muted, content)
        line(4f,seam,w-4f,seam,muted,true)
        paint.color = background
        canvas.drawCircle(4f,seam,5f,paint)
        canvas.drawCircle(w-4f,seam,5f,paint)
        if (compact) {
            text(listOf(state.timing,state.next).filter { it.isNotBlank() }.joinToString(" · "),pad,h-8f,9f,foreground,content)
        } else {
            text(state.timing.ifBlank { "OPEN DAY" },pad,seam+17f,if(w<180f) 13f else 17f,foreground,content,true)
            text(state.next,pad,(seam+33f).coerceAtMost(h-12f),10f,muted,content)
            if(h>=115f) {
                val y = h-9f
                rect(pad,y-3f,w-pad,y,1.5f,track)
                rect(pad,y-3f,pad+content*state.progress,y,1.5f,accent)
            }
        }
    } else {
        val y = if (compact) 21f else 30f
        val barHeight = if (compact) 10f else 17f
        rect(pad,y,w-pad,y+barHeight,3f,track)
        state.blocks.forEach { block ->
            val left = pad+content*block.start/1440f
            val right = pad+content*block.end/1440f
            rect(left,y,(right-.4f).coerceAtLeast(left+.4f),y+barHeight,1f,rhythmColor(block.color,dark))
        }
        val marker = pad + content*state.minute/1440f
        line(marker,y-3f,marker,y+barHeight+3f,foreground)
        if(!compact) {
            text("00:00",pad,y+barHeight+12f,8f,muted,content*.5f)
            text("24:00",w-pad-23f,y+barHeight+12f,8f,muted,23f)
        }
        val titleY = (y+barHeight+font+16f).coerceAtMost(h-20f)
        text(state.title,pad,titleY,font,foreground,content,true)
        val footer = listOf(state.status,state.timing,state.next).filter { it.isNotBlank() }.joinToString(" · ")
        text(footer,pad,(titleY+15f).coerceAtMost(h-7f),if(compact) 8f else 10f,muted,content)
    }
    return bitmap
}

private fun rhythmColor(color: ItemColor, dark: Boolean): Int = Color.parseColor(when(color) {
    ItemColor.BLUE -> "#7295D0"
    ItemColor.SAGE -> "#82AC88"
    ItemColor.AMBER -> "#C7A466"
    ItemColor.ROSE -> "#C58B85"
    ItemColor.VIOLET -> "#A18AC2"
    ItemColor.MONO -> if(dark) "#888C91" else "#9A9D98"
})
