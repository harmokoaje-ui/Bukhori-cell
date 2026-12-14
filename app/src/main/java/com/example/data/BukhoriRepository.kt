package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AgentProfile
import com.example.model.AgentTransaction
import com.example.model.BankMutation
import com.example.model.ProductCategory
import com.example.model.QrisDeposit
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class BukhoriRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Silakan masuk dengan Google terlebih dahulu.")
    }

    suspend fun ensureAgentProfile(ownerName: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Belum login"))
        val docPath = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeOwner = ownerName.trim().ifBlank { "Agen Bukhori" }.take(60)
                val payload = mapOf(
                    "userId" to uid,
                    "counterName" to "Konter Bukhori Cell",
                    "ownerName" to safeOwner,
                    "balance" to 0L,
                    "selectedServerId" to "srv_jkt_01",
                    "autoFailover" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeAgentProfile(userId: String): Flow<AgentProfile?> = flow {
        require(userId.isNotBlank()) { "User ID tidak valid" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        AgentProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    fun observeTransactions(userId: String): Flow<List<AgentTransaction>> = flow {
        require(userId.isNotBlank()) { "User ID tidak valid" }
        val path = "users/$userId/transactions"
        emitAll(
            db.collection("users").document(userId).collection("transactions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(150)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AgentTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeMutations(userId: String): Flow<List<BankMutation>> = flow {
        require(userId.isNotBlank()) { "User ID tidak valid" }
        val path = "users/$userId/mutations"
        emitAll(
            db.collection("users").document(userId).collection("mutations")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(150)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BankMutation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeDeposits(userId: String): Flow<List<QrisDeposit>> = flow {
        require(userId.isNotBlank()) { "User ID tidak valid" }
        val path = "users/$userId/deposits"
        emitAll(
            db.collection("users").document(userId).collection("deposits")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        QrisDeposit::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun createQrisDeposit(amount: Long): Result<QrisDeposit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/deposits"
        return try {
            val uid = requireUserId()
            require(amount in 10_000L..50_000_000L) {
                "Nominal deposit QRIS minimal Rp 10.000 dan maksimal Rp 50.000.000"
            }
            val uniqueCode = Random.nextInt(101, 999).toLong()
            val totalAmount = amount + uniqueCode
            val refCode = "QRIS-BC-${System.currentTimeMillis().toString().takeLast(6)}"
            val qrisPayload =
                "00020101021226610014ID.CO.QRIS.WWW0118936009143000088412520448145303360540${totalAmount}5802ID5912BUKHORI CELL6007JAKARTA62140510$refCode"

            val depRef = db.collection("users").document(uid).collection("deposits").document()
            path = depRef.path
            val payload = mapOf(
                "userId" to uid,
                "amount" to amount,
                "uniqueCode" to uniqueCode,
                "totalAmount" to totalAmount,
                "qrisPayload" to qrisPayload,
                "referenceCode" to refCode,
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            depRef.set(payload).await()
            val created = QrisDeposit(
                id = depRef.id,
                userId = uid,
                amount = amount,
                uniqueCode = uniqueCode,
                totalAmount = totalAmount,
                qrisPayload = qrisPayload,
                referenceCode = refCode,
                status = "PENDING",
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun confirmQrisDeposit(deposit: QrisDeposit, currentBalance: Long): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/deposits/${deposit.id}"
        return try {
            val uid = requireUserId()
            require(deposit.id.isNotBlank()) { "ID deposit tidak valid" }
            require(deposit.status == "PENDING") { "Deposit ini sudah diproses." }

            val userRef = db.collection("users").document(uid)
            val depRef = userRef.collection("deposits").document(deposit.id)
            val mutRef = userRef.collection("mutations").document()
            path = depRef.path

            val newBalance = currentBalance + deposit.totalAmount
            val batch = db.batch()
            batch.update(
                depRef,
                mapOf(
                    "status" to "PAID",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userRef,
                mapOf(
                    "balance" to FieldValue.increment(deposit.totalAmount),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                mutRef,
                mapOf(
                    "userId" to uid,
                    "mutationType" to "CREDIT",
                    "channel" to "QRIS_AUTO",
                    "amount" to deposit.totalAmount,
                    "balanceBefore" to currentBalance,
                    "balanceAfter" to newBalance,
                    "referenceCode" to deposit.referenceCode,
                    "description" to "Deposit Otomatis QRIS (+kode ${deposit.uniqueCode})",
                    "status" to "VERIFIED",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordBankTransferMutation(
        channel: String,
        amount: Long,
        currentBalance: Long
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/mutations"
        return try {
            val uid = requireUserId()
            require(channel in listOf("BCA", "BRI", "BNI", "MANDIRI")) { "Bank tidak valid" }
            require(amount in 10_000L..50_000_000L) {
                "Nominal mutasi bank minimal Rp 10.000"
            }
            val userRef = db.collection("users").document(uid)
            val mutRef = userRef.collection("mutations").document()
            path = mutRef.path

            val refCode = "$channel-${System.currentTimeMillis().toString().takeLast(6)}"
            val newBalance = currentBalance + amount
            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "balance" to FieldValue.increment(amount),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                mutRef,
                mapOf(
                    "userId" to uid,
                    "mutationType" to "CREDIT",
                    "channel" to channel,
                    "amount" to amount,
                    "balanceBefore" to currentBalance,
                    "balanceAfter" to newBalance,
                    "referenceCode" to refCode,
                    "description" to "Mutasi Bank Real-Time $channel (Auto-Match)",
                    "status" to "VERIFIED",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun executePurchase(
        productCode: String,
        productName: String,
        category: ProductCategory,
        targetNumber: String,
        customerName: String?,
        agentPrice: Long,
        sellPrice: Long,
        discountAmount: Long,
        serverNode: String,
        currentBalance: Long
    ): Result<AgentTransaction> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/transactions"
        return try {
            val uid = requireUserId()
            val cleanTarget = targetNumber.trim()
            require(cleanTarget.length in 4..30) { "Nomor tujuan / ID pelanggan tidak valid" }
            require(agentPrice >= 0L) { "Harga agen tidak valid" }
            require(currentBalance >= agentPrice) {
                "Saldo tidak mencukupi. Silakan Deposit QRIS terlebih dahulu."
            }

            val finalSellPrice = sellPrice.coerceAtLeast(agentPrice)
            val profit = (finalSellPrice - agentPrice).coerceAtLeast(0L)
            val serialNumber = generateSerialNumber(category)
            val newBalance = (currentBalance - agentPrice).coerceAtLeast(0L)

            val userRef = db.collection("users").document(uid)
            val trxRef = userRef.collection("transactions").document()
            val mutRef = userRef.collection("mutations").document()
            path = trxRef.path

            val safeCustomerName = customerName?.trim()?.takeIf { it.isNotEmpty() }?.take(60)
            val trxPayload = mapOf(
                "userId" to uid,
                "productCode" to productCode.take(30),
                "productName" to productName.take(80),
                "category" to category.code,
                "targetNumber" to cleanTarget,
                "customerName" to safeCustomerName,
                "agentPrice" to agentPrice,
                "sellPrice" to finalSellPrice,
                "discountAmount" to discountAmount.coerceAtLeast(0L),
                "profit" to profit,
                "status" to "SUCCESS",
                "serialNumber" to serialNumber,
                "serverNode" to serverNode.take(50),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            val mutPayload = mapOf(
                "userId" to uid,
                "mutationType" to "DEBIT",
                "channel" to "SALDO_TRX",
                "amount" to agentPrice,
                "balanceBefore" to currentBalance,
                "balanceAfter" to newBalance,
                "referenceCode" to "TRX-${trxRef.id.take(8).uppercase()}",
                "description" to "$productName • $cleanTarget",
                "status" to "VERIFIED",
                "createdAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(trxRef, trxPayload)
            batch.update(
                userRef,
                mapOf(
                    "balance" to FieldValue.increment(-agentPrice),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(mutRef, mutPayload)
            batch.commit().await()

            val created = AgentTransaction(
                id = trxRef.id,
                userId = uid,
                productCode = productCode,
                productName = productName,
                category = category.code,
                targetNumber = cleanTarget,
                customerName = safeCustomerName,
                agentPrice = agentPrice,
                sellPrice = finalSellPrice,
                discountAmount = discountAmount,
                profit = profit,
                status = "SUCCESS",
                serialNumber = serialNumber,
                serverNode = serverNode,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTransactionSellPrice(
        transactionId: String,
        newSellPrice: Long,
        agentPrice: Long
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/transactions/$transactionId"
        return try {
            val uid = requireUserId()
            require(transactionId.isNotBlank()) { "ID transaksi kosong" }
            val safeSellPrice = newSellPrice.coerceAtLeast(0L)
            val safeProfit = (safeSellPrice - agentPrice).coerceAtLeast(0L)
            val trxRef = db.collection("users").document(uid)
                .collection("transactions").document(transactionId)
            path = trxRef.path
            trxRef.update(
                mapOf(
                    "sellPrice" to safeSellPrice,
                    "profit" to safeProfit,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateServerSettings(selectedServerId: String, autoFailover: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}"
        return try {
            val uid = requireUserId()
            require(selectedServerId in listOf("srv_jkt_01", "srv_sby_02", "srv_cloud_03"))
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            userRef.update(
                mapOf(
                    "selectedServerId" to selectedServerId,
                    "autoFailover" to autoFailover,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCounterAndPrinter(
        counterName: String,
        printerName: String?,
        printerAddress: String?
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}"
        return try {
            val uid = requireUserId()
            val cleanCounter = counterName.trim()
            require(cleanCounter.length in 2..50) { "Nama konter harus 2-50 karakter" }
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val payload = mutableMapOf<String, Any>(
                "counterName" to cleanCounter,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!printerName.isNullOrBlank()) payload["printerName"] = printerName.take(80)
            if (!printerAddress.isNullOrBlank()) payload["printerAddress"] = printerAddress.take(40)
            userRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun generateSerialNumber(category: ProductCategory): String {
        return when (category) {
            ProductCategory.TOKEN_PLN -> {
                (1..5).joinToString("-") {
                    Random.nextInt(1000, 9999).toString()
                }
            }
            ProductCategory.PPOB -> {
                "REF-${Random.nextInt(100000, 999999)}-${Random.nextInt(100, 999)}"
            }
            ProductCategory.PULSA, ProductCategory.DATA -> {
                "SN${System.currentTimeMillis().toString().takeLast(6)}${Random.nextInt(1000, 9999)}"
            }
        }
    }

    private fun logStreamErrorIfActive(
        error: Throwable,
        op: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val toLog = firestoreError ?: (error as? Exception)
        if (toLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(toLog, op, path)
        }
    }
}
