package com.billsplitter.app.data

import android.content.Context
import com.billsplitter.app.model.Bill
import com.billsplitter.app.model.Discount
import com.billsplitter.app.model.Fee
import com.billsplitter.app.model.Item
import com.billsplitter.app.model.MAX_QUANTITY
import com.billsplitter.app.model.Person
import com.billsplitter.app.model.Tax
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Stores every bill in one JSON file in the app's private storage. Fields added later have defaults. */
class BillRepository(context: Context) {

    private val file = File(context.filesDir, "bills.json")

    fun load(): List<Bill> = try {
        if (file.exists()) fromJson(file.readText()) else emptyList()
    } catch (e: Exception) {
        emptyList()
    }

    @Synchronized
    fun save(bills: List<Bill>) {
        val tmp = File(file.parentFile, "bills.json.tmp")
        tmp.writeText(toJson(bills))
        if (!tmp.renameTo(file)) {
            file.writeText(tmp.readText())
            tmp.delete()
        }
    }

    private fun toJson(bills: List<Bill>): String {
        val arr = JSONArray()
        for (b in bills) {
            arr.put(JSONObject().apply {
                put("id", b.id)
                put("title", b.title)
                put("createdAt", b.createdAt)
                put("people", JSONArray().apply {
                    for (p in b.people) put(JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("items", JSONArray().apply {
                            for (i in p.items) put(JSONObject().apply {
                                put("id", i.id)
                                put("name", i.name)
                                put("price", i.price)
                                put("quantity", i.quantity)
                                put("sharedWith", JSONArray().apply { i.sharedWith.forEach { put(it) } })
                            })
                        })
                    })
                })
                put("taxes", JSONArray().apply {
                    for (t in b.taxes) put(JSONObject().apply {
                        put("id", t.id)
                        put("name", t.name)
                        put("percent", t.percent)
                    })
                })
                put("discounts", JSONArray().apply {
                    for (d in b.discounts) put(JSONObject().apply {
                        put("id", d.id)
                        put("name", d.name)
                        put("value", d.value)
                        put("isPercent", d.isPercent)
                        put("afterTax", d.afterTax)
                    })
                })
                put("fees", JSONArray().apply {
                    for (f in b.fees) put(JSONObject().apply {
                        put("id", f.id)
                        put("name", f.name)
                        put("amount", f.amount)
                        put("splitEqually", f.splitEqually)
                    })
                })
            })
        }
        return JSONObject().put("version", 2).put("bills", arr).toString()
    }

    private fun JSONArray?.objects(): List<JSONObject> =
        if (this == null) emptyList() else (0 until length()).map { getJSONObject(it) }

    private fun fromJson(text: String): List<Bill> {
        val arr = JSONObject(text).optJSONArray("bills") ?: return emptyList()
        return (0 until arr.length()).map { bi ->
            val b = arr.getJSONObject(bi)
            Bill(
                id = b.getLong("id"),
                title = b.optString("title"),
                createdAt = b.optLong("createdAt"),
                people = b.optJSONArray("people").objects().map { p ->
                    Person(
                        id = p.getLong("id"),
                        name = p.optString("name"),
                        items = p.optJSONArray("items").objects().map { i ->
                            val shared = i.optJSONArray("sharedWith")
                            Item(
                                id = i.getLong("id"),
                                name = i.optString("name"),
                                price = i.optString("price"),
                                quantity = i.optInt("quantity", 1).coerceIn(1, MAX_QUANTITY),
                                sharedWith = if (shared == null) emptyList() else (0 until shared.length()).map { shared.getLong(it) },
                            )
                        },
                    )
                },
                taxes = b.optJSONArray("taxes").objects().map { t ->
                    Tax(t.getLong("id"), t.optString("name"), t.optString("percent"))
                },
                discounts = b.optJSONArray("discounts").objects().map { d ->
                    Discount(
                        id = d.getLong("id"),
                        name = d.optString("name"),
                        value = d.optString("value"),
                        isPercent = d.optBoolean("isPercent", true),
                        afterTax = d.optBoolean("afterTax", false),
                    )
                },
                fees = b.optJSONArray("fees").objects().map { f ->
                    Fee(
                        id = f.getLong("id"),
                        name = f.optString("name"),
                        amount = f.optString("amount"),
                        splitEqually = f.optBoolean("splitEqually", true),
                    )
                },
            )
        }
    }
}
