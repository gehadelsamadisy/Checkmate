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

    private fun bill(
        people: List<Person>,
        taxes: List<Tax> = emptyList(),
        discounts: List<Discount> = emptyList(),
        fees: List<Fee> = emptyList(),
    ) = Bill(id(), "", 0L, people, taxes, discounts, fees)

    private fun single(p: Person, taxes: List<Tax>) = SplitCalculator.splitBill(bill(listOf(p), taxes)).single()

    private fun assertAddsUp(b: Bill) {
        val splits = SplitCalculator.splitBill(b)
        for (s in splits) {
            val parts = s.subtotal + s.discountsBeforeTax.sumOf { it.amount } + s.taxLines.sumOf { it.amount } +
                s.discountsAfterTax.sumOf { it.amount } + s.fees.sumOf { it.amount }
            assertEquals(s.total, parts)
            assertEquals(s.subtotal, s.items.sumOf { it.amount })
        }
    }

    @Test
    fun exampleFromTheBrief() {
        // Ice latte 150 + espresso 100, with 12% service and 14% VAT.
        val split = single(person("150", "100", names = listOf("Ice latte", "Espresso")), listOf(tax("Service", "12"), tax("VAT", "14")))
        assertEquals(25_000L, split.subtotal)
        assertEquals(listOf(3_000L, 3_500L), split.taxLines.map { it.amount })
        assertEquals(31_500L, split.total)
        assertEquals("315.00", SplitCalculator.formatMoney(split.total))
    }

    @Test
    fun itemNamesAreOptional() {
        val split = single(person("80"), emptyList())
        assertEquals(8_000L, split.total)
        assertEquals("Item 1", split.items.single().label)
    }

    @Test
    fun noTaxesMeansTotalEqualsSubtotal() {
        val split = single(person("10.50", "4.25"), emptyList())
        assertEquals(1_475L, split.subtotal)
        assertEquals(1_475L, split.total)
    }

    @Test
    fun taxesAreRoundedHalfUpPerLine() {
        // 33.33 * 14% = 4.6662 -> 4.67
        val split = single(person("33.33"), listOf(tax("VAT", "14")))
        assertEquals(467L, split.taxLines.single().amount)
        assertEquals(3_800L, split.total)
    }

    @Test
    fun decimalPercentWorks() {
        val split = single(person("200"), listOf(tax("", "12.5")))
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
    fun quantityMultipliesThePrice() {
        val p = Person(id(), "A", listOf(Item(id(), "Espresso", "75", quantity = 2)))
        val split = single(p, emptyList())
        assertEquals(15_000L, split.subtotal)
        assertEquals("2 × 75.00", split.items.single().detail)
    }

    @Test
    fun sharedItemIsSplitEquallyAndAddsUpExactly() {
        val b2 = Person(id(), "B", emptyList())
        val c2 = Person(id(), "C", emptyList())
        val a2 = Person(id(), "A", listOf(Item(id(), "Pizza", "100", sharedWith = listOf(b2.id, c2.id))))
        val b = bill(listOf(a2, b2, c2))
        val splits = SplitCalculator.splitBill(b)
        // 100.00 / 3: the owner gets the extra piastre.
        assertEquals(listOf(3_334L, 3_333L, 3_333L), splits.map { it.subtotal })
        assertEquals(10_000L, SplitCalculator.billTotal(b))
        assertEquals(a2.id, splits[1].items.single().ownerId)
        assertEquals("shared by 3 · from A", splits[1].items.single().detail)
        assertAddsUp(b)
    }

    @Test
    fun sharingWithARemovedPersonIsIgnored() {
        val a = Person(id(), "A", listOf(Item(id(), "Pizza", "90", sharedWith = listOf(999L))))
        assertEquals(9_000L, single(a, emptyList()).subtotal)
    }

    @Test
    fun percentDiscountBeforeTaxLowersTheTaxes() {
        val p = person("150", "100")
        val b = bill(
            listOf(p),
            listOf(tax("Service", "12"), tax("VAT", "14")),
            listOf(Discount(id(), "Promo", "10", isPercent = true, afterTax = false)),
        )
        val s = SplitCalculator.splitBill(b).single()
        assertEquals(-2_500L, s.discountsBeforeTax.single().amount)
        assertEquals(listOf(2_700L, 3_150L), s.taxLines.map { it.amount }) // on 225.00
        assertEquals(28_350L, s.total)
        assertAddsUp(b)
    }

    @Test
    fun percentDiscountAfterTax() {
        val b = bill(
            listOf(person("150", "100")),
            listOf(tax("Service", "12"), tax("VAT", "14")),
            listOf(Discount(id(), "", "10", isPercent = true, afterTax = true)),
        )
        val s = SplitCalculator.splitBill(b).single()
        assertEquals(listOf(3_000L, 3_500L), s.taxLines.map { it.amount })
        assertEquals(-3_150L, s.discountsAfterTax.single().amount) // 10% of 315.00
        assertEquals(28_350L, s.total)
        assertEquals("Discount 1", s.discountsAfterTax.single().label)
    }

    @Test
    fun fixedDiscountIsSharedByWhatEachOrdered() {
        val b = bill(
            listOf(person("200"), person("100")),
            discounts = listOf(Discount(id(), "", "30", isPercent = false, afterTax = false)),
        )
        val splits = SplitCalculator.splitBill(b)
        assertEquals(listOf(-2_000L, -1_000L), splits.map { it.discountsBeforeTax.single().amount })
        assertEquals(27_000L, SplitCalculator.billTotal(b))
        assertAddsUp(b)
    }

    @Test
    fun fixedDiscountCannotExceedTheBill() {
        val b = bill(listOf(person("20")), discounts = listOf(Discount(id(), "", "50", isPercent = false)))
        assertEquals(0L, SplitCalculator.billTotal(b))
    }

    @Test
    fun feeSplitEquallyAddsUpExactly() {
        val b = bill(listOf(person("50"), person("80"), person("10")), fees = listOf(Fee(id(), "Delivery", "10", splitEqually = true)))
        val splits = SplitCalculator.splitBill(b)
        assertEquals(listOf(334L, 333L, 333L), splits.map { it.fees.single().amount })
        assertEquals(15_000L, SplitCalculator.billTotal(b))
        assertAddsUp(b)
    }

    @Test
    fun feeSplitByOrderIsProportional() {
        val b = bill(
            listOf(person("200"), person("100")),
            listOf(tax("VAT", "14")),
            fees = listOf(Fee(id(), "Tip", "50", splitEqually = false)),
        )
        val splits = SplitCalculator.splitBill(b)
        // 50 × 2/3 = 33.333 and 50 × 1/3 = 16.667: the larger remainder gets the extra piastre.
        assertEquals(listOf(3_333L, 1_667L), splits.map { it.fees.single().amount })
        // Fees are not taxed.
        assertEquals(listOf(2_800L, 1_400L), splits.map { it.taxLines.single().amount })
        assertAddsUp(b)
    }

    @Test
    fun allocateAlwaysAddsUp() {
        assertEquals(listOf(4L, 3L, 3L), SplitCalculator.allocate(10L, listOf(1L, 1L, 1L)))
        assertEquals(listOf(5L, 5L), SplitCalculator.allocate(10L, listOf(0L, 0L)))
        assertEquals(listOf(0L, 7L), SplitCalculator.allocate(7L, listOf(0L, 3L)))
        assertEquals(1_000_001L, SplitCalculator.allocate(1_000_001L, listOf(3L, 7L, 11L)).sum())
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
        assertEquals("−25.00", SplitCalculator.formatMoney(-2_500L))
        assertEquals("14", SplitCalculator.formatPercent(SplitCalculator.parsePercent("14.0")))
        assertEquals("12.5", SplitCalculator.formatPercent(SplitCalculator.parsePercent("12.50")))
        assertEquals("0", SplitCalculator.formatPercent(SplitCalculator.parsePercent("")))
    }
}
