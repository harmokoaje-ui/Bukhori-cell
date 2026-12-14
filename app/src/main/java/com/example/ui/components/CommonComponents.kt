package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bluetooth.BluetoothReceiptPrinter
import com.example.bluetooth.PairedPrinterDevice
import com.example.model.AgentProfile
import com.example.model.AgentTransaction
import com.example.model.ProductCategory
import com.example.model.formatRupiah
import com.example.model.formatTimestampId
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldPromo
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.SuccessGreen
import kotlinx.coroutines.launch
import kotlin.math.abs

const val RUNNING_PROMO_TEXT =
    "SELAMAT DATANG DI BUKHORI CELL AGEN PULSA TERMURAH ....GOKIL..DENGAN BANYAK DISKON TENTUNYA   •   "

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RunningPromoBanner(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("running_promo_banner"),
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(NavyDeep, EmeraldPrimary)
                    )
                )
                .border(
                    width = 1.dp,
                    color = GoldPromo.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp)
                )
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = GoldPromo,
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Campaign,
                        contentDescription = "Info Promo",
                        tint = Color(0xFF1F1200),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "INFO",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1F1200)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = RUNNING_PROMO_TEXT,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp
                ),
                color = Color(0xFFFEF3C7),
                maxLines = 1,
                modifier = Modifier
                    .weight(1f)
                    .basicMarquee(
                        iterations = Int.MAX_VALUE,
                        velocity = 54.dp
                    )
            )
        }
    }
}

