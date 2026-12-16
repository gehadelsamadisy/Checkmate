package com.billsplitter.app.model

import java.util.concurrent.atomic.AtomicLong

/** Amounts and percents are kept as the text the user typed, and parsed by [SplitCalculator]. */
data class Item(
    val id: Long,
    val name: String = "",
    val price: String = "",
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

data class Bill(
    val id: Long,
    val title: String,
    val createdAt: Long,
    val people: List<Person>,
    val taxes: List<Tax>,
)

object IdGen {
    private val counter = AtomicLong(System.currentTimeMillis() * 1000)
    fun next(): Long = counter.incrementAndGet()
}

const val MAX_PEOPLE = 50
