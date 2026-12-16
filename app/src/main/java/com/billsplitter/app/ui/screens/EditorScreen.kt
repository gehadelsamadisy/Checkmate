package com.billsplitter.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.billsplitter.app.model.Bill
import com.billsplitter.app.model.MAX_PEOPLE
import com.billsplitter.app.model.MAX_QUANTITY
import com.billsplitter.app.model.Person
import com.billsplitter.app.model.PersonSplit
import com.billsplitter.app.model.SplitCalculator
import com.billsplitter.app.ui.BillViewModel
import com.billsplitter.app.ui.Screen
import com.billsplitter.app.ui.components.Avatar
import com.billsplitter.app.ui.components.CircleIconButton
import com.billsplitter.app.ui.components.DashedButton
import com.billsplitter.app.ui.components.FieldBox
import com.billsplitter.app.ui.components.Pill
import com.billsplitter.app.ui.components.QtyStepper
import com.billsplitter.app.ui.components.SectionLabel
import com.billsplitter.app.ui.components.Segmented
import com.billsplitter.app.ui.components.TopBar
import com.billsplitter.app.ui.theme.AppTheme

private val numberChars = Regex("[0-9٠-٩۰-۹.,٫-]*")

/** Keeps only characters that can be part of a number. */
private fun numberInput(text: String, maxLength: Int): String? =
    if (text.length <= maxLength && numberChars.matches(text)) text else null

/** Which item's "share with" dialog is open. */
private data class ShareTarget(val personId: Long, val itemId: Long)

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
    var shareTarget by remember { mutableStateOf<ShareTarget?>(null) }
    var renaming by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
            .imePadding(),
    ) {
        TopBar(title = billDisplayTitle(bill), onBack = { vm.back() }) {
            CircleIconButton(Icons.Filled.Edit, "Rename bill") { renaming = true }
            if (bill.people.size < MAX_PEOPLE) {
                Spacer(Modifier.width(8.dp))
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
                    split = splits.getOrNull(index),
                    onShare = { itemId -> shareTarget = ShareTarget(person.id, itemId) },
                    onRemove = if (bill.people.size > 1) ({ personToRemove = person }) else null,
                )
            }
            item { SectionLabel("Taxes & charges", Modifier.padding(top = 12.dp)) }
            item { TaxesCard(vm, bill) }
            item { SectionLabel("Discounts", Modifier.padding(top = 12.dp)) }
            item { DiscountsCard(vm, bill) }
            item { SectionLabel("Delivery, tip & fees", Modifier.padding(top = 12.dp)) }
            item { FeesCard(vm, bill) }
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

    shareTarget?.let { target ->
        val ownerIndex = bill.people.indexOfFirst { it.id == target.personId }
        val item = bill.people.getOrNull(ownerIndex)?.items?.firstOrNull { it.id == target.itemId }
        if (item == null) {
            LaunchedEffect(target) { shareTarget = null }
        } else {
            ShareItemDialog(
                bill = bill,
                ownerIndex = ownerIndex,
                itemName = SplitCalculator.itemLabel(item, bill.people[ownerIndex].items.indexOf(item)),
                initial = item.sharedWith.toSet(),
                onDismiss = { shareTarget = null },
                onSave = { ids ->
                    vm.updateItem(bill.id, target.personId, target.itemId) { it.copy(sharedWith = ids) }
                    shareTarget = null
                },
            )
        }
    }

    if (renaming) {
        RenameDialog(
            initial = bill.title,
            onDismiss = { renaming = false },
            onSave = {
                vm.renameBill(bill.id, it)
                renaming = false
            },
        )
    }
}