@Composable
fun QrisMatrixCanvas(
    payload: String,
    modifier: Modifier = Modifier
) {
    val gridSize = 25
    val matrix = remember(payload) {
        val m = Array(gridSize) { BooleanArray(gridSize) }
        fun drawFinder(startR: Int, startC: Int) {
            for (r in 0..6) {
                for (c in 0..6) {
                    val border = r == 0 || r == 6 || c == 0 || c == 6
                    val inner = r in 2..4 && c in 2..4
                    m[startR + r][startC + c] = border || inner
                }
            }
        }
        drawFinder(0, 0)
        drawFinder(0, gridSize - 7)
        drawFinder(gridSize - 7, 0)

        // Timing patterns
        for (i in 8 until gridSize - 8) {
            m[6][i] = i % 2 == 0
            m[i][6] = i % 2 == 0
        }

        // Alignment square near bottom-right
        for (r in 16..20) {
            for (c in 16..20) {
                val border = r == 16 || r == 20 || c == 16 || c == 20
                val center = r == 18 && c == 18
                m[r][c] = border || center
            }
        }

        // Deterministic payload bits
        var hash = 0x811c9dc5.toInt()
        for (ch in payload) {
            hash = (hash xor ch.code) * 0x01000193
        }
        for (r in 0 until gridSize) {
            for (c in 0 until gridSize) {
                val inTopLeft = r <= 7 && c <= 7
                val inTopRight = r <= 7 && c >= gridSize - 8
                val inBottomLeft = r >= gridSize - 8 && c <= 7
                val inTiming = r == 6 || c == 6
                val inAlign = r in 16..20 && c in 16..20
                if (!inTopLeft && !inTopRight && !inBottomLeft && !inTiming && !inAlign) {
                    val v = abs((hash xor (r * 31 + c * 97)) * 1103515245 + 12345)
                    m[r][c] = (v % 100) < 48
                }
            }
        }
        m
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "QRIS",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A)
                )
                Text(
                    text = "BUKHORI CELL",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldPrimary
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Canvas(
                modifier = Modifier
                    .size(210.dp)
                    .background(Color.White)
                    .padding(6.dp)
            ) {
                val cell = size.width / gridSize.toFloat()
                for (r in 0 until gridSize) {
                    for (c in 0 until gridSize) {
                        if (matrix[r][c]) {
                            drawRect(
                                color = Color(0xFF0F172A),
                                topLeft = Offset(c * cell, r * cell),
                                size = Size(cell + 0.5f, cell + 0.5f)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "NMID: ID1026008841299 • Auto-Verify 24 Jam",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF475569)
            )
        }
    }
}

data class DailyChartEntry(
    val label: String,
    val totalValue: Long
)

@Composable
fun DailySalesBarChart(
    entries: List<DailyChartEntry>,
    modifier: Modifier = Modifier
) {
    val maxVal = (entries.maxOfOrNull { it.totalValue } ?: 1L).coerceAtLeast(1L)
    val barColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
        ) {
            if (entries.isEmpty()) return@Canvas
            val count = entries.size
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.48f).coerceIn(14f, 44f)
            val maxBarHeight = size.height - 12f

            entries.forEachIndexed { idx, entry ->
                val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(x, 6f),
                    size = Size(barWidth, maxBarHeight),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                val ratio = (entry.totalValue.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                val barH = (maxBarHeight * ratio).coerceAtLeast(if (entry.totalValue > 0L) 10f else 0f)
                if (barH > 0f) {
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(x, 6f + (maxBarHeight - barH)),
                        size = Size(barWidth, barH),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            entries.forEach { entry ->
                Text(
                    text = entry.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThermalReceiptSheet(
    transaction: AgentTransaction,
    profile: AgentProfile?,
    onDismiss: () -> Unit,
    onUpdateSellPrice: (Long) -> Unit,
    onSelectPrinter: (PairedPrinterDevice) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var sellPriceInput by remember(transaction.id, transaction.sellPrice) {
        mutableStateOf(transaction.sellPrice.toString())
    }
    var pairedDevices by remember { mutableStateOf<List<PairedPrinterDevice>>(emptyList()) }
    var selectedPrinter by remember(profile?.printerAddress) {
        mutableStateOf(
            if (!profile?.printerAddress.isNullOrBlank()) {
                PairedPrinterDevice(
                    name = profile?.printerName ?: "Printer Tersimpan",
                    address = profile?.printerAddress ?: ""
                )
            } else null
        )
    }
    var printStatus by remember { mutableStateOf<String?>(null) }
    var isPrinting by remember { mutableStateOf(false) }

    fun loadPairedPrinters() {
        BluetoothReceiptPrinter.getPairedDevices(context)
            .onSuccess { list ->
                pairedDevices = list
                if (selectedPrinter == null && list.isNotEmpty()) {
                    selectedPrinter = list.first()
                }
                if (list.isEmpty()) {
                    printStatus = "Belum ada printer Bluetooth yang dipasangkan (paired) di Pengaturan Android."
                }
            }
            .onFailure { err ->
                printStatus = err.localizedMessage
            }
    }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants.values.all { it }
        if (granted) {
            loadPairedPrinters()
        } else {
            printStatus = "Izin Bluetooth ditolak. Aktifkan izin Perangkat Sekitar untuk mencetak struk."
        }
    }

    LaunchedEffect(Unit) {
        if (BluetoothReceiptPrinter.hasBluetoothPermission(context)) {
            loadPairedPrinters()
        }
    }

    val parsedSell = sellPriceInput.filter { it.isDigit() }.toLongOrNull() ?: transaction.sellPrice
    val previewTrx = transaction.copy(
        sellPrice = parsedSell,
        profit = (parsedSell - transaction.agentPrice).coerceAtLeast(0L)
    )
    val counterName = profile?.counterName ?: "Konter Bukhori Cell"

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Sukses",
                        tint = SuccessGreen,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Struk Transaksi 58mm",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                TextButton(onClick = onDismiss) {
                    Text("Tutup")
                }
            }

            // Thermal paper preview
            Surface(
                color = Color(0xFFFFFDF7),
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(14.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "BUKHORI CELL",
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Color(0xFF0F172A)
                    )
                    Text(
                        text = counterName.uppercase(),
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        color = Color(0xFF334155)
                    )
                    Text(
                        text = "--------------------------------",
                        fontFamily = JetBrainsMono,
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8)
                    )
                    ReceiptRow("Tanggal", formatTimestampId(previewTrx.createdAt))
                    ReceiptRow("Kategori", ProductCategory.fromCode(previewTrx.category).label)
                    ReceiptRow("Produk", previewTrx.productName)
                    ReceiptRow("No. Tujuan", previewTrx.targetNumber)
                    if (!previewTrx.customerName.isNullOrBlank()) {
                        ReceiptRow("Pelanggan", previewTrx.customerName)
                    }
                    ReceiptRow("Status", previewTrx.status)
                    ReceiptRow("Server", previewTrx.serverNode)
                    Spacer(modifier = Modifier.height(6.dp))
                    HorizontalDivider(color = Color(0xFFCBD5E1))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (previewTrx.category == ProductCategory.TOKEN_PLN.code)
                            "TOKEN LISTRIK (STROOM)" else "SN / REFERENSI",
                        fontFamily = JetBrainsMono,
                        fontSize = 11.sp,
                        color = Color(0xFF475569)
                    )
                    Text(
                        text = previewTrx.serialNumber,
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color(0xFF0F172A),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    HorizontalDivider(color = Color(0xFFCBD5E1))
                    Spacer(modifier = Modifier.height(6.dp))
                    ReceiptRow("HARGA BAYAR", formatRupiah(previewTrx.sellPrice), bold = true)
                    Text(
                        text = "Modal: ${formatRupiah(previewTrx.agentPrice)} • Profit: ${formatRupiah(previewTrx.profit)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldPrimary,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }

            // Custom sell price editor
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = sellPriceInput,
                    onValueChange = { sellPriceInput = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Harga Jual ke Pelanggan (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("receipt_sell_price_input")
                )
                OutlinedButton(
                    onClick = { onUpdateSellPrice(parsedSell) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Simpan")
                }
            }

            // Bluetooth printer selector
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Bluetooth,
                                contentDescription = "Printer Bluetooth",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Printer Thermal Bluetooth",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        TextButton(onClick = {
                            if (BluetoothReceiptPrinter.hasBluetoothPermission(context)) {
                                loadPairedPrinters()
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                btPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.BLUETOOTH_CONNECT,
                                        Manifest.permission.BLUETOOTH_SCAN
                                    )
                                )
                            }
                        }) {
                            Text("Cari Printer")
                        }
                    }

                    if (pairedDevices.isNotEmpty()) {
                        pairedDevices.forEach { device ->
                            val isSelected = selectedPrinter?.address == device.address
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surface
                                    )
                                    .clickable {
                                        selectedPrinter = device
                                        onSelectPrinter(device)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = device.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = device.address,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isSelected) {
                                    Text(
                                        text = "Terpilih",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = selectedPrinter?.let { "Tersimpan: ${it.name} (${it.address})" }
                                ?: "Ketuk 'Cari Printer' untuk memilih printer thermal 58mm/80mm yang sudah dipasangkan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (!printStatus.isNullOrBlank()) {
                        Text(
                            text = printStatus ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        if (!BluetoothReceiptPrinter.hasBluetoothPermission(context)) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                btPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.BLUETOOTH_CONNECT,
                                        Manifest.permission.BLUETOOTH_SCAN
                                    )
                                )
                            }
                            return@Button
                        }
                        val printer = selectedPrinter
                        if (printer == null) {
                            printStatus = "Pilih printer Bluetooth terlebih dahulu atau gunakan Bagikan Struk."
                            return@Button
                        }
                        isPrinting = true
                        scope.launch {
                            BluetoothReceiptPrinter.printReceipt(
                                context = context,
                                printerAddress = printer.address,
                                counterName = counterName,
                                transaction = previewTrx
                            ).onSuccess { msg ->
                                printStatus = msg
                            }.onFailure { err ->
                                printStatus = err.localizedMessage
                            }
                            isPrinting = false
                        }
                    },
                    enabled = !isPrinting,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("print_bluetooth_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isPrinting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Print,
                            contentDescription = "Cetak Bluetooth",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cetak Struk")
                    }
                }

                OutlinedButton(
                    onClick = {
                        val shareText = BluetoothReceiptPrinter.buildEscPosReceiptText(
                            counterName = counterName,
                            transaction = previewTrx
                        )
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Struk Bukhori Cell - ${previewTrx.productName}")
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Bagikan Struk Transaksi"))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("share_receipt_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors()
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Bagikan Struk",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Bagikan")
                }
            }
        }
    }
}

@Composable
private fun ReceiptRow(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMono,
            fontSize = 11.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = Color(0xFF475569)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            fontFamily = JetBrainsMono,
            fontSize = 11.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = Color(0xFF0F172A),
            textAlign = TextAlign.End
        )
    }
}
