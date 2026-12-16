package com.billsplitter.app.model

import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** One item as it appears on a person's split. [ownerId] differs from the person when it is shared to them. */
data class ItemLine(
    val label: String,
    val detail: String?,
    val amount: Long,
    val ownerId: Long,
    val itemId: Long,
)

/** A discount (negative amount) or fee (positive amount) on a person's split. */
data class ChargeLine(val label: String, val amount: Long)

data class TaxLine(val label: String, val percent: BigDecimal, val amount: Long)

data class PersonSplit(
    val person: Person,
    val items: List<ItemLine>,
    /** Sum of the person's items and shares, in piastres (1/100 of the currency unit). */
    val subtotal: Long,
    val discountsBeforeTax: List<ChargeLine>,
    val taxLines: List<TaxLine>,
    val discountsAfterTax: List<ChargeLine>,
    val fees: List<ChargeLine>,
    val total: Long,
)

/**
 * All money is handled as whole piastres (Long) so there are no floating-point errors.
 *
 * For each person:
 *  1. subtotal = their items (price × quantity) plus their equal part of every shared item;
 *  2. discounts marked "before tax" come off the subtotal;
 *  3. every tax is a percent of that discounted amount (taxes are not compounded);
 *  4. discounts marked "after tax" come off the result;
 *  5. fees are added, either split equally or in proportion to what each person ordered.
 *
 * Percent amounts are rounded half-up per person. Fixed amounts (shared items, fixed discounts,
 * fees) are divided with the largest-remainder method so the parts always add up exactly, and
 * the bill total is the sum of the per-person totals.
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
                '٬', ' ', ' ' -> Unit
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

    fun taxAmount(base: Long, percent: BigDecimal): Long =
        BigDecimal(base).multiply(percent).divide(HUNDRED, 0, RoundingMode.HALF_UP).toLong()

    fun taxLabel(tax: Tax, index: Int): String = tax.name.trim().ifBlank { "Tax ${index + 1}" }

    fun discountLabel(d: Discount, index: Int): String = d.name.trim().ifBlank { "Discount ${index + 1}" }

    fun feeLabel(f: Fee, index: Int): String = f.name.trim().ifBlank { "Fee ${index + 1}" }

    fun itemLabel(item: Item, index: Int): String = item.name.trim().ifBlank { "Item ${index + 1}" }

    /** price × quantity, in piastres. */
    fun itemAmount(item: Item): Long = parseMoney(item.price) * item.quantity.coerceIn(1, MAX_QUANTITY)

    /** "10%" or "30.00", for showing a discount's value. */
    fun discountValueText(d: Discount, currency: String): String =
        if (d.isPercent) "${formatPercent(parsePercent(d.value))}%" else "${formatMoney(parseMoney(d.value))} $currency"

    /**
     * Splits [total] into parts proportional to [weights], using the largest-remainder method so
     * the parts add up to exactly [total]. If every weight is 0, the split is equal.
     */
    fun allocate(total: Long, weights: List<Long>): List<Long> {
        if (weights.isEmpty()) return emptyList()
        val w = weights.map { it.coerceAtLeast(0L) }
        val sum = w.sum()
        if (sum == 0L) return allocate(total, List(w.size) { 1L })
        val t = BigInteger.valueOf(total)
        val s = BigInteger.valueOf(sum)
        val base = LongArray(w.size)
        val rem = arrayOfNulls<BigInteger>(w.size)
        w.forEachIndexed { i, wi ->
            val qr = t.multiply(BigInteger.valueOf(wi)).divideAndRemainder(s)
            base[i] = qr[0].toLong()
            rem[i] = qr[1]
        }
        var left = total - base.sum()
        val order = w.indices.sortedWith(compareByDescending<Int> { rem[it]!! }.thenBy { it })
        var k = 0
        while (left > 0) {
            base[order[k % order.size]]++
            left--
            k++
        }
        return base.toList()
    }

    fun splitBill(bill: Bill): List<PersonSplit> {
        val people = bill.people
        val n = people.size
        if (n == 0) return emptyList()
        val indexOf = people.withIndex().associate { it.value.id to it.index }

        // 1. Items, including shared ones.
        val itemLines = List(n) { mutableListOf<ItemLine>() }
        people.forEachIndexed { ownerIdx, owner ->
            owner.items.forEachIndexed { ii, item ->
                val amount = itemAmount(item)
                if (amount == 0L) return@forEachIndexed
                val label = itemLabel(item, ii)
                val qty = item.quantity.coerceIn(1, MAX_QUANTITY)
                val qtyText = if (qty > 1) "$qty × ${formatMoney(parseMoney(item.price))}" else null
                val sharers = (listOf(ownerIdx) + item.sharedWith.mapNotNull { indexOf[it] }).distinct()
                if (sharers.size == 1) {
                    itemLines[ownerIdx] += ItemLine(label, qtyText, amount, owner.id, item.id)
                } else {
                    val parts = allocate(amount, List(sharers.size) { 1L })
                    sharers.forEachIndexed { k, who ->
                        val detail = buildList {
                            qtyText?.let { add(it) }
                            add("shared by ${sharers.size}")
                            if (who != ownerIdx) add("from ${personName(owner, ownerIdx)}")
                        }.joinToString(" · ")
                        itemLines[who] += ItemLine(label, detail, parts[k], owner.id, item.id)
                    }
                }
            }
        }
        val subtotals = itemLines.map { lines -> lines.sumOf { it.amount } }

        // 2. Discounts before tax.
        val before = List(n) { mutableListOf<ChargeLine>() }
        bill.discounts.forEachIndexed { di, d ->
            if (d.afterTax) return@forEachIndexed
            val parts = discountParts(d, subtotals)
            val label = discountLabel(d, di)
            parts.forEachIndexed { p, amt -> if (amt != 0L) before[p] += ChargeLine(label, -amt) }
        }
        val taxable = List(n) { p -> subtotals[p] + before[p].sumOf { it.amount } }

        // 3. Taxes.
        val taxLines = List(n) { p ->
            bill.taxes.mapIndexed { ti, tax ->
                val pct = parsePercent(tax.percent)
                TaxLine(taxLabel(tax, ti), pct, taxAmount(taxable[p].coerceAtLeast(0L), pct))
            }
        }
        val afterTaxBase = List(n) { p -> taxable[p] + taxLines[p].sumOf { it.amount } }

        // 4. Discounts after tax.
        val after = List(n) { mutableListOf<ChargeLine>() }
        bill.discounts.forEachIndexed { di, d ->
            if (!d.afterTax) return@forEachIndexed
            val parts = discountParts(d, afterTaxBase)
            val label = discountLabel(d, di)
            parts.forEachIndexed { p, amt -> if (amt != 0L) after[p] += ChargeLine(label, -amt) }
        }

        // 5. Fees.
        val fees = List(n) { mutableListOf<ChargeLine>() }
        bill.fees.forEachIndexed { fi, f ->
            val amount = parseMoney(f.amount).coerceAtLeast(0L)
            if (amount == 0L) return@forEachIndexed
            val parts = if (f.splitEqually) allocate(amount, List(n) { 1L }) else allocate(amount, subtotals)
            val label = feeLabel(f, fi)
            parts.forEachIndexed { p, amt -> if (amt != 0L) fees[p] += ChargeLine(label, amt) }
        }

        return people.mapIndexed { p, person ->
            val total = afterTaxBase[p] + after[p].sumOf { it.amount } + fees[p].sumOf { it.amount }
            PersonSplit(person, itemLines[p], subtotals[p], before[p], taxLines[p], after[p], fees[p], total)
        }
    }

    /** How much of discount [d] each person gets (positive amounts), given each person's [bases]. */
    private fun discountParts(d: Discount, bases: List<Long>): List<Long> {
        val safe = bases.map { it.coerceAtLeast(0L) }
        return if (d.isPercent) {
            val pct = parsePercent(d.value).max(BigDecimal.ZERO).min(HUNDRED)
            safe.map { taxAmount(it, pct) }
        } else {
            val amount = parseMoney(d.value).coerceIn(0L, safe.sum())
            if (amount == 0L) List(safe.size) { 0L } else allocate(amount, safe)
        }
    }

    fun personName(person: Person, index: Int): String = person.name.trim().ifBlank { "Person ${index + 1}" }

    fun billSubtotal(bill: Bill): Long = splitBill(bill).sumOf { it.subtotal }

    fun billTotal(bill: Bill): Long = splitBill(bill).sumOf { it.total }

    fun formatMoney(piastres: Long): String {
        val format = DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.US))
        val text = format.format(BigDecimal(piastres).abs().movePointLeft(2))
        return if (piastres < 0) "−$text" else text
    }

    fun formatPercent(percent: BigDecimal): String =
        if (percent.signum() == 0) "0" else percent.stripTrailingZeros().toPlainString()
}