@Composable
private fun PersonCard(
    vm: BillViewModel,
    bill: Bill,
    person: Person,
    index: Int,
    split: PersonSplit?,
    onShare: (Long) -> Unit,
    onRemove: (() -> Unit)?,
) {
    val colors = AppTheme.colors
    val pc = colors.person(index)
    val ownParts = split?.items?.filter { it.ownerId == person.id }?.associate { it.itemId to it.amount } ?: emptyMap()
    val received = split?.items?.filter { it.ownerId != person.id } ?: emptyList()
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
                SplitCalculator.formatMoney(split?.subtotal ?: 0L),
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
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                            Icon(Icons.Filled.Close, contentDescription = "Delete item", tint = colors.muted)
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 8.dp),
                    ) {
                        QtyStepper(item.quantity, 1, MAX_QUANTITY) { q ->
                            vm.updateItem(bill.id, person.id, item.id) { it.copy(quantity = q) }
                        }
                        if (bill.people.size > 1) {
                            Spacer(Modifier.width(8.dp))
                            val sharers = item.sharedWith.count { id -> bill.people.any { it.id == id } } + 1
                            if (sharers > 1) {
                                Pill("Shared by $sharers", pc.fill, Color.White) { onShare(item.id) }
                            } else {
                                Pill("Share", colors.chip, colors.onChip) { onShare(item.id) }
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        val part = ownParts[item.id]
                        val shared = item.sharedWith.any { id -> bill.people.any { it.id == id } }
                        if (part != null && (item.quantity > 1 || shared)) {
                            Text(
                                if (shared) "${SplitCalculator.formatMoney(part)} each" else "= ${SplitCalculator.formatMoney(part)}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.muted,
                            )
                        }
                    }
                }
            }
            received.forEach { line ->
                val ownerIndex = bill.people.indexOfFirst { it.id == line.ownerId }
                val ownerColor = colors.person(ownerIndex.coerceAtLeast(0)).accent
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.field)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Box(Modifier.size(10.dp).background(ownerColor, CircleShape))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(line.label, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        line.detail?.let { Text(it, fontSize = 12.sp, color = colors.muted, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                    Text(SplitCalculator.formatMoney(line.amount), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Row(Modifier.padding(end = 8.dp)) {
                DashedButton("Add item", pc.accent) { vm.addItem(bill.id, person.id) }
            }
        }
    }
}

@Composable
private fun ShareItemDialog(
    bill: Bill,
    ownerIndex: Int,
    itemName: String,
    initial: Set<Long>,
    onDismiss: () -> Unit,
    onSave: (List<Long>) -> Unit,
) {
    val colors = AppTheme.colors
    val others = bill.people.withIndex().filter { it.index != ownerIndex }
    var selected by remember { mutableStateOf(initial.filter { id -> others.any { it.value.id == id } }.toSet()) }
    val allSelected = selected.size == others.size
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Share “$itemName”") },
        text = {
            Column {
                Text(
                    "${SplitCalculator.personName(bill.people[ownerIndex], ownerIndex)} shares it equally with:",
                    fontSize = 14.sp,
                    color = colors.muted,
                )
                Spacer(Modifier.height(8.dp))
                Column(
                    Modifier
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    ShareRow(
                        checked = allSelected,
                        onToggle = { selected = if (allSelected) emptySet() else others.map { it.value.id }.toSet() },
                    ) { Text("Everyone", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
                    others.forEach { (i, p) ->
                        val pc = colors.person(i)
                        ShareRow(
                            checked = p.id in selected,
                            color = pc.accent,
                            onToggle = { selected = if (p.id in selected) selected - p.id else selected + p.id },
                        ) {
                            Avatar(i + 1, pc.fill, size = 28.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(SplitCalculator.personName(p, i), fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(others.map { it.value.id }.filter { it in selected }) }) { Text("Done") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun ShareRow(
    checked: Boolean,
    onToggle: () -> Unit,
    color: Color = MaterialTheme.colorScheme.primary,
    content: @Composable () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Checkbox, onClick = onToggle)
            .padding(vertical = 2.dp),
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            colors = CheckboxDefaults.colors(checkedColor = color),
            modifier = Modifier.padding(12.dp),
        )
        content()
    }
}

@Composable
private fun RenameDialog(initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename bill") },
        text = {
            Column {
                FieldBox(
                    value = text,
                    onValueChange = { text = it.take(60) },
                    placeholder = "Bill name (optional)",
                    modifier = Modifier.fillMaxWidth(),
                    label = "Bill name",
                )
                Spacer(Modifier.height(8.dp))
                Text("Leave it empty to show the date.", fontSize = 13.sp, color = AppTheme.colors.muted)
            }
        },
        confirmButton = { TextButton(onClick = { onSave(text) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun CardColumn(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

@Composable
private fun EmptyNote(text: String) {
    Text(text, fontSize = 14.sp, color = AppTheme.colors.muted, modifier = Modifier.padding(end = 8.dp, bottom = 4.dp))
}

@Composable
private fun TaxesCard(vm: BillViewModel, bill: Bill) {
    val colors = AppTheme.colors
    CardColumn {
        if (bill.taxes.isEmpty()) EmptyNote("No taxes yet. Tap a quick add below or add your own.")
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiscountsCard(vm: BillViewModel, bill: Bill) {
    val colors = AppTheme.colors
    CardColumn {
        if (bill.discounts.isEmpty()) EmptyNote("No discounts. Add a % or a fixed amount off, before or after taxes.")
        bill.discounts.forEach { d ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FieldBox(
                        value = d.name,
                        onValueChange = { text -> vm.updateDiscount(bill.id, d.id) { it.copy(name = text.take(40)) } },
                        placeholder = "Discount (optional)",
                        modifier = Modifier.weight(1f),
                        label = "Discount name, optional",
                    )
                    Spacer(Modifier.width(8.dp))
                    FieldBox(
                        value = d.value,
                        onValueChange = { text ->
                            numberInput(text, 12)?.let { ok -> vm.updateDiscount(bill.id, d.id) { it.copy(value = ok) } }
                        },
                        placeholder = "0",
                        modifier = Modifier.width(112.dp),
                        keyboardType = KeyboardType.Decimal,
                        textAlign = TextAlign.End,
                        suffix = if (d.isPercent) "%" else vm.currency,
                        bold = true,
                        label = "Discount amount",
                    )
                    IconButton(onClick = { vm.removeDiscount(bill.id, d.id) }, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Delete discount", tint = colors.muted)
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(end = 8.dp),
                ) {
                    Segmented(
                        options = listOf("%", vm.currency),
                        selected = if (d.isPercent) 0 else 1,
                        onSelect = { i -> vm.updateDiscount(bill.id, d.id) { it.copy(isPercent = i == 0) } },
                        description = "Discount type",
                    )
                    Segmented(
                        options = listOf("Before tax", "After tax"),
                        selected = if (d.afterTax) 1 else 0,
                        onSelect = { i -> vm.updateDiscount(bill.id, d.id) { it.copy(afterTax = i == 1) } },
                        description = "When the discount applies",
                    )
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        Row(Modifier.padding(end = 8.dp)) {
            DashedButton("Add discount", MaterialTheme.colorScheme.primary) { vm.addDiscount(bill.id) }
        }
    }
}

@Composable
private fun FeesCard(vm: BillViewModel, bill: Bill) {
    val colors = AppTheme.colors
    CardColumn {
        if (bill.fees.isEmpty()) EmptyNote("No extra fees. Fees are added after taxes and are not taxed.")
        bill.fees.forEach { f ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FieldBox(
                        value = f.name,
                        onValueChange = { text -> vm.updateFee(bill.id, f.id) { it.copy(name = text.take(40)) } },
                        placeholder = "Fee name (optional)",
                        modifier = Modifier.weight(1f),
                        label = "Fee name, optional",
                    )
                    Spacer(Modifier.width(8.dp))
                    FieldBox(
                        value = f.amount,
                        onValueChange = { text ->
                            numberInput(text, 12)?.let { ok -> vm.updateFee(bill.id, f.id) { it.copy(amount = ok) } }
                        },
                        placeholder = "0.00",
                        modifier = Modifier.width(112.dp),
                        keyboardType = KeyboardType.Decimal,
                        textAlign = TextAlign.End,
                        suffix = vm.currency,
                        bold = true,
                        label = "Fee amount",
                    )
                    IconButton(onClick = { vm.removeFee(bill.id, f.id) }, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Delete fee", tint = colors.muted)
                    }
                }
                Row(Modifier.padding(end = 8.dp)) {
                    Segmented(
                        options = listOf("Split equally", "By what each ordered"),
                        selected = if (f.splitEqually) 0 else 1,
                        onSelect = { i -> vm.updateFee(bill.id, f.id) { it.copy(splitEqually = i == 0) } },
                        description = "How the fee is split",
                    )
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 4.dp),
        ) {
            Pill("+ Delivery", colors.chip, colors.onChip) { vm.addFee(bill.id, "Delivery", splitEqually = true) }
            Pill("+ Tip", colors.chip, colors.onChip) { vm.addFee(bill.id, "Tip", splitEqually = false) }
        }
        Spacer(Modifier.height(2.dp))
        Row(Modifier.padding(end = 8.dp)) {
            DashedButton("Add fee", MaterialTheme.colorScheme.primary) { vm.addFee(bill.id) }
        }
    }
}
