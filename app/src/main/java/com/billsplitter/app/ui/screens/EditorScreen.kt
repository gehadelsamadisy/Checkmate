package com.billsplitter.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.billsplitter.app.model.Bill
import com.billsplitter.app.model.MAX_PEOPLE
import com.billsplitter.app.model.Person
import com.billsplitter.app.model.SplitCalculator
import com.billsplitter.app.ui.BillViewModel
import com.billsplitter.app.ui.Screen
import com.billsplitter.app.ui.components.Avatar
import com.billsplitter.app.ui.components.CircleIconButton
import com.billsplitter.app.ui.components.DashedButton
import com.billsplitter.app.ui.components.FieldBox
import com.billsplitter.app.ui.components.Pill
import com.billsplitter.app.ui.components.SectionLabel
import com.billsplitter.app.ui.components.TopBar
import com.billsplitter.app.ui.theme.AppTheme

private val numberChars = Regex("[0-9٠-٩۰-۹.,٫-]*")

/** Keeps only characters that can be part of a number. */
private fun numberInput(text: String, maxLength: Int): String? =
    if (text.length <= maxLength && numberChars.matches(text)) text else null

@Composable
fun EditorScreen(vm: BillViewModel, billId: Long) {
    val bill = vm.bill(billId)
    if (bill == null) {
        LaunchedEffect(Unit) { vm.navigate(Screen.History) }
        return
    }
    val scheme = MaterialTheme.colorScheme
    val colors = AppTheme.colors
    val splits = remember(bill) { SplitCalculator.splitBill(bill) }
    val total = splits.sumOf { it.total }
    var personToRemove by remember { mutableStateOf<Person?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
            .imePadding(),
    ) {
        TopBar(title = billDisplayTitle(bill), onBack = { vm.back() }) {
            if (bill.people.size < MAX_PEOPLE) {
                CircleIconButton(Icons.Filled.Person, "Add person") { vm.addPerson(bill.id) }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { SectionLabel("People", Modifier.padding(top = 4.dp)) }
            itemsIndexed(bill.people, key = { _, p -> p.id }) { index, person ->
                PersonCard(
                    vm = vm,
                    bill = bill,
                    person = person,
                    index = index,
                    subtotal = splits.getOrNull(index)?.subtotal ?: 0L,
                    onRemove = if (bill.people.size > 1) ({ personToRemove = person }) else null,
                )
            }
            item { SectionLabel("Taxes & charges", Modifier.padding(top = 12.dp)) }
            item { TaxesCard(vm, bill) }
        }

        HorizontalDivider(color = colors.divider)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(scheme.surface)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Bill total", fontSize = 13.sp, color = colors.muted)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(SplitCalculator.formatMoney(total), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        vm.currency,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.muted,
                        modifier = Modifier.padding(bottom = 3.dp),
                    )
                }
            }
            Button(
                onClick = { vm.navigate(Screen.Summary(bill.id)) },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = scheme.primary, contentColor = scheme.onPrimary),
                contentPadding = PaddingValues(horizontal = 24.dp),
                modifier = Modifier.height(56.dp),
            ) {
                Text("See split", fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    personToRemove?.let { person ->
        AlertDialog(
            onDismissRequest = { personToRemove = null },
            title = { Text("Remove ${person.name.ifBlank { "this person" }}?") },
            text = { Text("Their items will be removed from this bill.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.removePerson(bill.id, person.id)
                    personToRemove = null
                }) { Text("Remove", color = colors.danger) }
            },
            dismissButton = { TextButton(onClick = { personToRemove = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun PersonCard(
    vm: BillViewModel,
    bill: Bill,
    person: Person,
    index: Int,
    subtotal: Long,
    onRemove: (() -> Unit)?,
) {
    val pc = AppTheme.colors.person(index)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(pc.fill)
                .padding(start = 16.dp, end = if (onRemove != null) 4.dp else 16.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(index + 1, pc.fill)
            BasicTextField(
                value = person.name,
                onValueChange = { vm.renamePerson(bill.id, person.id, it.take(40)) },
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold),
                cursorBrush = SolidColor(Color.White),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next,
                ),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
                    .semantics { contentDescription = "Person name" },
            )
            Text(
                SplitCalculator.formatMoney(subtotal),
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            if (onRemove != null) {
                IconButton(onClick = onRemove, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Remove person", tint = Color.White)
                }
            }
        }
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            person.items.forEach { item ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FieldBox(
                        value = item.name,
                        onValueChange = { text ->
                            vm.updateItem(bill.id, person.id, item.id) { it.copy(name = text.take(60)) }
                        },
                        placeholder = "Item (optional)",
                        modifier = Modifier.weight(1f),
                        label = "Item name, optional",
                    )
                    Spacer(Modifier.width(8.dp))
                    FieldBox(
                        value = item.price,
                        onValueChange = { text ->
                            numberInput(text, 12)?.let { ok ->
                                vm.updateItem(bill.id, person.id, item.id) { it.copy(price = ok) }
                            }
                        },
                        placeholder = "0.00",
                        modifier = Modifier.width(104.dp),
                        keyboardType = KeyboardType.Decimal,
                        textAlign = TextAlign.End,
                        bold = true,
                        label = "Price",
                    )
                    IconButton(
                        onClick = { vm.removeItem(bill.id, person.id, item.id) },
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Delete item", tint = AppTheme.colors.muted)
                    }
                }
            }
            Row(Modifier.padding(end = 8.dp)) {
                DashedButton("Add item", pc.accent) { vm.addItem(bill.id, person.id) }
            }
        }
    }
}

@Composable
private fun TaxesCard(vm: BillViewModel, bill: Bill) {
    val colors = AppTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (bill.taxes.isEmpty()) {
            Text(
                "No taxes yet. Tap a quick add below or add your own.",
                fontSize = 14.sp,
                color = colors.muted,
                modifier = Modifier.padding(end = 8.dp, bottom = 4.dp),
            )
        }
        bill.taxes.forEach { tax ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                FieldBox(
                    value = tax.name,
                    onValueChange = { text -> vm.updateTax(bill.id, tax.id) { it.copy(name = text.take(40)) } },
                    placeholder = "Tax name (optional)",
                    modifier = Modifier.weight(1f),
                    label = "Tax name, optional",
                )
                Spacer(Modifier.width(8.dp))
                FieldBox(
                    value = tax.percent,
                    onValueChange = { text ->
                        numberInput(text, 6)?.let { ok -> vm.updateTax(bill.id, tax.id) { it.copy(percent = ok) } }
                    },
                    placeholder = "0",
                    modifier = Modifier.width(96.dp),
                    keyboardType = KeyboardType.Decimal,
                    textAlign = TextAlign.End,
                    suffix = "%",
                    bold = true,
                    label = "Tax percent",
                )
                IconButton(onClick = { vm.removeTax(bill.id, tax.id) }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Delete tax", tint = colors.muted)
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 4.dp),
        ) {
            Pill("+ VAT 14%", colors.chip, colors.onChip) { vm.addTax(bill.id, "VAT", "14") }
            Pill("+ Service 12%", colors.chip, colors.onChip) { vm.addTax(bill.id, "Service", "12") }
        }
        Spacer(Modifier.height(2.dp))
        Row(Modifier.padding(end = 8.dp)) {
            DashedButton("Add tax", MaterialTheme.colorScheme.primary) { vm.addTax(bill.id) }
        }
    }
}
