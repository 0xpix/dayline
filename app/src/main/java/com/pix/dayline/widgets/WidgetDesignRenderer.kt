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

/** Aspect-correct drawings for actual widget bounds. Text is laid out in separate regions. */
internal fun renderDesign(
    design: WidgetDesign, state: DesignSnapshot, widthDp: Int, heightDp: Int, dark: Boolean
): Bitmap {
    val width = widthDp.coerceIn(1, 640)
    val height = heightDp.coerceIn(1, 400)
    val bitmap = Bitmap.createBitmap(width * 3, height * 3, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.scale(3f, 3f)
    val w = width.toFloat()
    val h = height.toFloat()
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val tp = TextPaint(Paint.ANTI_ALIAS_FLAG)
    fun color(hex: String) = Color.parseColor(hex)
    fun rect(x: Float, y: Float, r: Float, b: Float, radius: Float, fill: Int) {
        if (r <= x || b <= y) return
        paint.color = fill
        canvas.drawRoundRect(x,y,r,b,radius,radius,paint)
    }
    fun text(value: String, x: Float, baseline: Float, size: Float, fill: Int, max: Float, bold: Boolean = false) {
        if (max <= 0f || size <= 0f || value.isBlank()) return
        tp.color = fill; tp.textSize = size
        tp.typeface = Typeface.create(if (bold) "sans-serif-medium" else "sans-serif", Typeface.NORMAL)
        canvas.drawText(TextUtils.ellipsize(value,tp,max,TextUtils.TruncateAt.END).toString(),x,baseline,tp)
    }
    fun line(x: Float,y: Float,r: Float,b: Float,fill: Int,dashed: Boolean=false) {
        paint.color=fill; paint.strokeWidth=1f
        paint.pathEffect=if(dashed) DashPathEffect(floatArrayOf(3f,3f),0f) else null
        canvas.drawLine(x,y,r,b,paint); paint.pathEffect=null
    }
    val ticket = design == WidgetDesign.ACTIVITY_TICKET
    val bg = color(if (ticket) { if(dark) "#292925" else "#DEDCD0" } else { if(dark) "#18191B" else "#F1F0EB" })
    val surface = color(if(ticket) { if(dark) "#D3D5C9" else "#FAF7E9" } else { if(dark) "#18191B" else "#F1F0EB" })
    val fg = color(if(ticket) "#30352E" else if(dark) "#F4F3ED" else "#222322")
    val muted = color(if(ticket) "#62675C" else if(dark) "#A0A3A5" else "#686C66")
    val track = color(if(ticket) "#B9BDB0" else if(dark) "#343639" else "#D9DAD4")
    val accent = color(if(ticket) "#486743" else if(dark) "#C4D6AB" else "#486743")
    rect(0f,0f,w,h, minOf(20f,h*.24f),bg)
    if(ticket) rect(3f,3f,w-3f,h-3f,minOf(16f,h*.19f),surface)
    val pad=if(w<140f) 10f else 13f
    val content=(w-2*pad).coerceAtLeast(1f)
    fun rhythm(y: Float, barH: Float) {
        rect(pad,y,w-pad,y+barH,3f,track)
        state.blocks.forEach { block ->
            val l=pad+content*block.start/1440f
            val r=pad+content*block.end/1440f
            rect(l,y,(r-.5f).coerceAtLeast(l+.3f),y+barH,1.5f,rhythmColor(block.color,dark))
        }
        val marker=pad+content*state.minute/1440f
        line(marker,y-3f,marker,y+barH+3f,fg)
    }
    // A one-row widget is a separate compact composition, not a squeezed full card.
    if(h<90f) {
        if(ticket) {
            val split=if(w>=170f) w*.66f else w*.58f
            val labelY=if(h<48f) 13f else 17f
            text("DAYLINE / "+state.status,pad,labelY,8f,muted,split-pad-5f,true)
            text(state.title,pad,h*.65f,if(h<48f) 12f else 17f,fg,split-pad-6f,true)
            line(split,6f,split,h-6f,muted,true)
            paint.color=bg
            canvas.drawCircle(split,3f,4f,paint); canvas.drawCircle(split,h-3f,4f,paint)
            text(state.timing.ifBlank { "OPEN DAY" },split+8f,h*.47f,if(h<48f) 10f else 13f,fg,w-split-14f,true)
            text(if(state.next.isNotBlank()) state.next.removePrefix("NEXT · ") else state.range,split+8f,h*.76f,8f,muted,w-split-14f)
        } else {
            rhythm(8f,if(h<48f) 6f else 9f)
            val split=if(w>=170f) w*.65f else w*.58f
            text(state.title,pad,h*.72f,if(h<48f) 12f else 17f,fg,split-pad-4f,true)
            text(state.timing.ifBlank { state.status },split,h*.71f,if(h<48f) 9f else 11f,muted,w-pad-split)
            if(h>=57f) text(if(state.next.isNotBlank()) state.next else state.range,pad,h-7f,9f,muted,content)
        }
        return bitmap
    }
    // Full design requires two launcher rows. The compact widget can be resized vertically.
    val heading=if(w<180f) 20f else 26f
    if(ticket) {
        val seam=h*.57f
        text("DAYLINE / "+state.status,pad,20f,10f,muted,content,true)
        text(state.title,pad,(seam-17f).coerceAtLeast(37f),heading,fg,content,true)
        text(state.range,pad,seam-5f,10f,muted,content)
        line(3f,seam,w-3f,seam,muted,true)
        paint.color=bg; canvas.drawCircle(3f,seam,6f,paint); canvas.drawCircle(w-3f,seam,6f,paint)
        val split=if(w>=210f) w*.46f else w*.51f
        text(if(state.status=="NOW") "TIME LEFT" else if(state.status=="NEXT") "STARTS IN" else "OPEN DAY",pad,seam+14f,8f,muted,split-pad-3f,true)
        text(state.timing.removePrefix("in ").removeSuffix(" left"),pad,(seam+35f).coerceAtMost(h-12f),if(w<180f) 17f else 22f,fg,split-pad-4f,true)
        if(state.next.isNotBlank()) {
            text("UP NEXT",split,seam+14f,8f,muted,w-pad-split,true)
            text(state.next.removePrefix("NEXT · "),split,(seam+32f).coerceAtMost(h-12f),11f,fg,w-pad-split)
        }
        if(h>=115f) {
            rect(pad,h-10f,w-pad,h-7f,1.5f,track)
            rect(pad,h-10f,pad+content*state.progress,h-7f,1.5f,accent)
        }
    } else {
        text(state.date+" · "+state.clock,pad,19f,10f,muted,content,true)
        rhythm(29f,if(h<115f) 12f else 18f)
        if(h>=115f) {
            text("00:00",pad,58f,8f,muted,content*.5f)
            text("24:00",w-pad-24f,58f,8f,muted,24f)
        }
        val titleY=if(h<115f) h-27f else h-37f
        text(state.title,pad,titleY,heading,fg,content,true)
        text(state.timing.ifBlank { state.status },pad,titleY+15f,11f,muted,content)
        if(h>=115f) text(if(state.next.isNotBlank()) state.next else state.range,pad,h-8f,10f,muted,content)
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
