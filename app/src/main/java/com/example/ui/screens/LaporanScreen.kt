package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AgentTransaction
import com.example.model.ProductCategory
import com.example.model.formatDateKey
import com.example.model.formatRupiah
import com.example.ui.UiState
import com.example.ui.components.DailyChartEntry
import com.example.ui.components.DailySalesBarChart
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SuccessGreen
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun LaporanScreen(
    transactionsState: UiState<List<AgentTransaction>>,
    onOpenReceipt: (AgentTransaction) -> Unit,
    modifier: Modifier = Modifier
) {
    var periodFilter by remember { mutableStateOf("TODAY") }
    var categoryFilter by remember { mutableStateOf("ALL") }

    val allTrx = (transactionsState as? UiState.Success)?.data ?: emptyList()

    val todayKey = remember { formatDateKey(Timestamp.now()) }
    val sevenDaysCutoff = remember {
        Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -6) }.timeInMillis
    }

    val filtered = remember(allTrx, periodFilter, categoryFilter) {
        allTrx.filter { trx ->
            val timeMatch = when (periodFilter) {
                "TODAY" -> formatDateKey(trx.createdAt) == todayKey
                "7DAYS" -> (trx.createdAt?.toDate()?.time ?: System.currentTimeMillis()) >= sevenDaysCutoff
                else -> true
            }
            val catMatch = categoryFilter == "ALL" || trx.category == categoryFilter
            timeMatch && catMatch
        }
    }

    val totalOmzet = remember(filtered) { filtered.sumOf { it.sellPrice } }
    val totalModal = remember(filtered) { filtered.sumOf { it.agentPrice } }
    val totalProfit = remember(filtered) { filtered.sumOf { it.profit } }

    val chartEntries = remember(allTrx) {
        val dayLabelFmt = SimpleDateFormat("dd/MM", Locale("in", "ID"))
        val cal = Calendar.getInstance()
        val days = (6 downTo 0).map { offset ->
            val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
            val key = formatDateKey(Timestamp(c.time))
            val label = dayLabelFmt.format(c.time)
            key to label
        }
        val grouped = allTrx.groupBy { formatDateKey(it.createdAt) }
        days.map { (key, label) ->
            DailyChartEntry(
                label = label,
                totalValue = grouped[key]?.sumOf { it.sellPrice } ?: 0L
            )
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Laporan Transaksi Harian",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "Rekap omzet, modal agen, profit bersih & cetak ulang struk",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Period Filter
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = periodFilter == "TODAY",
                    onClick = { periodFilter = "TODAY" },
                    label = { Text("Hari Ini") }
                )
                FilterChip(
                    selected = periodFilter == "7DAYS",
                    onClick = { periodFilter = "7DAYS" },
                    label = { Text("7 Hari") }
                )
                FilterChip(
                    selected = periodFilter == "ALL",
                    onClick = { periodFilter = "ALL" },
                    label = { Text("Semua") }
                )
            }
        }

        // KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ReportKpiCard(
                        title = "Omzet Penjualan",
                        value = formatRupiah(totalOmzet),
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    ReportKpiCard(
                        title = "Profit Bersih Agen",
                        value = "+${formatRupiah(totalProfit)}",
                        accent = SuccessGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ReportKpiCard(
                        title = "Total Modal",
                        value = formatRupiah(totalModal),
                        accent = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    ReportKpiCard(
                        title = "Jumlah Transaksi",
                        value = "${filtered.size} Trx",
                        accent = EmeraldPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Daily Bar Chart
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Grafik Omzet 7 Hari Terakhir",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    DailySalesBarChart(entries = chartEntries)
                }
            }
        }

        // Category Filter
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = categoryFilter == "ALL",
                    onClick = { categoryFilter = "ALL" },
                    label = { Text("Semua") }
                )
                ProductCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = categoryFilter == cat.code,
                        onClick = { categoryFilter = cat.code },
                        label = { Text(cat.label) }
                    )
                }
            }
        }

        when (transactionsState) {
            is UiState.Loading -> {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Text(transactionsState.message, color = MaterialTheme.colorScheme.error)
                }
            }
            is UiState.Success -> {
                if (filtered.isEmpty()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Belum ada transaksi pada periode & kategori ini.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { trx ->
                        TransactionItemCard(
                            transaction = trx,
                            onPrintClick = { onOpenReceipt(trx) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportKpiCard(
    title: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
    }
}
