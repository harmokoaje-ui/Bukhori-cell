package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.ProductCatalog
import com.example.model.AgentTransaction
import com.example.model.PpobBillInquiry
import com.example.model.ProductCategory
import com.example.model.ProductItem
import com.example.model.formatRupiah
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldPromo
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SuccessGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransaksiOrderSheet(
    category: ProductCategory,
    currentBalance: Long,
    serverLabel: String,
    recentTargets: List<String>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmitPurchase: (
        productCode: String,
        productName: String,
        category: ProductCategory,
        targetNumber: String,
        customerName: String?,
        agentPrice: Long,
        sellPrice: Long,
        discountAmount: Long
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var targetInput by remember { mutableStateOf("") }
    var selectedOperator by remember { mutableStateOf("Telkomsel") }
    var selectedProduct by remember(category) {
        mutableStateOf<ProductItem?>(
            when (category) {
                ProductCategory.PULSA -> ProductCatalog.pulsaProducts.first()
                ProductCategory.DATA -> ProductCatalog.dataProducts.first()
                ProductCategory.TOKEN_PLN -> ProductCatalog.plnTokenProducts.first()
                ProductCategory.PPOB -> null
            }
        )
    }
    var selectedBiller by remember { mutableStateOf(ProductCatalog.ppobBillers.first()) }
    var ppobInquiry by remember { mutableStateOf<PpobBillInquiry?>(null) }

    val detectedOp = remember(targetInput) {
        if (category == ProductCategory.PULSA || category == ProductCategory.DATA) {
            ProductCatalog.detectOperator(targetInput)
        } else {
            selectedOperator
        }
    }

    val activeOperator = if (targetInput.length >= 4 && (category == ProductCategory.PULSA || category == ProductCategory.DATA)) {
        detectedOp
    } else {
        selectedOperator
    }

    val productList = remember(category, activeOperator) {
        when (category) {
            ProductCategory.PULSA -> ProductCatalog.pulsaProducts.filter { it.operatorOrProvider == activeOperator }
            ProductCategory.DATA -> ProductCatalog.dataProducts.filter { it.operatorOrProvider == activeOperator }
            ProductCategory.TOKEN_PLN -> ProductCatalog.plnTokenProducts
            ProductCategory.PPOB -> emptyList()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = category.label,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Jalur $serverLabel • Saldo ${formatRupiah(currentBalance)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onDismiss) { Text("Tutup") }
            }

            if (category == ProductCategory.PPOB) {
                // Biller selector
                Text("Pilih Layanan PPOB 24 Jam", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProductCatalog.ppobBillers.forEach { biller ->
                        FilterChip(
                            selected = selectedBiller.code == biller.code,
                            onClick = {
                                selectedBiller = biller
                                ppobInquiry = null
                            },
                            label = { Text(biller.name) }
                        )
                    }
                }
            }

            val fieldLabel = when (category) {
                ProductCategory.PULSA, ProductCategory.DATA -> "Nomor HP Pelanggan"
                ProductCategory.TOKEN_PLN -> "ID Pelanggan / Nomor Meter PLN"
                ProductCategory.PPOB -> "ID Pelanggan / Nomor Tagihan (${selectedBiller.name})"
            }

            OutlinedTextField(
                value = targetInput,
                onValueChange = { newVal ->
                    targetInput = newVal.filter { it.isDigit() }.take(20)
                    ppobInquiry = null
                },
                label = { Text(fieldLabel) },
                placeholder = {
                    Text(
                        when (category) {
                            ProductCategory.TOKEN_PLN -> "Contoh: 14235678901"
                            ProductCategory.PPOB -> selectedBiller.hint
                            else -> "Contoh: 081234567890"
                        }
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_target_input")
            )

            if (recentTargets.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    recentTargets.take(5).forEach { num ->
                        FilterChip(
                            selected = targetInput == num,
                            onClick = {
                                targetInput = num
                                ppobInquiry = null
                            },
                            label = { Text(num) }
                        )
                    }
                }
            }

            if (category == ProductCategory.PULSA || category == ProductCategory.DATA) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProductCatalog.operators.forEach { op ->
                        FilterChip(
                            selected = activeOperator == op,
                            onClick = {
                                selectedOperator = op
                                selectedProduct = null
                            },
                            label = { Text(op) }
                        )
                    }
                }
            }

            if (category != ProductCategory.PPOB) {
                Text(
                    text = "Pilih Nominal Termurah",
                    style = MaterialTheme.typography.titleSmall
                )
                productList.forEach { item ->
                    val isSelected = selectedProduct?.code == item.code
                    Surface(
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { selectedProduct = item }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    if (item.isPromo) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            color = GoldPromo,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = "DISKON",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF1F1200),
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = item.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = formatRupiah(item.normalPrice),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        textDecoration = TextDecoration.LineThrough
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatRupiah(item.agentPrice),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldPrimary
                                )
                            }
                        }
                    }
                }

                val chosen = selectedProduct ?: productList.firstOrNull()
                if (chosen != null) {
                    val insufficient = currentBalance < chosen.agentPrice
                    if (insufficient) {
                        Text(
                            text = "Saldo kurang (${formatRupiah(currentBalance)} < ${formatRupiah(chosen.agentPrice)}). Silakan isi Deposit QRIS.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Button(
                        onClick = {
                            onSubmitPurchase(
                                chosen.code,
                                chosen.name,
                                chosen.category,
                                targetInput,
                                null,
                                chosen.agentPrice,
                                chosen.suggestedSellPrice,
                                chosen.discountAmount
                            )
                        },
                        enabled = !isBusy && targetInput.length >= 4 && !insufficient,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("confirm_purchase_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Beli Sekarang • ${formatRupiah(chosen.agentPrice)}")
                        }
                    }
                }
            } else {
                // PPOB Inquiry + Payment
                OutlinedButton(
                    onClick = {
                        if (targetInput.length >= 5) {
                            ppobInquiry = ProductCatalog.inquirePpobBill(selectedBiller, targetInput)
                        }
                    },
                    enabled = targetInput.length >= 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("ppob_check_bill_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cek Tagihan (Inquiry 24 Jam)")
                }

                val bill = ppobInquiry
                if (bill != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Tagihan Ditemukan", style = MaterialTheme.typography.titleSmall)
                            }
                            HorizontalDivider()
                            BillDetailRow("Layanan", bill.billerName)
                            BillDetailRow("Nama Pelanggan", bill.customerName)
                            BillDetailRow("Periode", bill.period)
                            BillDetailRow("Tagihan Pokok", formatRupiah(bill.billAmount))
                            BillDetailRow("Biaya Admin", formatRupiah(bill.adminFee))
                            BillDetailRow("Cashback Agen", "- ${formatRupiah(bill.agentCashback)}")
                            HorizontalDivider()
                            BillDetailRow("Modal Agen Bayar", formatRupiah(bill.agentTotalPay), highlight = true)
                        }
                    }

                    val insufficient = currentBalance < bill.agentTotalPay
                    if (insufficient) {
                        Text(
                            text = "Saldo kurang untuk membayar tagihan. Silakan isi Deposit QRIS.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Button(
                        onClick = {
                            onSubmitPurchase(
                                bill.billerCode,
                                "${bill.billerName} (${bill.period})",
                                ProductCategory.PPOB,
                                bill.customerId,
                                bill.customerName,
                                bill.agentTotalPay,
                                bill.customerTotalPay,
                                bill.agentCashback
                            )
                        },
                        enabled = !isBusy && !insufficient,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("ppob_pay_bill_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Bayar Tagihan • ${formatRupiah(bill.agentTotalPay)}")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BillDetailRow(label: String, value: String, highlight: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (highlight) MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono)
            else MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (highlight) EmeraldPrimary else MaterialTheme.colorScheme.onSurface
        )
    }
}
