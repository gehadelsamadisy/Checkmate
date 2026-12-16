package com.billsplitter.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.billsplitter.app.model.Bill
import com.billsplitter.app.model.SplitCalculator
import com.billsplitter.app.ui.BillViewModel
import com.billsplitter.app.ui.Screen
import com.billsplitter.app.ui.components.CircleIconButton
import com.billsplitter.app.ui.components.FieldBox
import com.billsplitter.app.ui.components.SectionLabel
import com.billsplitter.app.ui.theme.AppTheme
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

fun billDisplayTitle(bill: Bill): String =
    bill.title.ifBlank { SimpleDateFormat("d MMM yyyy", Locale.ENGLISH).format(Date(bill.createdAt)) }

private fun shortDate(millis: Long): String = SimpleDateFormat("d MMM", Locale.ENGLISH).format(Date(millis))

private fun peopleLabel(count: Int) = if (count == 1) "1 person" else "$count people"

@Composable
fun HistoryScreen(vm: BillViewModel) {
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showSettings by remember { mutableStateOf(false) }
    val bills = vm.bills
    val colors = AppTheme.colors

    val (monthTotal, monthCount) = remember(bills) {
        val now = Calendar.getInstance()
        val inMonth = bills.filter {
            val c = Calendar.getInstance().apply { timeInMillis = it.createdAt }
            c.get(Calendar.YEAR) == now.get(Calendar.YEAR) && c.get(Calendar.MONTH) == now.get(Calendar.MONTH)
        }
        inMonth.sumOf { SplitCalculator.billTotal(it) } to inMonth.size
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { vm.navigate(Screen.Setup) },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("New bill", fontWeight = FontWeight.Bold, fontSize = 17.sp) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(20.dp),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding() + 24.dp,
                bottom = padding.calculateBottomPadding() + 112.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Bills", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Split fairly, in seconds", fontSize = 15.sp, color = colors.muted)
                    }
                    CircleIconButton(Icons.Filled.Settings, "Settings") { showSettings = true }
                }
            }
            item {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 24.dp, vertical = 8.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.heroBg)
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("This month", color = colors.heroSub, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text(
                            "${SplitCalculator.formatMoney(monthTotal)} ${vm.currency}",
                            color = colors.heroText,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            if (monthCount == 1) "1 bill" else "$monthCount bills",
                            color = colors.heroText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            if (bills.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("No bills yet", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Tap New bill to start splitting.",
                            color = colors.muted,
                            fontSize = 15.sp,
                        )
                    }
                }
            } else {
                item { SectionLabel("Recent", Modifier.padding(start = 16.dp, top = 8.dp)) }
                itemsIndexed(bills, key = { _, b -> b.id }) { index, bill ->
                    SwipeableBillRow(
                        bill = bill,
                        index = index,
                        currency = vm.currency,
                        onOpen = { vm.navigate(Screen.Summary(bill.id)) },
                        onDelete = {
                            vm.deleteBill(bill.id)?.let { removed ->
                                scope.launch {
                                    snackbar.currentSnackbarData?.dismiss()
                                    val result = snackbar.showSnackbar(
                                        message = "Bill deleted",
                                        actionLabel = "Undo",
                                        duration = SnackbarDuration.Short,
                                    )
                                    if (result == SnackbarResult.ActionPerformed) vm.restoreBill(removed)
                                }
                            }
                        },
                    )
                }
                item {
                    Text(
                        "Swipe a bill to delete it",
                        color = colors.muted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }

    if (showSettings) {
        SettingsDialog(
            currency = vm.currency,
            theme = vm.themeMode,
            onDismiss = { showSettings = false },
            onSave = { c, t ->
                vm.saveSettings(c, t)
                showSettings = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableBillRow(
    bill: Bill,
    index: Int,
    currency: String,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value != SwipeToDismissBoxValue.Settled) {
                onDelete()
                true
            } else {
                false
            }
        },
    )
    SwipeToDismissBox(
        state = state,
        modifier = Modifier.padding(horizontal = 16.dp),
        backgroundContent = {
            val alignEnd = state.dismissDirection == SwipeToDismissBoxValue.EndToStart
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(AppTheme.colors.danger)
                    .padding(horizontal = 24.dp),
                contentAlignment = if (alignEnd) Alignment.CenterEnd else Alignment.CenterStart,
            ) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = Color.White)
            }
        },
    ) {
        BillRow(bill, index, currency, onOpen)
    }
}

@Composable
private fun BillRow(bill: Bill, index: Int, currency: String, onOpen: () -> Unit) {
    val colors = AppTheme.colors
    val accent = colors.person(index).fill
    val title = billDisplayTitle(bill)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onOpen, role = Role.Button)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(accent),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                title.first().uppercaseChar().toString(),
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${shortDate(bill.createdAt)} · ${peopleLabel(bill.people.size)}",
                fontSize = 13.sp,
                color = colors.muted,
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                SplitCalculator.formatMoney(SplitCalculator.billTotal(bill)),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(currency, fontSize = 12.sp, color = colors.muted)
        }
    }
}

@Composable
private fun SettingsDialog(
    currency: String,
    theme: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    var newCurrency by remember { mutableStateOf(currency) }
    var newTheme by remember { mutableStateOf(theme) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Currency", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                FieldBox(
                    value = newCurrency,
                    onValueChange = { newCurrency = it.take(6) },
                    placeholder = "EGP",
                    modifier = Modifier.fillMaxWidth(),
                    label = "Currency",
                )
                Text("Theme", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(AppTheme.colors.field)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf("system" to "System", "light" to "Light", "dark" to "Dark").forEach { (key, label) ->
                        val selected = newTheme == key
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                .clickable(role = Role.RadioButton) { newTheme = key },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                label,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else AppTheme.colors.muted,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(newCurrency, newTheme) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
