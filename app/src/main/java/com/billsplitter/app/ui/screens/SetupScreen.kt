package com.billsplitter.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.billsplitter.app.model.MAX_PEOPLE
import com.billsplitter.app.ui.BillViewModel
import com.billsplitter.app.ui.components.Avatar
import com.billsplitter.app.ui.components.TopBar
import com.billsplitter.app.ui.theme.AppTheme
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupScreen(vm: BillViewModel) {
    var title by rememberSaveable { mutableStateOf("") }
    var count by rememberSaveable { mutableIntStateOf(2) }
    val colors = AppTheme.colors
    val scheme = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
            .imePadding(),
    ) {
        TopBar(title = "New bill", onBack = { vm.back() })

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row {
                    Text("Bill name ", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = colors.muted)
                    Text("(optional)", fontSize = 14.sp, color = colors.muted)
                }
                BasicTextField(
                    value = title,
                    onValueChange = { title = it.take(60) },
                    singleLine = true,
                    textStyle = TextStyle(color = scheme.onSurface, fontSize = 17.sp),
                    cursorBrush = SolidColor(scheme.onSurface),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .semantics { contentDescription = "Bill name, optional" },
                    decorationBox = { inner ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(16.dp))
                                .background(scheme.surface)
                                .border(1.dp, scheme.outline, RoundedCornerShape(16.dp))
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (title.isEmpty()) Text("e.g. Café Lunch", color = colors.muted, fontSize = 17.sp)
                            inner()
                        }
                    },
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(scheme.surface)
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text("How many people?", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = colors.muted)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    StepButton("−", "Fewer people", primary = false, enabled = count > 1) { count-- }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$count", fontSize = 64.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 64.sp)
                        Text(if (count == 1) "person" else "people", fontSize = 14.sp, color = colors.muted)
                    }
                    StepButton("+", "More people", primary = true, enabled = count < MAX_PEOPLE) { count++ }
                }
                Slider(
                    value = count.toFloat(),
                    onValueChange = { count = it.roundToInt().coerceIn(1, MAX_PEOPLE) },
                    valueRange = 1f..MAX_PEOPLE.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = scheme.primary,
                        activeTrackColor = scheme.primary,
                        inactiveTrackColor = colors.divider,
                    ),
                    modifier = Modifier.semantics { contentDescription = "Number of people" },
                )
                HorizontalDivider(color = colors.divider)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (i in 1..count) {
                        val pc = colors.person(i - 1)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(pc.fill)
                                .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Avatar(i, pc.fill, size = 24.dp)
                            Spacer(Modifier.width(6.dp))
                            Text("Person $i", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Text(
                    "You can rename people and add or remove them later.",
                    fontSize = 13.sp,
                    color = colors.muted,
                )
            }
        }

        Button(
            onClick = { vm.createBill(title, count) },
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(containerColor = scheme.primary, contentColor = scheme.onPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .height(60.dp),
        ) {
            Text("Start", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun StepButton(symbol: String, description: String, primary: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val bg = if (primary) scheme.primary else scheme.secondaryContainer
    val fg = if (primary) scheme.onPrimary else scheme.onSecondaryContainer
    Box(
        modifier = Modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(if (enabled) bg else bg.copy(alpha = 0.4f))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol, color = fg, fontSize = 32.sp, fontWeight = FontWeight.Bold)
    }
}
