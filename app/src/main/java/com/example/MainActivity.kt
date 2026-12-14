package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.AuthScreen
import com.example.auth.authStateFlow
import com.example.auth.signOutAgent
import com.example.data.BukhoriRepository
import com.example.model.ProductCategory
import com.example.ui.BukhoriViewModel
import com.example.ui.UiState
import com.example.ui.components.ThermalReceiptSheet
import com.example.ui.screens.DepositQrisScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LaporanScreen
import com.example.ui.screens.MutasiScreen
import com.example.ui.screens.ServerAndPrinterScreen
import com.example.ui.screens.TransaksiOrderSheet
import com.example.ui.theme.BukhoriCellTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

object BukhoriRoutes {
    const val HOME = "home"
    const val QRIS = "qris"
    const val MUTASI = "mutasi"
    const val LAPORAN = "laporan"
    const val SERVER = "server"
}

private data class NavTabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_TABS = listOf(
    NavTabItem(BukhoriRoutes.HOME, "Menu", Icons.Filled.Home, Icons.Outlined.Home),
    NavTabItem(BukhoriRoutes.QRIS, "QRIS", Icons.Filled.QrCode2, Icons.Outlined.QrCode2),
    NavTabItem(BukhoriRoutes.MUTASI, "Mutasi", Icons.Filled.AccountBalance, Icons.Outlined.AccountBalance),
    NavTabItem(BukhoriRoutes.LAPORAN, "Laporan", Icons.Filled.Assessment, Icons.Outlined.Assessment),
    NavTabItem(BukhoriRoutes.SERVER, "Server", Icons.Filled.Dns, Icons.Outlined.Dns)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BukhoriCellTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = { /* AuthStateListener drives navigation */ })
    } else {
        key(user.uid) {
            BukhoriMainApp(
                currentUserId = user.uid,
                ownerDisplayName = user.displayName ?: user.email ?: "Agen Bukhori"
            )
        }
    }
}

@Composable
fun BukhoriMainApp(
    currentUserId: String,
    ownerDisplayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: BukhoriViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                BukhoriViewModel(
                    repository = BukhoriRepository(db),
                    currentUserId = currentUserId,
                    ownerDisplayName = ownerDisplayName
                )
            }
        }
    )

    val profileState by viewModel.agentProfileState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val mutationsState by viewModel.mutationsState.collectAsStateWithLifecycle()
    val depositsState by viewModel.depositsState.collectAsStateWithLifecycle()
    val servers by viewModel.serversState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val activeReceipt by viewModel.activeReceipt.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: BukhoriRoutes.HOME

    var activeOrderCategory by remember { mutableStateOf<ProductCategory?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        NAV_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        NAV_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_rail_${tab.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = BukhoriRoutes.HOME
                    ) {
                        composable(BukhoriRoutes.HOME) {
                            HomeScreen(
                                profileState = profileState,
                                transactionsState = transactionsState,
                                servers = servers,
                                onOpenCategory = { activeOrderCategory = it },
                                onNavigateDepositQris = { navigateToTab(BukhoriRoutes.QRIS) },
                                onNavigateMutasi = { navigateToTab(BukhoriRoutes.MUTASI) },
                                onNavigateLaporan = { navigateToTab(BukhoriRoutes.LAPORAN) },
                                onNavigateServer = { navigateToTab(BukhoriRoutes.SERVER) },
                                onOpenReceipt = { viewModel.openReceipt(it) },
                                onSignOut = {
                                    signOutAgent(credentialManager = credentialManager, scope = scope)
                                }
                            )
                        }

                        composable(BukhoriRoutes.QRIS) {
                            DepositQrisScreen(
                                depositsState = depositsState,
                                currentBalance = (profileState as? UiState.Success)?.data?.balance ?: 0L,
                                isBusy = isBusy,
                                onCreateDeposit = { amount -> viewModel.createQrisDeposit(amount) },
                                onConfirmDeposit = { dep -> viewModel.confirmQrisDeposit(dep) }
                            )
                        }

                        composable(BukhoriRoutes.MUTASI) {
                            MutasiScreen(
                                mutationsState = mutationsState,
                                isBusy = isBusy,
                                onRecordBankTransfer = { channel, amount ->
                                    viewModel.recordBankMutation(channel, amount)
                                }
                            )
                        }

                        composable(BukhoriRoutes.LAPORAN) {
                            LaporanScreen(
                                transactionsState = transactionsState,
                                onOpenReceipt = { viewModel.openReceipt(it) }
                            )
                        }

                        composable(BukhoriRoutes.SERVER) {
                            ServerAndPrinterScreen(
                                profileState = profileState,
                                servers = servers,
                                isBusy = isBusy,
                                onRefreshLatencies = { viewModel.refreshServerLatencies() },
                                onUpdateServerSettings = { serverId, autoFailover ->
                                    viewModel.updateServerSettings(serverId, autoFailover)
                                },
                                onSaveCounterAndPrinter = { counterName, printerName, printerAddress ->
                                    viewModel.updateCounterAndPrinter(counterName, printerName, printerAddress)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Order BottomSheet for Pulsa, Paket Data, Token PLN, and PPOB
    val orderCat = activeOrderCategory
    if (orderCat != null) {
        val recentTargets = remember(transactionsState, orderCat) {
            ((transactionsState as? UiState.Success)?.data ?: emptyList())
                .filter { it.category == orderCat.code }
                .map { it.targetNumber }
                .distinct()
        }
        TransaksiOrderSheet(
            category = orderCat,
            currentBalance = (profileState as? UiState.Success)?.data?.balance ?: 0L,
            serverLabel = viewModel.currentServerLabel(orderCat),
            recentTargets = recentTargets,
            isBusy = isBusy,
            onDismiss = { activeOrderCategory = null },
            onSubmitPurchase = { code, name, cat, target, custName, agentPrice, sellPrice, discount ->
                viewModel.submitPurchase(
                    productCode = code,
                    productName = name,
                    category = cat,
                    targetNumber = target,
                    customerName = custName,
                    agentPrice = agentPrice,
                    sellPrice = sellPrice,
                    discountAmount = discount,
                    onSuccess = {
                        activeOrderCategory = null
                    }
                )
            }
        )
    }

    // Thermal Receipt Preview & Bluetooth Printer Sheet
    val receiptTrx = activeReceipt
    if (receiptTrx != null) {
        val profile = (profileState as? UiState.Success)?.data
        ThermalReceiptSheet(
            transaction = receiptTrx,
            profile = profile,
            onDismiss = { viewModel.closeReceipt() },
            onUpdateSellPrice = { newSell ->
                viewModel.updateTransactionSellPrice(receiptTrx, newSell)
            },
            onSelectPrinter = { printer ->
                viewModel.updateCounterAndPrinter(
                    counterName = profile?.counterName ?: "Konter Bukhori Cell",
                    printerName = printer.name,
                    printerAddress = printer.address
                )
            }
        )
    }
}
