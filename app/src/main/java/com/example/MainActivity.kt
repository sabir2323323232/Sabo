package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.configureAppCheck
import com.example.data.AppMode
import com.example.data.CustomerTab
import com.example.data.OwnerTab
import com.example.ui.SaboViewModel
import com.example.ui.components.AccountSyncSheet
import com.example.ui.components.AdaptiveNavItem
import com.example.ui.components.AdaptiveNavigationShell
import com.example.ui.components.PostBillInterstitialDialog
import com.example.ui.components.SettingsAndAdConfigSheet
import com.example.ui.customer.CustomerDealsScreen
import com.example.ui.customer.CustomerHomeScreen
import com.example.ui.customer.CustomerListAiScreen
import com.example.ui.customer.CustomerNearbyScreen
import com.example.ui.customer.CustomerVaultScreen
import com.example.ui.owner.OwnerAiToolsScreen
import com.example.ui.owner.OwnerBillingScreen
import com.example.ui.owner.OwnerHomeScreen
import com.example.ui.owner.OwnerInventoryScreen
import com.example.ui.owner.OwnerKhataScreen
import com.example.ui.theme.SaboHelperTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // MUST run before setContent, ViewModels, or any Firebase operation.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            SaboHelperTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SaboHelperApp()
                }
            }
        }
    }
}

