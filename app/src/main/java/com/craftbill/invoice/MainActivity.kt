package com.craftbill.invoice

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.craftbill.invoice.ui.CraftBillViewModel
import com.craftbill.invoice.ui.screens.ClientsScreen
import com.craftbill.invoice.ui.screens.DashboardScreen
import com.craftbill.invoice.ui.screens.DocumentEditorScreen
import com.craftbill.invoice.ui.screens.OnboardingScreen
import com.craftbill.invoice.ui.screens.PaywallScreen
import com.craftbill.invoice.ui.screens.PdfPreviewScreen
import com.craftbill.invoice.ui.screens.SavedItemsScreen
import com.craftbill.invoice.ui.screens.SettingsScreen
import com.craftbill.invoice.ui.theme.CraftBillTheme

class MainActivity : ComponentActivity() {

    private val viewModel: CraftBillViewModel by viewModels {
        val app = application as CraftBillApp
        CraftBillViewModel.Factory(app.repository, app.billingManager, applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        setContent {
            CraftBillTheme {
                val onboardingDone by viewModel.onboardingDone.collectAsState()
                if (!onboardingDone) {
                    OnboardingScreen(
                        onComplete = { viewModel.completeOnboarding(it) },
                        onSkip = { viewModel.skipOnboarding() }
                    )
                } else {
                    CraftBillRoot(activity = this, viewModel = viewModel)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CraftBillRoot(activity: ComponentActivity, viewModel: CraftBillViewModel) {
    val navController = rememberNavController()
    val context = LocalContext.current

    val businesses by viewModel.businesses.collectAsState()
    val activeBusiness by viewModel.activeBusiness.collectAsState()
    val clients by viewModel.clients.collectAsState()
    val savedItems by viewModel.savedItems.collectAsState()
    val documents by viewModel.documents.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val isPro by viewModel.isPro.collectAsState()
    val plans by viewModel.plans.collectAsState()
    val toastMsg by viewModel.toastMessage.collectAsState()
    val billingStatus by viewModel.billingManager.billingStatus.collectAsState()

    var showBizMenu by remember { mutableStateOf(false) }
    var showAddBizDialog by remember { mutableStateOf(false) }

    LaunchedEffect(toastMsg) {
        toastMsg?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearToast()
        }
    }

    LaunchedEffect(billingStatus) {
        billingStatus?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.billingManager.clearStatus()
        }
    }

    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBottomBar = currentRoute in listOf("dashboard", "clients", "items", "settings")

    Scaffold(
        topBar = {
            if (showBottomBar) {
                TopAppBar(
                    title = {
                        Box {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { showBizMenu = true }
                            ) {
                                Text(
                                    when (currentRoute) {
                                        "clients" -> "Clients"
                                        "items" -> "Items & Services"
                                        "settings" -> "Business & Design"
                                        else -> activeBusiness.businessName.ifBlank { "CraftBill" }
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                                if (currentRoute == "dashboard") {
                                    Spacer(Modifier.width(4.dp))
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Switch Business")
                                }
                            }
                            DropdownMenu(
                                expanded = showBizMenu,
                                onDismissRequest = { showBizMenu = false }
                            ) {
                                businesses.forEach { biz ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "${biz.businessName} (${biz.currencySymbol.trim()})",
                                                fontWeight = if (biz.id == activeBusiness.id) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            viewModel.switchBusiness(biz.id)
                                            showBizMenu = false
                                        }
                                    )
                                }
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (viewModel.canAddBusiness()) "+ Add New Business" else "+ Add Business (Pro)",
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    },
                                    onClick = {
                                        showBizMenu = false
                                        if (viewModel.canAddBusiness()) {
                                            showAddBizDialog = true
                                        } else {
                                            navController.navigate("paywall")
                                        }
                                    }
                                )
                            }
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentRoute == "dashboard",
                        onClick = { navController.navigate("dashboard") { launchSingleTop = true } },
                        icon = { Icon(Icons.Default.Home, contentDescription = null) },
                        label = { Text("Home") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == "clients",
                        onClick = { navController.navigate("clients") { launchSingleTop = true } },
                        icon = { Icon(Icons.Default.People, contentDescription = null) },
                        label = { Text("Clients") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == "items",
                        onClick = { navController.navigate("items") { launchSingleTop = true } },
                        icon = { Icon(Icons.Default.Inventory2, contentDescription = null) },
                        label = { Text("Items") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == "settings",
                        onClick = { navController.navigate("settings") { launchSingleTop = true } },
                        icon = { Icon(Icons.Default.Business, contentDescription = null) },
                        label = { Text("Business") }
                    )
                }
            }
        },
        floatingActionButton = {
            if (currentRoute == "dashboard") {
                FloatingActionButton(
                    onClick = {
                        if (viewModel.canCreateMoreDocuments()) {
                            navController.navigate("editor/-1")
                        } else {
                            navController.navigate("paywall")
                        }
                    }
                ) {
                    Icon(Icons.Default.Add, contentDescription = "New Invoice or Estimate")
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "dashboard",
            modifier = Modifier.padding(padding)
        ) {
            composable("dashboard") {
                DashboardScreen(
                    stats = stats,
                    documents = documents,
                    currencySymbol = activeBusiness.currencySymbol,
                    isPro = isPro,
                    onOpenDocument = { id -> navController.navigate("editor/$id") },
                    onPreviewPdf = { id -> navController.navigate("preview/$id") },
                    onSharePdf = { doc -> viewModel.shareDocumentPdf(context, doc) },
                    onRecordPayment = { doc, amt -> viewModel.recordPayment(doc, amt) },
                    onConvertToInvoice = { doc -> viewModel.convertEstimateToInvoice(doc) },
                    onDuplicate = { doc -> viewModel.duplicateDocument(doc) },
                    onSendReminder = { doc -> viewModel.sendPaymentReminder(context, doc) },
                    onDeleteDocument = { id -> viewModel.deleteDocument(id) },
                    onOpenPaywall = { navController.navigate("paywall") }
                )
            }

            composable("clients") {
                ClientsScreen(
                    clients = clients,
                    onSaveClient = { viewModel.saveClient(it) },
                    onDeleteClient = { viewModel.deleteClient(it) }
                )
            }

            composable("items") {
                SavedItemsScreen(
                    items = savedItems,
                    currencySymbol = activeBusiness.currencySymbol,
                    onSaveItem = { viewModel.saveCatalogItem(it) },
                    onDeleteItem = { viewModel.deleteCatalogItem(it) }
                )
            }

            composable("settings") {
                SettingsScreen(
                    profile = activeBusiness,
                    isPro = isPro,
                    onToggleTestPro = { viewModel.billingManager.setTestProMode(it) },
                    onSaveProfile = { viewModel.saveBusinessProfile(it) },
                    onExportCsv = {
                        if (isPro) {
                            viewModel.exportCsv(context)
                        } else {
                            navController.navigate("paywall")
                        }
                    },
                    onExportBackup = { viewModel.exportBackup(context) },
                    onImportBackup = { uri -> viewModel.importBackup(context, uri) },
                    onOpenPaywall = { navController.navigate("paywall") }
                )
            }

            composable(
                route = "editor/{docId}",
                arguments = listOf(navArgument("docId") { type = NavType.LongType })
            ) { entry ->
                val docId = entry.arguments?.getLong("docId") ?: -1L
                val existing = documents.firstOrNull { it.document.id == docId }
                DocumentEditorScreen(
                    existingDoc = existing,
                    profile = activeBusiness,
                    clients = clients,
                    savedItems = savedItems,
                    onBack = { navController.popBackStack() },
                    onSendReminder = { doc -> viewModel.sendPaymentReminder(context, doc) },
                    onSave = { doc, items ->
                        viewModel.saveDocument(doc, items) {
                            navController.popBackStack()
                        }
                    }
                )
            }

            composable(
                route = "preview/{docId}",
                arguments = listOf(navArgument("docId") { type = NavType.LongType })
            ) { entry ->
                val docId = entry.arguments?.getLong("docId") ?: -1L
                val doc = documents.firstOrNull { it.document.id == docId }
                if (doc != null) {
                    PdfPreviewScreen(
                        docWithItems = doc,
                        generatePdf = { viewModel.generatePdfFile(context, doc) },
                        onSharePdf = { file -> viewModel.sharePdfFile(context, file, doc) },
                        onEdit = {
                            navController.popBackStack()
                            navController.navigate("editor/$docId")
                        },
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            composable("paywall") {
                PaywallScreen(
                    plans = plans,
                    onSelectPlan = { plan -> viewModel.subscribe(activity, plan) },
                    onRestorePurchases = { viewModel.billingManager.queryActivePurchases() },
                    onClose = { navController.popBackStack() }
                )
            }
        }
    }

    if (showAddBizDialog) {
        var name by remember { mutableStateOf("") }
        var currency by remember { mutableStateOf("$") }
        var taxLabel by remember { mutableStateOf("Tax") }
        AlertDialog(
            onDismissRequest = { showAddBizDialog = false },
            title = { Text("Add Business Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Business Name *") })
                    OutlinedTextField(value = currency, onValueChange = { currency = it }, label = { Text("Currency Symbol ($, €, £, ₹)") })
                    OutlinedTextField(value = taxLabel, onValueChange = { taxLabel = it }, label = { Text("Tax Name (Tax, VAT, GST)") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addNewBusiness(name, currency.ifBlank { "$" }, taxLabel.ifBlank { "Tax" }, 0.0)
                        showAddBizDialog = false
                    },
                    enabled = name.isNotBlank()
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showAddBizDialog = false }) { Text("Cancel") }
            }
        )
    }
}
