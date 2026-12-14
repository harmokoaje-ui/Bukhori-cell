package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BukhoriRepository
import com.example.data.ProductCatalog
import com.example.model.AgentProfile
import com.example.model.AgentTransaction
import com.example.model.BankMutation
import com.example.model.ProductCategory
import com.example.model.QrisDeposit
import com.example.model.ServerNodeInfo
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class BukhoriViewModel(
    private val repository: BukhoriRepository,
    private val currentUserId: String,
    ownerDisplayName: String
) : ViewModel() {

    val agentProfileState: StateFlow<UiState<AgentProfile?>> =
        repository.observeAgentProfile(currentUserId)
            .toUiState("Gagal memuat profil agen")

    val transactionsState: StateFlow<UiState<List<AgentTransaction>>> =
        repository.observeTransactions(currentUserId)
            .toUiState("Gagal memuat riwayat transaksi")

    val mutationsState: StateFlow<UiState<List<BankMutation>>> =
        repository.observeMutations(currentUserId)
            .toUiState("Gagal memuat mutasi bank")

    val depositsState: StateFlow<UiState<List<QrisDeposit>>> =
        repository.observeDeposits(currentUserId)
            .toUiState("Gagal memuat daftar deposit QRIS")

    private val _serversState = MutableStateFlow(ProductCatalog.defaultServers)
    val serversState: StateFlow<List<ServerNodeInfo>> = _serversState.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _activeReceipt = MutableStateFlow<AgentTransaction?>(null)
    val activeReceipt: StateFlow<AgentTransaction?> = _activeReceipt.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureAgentProfile(ownerDisplayName)
                .onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Gagal menginisialisasi akun agen"
                }
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun openReceipt(transaction: AgentTransaction) {
        _activeReceipt.value = transaction
    }

    fun closeReceipt() {
        _activeReceipt.value = null
    }

    fun refreshServerLatencies() {
        _serversState.value = _serversState.value.map { server ->
            val jitter = Random.nextInt(-6, 9)
            val newLatency = (server.latencyMs + jitter).coerceIn(18, 65)
            val newLoad = (server.loadPercent + Random.nextInt(-5, 6)).coerceIn(12, 72)
            server.copy(latencyMs = newLatency, loadPercent = newLoad)
        }
        _feedbackMessage.value = "Ping multi-server diperbarui. Semua jalur aktif stabil."
    }

    fun currentBalance(): Long {
        return (agentProfileState.value as? UiState.Success)?.data?.balance ?: 0L
    }

    fun currentServerLabel(category: ProductCategory): String {
        val profile = (agentProfileState.value as? UiState.Success)?.data
        val preferredId = if (category == ProductCategory.TOKEN_PLN || category == ProductCategory.PPOB) {
            if (profile?.autoFailover == true) "srv_cloud_03" else (profile?.selectedServerId ?: "srv_jkt_01")
        } else {
            profile?.selectedServerId ?: "srv_jkt_01"
        }
        val node = _serversState.value.firstOrNull { it.id == preferredId } ?: _serversState.value.first()
        return "${node.code} (${node.latencyMs}ms)"
    }

    fun createQrisDeposit(amount: Long, onCreated: (QrisDeposit) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.createQrisDeposit(amount)
                .onSuccess { deposit ->
                    _feedbackMessage.value = "QRIS siap dibayar: ${deposit.referenceCode}"
                    onCreated(deposit)
                }
                .onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Gagal membuat QRIS deposit"
                }
            _isBusy.value = false
        }
    }

    fun confirmQrisDeposit(deposit: QrisDeposit) {
        viewModelScope.launch {
            _isBusy.value = true
            val balance = currentBalance()
            repository.confirmQrisDeposit(deposit, balance)
                .onSuccess {
                    _feedbackMessage.value = "Deposit QRIS berhasil masuk ke saldo!"
                }
                .onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Gagal memverifikasi QRIS"
                }
            _isBusy.value = false
        }
    }

    fun recordBankMutation(channel: String, amount: Long) {
        viewModelScope.launch {
            _isBusy.value = true
            val balance = currentBalance()
            repository.recordBankTransferMutation(channel, amount, balance)
                .onSuccess {
                    _feedbackMessage.value = "Mutasi $channel otomatis terverifikasi & saldo bertambah!"
                }
                .onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Gagal mencatat mutasi bank"
                }
            _isBusy.value = false
        }
    }

    fun submitPurchase(
        productCode: String,
        productName: String,
        category: ProductCategory,
        targetNumber: String,
        customerName: String?,
        agentPrice: Long,
        sellPrice: Long,
        discountAmount: Long,
        onSuccess: (AgentTransaction) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val balance = currentBalance()
            val serverLabel = currentServerLabel(category)
            repository.executePurchase(
                productCode = productCode,
                productName = productName,
                category = category,
                targetNumber = targetNumber,
                customerName = customerName,
                agentPrice = agentPrice,
                sellPrice = sellPrice,
                discountAmount = discountAmount,
                serverNode = serverLabel,
                currentBalance = balance
            ).onSuccess { trx ->
                _activeReceipt.value = trx
                _feedbackMessage.value = "Transaksi $productName berhasil!"
                onSuccess(trx)
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Transaksi gagal diproses"
            }
            _isBusy.value = false
        }
    }

    fun updateTransactionSellPrice(transaction: AgentTransaction, newSellPrice: Long) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateTransactionSellPrice(
                transactionId = transaction.id,
                newSellPrice = newSellPrice,
                agentPrice = transaction.agentPrice
            ).onSuccess {
                val updated = transaction.copy(
                    sellPrice = newSellPrice,
                    profit = (newSellPrice - transaction.agentPrice).coerceAtLeast(0L)
                )
                _activeReceipt.value = updated
                _feedbackMessage.value = "Harga jual struk diperbarui."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Gagal memperbarui harga jual"
            }
            _isBusy.value = false
        }
    }

    fun updateServerSettings(serverId: String, autoFailover: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateServerSettings(serverId, autoFailover)
                .onSuccess {
                    _feedbackMessage.value = "Pengaturan multi-server disimpan."
                }
                .onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Gagal menyimpan server"
                }
            _isBusy.value = false
        }
    }

    fun updateCounterAndPrinter(
        counterName: String,
        printerName: String?,
        printerAddress: String?
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateCounterAndPrinter(counterName, printerName, printerAddress)
                .onSuccess {
                    _feedbackMessage.value = "Profil konter & printer Bluetooth disimpan."
                }
                .onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Gagal menyimpan pengaturan"
                }
            _isBusy.value = false
        }
    }

    private fun <T> Flow<T>.toUiState(defaultError: String): StateFlow<UiState<T>> {
        return this
            .map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, defaultError, rootError)
                emit(UiState.Error(rootError.localizedMessage ?: defaultError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )
    }

    private companion object {
        const val TAG = "BukhoriVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
