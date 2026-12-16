package com.billsplitter.app.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.billsplitter.app.ui.SplitImage
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.billsplitter.app.model.Bill
import com.billsplitter.app.model.PersonSplit
import com.billsplitter.app.model.SplitCalculator
import com.billsplitter.app.ui.BillViewModel
import com.billsplitter.app.ui.Screen
import com.billsplitter.app.ui.components.Avatar
import com.billsplitter.app.ui.components.CircleIconButton
import com.billsplitter.app.ui.components.Pill
import com.billsplitter.app.ui.components.TopBar
import com.billsplitter.app.ui.theme.AppTheme

private fun personLabel(split: PersonSplit, index: Int) = split.person.name.trim().ifBlank { "Person ${index + 1}" }

private fun chargeLabels(bill: Bill, currency: String): List<String> = buildList {
    bill.taxes.forEachIndexed { i, t ->
        add("${SplitCalculator.taxLabel(t, i)} ${SplitCalculator.formatPercent(SplitCalculator.parsePercent(t.percent))}%")
    }
    bill.discounts.forEachIndexed { i, d ->
        add("${SplitCalculator.discountLabel(d, i)} −${SplitCalculator.discountValueText(d, currency)}")
    }
    bill.fees.forEachIndexed { i, f ->
        add("${SplitCalculator.feeLabel(f, i)} ${SplitCalculator.formatMoney(SplitCalculator.parseMoney(f.amount))}")
    }
}

private fun shareText(bill: Bill, splits: List<PersonSplit>, currency: String): String {
    val sb = StringBuilder()
    sb.appendLine(billDisplayTitle(bill))
    sb.appendLine()
    splits.forEachIndexed { i, s ->
        sb.appendLine("${personLabel(s, i)}: ${SplitCalculator.formatMoney(s.total)} $currency")
    }
    sb.appendLine()
    sb.append("Total: ${SplitCalculator.formatMoney(splits.sumOf { it.total })} $currency")
    val charges = chargeLabels(bill, currency)
    if (charges.isNotEmpty()) sb.append("\n(incl. ${charges.joinToString(", ")})")
    return sb.toString()
}

private fun share(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(send, "Share split"))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SummaryScreen(vm: BillViewModel, billId: Long) {
    val bill = vm.bill(billId)
    if (bill == null) {
        LaunchedEffect(Unit) { vm.navigate(Screen.History) }
        return
    }
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val colors = AppTheme.colors
    val splits = remember(bill) { SplitCalculator.splitBill(bill) }
    val total = splits.sumOf { it.total }
    var choosingShare by remember { mutableStateOf(false) }
    val doShare = { choosingShare = true }

    Column(Modifier.fillMaxSize().background(scheme.background)) {
        TopBar(title = "Split", onBack = { vm.back() }) {
            CircleIconButton(Icons.Filled.Share, "Share") { doShare() }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(colors.heroBg)
                        .padding(24.dp),
                ) {
                    Text(
                        "${billDisplayTitle(bill)} · ${if (bill.people.size == 1) "1 person" else "${bill.people.size} people"}",
                        color = colors.heroSub,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            SplitCalculator.formatMoney(total),
                            color = colors.heroText,
                            fontSize = 40.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            vm.currency,
                            color = colors.heroText,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 7.dp),
                        )
                    }
                    Text(
                        "Subtotal ${SplitCalculator.formatMoney(splits.sumOf { it.subtotal })}",
                        color = colors.heroSub,
                        fontSize = 14.sp,
                    )
                    val charges = chargeLabels(bill, vm.currency)
                    if (charges.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            charges.forEach { label ->
                                Pill(label, Color.White.copy(alpha = 0.16f), colors.heroText)
                            }
                        }
                    }
                }
            }
            itemsIndexed(splits, key = { _, s -> s.person.id }) { index, split ->
                PersonSummaryCard(split, index, vm.currency)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = { vm.navigate(Screen.History) },
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = scheme.secondaryContainer,
                    contentColor = scheme.onSecondaryContainer,
                ),
                modifier = Modifier.weight(1f).height(60.dp),
            ) {
                Text("Done", fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = { doShare() },
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = scheme.primary, contentColor = scheme.onPrimary),
                modifier = Modifier.weight(2f).height(60.dp),
            ) {
                Icon(Icons.Filled.Share, contentDescription = null)
                Spacer(Modifier.width(10.dp))
                Text("Share split", fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (choosingShare) {
        AlertDialog(
            onDismissRequest = { choosingShare = false },
            title = { Text("Share split") },
            text = { Text("Send a picture of the split, or the totals as text.") },
            confirmButton = {
                TextButton(onClick = {
                    choosingShare = false
                    SplitImage.share(context, bill, splits, billDisplayTitle(bill), vm.currency)
                }) { Text("As image") }
            },
            dismissButton = {
                TextButton(onClick = {
                    choosingShare = false
                    share(context, shareText(bill, splits, vm.currency))
                }) { Text("As text") }
            },
        )
    }
}

@Composable
private fun PersonSummaryCard(split: PersonSplit, index: Int, currency: String) {
    val colors = AppTheme.colors
    val pc = colors.person(index)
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
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(index + 1, pc.fill)
            Spacer(Modifier.width(10.dp))
            Text(
                personLabel(split, index),
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (split.items.isEmpty()) {
                Text("No items", color = colors.muted, fontSize = 15.sp)
            }
            split.items.forEach { line -> Line(line.label, line.amount, line.detail) }
            split.discountsBeforeTax.forEach { Line(it.label, it.amount) }
            split.taxLines.forEach { line ->
                Line("${line.label} ${SplitCalculator.formatPercent(line.percent)}%", line.amount)
            }
            split.discountsAfterTax.forEach { Line(it.label, it.amount) }
            split.fees.forEach { Line(it.label, it.amount) }
            HorizontalDivider(color = colors.divider, modifier = Modifier.padding(top = 2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Pays", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text(
                    SplitCalculator.formatMoney(split.total),
                    color = pc.accent,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                Spacer(Modifier.width(4.dp))
                Text(currency, color = pc.accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun Line(label: String, amount: Long, detail: String? = null) {
    Row {
        Column(Modifier.weight(1f)) {
            Text(
                label,
                color = AppTheme.colors.muted,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (detail != null) {
                Text(detail, color = AppTheme.colors.muted.copy(alpha = 0.75f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(SplitCalculator.formatMoney(amount), color = AppTheme.colors.muted, fontSize = 15.sp)
    }
}
