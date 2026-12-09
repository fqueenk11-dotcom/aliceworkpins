package com.example.pinboard

import android.graphics.*
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils

object BoardRenderer {
    fun render(list: List<Note>, size: Int): Bitmap {
        val w = 1000
        val h = 560
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(),
                0xFF1E232D.toInt(), 0xFF0B0D12.toInt(), Shader.TileMode.CLAMP)
        }
        c.drawRoundRect(0f, 0f, w.toFloat(), h.toFloat(), 36f, 36f, bg)
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 3f; color = 0x33FFFFFF
        }
        c.drawRoundRect(2f, 2f, w - 2f, h - 2f, 36f, 36f, border)

        val cols = 3
        val rows = (size + cols - 1) / cols
        val pad = 28f
        val cw = (w - pad * (cols + 1)) / cols
        val ch = (h - pad * (rows + 1)) / rows

        val paper = Paint(Paint.ANTI_ALIAS_FLAG)
        val pinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE53935.toInt() }
        val pinLight = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66FFFFFF }
        val hl = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 6f; color = Color.WHITE
        }
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF222222.toInt(); textSize = 34f
        }

        list.take(size).forEachIndexed { i, n ->
            val x = pad + (i % cols) * (cw + pad)
            val y = pad + (i / cols) * (ch + pad)
            c.save()
            c.rotate(((i % 3) - 1) * 2.5f, x + cw / 2, y + ch / 2)
            paper.color = n.color
            val r = RectF(x, y, x + cw, y + ch)
            c.drawRoundRect(r, 14f, 14f, paper)
            if (i == 0) c.drawRoundRect(r, 14f, 14f, hl)

            val tw = (cw - 32).toInt()
            val layout = StaticLayout.Builder.obtain(n.text, 0, n.text.length, tp, tw)
                .setMaxLines(4).setEllipsize(TextUtils.TruncateAt.END).build()
            c.save()
            c.translate(x + 16, y + 40)
            layout.draw(c)
            c.restore()

            c.drawCircle(x + cw / 2, y + 6f, 15f, pinPaint)
            c.drawCircle(x + cw / 2 - 5, y + 1f, 5f, pinLight)
            c.restore()
        }
        return bmp
    }
}
