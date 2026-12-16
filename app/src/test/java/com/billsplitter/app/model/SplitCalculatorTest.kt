package com.billsplitter.app.model

import org.junit.Assert.assertEquals
import org.junit.Test

class SplitCalculatorTest {

    private var nextId = 1L
    private fun id() = nextId++

    private fun person(vararg prices: String, names: List<String> = emptyList()) = Person(
        id = id(),
        name = "P",
        items = prices.mapIndexed { i, p -> Item(id(), names.getOrElse(i) { "" }, p) },
    )

    private fun tax(name: String, percent: String) = Tax(id(), name, percent)

    private fun bill(people: List<Person>, taxes: List<Tax>) = Bill(id(), "", 0L, people, taxes)

    @Test
    fun exampleFromTheBrief() {
        // Ice latte 150 + espresso 100, with 12% service and 14% VAT.
        val p = person("150", "100", names = listOf("Ice latte", "Espresso"))
        val split = SplitCalculator.split(p, listOf(tax("Service", "12"), tax("VAT", "14")))
        assertEquals(25_000L, split.subtotal)
        assertEquals(listOf(3_000L, 3_500L), split.taxLines.map { it.amount })
        assertEquals(31_500L, split.total)
        assertEquals("315.00", SplitCalculator.formatMoney(split.total))
    }

    @Test
    fun itemNamesAreOptional() {
        val p = person("80")
        assertEquals(8_000L, SplitCalculator.split(p, emptyList()).total)
    }

    @Test
    fun noTaxesMeansTotalEqualsSubtotal() {
        val split = SplitCalculator.split(person("10.50", "4.25"), emptyList())
        assertEquals(1_475L, split.subtotal)
        assertEquals(1_475L, split.total)
    }

    @Test
    fun taxesAreRoundedHalfUpPerLine() {
        // 33.33 * 14% = 4.6662 -> 4.67
        val split = SplitCalculator.split(person("33.33"), listOf(tax("VAT", "14")))
        assertEquals(467L, split.taxLines.single().amount)
        assertEquals(3_800L, split.total)
    }

    @Test
    fun decimalPercentWorks() {
        val split = SplitCalculator.split(person("200"), listOf(tax("", "12.5")))
        assertEquals(2_500L, split.taxLines.single().amount)
        assertEquals("Tax 1", split.taxLines.single().label)
    }

    @Test
    fun billTotalIsSumOfPeopleTotals() {
        val b = bill(
            listOf(person("150", "100"), person("80"), person("33.33")),
            listOf(tax("Service", "12"), tax("VAT", "14")),
        )
        val splits = SplitCalculator.splitBill(b)
        assertEquals(splits.sumOf { it.total }, SplitCalculator.billTotal(b))
        assertEquals(listOf(31_500L, 10_080L, 4_200L), splits.map { it.total })
        assertEquals(36_333L, SplitCalculator.billSubtotal(b))
    }

    @Test
    fun arabicDigitsAndSeparatorsAreUnderstood() {
        assertEquals(15_000L, SplitCalculator.parseMoney("١٥٠"))
        assertEquals(1_250L, SplitCalculator.parseMoney("١٢٫٥"))
        assertEquals(1_250L, SplitCalculator.parseMoney("12,5"))
        assertEquals(1_250L, SplitCalculator.parseMoney("۱۲.۵"))
    }

    @Test
    fun unreadableInputCountsAsZero() {
        assertEquals(0L, SplitCalculator.parseMoney(""))
        assertEquals(0L, SplitCalculator.parseMoney("."))
        assertEquals(0L, SplitCalculator.parseMoney("-"))
        assertEquals(0L, SplitCalculator.parseMoney("abc"))
        assertEquals(0L, SplitCalculator.parseMoney("1.2.3"))
    }

    @Test
    fun formatting() {
        assertEquals("1,234.56", SplitCalculator.formatMoney(123_456L))
        assertEquals("0.00", SplitCalculator.formatMoney(0L))
        assertEquals("14", SplitCalculator.formatPercent(SplitCalculator.parsePercent("14.0")))
        assertEquals("12.5", SplitCalculator.formatPercent(SplitCalculator.parsePercent("12.50")))
        assertEquals("0", SplitCalculator.formatPercent(SplitCalculator.parsePercent("")))
    }
}
