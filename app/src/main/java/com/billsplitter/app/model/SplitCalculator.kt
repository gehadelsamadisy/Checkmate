package com.billsplitter.app.model

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

data class TaxLine(val label: String, val percent: BigDecimal, val amount: Long)

data class PersonSplit(
    val person: Person,
    /** Sum of the person's items, in piastres (1/100 of the currency unit). */
    val subtotal: Long,
    val taxLines: List<TaxLine>,
    val total: Long,
)

/**
 * All money is handled as whole piastres (Long) so there are no floating-point errors.
 * Every tax is a percent of each person's subtotal (taxes are not compounded).
 * Each tax line is rounded half-up to the piastre, and the bill total is the sum of the
 * per-person totals, so the shares always add up exactly.
 */
object SplitCalculator {

    private val HUNDRED = BigDecimal(100)

    /** Converts Arabic-Indic digits and decimal separators so "١٥٠٫٥" reads as "150.5". */
    fun normalize(input: String): String {
        val sb = StringBuilder()
        for (c in input.trim()) {
            when (c) {
                in '٠'..'٩' -> sb.append('0' + (c - '٠'))
                in '۰'..'۹' -> sb.append('0' + (c - '۰'))
                '٫', ',' -> sb.append('.')
                '٬', ' ', ' ' -> Unit
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    private fun parseDecimal(input: String): BigDecimal? {
        val s = normalize(input)
        if (s.isEmpty()) return null
        return try {
            BigDecimal(s)
        } catch (e: NumberFormatException) {
            null
        }
    }

    /** Parses a typed price into piastres; anything unreadable counts as 0. */
    fun parseMoney(input: String): Long {
        val value = parseDecimal(input) ?: return 0L
        return try {
            value.setScale(2, RoundingMode.HALF_UP).movePointRight(2).longValueExact()
        } catch (e: ArithmeticException) {
            0L
        }
    }

    fun parsePercent(input: String): BigDecimal = parseDecimal(input) ?: BigDecimal.ZERO

    fun taxAmount(subtotal: Long, percent: BigDecimal): Long =
        BigDecimal(subtotal).multiply(percent).divide(HUNDRED, 0, RoundingMode.HALF_UP).toLong()

    fun taxLabel(tax: Tax, index: Int): String = tax.name.trim().ifBlank { "Tax ${index + 1}" }

    fun subtotal(person: Person): Long = person.items.sumOf { parseMoney(it.price) }

    fun split(person: Person, taxes: List<Tax>): PersonSplit {
        val sub = subtotal(person)
        val lines = taxes.mapIndexed { i, tax ->
            val pct = parsePercent(tax.percent)
            TaxLine(taxLabel(tax, i), pct, taxAmount(sub, pct))
        }
        return PersonSplit(person, sub, lines, sub + lines.sumOf { it.amount })
    }

    fun splitBill(bill: Bill): List<PersonSplit> = bill.people.map { split(it, bill.taxes) }

    fun billSubtotal(bill: Bill): Long = bill.people.sumOf { subtotal(it) }

    fun billTotal(bill: Bill): Long = splitBill(bill).sumOf { it.total }

    fun formatMoney(piastres: Long): String {
        val format = DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.US))
        return format.format(BigDecimal(piastres).movePointLeft(2))
    }

    fun formatPercent(percent: BigDecimal): String =
        if (percent.signum() == 0) "0" else percent.stripTrailingZeros().toPlainString()
}