@Composable
fun SaboHelperApp(
    vm: SaboViewModel = viewModel()
) {
    val appMode by vm.appMode.collectAsStateWithLifecycle()
    val customerTab by vm.customerTab.collectAsStateWithLifecycle()
    val ownerTab by vm.ownerTab.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val adConfig by vm.adConfig.collectAsStateWithLifecycle()
    val userId by vm.currentUserId.collectAsStateWithLifecycle()
    val userEmail by vm.currentUserEmail.collectAsStateWithLifecycle()
    val userName by vm.currentUserName.collectAsStateWithLifecycle()

    val products by vm.products.collectAsStateWithLifecycle()
    val bills by vm.bills.collectAsStateWithLifecycle()
    val udhaarList by vm.udhaarList.collectAsStateWithLifecycle()
    val receipts by vm.receipts.collectAsStateWithLifecycle()
    val shoppingItems by vm.shoppingItems.collectAsStateWithLifecycle()
    val cart by vm.cart.collectAsStateWithLifecycle()
    val lastSavedBill by vm.lastSavedBill.collectAsStateWithLifecycle()
    val showInterstitial by vm.showInterstitialAd.collectAsStateWithLifecycle()

    val nearbyPlaces by vm.nearbyPlaces.collectAsStateWithLifecycle()
    val nearbyCategory by vm.nearbyCategory.collectAsStateWithLifecycle()
    val nearbyLoading by vm.nearbyLoading.collectAsStateWithLifecycle()
    val nearbyError by vm.nearbyError.collectAsStateWithLifecycle()

    val parchiAiState by vm.parchiAiState.collectAsStateWithLifecycle()
    val profitAiState by vm.profitAiState.collectAsStateWithLifecycle()
    val restockAiState by vm.restockAiState.collectAsStateWithLifecycle()
    val udhaarReminderState by vm.udhaarReminderState.collectAsStateWithLifecycle()
    val shoppingAiState by vm.shoppingAiState.collectAsStateWithLifecycle()
    val itemFinderAiState by vm.itemFinderAiState.collectAsStateWithLifecycle()

    val statusMessage by vm.statusMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showAccountSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearStatusMessage()
    }

    // Back handler returns from secondary tabs back to Home tab in current mode
    if (appMode == AppMode.CUSTOMER && customerTab != CustomerTab.HOME) {
        BackHandler { vm.setCustomerTab(CustomerTab.HOME) }
    } else if (appMode == AppMode.OWNER && ownerTab != OwnerTab.HOME) {
        BackHandler { vm.setOwnerTab(OwnerTab.HOME) }
    }

    val navItems = if (appMode == AppMode.CUSTOMER) {
        listOf(
            AdaptiveNavItem(
                id = "c_home",
                label = "Customer Home",
                shortLabel = "Home",
                selectedIcon = Icons.Rounded.Home,
                unselectedIcon = Icons.Outlined.Home,
                testTag = "nav_cust_home",
                selected = customerTab == CustomerTab.HOME,
                onClick = { vm.setCustomerTab(CustomerTab.HOME) }
            ),
            AdaptiveNavItem(
                id = "c_nearby",
                label = "Nearby Shops & Hotels",
                shortLabel = "Nearby",
                selectedIcon = Icons.Rounded.LocationOn,
                unselectedIcon = Icons.Outlined.LocationOn,
                testTag = "nav_cust_nearby",
                selected = customerTab == CustomerTab.NEARBY,
                onClick = { vm.setCustomerTab(CustomerTab.NEARBY) }
            ),
            AdaptiveNavItem(
                id = "c_deals",
                label = "Flash Deals",
                shortLabel = "Deals",
                selectedIcon = Icons.Rounded.LocalOffer,
                unselectedIcon = Icons.Outlined.LocalOffer,
                testTag = "nav_cust_deals",
                selected = customerTab == CustomerTab.DEALS,
                onClick = { vm.setCustomerTab(CustomerTab.DEALS) }
            ),
            AdaptiveNavItem(
                id = "c_vault",
                label = "Receipt Vault",
                shortLabel = "Vault",
                selectedIcon = Icons.Rounded.ReceiptLong,
                unselectedIcon = Icons.Outlined.ReceiptLong,
                testTag = "nav_cust_vault",
                selected = customerTab == CustomerTab.VAULT,
                onClick = { vm.setCustomerTab(CustomerTab.VAULT) }
            ),
            AdaptiveNavItem(
                id = "c_ai",
                label = "AI List & Item Finder",
                shortLabel = "AI List",
                selectedIcon = Icons.Rounded.AutoAwesome,
                unselectedIcon = Icons.Outlined.AutoAwesome,
                testTag = "nav_cust_ai",
                selected = customerTab == CustomerTab.LIST_AI,
                onClick = { vm.setCustomerTab(CustomerTab.LIST_AI) }
            )
        )
    } else {
        listOf(
            AdaptiveNavItem(
                id = "o_home",
                label = "Owner Dashboard",
                shortLabel = "Home",
                selectedIcon = Icons.Rounded.Home,
                unselectedIcon = Icons.Outlined.Home,
                testTag = "nav_owner_home",
                selected = ownerTab == OwnerTab.HOME,
                onClick = { vm.setOwnerTab(OwnerTab.HOME) }
            ),
            AdaptiveNavItem(
                id = "o_bill",
                label = "Fast Billing POS",
                shortLabel = "Bill",
                selectedIcon = Icons.Rounded.PointOfSale,
                unselectedIcon = Icons.Outlined.PointOfSale,
                testTag = "nav_owner_billing",
                selected = ownerTab == OwnerTab.BILLING,
                onClick = { vm.setOwnerTab(OwnerTab.BILLING) }
            ),
            AdaptiveNavItem(
                id = "o_stock",
                label = "Inventory & Expiry",
                shortLabel = "Stock",
                selectedIcon = Icons.Rounded.Inventory2,
                unselectedIcon = Icons.Outlined.Inventory2,
                testTag = "nav_owner_inventory",
                selected = ownerTab == OwnerTab.INVENTORY,
                onClick = { vm.setOwnerTab(OwnerTab.INVENTORY) }
            ),
            AdaptiveNavItem(
                id = "o_khata",
                label = "Digital Udhaar Khata",
                shortLabel = "Khata",
                selectedIcon = Icons.Rounded.AccountBalanceWallet,
                unselectedIcon = Icons.Outlined.AccountBalanceWallet,
                testTag = "nav_owner_khata",
                selected = ownerTab == OwnerTab.KHATA,
                onClick = { vm.setOwnerTab(OwnerTab.KHATA) }
            ),
            AdaptiveNavItem(
                id = "o_ai",
                label = "AI Owner Suite",
                shortLabel = "AI",
                selectedIcon = Icons.Rounded.AutoAwesome,
                unselectedIcon = Icons.Outlined.AutoAwesome,
                testTag = "nav_owner_ai",
                selected = ownerTab == OwnerTab.AI_TOOLS,
                onClick = { vm.setOwnerTab(OwnerTab.AI_TOOLS) }
            )
        )
    }

    AdaptiveNavigationShell(
        appMode = appMode,
        isSignedIn = userId != null,
        userEmail = userEmail,
        navItems = navItems,
        snackbarHostState = snackbarHostState,
        onModeChange = { vm.setAppMode(it) },
        onAccountClick = { showAccountSheet = true },
        onSettingsClick = { showSettingsSheet = true }
    ) {
        Crossfade(
            targetState = appMode,
            label = "sabo_mode_switch"
        ) { mode ->
            Box(modifier = Modifier.fillMaxSize()) {
                if (mode == AppMode.CUSTOMER) {
                    Crossfade(targetState = customerTab, label = "cust_tab") { tab ->
                        when (tab) {
                            CustomerTab.HOME -> CustomerHomeScreen(
                                profile = profile,
                                products = products,
                                receipts = receipts,
                                shoppingItems = shoppingItems,
                                adConfig = adConfig,
                                onNavigateTab = { vm.setCustomerTab(it) },
                                onClaimDailyPoints = { vm.claimDailyCheckIn() }
                            )
                            CustomerTab.NEARBY -> CustomerNearbyScreen(
                                places = nearbyPlaces,
                                selectedCategory = nearbyCategory,
                                isLoading = nearbyLoading,
                                errorMessage = nearbyError,
                                adConfig = adConfig,
                                onCategoryChange = { vm.setNearbyCategory(it) },
                                onRefresh = { vm.refreshNearbyPlaces() }
                            )
                            CustomerTab.DEALS -> CustomerDealsScreen(
                                products = products,
                                profile = profile,
                                adConfig = adConfig,
                                onSwitchToOwner = {
                                    vm.setAppMode(AppMode.OWNER)
                                    vm.setOwnerTab(OwnerTab.INVENTORY)
                                }
                            )
                            CustomerTab.VAULT -> CustomerVaultScreen(
                                receipts = receipts,
                                profile = profile,
                                onSaveReceipt = { vm.saveReceipt(it) },
                                onDeleteReceipt = { vm.deleteReceipt(it) }
                            )
                            CustomerTab.LIST_AI -> CustomerListAiScreen(
                                items = shoppingItems,
                                profile = profile,
                                adConfig = adConfig,
                                shoppingAiState = shoppingAiState,
                                itemFinderAiState = itemFinderAiState,
                                onAddItem = { vm.saveShoppingItem(it) },
                                onToggleItem = { vm.toggleShoppingItem(it) },
                                onDeleteItem = { vm.deleteShoppingItem(it) },
                                onRunShoppingAdvisor = { vm.runShoppingAdvisor() },
                                onRunItemFinder = { q, bmp -> vm.runItemFinder(q, bmp) },
                                onOpenNearby = { vm.setCustomerTab(CustomerTab.NEARBY) }
                            )
                        }
                    }
                } else {
                    Crossfade(targetState = ownerTab, label = "owner_tab") { tab ->
                        when (tab) {
                            OwnerTab.HOME -> OwnerHomeScreen(
                                profile = profile,
                                products = products,
                                bills = bills,
                                udhaarList = udhaarList,
                                adConfig = adConfig,
                                onNavigateTab = { vm.setOwnerTab(it) }
                            )
                            OwnerTab.BILLING -> OwnerBillingScreen(
                                profile = profile,
                                products = products,
                                cart = cart,
                                recentBills = bills,
                                lastSavedBill = lastSavedBill,
                                onAddQuickPrice = { label, price, qty -> vm.addQuickPriceItem(label, price, qty) },
                                onAddProductToCart = { vm.addProductToCart(it) },
                                onUpdateCartQty = { idx, d -> vm.updateCartItemQty(idx, d) },
                                onClearCart = { vm.clearCart() },
                                onGenerateBill = { cName, cPhone, disc, method ->
                                    vm.generateAndSaveBill(cName, cPhone, disc, method)
                                },
                                onDismissSavedBill = { vm.clearLastSavedBill() }
                            )
                            OwnerTab.INVENTORY -> OwnerInventoryScreen(
                                products = products,
                                profile = profile,
                                adConfig = adConfig,
                                onSaveProduct = { vm.saveProduct(it) },
                                onDeleteProduct = { vm.deleteProduct(it) }
                            )
                            OwnerTab.KHATA -> OwnerKhataScreen(
                                entries = udhaarList,
                                profile = profile,
                                reminderState = udhaarReminderState,
                                onSaveEntry = { vm.saveUdhaar(it) },
                                onToggleSettled = { vm.toggleUdhaarSettled(it) },
                                onDeleteEntry = { vm.deleteUdhaar(it) },
                                onDraftReminder = { vm.runUdhaarReminder(it) },
                                onClearReminder = { vm.clearUdhaarReminder() }
                            )
                            OwnerTab.AI_TOOLS -> OwnerAiToolsScreen(
                                profile = profile,
                                adConfig = adConfig,
                                parchiState = parchiAiState,
                                profitState = profitAiState,
                                restockState = restockAiState,
                                onScanParchi = { text, bmp -> vm.runParchiScan(text, bmp) },
                                onLoadItemsIntoBilling = { vm.loadParchiItemsIntoCart(it) },
                                onRunProfitReport = { vm.runProfitReport() },
                                onRunRestockPlan = { vm.runRestockPredictor() }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAccountSheet) {
        AccountSyncSheet(
            userEmail = userEmail,
            userName = userName,
            onDismiss = { showAccountSheet = false }
        )
    }

    if (showSettingsSheet) {
        SettingsAndAdConfigSheet(
            profile = profile,
            adConfig = adConfig,
            onSaveProfile = { name, wa, cur -> vm.saveProfile(name, wa, cur) },
            onSaveAdConfig = { vm.saveAdConfig(it) },
            onDismiss = { showSettingsSheet = false }
        )
    }

    if (showInterstitial && lastSavedBill == null) {
        PostBillInterstitialDialog(
            adConfig = adConfig,
            onDismiss = { vm.dismissInterstitial() }
        )
    }
}

