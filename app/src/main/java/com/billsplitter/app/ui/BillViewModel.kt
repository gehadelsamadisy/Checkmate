package com.billsplitter.app.ui

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.billsplitter.app.data.BillRepository
import com.billsplitter.app.model.Bill
import com.billsplitter.app.model.Discount
import com.billsplitter.app.model.Fee
import com.billsplitter.app.model.IdGen
import com.billsplitter.app.model.Item
import com.billsplitter.app.model.MAX_PEOPLE
import com.billsplitter.app.model.Person
import com.billsplitter.app.model.SplitCalculator
import com.billsplitter.app.model.Tax
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

sealed interface Screen {
    data object History : Screen
    data object Setup : Screen
    data class Editor(val billId: Long) : Screen
    data class Summary(val billId: Long) : Screen
}

class BillViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = BillRepository(app)
    private val prefs = app.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private var saveJob: Job? = null

    var bills by mutableStateOf(repo.load().sortedByDescending { it.createdAt })
        private set
    var screen by mutableStateOf<Screen>(Screen.History)
        private set
    var currency by mutableStateOf(prefs.getString("currency", "EGP") ?: "EGP")
        private set
    var themeMode by mutableStateOf(prefs.getString("theme", "system") ?: "system")
        private set

    fun bill(id: Long): Bill? = bills.firstOrNull { it.id == id }

    fun navigate(to: Screen) {
        screen = to
    }

    /** Handles the system back button. */
    fun back() {
        when (val s = screen) {
            Screen.History -> Unit
            Screen.Setup -> screen = Screen.History
            is Screen.Editor -> {
                discardIfEmpty(s.billId)
                screen = Screen.History
            }
            is Screen.Summary -> screen = Screen.Editor(s.billId)
        }
    }

    fun saveSettings(newCurrency: String, newTheme: String) {
        currency = newCurrency.trim().ifBlank { "EGP" }
        themeMode = newTheme
        prefs.edit().putString("currency", currency).putString("theme", themeMode).apply()
    }

    // ---- Bills ----

    fun createBill(title: String, peopleCount: Int) {
        val count = peopleCount.coerceIn(1, MAX_PEOPLE)
        val bill = Bill(
            id = IdGen.next(),
            title = title.trim(),
            createdAt = System.currentTimeMillis(),
            people = (1..count).map { newPerson(it) },
            taxes = emptyList(),
        )
        bills = listOf(bill) + bills
        persist()
        screen = Screen.Editor(bill.id)
    }

    fun deleteBill(id: Long): Bill? {
        val removed = bill(id) ?: return null
        bills = bills.filterNot { it.id == id }
        persist()
        return removed
    }

    fun restoreBill(bill: Bill) {
        if (bills.any { it.id == bill.id }) return
        bills = (bills + bill).sortedByDescending { it.createdAt }
        persist()
    }

    private fun discardIfEmpty(id: Long) {
        val b = bill(id) ?: return
        val hasAmounts = b.people.any { p -> p.items.any { SplitCalculator.parseMoney(it.price) != 0L } }
        if (!hasAmounts) deleteBill(id)
    }

    private fun update(billId: Long, transform: (Bill) -> Bill) {
        bills = bills.map { if (it.id == billId) transform(it) else it }
        persist()
    }

    // ---- People & items ----

    private fun newPerson(number: Int) = Person(IdGen.next(), "Person $number", listOf(Item(IdGen.next())))

    fun addPerson(billId: Long) = update(billId) { b ->
        if (b.people.size >= MAX_PEOPLE) b else b.copy(people = b.people + newPerson(b.people.size + 1))
    }

    /** Removes the person and takes them off every item they were sharing. */
    fun removePerson(billId: Long, personId: Long) = update(billId) { b ->
        if (b.people.size <= 1) b else b.copy(
            people = b.people.filterNot { it.id == personId }.map { p ->
                p.copy(items = p.items.map { i -> if (personId in i.sharedWith) i.copy(sharedWith = i.sharedWith - personId) else i })
            },
        )
    }

    fun renameBill(billId: Long, title: String) = update(billId) { it.copy(title = title.trim().take(60)) }

    private fun updatePerson(billId: Long, personId: Long, f: (Person) -> Person) = update(billId) { b ->
        b.copy(people = b.people.map { if (it.id == personId) f(it) else it })
    }

    fun renamePerson(billId: Long, personId: Long, name: String) =
        updatePerson(billId, personId) { it.copy(name = name) }

    fun addItem(billId: Long, personId: Long) =
        updatePerson(billId, personId) { it.copy(items = it.items + Item(IdGen.next())) }

    fun removeItem(billId: Long, personId: Long, itemId: Long) =
        updatePerson(billId, personId) { p -> p.copy(items = p.items.filterNot { it.id == itemId }) }

    fun updateItem(billId: Long, personId: Long, itemId: Long, f: (Item) -> Item) =
        updatePerson(billId, personId) { p -> p.copy(items = p.items.map { if (it.id == itemId) f(it) else it }) }

    // ---- Taxes ----

    fun addTax(billId: Long, name: String = "", percent: String = "") = update(billId) { b ->
        b.copy(taxes = b.taxes + Tax(IdGen.next(), name, percent))
    }

    fun removeTax(billId: Long, taxId: Long) = update(billId) { b ->
        b.copy(taxes = b.taxes.filterNot { it.id == taxId })
    }

    fun updateTax(billId: Long, taxId: Long, f: (Tax) -> Tax) = update(billId) { b ->
        b.copy(taxes = b.taxes.map { if (it.id == taxId) f(it) else it })
    }

    // ---- Discounts ----

    fun addDiscount(billId: Long) = update(billId) { b ->
        b.copy(discounts = b.discounts + Discount(IdGen.next()))
    }

    fun removeDiscount(billId: Long, id: Long) = update(billId) { b ->
        b.copy(discounts = b.discounts.filterNot { it.id == id })
    }

    fun updateDiscount(billId: Long, id: Long, f: (Discount) -> Discount) = update(billId) { b ->
        b.copy(discounts = b.discounts.map { if (it.id == id) f(it) else it })
    }

    // ---- Fees ----

    fun addFee(billId: Long, name: String = "", splitEqually: Boolean = true) = update(billId) { b ->
        b.copy(fees = b.fees + Fee(IdGen.next(), name, "", splitEqually))
    }

    fun removeFee(billId: Long, id: Long) = update(billId) { b ->
        b.copy(fees = b.fees.filterNot { it.id == id })
    }

    fun updateFee(billId: Long, id: Long, f: (Fee) -> Fee) = update(billId) { b ->
        b.copy(fees = b.fees.map { if (it.id == id) f(it) else it })
    }

    // ---- Saving ----

    /** Every change is saved shortly after it happens, so nothing is lost if the app closes. */
    private fun persist() {
        val snapshot = bills
        saveJob?.cancel()
        saveJob = viewModelScope.launch(Dispatchers.IO) {
            delay(300)
            repo.save(snapshot)
        }
    }

    /** Called when the app goes to the background. */
    fun flushNow() {
        saveJob?.cancel()
        repo.save(bills)
    }
}
