package com.example.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.model.AgentTransaction
import com.example.model.ProductCategory
import com.example.model.formatRupiah
import com.example.model.formatTimestampId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.UUID

data class PairedPrinterDevice(
    val name: String,
    val address: String
)

object BluetoothReceiptPrinter {

    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    fun hasBluetoothPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun isBluetoothAvailableAndEnabled(context: Context): Boolean {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = manager?.adapter ?: return false
        return adapter.isEnabled
    }

    @SuppressLint("MissingPermission")
    fun getPairedDevices(context: Context): Result<List<PairedPrinterDevice>> {
        if (!hasBluetoothPermission(context)) {
            return Result.failure(SecurityException("Izin Bluetooth belum diberikan."))
        }
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter: BluetoothAdapter = manager?.adapter
            ?: return Result.failure(IllegalStateException("Perangkat tidak mendukung Bluetooth."))
        if (!adapter.isEnabled) {
            return Result.failure(IllegalStateException("Bluetooth dalam keadaan mati. Aktifkan terlebih dahulu."))
        }
        val paired = adapter.bondedDevices
            ?.map { device ->
                PairedPrinterDevice(
                    name = device.name?.takeIf { it.isNotBlank() } ?: "Printer Bluetooth",
                    address = device.address
                )
            }
            ?.sortedBy { it.name }
            ?: emptyList()
        return Result.success(paired)
    }

    fun buildEscPosReceiptText(
        counterName: String,
        transaction: AgentTransaction
    ): String {
        val divider = "--------------------------------"
        val categoryLabel = ProductCategory.fromCode(transaction.category).label
        val sb = StringBuilder()
        sb.appendLine("         BUKHORI CELL")
        sb.appendLine(centerLine(counterName.uppercase(), 32))
        sb.appendLine("   Agen Pulsa & PPOB 24 Jam")
        sb.appendLine(divider)
        sb.appendLine("Tgl   : ${formatTimestampId(transaction.createdAt)}")
        sb.appendLine("Jenis : $categoryLabel")
        sb.appendLine("Produk: ${transaction.productName}")
        sb.appendLine("Tujuan: ${transaction.targetNumber}")
        if (!transaction.customerName.isNullOrBlank()) {
            sb.appendLine("Nama  : ${transaction.customerName}")
        }
        sb.appendLine("Status: ${transaction.status}")
        sb.appendLine(divider)
        if (transaction.category == ProductCategory.TOKEN_PLN.code) {
            sb.appendLine("NO. TOKEN LISTRIK (STROOM):")
            sb.appendLine(transaction.serialNumber)
        } else {
            sb.appendLine("SN/Ref: ${transaction.serialNumber}")
        }
        sb.appendLine(divider)
        sb.appendLine("TOTAL BAYAR : ${formatRupiah(transaction.sellPrice)}")
        sb.appendLine("Server      : ${transaction.serverNode}")
        sb.appendLine(divider)
        sb.appendLine("  Terima kasih telah bertransaksi")
        sb.appendLine("   Simpan struk sebagai bukti")
        sb.appendLine()
        sb.appendLine()
        return sb.toString()
    }

    @SuppressLint("MissingPermission")
    suspend fun printReceipt(
        context: Context,
        printerAddress: String,
        counterName: String,
        transaction: AgentTransaction
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!hasBluetoothPermission(context)) {
            return@withContext Result.failure(SecurityException("Izin Bluetooth Connect diperlukan."))
        }
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = manager?.adapter
            ?: return@withContext Result.failure(IllegalStateException("Adapter Bluetooth tidak tersedia."))
        if (!adapter.isEnabled) {
            return@withContext Result.failure(IllegalStateException("Bluetooth belum diaktifkan."))
        }

        val device: BluetoothDevice = try {
            adapter.getRemoteDevice(printerAddress)
        } catch (e: IllegalArgumentException) {
            return@withContext Result.failure(IllegalArgumentException("Alamat MAC printer tidak valid."))
        }

        val escInit = byteArrayOf(0x1B, 0x40) // ESC @ initialize
        val receiptBytes = buildEscPosReceiptText(counterName, transaction).toByteArray(Charsets.UTF_8)
        val feedCut = byteArrayOf(0x0A, 0x0A, 0x1D, 0x56, 0x41, 0x10) // GS V A partial cut

        var socket = try {
            device.createRfcommSocketToServiceRecord(SPP_UUID)
        } catch (e: IOException) {
            return@withContext Result.failure(e)
        }

        try {
            if (adapter.isDiscovering) {
                adapter.cancelDiscovery()
            }
            socket.connect()
            val out = socket.outputStream
            out.write(escInit)
            out.write(receiptBytes)
            out.write(feedCut)
            out.flush()
            Result.success("Struk berhasil dicetak ke ${device.name ?: printerAddress}")
        } catch (e: IOException) {
            Result.failure(
                IOException("Gagal terhubung ke printer ${device.name ?: printerAddress}. Pastikan printer menyala & berada dalam jangkauan.")
            )
        } finally {
            try {
                socket.close()
            } catch (_: IOException) {
            }
        }
    }

    private fun centerLine(text: String, width: Int): String {
        if (text.length >= width) return text.take(width)
        val pad = (width - text.length) / 2
        return " ".repeat(pad) + text
    }
}
