package com.billsplitter.app.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import com.billsplitter.app.model.Bill
import com.billsplitter.app.model.PersonSplit
import com.billsplitter.app.model.SplitCalculator
import java.io.File

/**
 * Draws the split as a PNG (light colours, like a printed receipt) and shares it.
 * Uses only android.graphics, so no extra library is needed.
 */
private class L(val label: String, val amount: Long, val detail: String?)

object SplitImage {

    private const val WIDTH = 1080
    private const val PAD = 48f
    private const val CARD_PAD = 40f
    private const val MAX_DETAILED_HEIGHT = 9000
    private const val MAX_HEIGHT = 16000

    private const val BG = 0xFFF5F5F7.toInt()
    private const val INK = 0xFF111111.toInt()
    private const val MUTED = 0xFF5C5C63.toInt()
    private const val FAINT = 0xFF8E8E93.toInt()
    private const val HERO_SUB = 0xFFB5B5BD.toInt()
    private const val WHITE = 0xFFFFFFFF.toInt()
    private val PERSON = intArrayOf(
        0xFFE30000.toInt(), 0xFF1F4BFF.toInt(), 0xFF007A1B.toInt(),
        0xFF8E00D6.toInt(), 0xFFD6006A.toInt(), 0xFF00799F.toInt(),
    )

