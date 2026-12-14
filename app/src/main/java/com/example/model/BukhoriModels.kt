package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class AgentProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val counterName: String = "Konter Bukhori Cell",
    val ownerName: String = "Agen Bukhori",
    val balance: Long = 0L,
    val selectedServerId: String = "srv_jkt_01",
    val autoFailover: Boolean = true,
    val printerName: String? = null,
    val printerAddress: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AgentTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productCode: String = "",
    val productName: String = "",
    val category: String = "PULSA",
    val targetNumber: String = "",
    val customerName: String? = null,
    val agentPrice: Long = 0L,
    val sellPrice: Long = 0L,
    val discountAmount: Long = 0L,
    val profit: Long = 0L,
    val status: String = "SUCCESS",
    val serialNumber: String = "",
    val serverNode: String = "SRV-JKT-01",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BankMutation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mutationType: String = "CREDIT",
    val channel: String = "QRIS_AUTO",
    val amount: Long = 0L,
    val balanceBefore: Long = 0L,
    val balanceAfter: Long = 0L,
    val referenceCode: String = "",
    val description: String = "",
    val status: String = "VERIFIED",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QrisDeposit(
    @DocumentId val id: String = "",
    val userId: String = "",
    val amount: Long = 0L,
    val uniqueCode: Long = 0L,
    val totalAmount: Long = 0L,
    val qrisPayload: String = "",
    val referenceCode: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class ProductCategory(val code: String, val label: String) {
    PULSA("PULSA", "Pulsa"),
    DATA("DATA", "Paket Data"),
    TOKEN_PLN("TOKEN_PLN", "Token Listrik"),
    PPOB("PPOB", "Tagihan PPOB");

    companion object {
        fun fromCode(raw: String): ProductCategory =
            entries.firstOrNull { it.code == raw } ?: PULSA
    }
}

data class ProductItem(
    val code: String,
    val name: String,
    val operatorOrProvider: String,
    val category: ProductCategory,
    val normalPrice: Long,
    val agentPrice: Long,
    val suggestedSellPrice: Long,
    val description: String,
    val isPromo: Boolean = false
) {
    val discountAmount: Long get() = (normalPrice - agentPrice).coerceAtLeast(0L)
}

data class PpobBillInquiry(
    val billerCode: String,
    val billerName: String,
    val customerId: String,
    val customerName: String,
    val period: String,
    val billAmount: Long,
    val adminFee: Long,
    val agentCashback: Long
) {
    val agentTotalPay: Long get() = (billAmount + adminFee - agentCashback).coerceAtLeast(0L)
    val customerTotalPay: Long get() = billAmount + adminFee
}

data class ServerNodeInfo(
    val id: String,
    val name: String,
    val code: String,
    val region: String,
    val latencyMs: Int,
    val uptimePercent: String,
    val loadPercent: Int,
    val specialty: String
)

fun formatRupiah(amount: Long): String {
    val localeId = Locale("in", "ID")
    val formatter = NumberFormat.getNumberInstance(localeId)
    return "Rp ${formatter.format(amount)}"
}

fun formatTimestampId(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: Date()
    val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("in", "ID"))
    return sdf.format(date)
}

fun formatTimeOnly(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: Date()
    val sdf = SimpleDateFormat("HH:mm", Locale("in", "ID"))
    return sdf.format(date)
}

fun formatDateKey(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: Date()
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return sdf.format(date)
}
