package com.example.ui.modules.pos

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimActionResult
import com.example.simulation.model.SimPaymentAllocation
import com.example.simulation.model.SimPaymentMode
import com.example.simulation.model.SimulationState
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.EmptyState
import com.example.ui.components.PharmaInlineBanner

/**
 * Persistent cart, discount, tender selection (CASH/CARD/SPLIT/CREDIT), and checkout panel
 * shared between Expanded split POS view and Compact/Medium bottom sheet.
 */
@Composable
fun PosCartCheckoutPanel(
    state: SimulationState,
    onDispatch: (SimulationAction) -> SimActionResult,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors

    val cartTotals = remember(state.activeCart, state.medicines, state.cartDiscountPercent) {
        SimulationSelectors.cartTotals(state)
    }

    var paymentModeName by rememberSaveable { mutableStateOf(SimPaymentMode.CASH.name) }
    val paymentMode = SimPaymentMode.entries.firstOrNull { it.name == paymentModeName } ?: SimPaymentMode.CASH

    var splitCashText by rememberSaveable { mutableStateOf("") }
    var splitCardText by rememberSaveable { mutableStateOf("") }
    var splitCreditText by rememberSaveable { mutableStateOf("0") }
    var showClearConfirm by rememberSaveable { mutableStateOf(false) }

    val splitCash = splitCashText.toIntOrNull() ?: 0
    val splitCard = splitCardText.toIntOrNull() ?: 0
    val splitCredit = splitCreditText.toIntOrNull() ?: 0
    val splitSum = splitCash + splitCard + splitCredit
    val splitValid = paymentMode != SimPaymentMode.SPLIT || (splitSum == cartTotals.netTotalIqd && cartTotals.netTotalIqd > 0)

    Surface(
        modifier = modifier.testTag("pos_cart_panel"),
        shape = PharmaTheme.shapes.medium,
        color = extended.cardSurface,
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
        tonalElevation = PharmaTheme.elevation.card
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.ShoppingCart, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(18.dp))
                    Text("سلة المبيعات (${cartTotals.itemCount})", style = MaterialTheme.typography.titleSmall)
                }
                if (state.activeCart.isNotEmpty()) {
                    TextButton(
                        onClick = { showClearConfirm = true },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("تفريغ السلة", color = extended.critical)
                    }
                }
            }
            HorizontalDivider(color = extended.divider)

            val linkedRx = remember(state.prescriptions, state.linkedPrescriptionId) {
                state.linkedPrescriptionId?.let { id -> state.prescriptions.firstOrNull { it.id == id } }
            }
            if (linkedRx != null) {
                PharmaInlineBanner(
                    message = "مرتبطة بالوصفة ${linkedRx.rxNumber} — ستتحول إلى مصروفة عند إتمام البيع",
                    tone = BusinessStatusTone.SUCCESS,
                    modifier = Modifier.testTag("pos_linked_rx_banner")
                )
            }

            if (state.activeCart.isEmpty()) {
                EmptyState(
                    title = "السلة فارغة",
                    message = "أضف أدوية من القائمة لبدء عملية بيع تجريبية.",
                    icon = Icons.Filled.ShoppingCart,
                    modifier = Modifier.padding(vertical = 18.dp)
                )
            } else {
                state.activeCart.forEach { line ->
                    val med = state.medicines.firstOrNull { it.id == line.medicineId } ?: return@forEach
                    val sellable = SimulationSelectors.sellableStockFor(state, med.id)
                    Surface(
                        shape = PharmaTheme.shapes.small,
                        color = extended.subtleSurface.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, extended.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pos_cart_line_${med.id}")
                    ) {
                        val lineTotalText = SimulationCalculators.formatIqd(med.salePriceIqd * line.quantity)
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            if (maxWidth < 420.dp) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = med.tradeName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${SimulationCalculators.formatIqd(med.salePriceIqd)} للعلبة • متاح $sellable",
                                        style = PharmaNumericStyles.tableCell,
                                        color = scheme.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        IconButton(
                                            onClick = {
                                                onDispatch(SimulationAction.UpdateCartQuantity("ui_pos_dec_${med.id}_${System.nanoTime()}", med.id, line.quantity - 1))
                                            },
                                            modifier = Modifier.testTag("pos_cart_dec_${med.id}")
                                        ) {
                                            Icon(Icons.Filled.Remove, contentDescription = "إنقاص الكمية", modifier = Modifier.size(18.dp))
                                        }
                                        Text(
                                            text = line.quantity.toString(),
                                            style = PharmaNumericStyles.tableAmount,
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        )
                                        IconButton(
                                            onClick = {
                                                onDispatch(SimulationAction.UpdateCartQuantity("ui_pos_inc_${med.id}_${System.nanoTime()}", med.id, line.quantity + 1))
                                            },
                                            modifier = Modifier.testTag("pos_cart_inc_${med.id}")
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = "زيادة الكمية", modifier = Modifier.size(18.dp))
                                        }
                                        Spacer(modifier = Modifier.weight(1f))
                                        Text(
                                            text = lineTotalText,
                                            style = PharmaNumericStyles.tableAmount,
                                            color = scheme.primary
                                        )
                                        IconButton(
                                            onClick = {
                                                onDispatch(SimulationAction.RemoveFromCart("ui_pos_rm_${med.id}_${System.nanoTime()}", med.id))
                                            },
                                            modifier = Modifier.testTag("pos_cart_rm_${med.id}")
                                        ) {
                                            Icon(Icons.Filled.Delete, contentDescription = "حذف من السلة", tint = extended.critical, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = med.tradeName,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "$lineTotalText • متاح $sellable",
                                            style = PharmaNumericStyles.tableCell,
                                            color = scheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            onDispatch(SimulationAction.UpdateCartQuantity("ui_pos_dec_${med.id}_${System.nanoTime()}", med.id, line.quantity - 1))
                                        },
                                        modifier = Modifier.testTag("pos_cart_dec_${med.id}")
                                    ) {
                                        Icon(Icons.Filled.Remove, contentDescription = "إنقاص الكمية", modifier = Modifier.size(16.dp))
                                    }
                                    Text(line.quantity.toString(), style = PharmaNumericStyles.tableAmount)
                                    IconButton(
                                        onClick = {
                                            onDispatch(SimulationAction.UpdateCartQuantity("ui_pos_inc_${med.id}_${System.nanoTime()}", med.id, line.quantity + 1))
                                        },
                                        modifier = Modifier.testTag("pos_cart_inc_${med.id}")
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = "زيادة الكمية", modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            onDispatch(SimulationAction.RemoveFromCart("ui_pos_rm_${med.id}_${System.nanoTime()}", med.id))
                                        },
                                        modifier = Modifier.testTag("pos_cart_rm_${med.id}")
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = "حذف من السلة", tint = extended.critical, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Discount selector
                HorizontalDivider(color = extended.divider)
                Text("الخصم التجريبي (%)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(0, 5, 10, 15, 20), key = { it }) { pct ->
                        FilterChip(
                            selected = state.cartDiscountPercent == pct,
                            onClick = {
                                onDispatch(SimulationAction.SetCartDiscount("ui_pos_disc_${pct}_${System.nanoTime()}", pct))
                            },
                            label = { Text("$pct%") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = scheme.primaryContainer,
                                selectedLabelColor = scheme.primary
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                // Totals
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("المجموع الفرعي", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                    Text(SimulationCalculators.formatIqd(cartTotals.subtotalIqd), style = PharmaNumericStyles.tableAmount)
                }
                if (cartTotals.discountIqd > 0) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("الخصم (${state.cartDiscountPercent}%)", style = MaterialTheme.typography.bodySmall, color = extended.warning)
                        Text("-${SimulationCalculators.formatIqd(cartTotals.discountIqd)}", style = PharmaNumericStyles.tableAmount, color = extended.warning)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("الصافي المستحق", style = MaterialTheme.typography.titleSmall)
                    Text(SimulationCalculators.formatIqd(cartTotals.netTotalIqd), style = PharmaNumericStyles.kpiValue, color = scheme.primary, modifier = Modifier.testTag("pos_net_total"))
                }

                // Payment mode
                HorizontalDivider(color = extended.divider)
                Text("طريقة الدفع (توضيحية)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SimPaymentMode.entries, key = { it.name }) { mode ->
                        FilterChip(
                            selected = paymentMode == mode,
                            onClick = {
                                paymentModeName = mode.name
                                if (mode == SimPaymentMode.SPLIT) {
                                    val half = cartTotals.netTotalIqd / 2
                                    splitCashText = half.toString()
                                    splitCardText = (cartTotals.netTotalIqd - half).toString()
                                    splitCreditText = "0"
                                }
                            },
                            label = { Text(mode.labelAr, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = extended.successContainer,
                                selectedLabelColor = scheme.primary
                            ),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("pos_pay_${mode.name}")
                        )
                    }
                }

                if (paymentMode == SimPaymentMode.SPLIT) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            if (maxWidth < 520.dp) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = splitCashText,
                                        onValueChange = { splitCashText = it.filter(Char::isDigit) },
                                        label = { Text("نقدي (IQD)") },
                                        supportingText = { Text(SimulationCalculators.formatIqd(splitCash), style = PharmaNumericStyles.badge) },
                                        singleLine = true,
                                        textStyle = PharmaNumericStyles.tableAmount,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.fillMaxWidth().testTag("pos_split_cash_input")
                                    )
                                    OutlinedTextField(
                                        value = splitCardText,
                                        onValueChange = { splitCardText = it.filter(Char::isDigit) },
                                        label = { Text("بطاقة (IQD)") },
                                        supportingText = { Text(SimulationCalculators.formatIqd(splitCard), style = PharmaNumericStyles.badge) },
                                        singleLine = true,
                                        textStyle = PharmaNumericStyles.tableAmount,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.fillMaxWidth().testTag("pos_split_card_input")
                                    )
                                    OutlinedTextField(
                                        value = splitCreditText,
                                        onValueChange = { splitCreditText = it.filter(Char::isDigit) },
                                        label = { Text("ذمم (IQD)") },
                                        supportingText = { Text(SimulationCalculators.formatIqd(splitCredit), style = PharmaNumericStyles.badge) },
                                        singleLine = true,
                                        textStyle = PharmaNumericStyles.tableAmount,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.fillMaxWidth().testTag("pos_split_credit_input")
                                    )
                                }
                            } else {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = splitCashText,
                                        onValueChange = { splitCashText = it.filter(Char::isDigit) },
                                        label = { Text("نقدي") },
                                        supportingText = { Text(SimulationCalculators.formatIqd(splitCash), style = PharmaNumericStyles.badge, maxLines = 1) },
                                        singleLine = true,
                                        textStyle = PharmaNumericStyles.tableAmount,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f).testTag("pos_split_cash_input")
                                    )
                                    OutlinedTextField(
                                        value = splitCardText,
                                        onValueChange = { splitCardText = it.filter(Char::isDigit) },
                                        label = { Text("بطاقة") },
                                        supportingText = { Text(SimulationCalculators.formatIqd(splitCard), style = PharmaNumericStyles.badge, maxLines = 1) },
                                        singleLine = true,
                                        textStyle = PharmaNumericStyles.tableAmount,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f).testTag("pos_split_card_input")
                                    )
                                    OutlinedTextField(
                                        value = splitCreditText,
                                        onValueChange = { splitCreditText = it.filter(Char::isDigit) },
                                        label = { Text("ذمم") },
                                        supportingText = { Text(SimulationCalculators.formatIqd(splitCredit), style = PharmaNumericStyles.badge, maxLines = 1) },
                                        singleLine = true,
                                        textStyle = PharmaNumericStyles.tableAmount,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f).testTag("pos_split_credit_input")
                                    )
                                }
                            }
                        }
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            if (maxWidth < 380.dp) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    BusinessStatusChip(
                                        label = "المجموع: ${SimulationCalculators.formatIqd(splitSum)}",
                                        tone = if (splitValid) BusinessStatusTone.SUCCESS else BusinessStatusTone.CRITICAL
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            val rem = (cartTotals.netTotalIqd - splitCash - splitCredit).coerceAtLeast(0)
                                            splitCardText = rem.toString()
                                        },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    ) { Text("توازن تلقائي") }
                                }
                            } else {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    BusinessStatusChip(
                                        label = "المجموع: ${SimulationCalculators.formatIqd(splitSum)}",
                                        tone = if (splitValid) BusinessStatusTone.SUCCESS else BusinessStatusTone.CRITICAL
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            val rem = (cartTotals.netTotalIqd - splitCash - splitCredit).coerceAtLeast(0)
                                            splitCardText = rem.toString()
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) { Text("توازن تلقائي") }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.size(2.dp))
                Button(
                    onClick = {
                        val alloc = if (paymentMode == SimPaymentMode.SPLIT) {
                            SimPaymentAllocation(cashIqd = splitCash, cardIqd = splitCard, creditIqd = splitCredit)
                        } else null
                        onDispatch(
                            SimulationAction.CompleteSale(
                                eventId = "ui_pos_sale_${System.nanoTime()}",
                                paymentMode = paymentMode,
                                customAllocation = alloc
                            )
                        )
                    },
                    enabled = state.activeCart.isNotEmpty() && splitValid && state.activeShiftId != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("pos_complete_sale_button")
                ) {
                    Text(
                        if (state.activeShiftId == null) "افتح وردية أولاً لإتمام البيع"
                        else "إتمام البيع التجريبي (${SimulationCalculators.formatIqd(cartTotals.netTotalIqd)})"
                    )
                }
            }
        }
    }

    if (showClearConfirm) {
        ConfirmationDialog(
            title = "تفريغ سلة المبيعات؟",
            message = "سيتم حذف جميع الأصناف وإعادة الخصم إلى 0%.",
            confirmLabel = "تفريغ",
            isDestructive = true,
            onConfirm = {
                showClearConfirm = false
                onDispatch(SimulationAction.ClearCart("ui_pos_clear_${System.nanoTime()}"))
            },
            onDismiss = { showClearConfirm = false }
        )
    }
}
