package com.billsplitter.app.data

import android.content.Context
import com.billsplitter.app.model.Bill
import com.billsplitter.app.model.Item
import com.billsplitter.app.model.Person
import com.billsplitter.app.model.Tax
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Stores every bill in one JSON file in the app's private storage. */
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
            })
        }
        return JSONObject().put("version", 1).put("bills", arr).toString()
    }

    private fun fromJson(text: String): List<Bill> {
        val arr = JSONObject(text).optJSONArray("bills") ?: return emptyList()
        return (0 until arr.length()).map { bi ->
            val b = arr.getJSONObject(bi)
            val people = b.optJSONArray("people") ?: JSONArray()
            val taxes = b.optJSONArray("taxes") ?: JSONArray()
            Bill(
                id = b.getLong("id"),
                title = b.optString("title"),
                createdAt = b.optLong("createdAt"),
                people = (0 until people.length()).map { pi ->
                    val p = people.getJSONObject(pi)
                    val items = p.optJSONArray("items") ?: JSONArray()
                    Person(
                        id = p.getLong("id"),
                        name = p.optString("name"),
                        items = (0 until items.length()).map { ii ->
                            val i = items.getJSONObject(ii)
                            Item(i.getLong("id"), i.optString("name"), i.optString("price"))
                        },
                    )
                },
                taxes = (0 until taxes.length()).map { ti ->
                    val t = taxes.getJSONObject(ti)
                    Tax(t.getLong("id"), t.optString("name"), t.optString("percent"))
                },
            )
        }
    }
}