    fun share(context: Context, bill: Bill, splits: List<PersonSplit>, title: String, currency: String) {
        val bitmap = render(bill, splits, title, currency)
        val dir = File(context.cacheDir, "images").apply { mkdirs() }
        val file = File(dir, "split.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Share split"))
    }

    fun render(bill: Bill, splits: List<PersonSplit>, title: String, currency: String): Bitmap {
        var detailed = true
        var height = draw(null, bill, splits, title, currency, true)
        if (height > MAX_DETAILED_HEIGHT) {
            detailed = false
            height = draw(null, bill, splits, title, currency, false)
        }
        val bitmap = Bitmap.createBitmap(WIDTH, height.coerceAtMost(MAX_HEIGHT), Bitmap.Config.ARGB_8888)
        draw(Canvas(bitmap), bill, splits, title, currency, detailed)
        return bitmap
    }

    private fun paint(size: Float, color: Int, bold: Boolean = false) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    /** Draws left text (ellipsized) and right-aligned text on the same baseline. */
    private fun row(c: Canvas?, left: String, right: String, x0: Float, x1: Float, baseline: Float, lp: TextPaint, rp: TextPaint) {
        if (c == null) return
        val rightWidth = rp.measureText(right)
        val room = (x1 - x0 - rightWidth - 24f).coerceAtLeast(40f)
        val l = TextUtils.ellipsize(left, lp, room, TextUtils.TruncateAt.END).toString()
        c.drawText(l, x0, baseline, lp)
        c.drawText(right, x1 - rightWidth, baseline, rp)
    }

    private fun chargesText(bill: Bill, currency: String): String = buildList {
        bill.taxes.forEachIndexed { i, t ->
            add("${SplitCalculator.taxLabel(t, i)} ${SplitCalculator.formatPercent(SplitCalculator.parsePercent(t.percent))}%")
        }
        bill.discounts.forEachIndexed { i, d ->
            add("${SplitCalculator.discountLabel(d, i)} −${SplitCalculator.discountValueText(d, currency)}")
        }
        bill.fees.forEachIndexed { i, f ->
            add("${SplitCalculator.feeLabel(f, i)} ${SplitCalculator.formatMoney(SplitCalculator.parseMoney(f.amount))}")
        }
    }.joinToString("  ·  ")

    /** Draws everything when [c] is not null; always returns the height needed. */
    private fun draw(
        c: Canvas?,
        bill: Bill,
        splits: List<PersonSplit>,
        title: String,
        currency: String,
        detailed: Boolean,
    ): Int {
        c?.drawColor(BG)
        val left = PAD
        val right = WIDTH - PAD
        var y = PAD

        // ---- Hero card: title, total, subtotal and charges ----
        val subP = paint(34f, HERO_SUB)
        val totalP = paint(96f, WHITE, bold = true)
        val curP = paint(40f, WHITE, bold = true)
        val chargesP = paint(30f, HERO_SUB)
        val total = splits.sumOf { it.total }
        val people = if (splits.size == 1) "1 person" else "${splits.size} people"
        val charges = chargesText(bill, currency)
        val chargesLayout = if (charges.isEmpty()) null else
            StaticLayout.Builder.obtain(charges, 0, charges.length, chargesP, (right - left - 2 * CARD_PAD).toInt())
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .build()
        val heroHeight = CARD_PAD + 50f + 120f + 50f + (chargesLayout?.let { 16f + it.height } ?: 0f) + CARD_PAD
        c?.drawRoundRect(RectF(left, y, right, y + heroHeight), 44f, 44f, fill(INK))
        if (c != null) {
            val x = left + CARD_PAD
            var b = y + CARD_PAD + 36f
            c.drawText(TextUtils.ellipsize("$title · $people", subP, right - left - 2 * CARD_PAD, TextUtils.TruncateAt.END).toString(), x, b, subP)
            b += 120f
            val totalText = SplitCalculator.formatMoney(total)
            c.drawText(totalText, x, b, totalP)
            c.drawText(currency, x + totalP.measureText(totalText) + 14f, b, curP)
            b += 50f
            c.drawText("Subtotal ${SplitCalculator.formatMoney(splits.sumOf { it.subtotal })}", x, b, subP)
            chargesLayout?.let {
                c.save()
                c.translate(x, b + 22f)
                it.draw(c)
                c.restore()
            }
        }
        y += heroHeight + 28f

        // ---- One card per person ----
        val nameP = paint(42f, WHITE, bold = true)
        val payP = paint(44f, WHITE, bold = true)
        val lineP = paint(34f, MUTED)
        val amountP = paint(34f, MUTED)
        val detailP = paint(28f, FAINT)
        val headerHeight = 112f
        splits.forEachIndexed { i, s ->
            val color = PERSON[i % PERSON.size]
            val lines = if (!detailed) emptyList() else buildList {
                s.items.forEach { add(L(it.label, it.amount, it.detail)) }
                s.discountsBeforeTax.forEach { add(L(it.label, it.amount, null)) }
                s.taxLines.forEach { add(L("${it.label} ${SplitCalculator.formatPercent(it.percent)}%", it.amount, null)) }
                s.discountsAfterTax.forEach { add(L(it.label, it.amount, null)) }
                s.fees.forEach { add(L(it.label, it.amount, null)) }
            }
            val bodyHeight = if (lines.isEmpty()) 0f else 28f + lines.sumOf { if (it.detail != null) 92L else 54L } + 20f
            val cardHeight = headerHeight + bodyHeight
            if (c != null) {
                c.drawRoundRect(RectF(left, y, right, y + cardHeight), 40f, 40f, fill(WHITE))
                c.drawRoundRect(RectF(left, y, right, y + headerHeight), 40f, 40f, fill(color))
                if (bodyHeight > 0f) c.drawRect(RectF(left, y + headerHeight - 40f, right, y + headerHeight), fill(color))
                row(
                    c,
                    SplitCalculator.personName(s.person, i),
                    "${SplitCalculator.formatMoney(s.total)} $currency",
                    left + CARD_PAD, right - CARD_PAD, y + 72f, nameP, payP,
                )
                var b = y + headerHeight + 28f
                lines.forEach { l ->
                    b += 42f
                    row(c, l.label, SplitCalculator.formatMoney(l.amount), left + CARD_PAD, right - CARD_PAD, b, lineP, amountP)
                    if (l.detail != null) {
                        b += 38f
                        c.drawText(
                            TextUtils.ellipsize(l.detail, detailP, right - left - 2 * CARD_PAD, TextUtils.TruncateAt.END).toString(),
                            left + CARD_PAD, b, detailP,
                        )
                    }
                    b += 12f
                }
            }
            y += cardHeight + 20f
        }

        // ---- Footer ----
        val footP = paint(28f, FAINT)
        y += 20f
        if (c != null) {
            val text = "Split with Checkmate"
            c.drawText(text, (WIDTH - footP.measureText(text)) / 2f, y + 28f, footP)
        }
        y += 28f + PAD
        return y.toInt()
    }
}
