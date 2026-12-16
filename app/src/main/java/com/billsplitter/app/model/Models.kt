package com.billsplitter.app.model

import java.util.concurrent.atomic.AtomicLong

/**
 * Amounts and percents are kept as the text the user typed, and parsed by [SplitCalculator].
 * [price] is the price of one; the line costs price × [quantity].
 * [sharedWith] lists the other people (by id) who share this item with its owner; the line is
 * then split equally between the owner and them.
 */
data class Item(
    val id: Long,
    val name: String = "",
    val price: String = "",
    val quantity: Int = 1,
    val sharedWith: List<Long> = emptyList(),
)

data class Person(
    val id: Long,
    val name: String,
    val items: List<Item>,
)

data class Tax(
    val id: Long,
    val name: String = "",
    val percent: String = "",
)

/** A discount is either a percent or a fixed amount, taken off before or after taxes. */
data class Discount(
    val id: Long,
    val name: String = "",
    val value: String = "",
    val isPercent: Boolean = true,
    val afterTax: Boolean = false,
)

/** A fixed extra amount such as delivery or a tip. Fees are not taxed or discounted. */
data class Fee(
    val id: Long,
    val name: String = "",
    val amount: String = "",
    val splitEqually: Boolean = true,
)

data class Bill(
    val id: Long,
    val title: String,
    val createdAt: Long,
    val people: List<Person>,
    val taxes: List<Tax>,
    val discounts: List<Discount> = emptyList(),
    val fees: List<Fee> = emptyList(),
)

object IdGen {
    private val counter = AtomicLong(System.currentTimeMillis() * 1000)
    fun next(): Long = counter.incrementAndGet()
}

const val MAX_PEOPLE = 50
const val MAX_QUANTITY = 99
