package com.example.ui

import android.annotation.SuppressLint
import android.app.Application
import android.graphics.Bitmap
import android.location.Location
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdConfig
import com.example.data.AppMode
import com.example.data.BillLineItem
import com.example.data.BillModel
import com.example.data.CustomerTab
import com.example.data.NearbyPlace
import com.example.data.OwnerTab
import com.example.data.ParsedParchiItem
import com.example.data.PaymentMethod
import com.example.data.PlaceCategory
import com.example.data.ProductModel
import com.example.data.ReceiptModel
import com.example.data.SaboRepository
import com.example.data.ShoppingItemModel
import com.example.data.UdhaarModel
import com.example.data.UserProfileModel
import com.example.data.remote.AiRepository
import com.example.data.remote.NearbyPlacesService
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.UUID

sealed interface AiResultState<out T> {
    data object Idle : AiResultState<Nothing>
    data object Loading : AiResultState<Nothing>
    data class Success<T>(val data: T) : AiResultState<T>
    data class Error(val message: String) : AiResultState<Nothing>
}

@OptIn(ExperimentalCoroutinesApi::class)
class SaboViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    private val repo = SaboRepository(application)
    private val aiRepo = AiRepository()
    private val placesService = NearbyPlacesService()
    private val auth = Firebase.auth

    private val _currentUserId = MutableStateFlow(auth.currentUser?.uid)
    val currentUserId: StateFlow<String?> = _currentUserId.asStateFlow()

    private val _currentUserEmail = MutableStateFlow(auth.currentUser?.email)
    val currentUserEmail: StateFlow<String?> = _currentUserEmail.asStateFlow()

    private val _currentUserName = MutableStateFlow(auth.currentUser?.displayName)
    val currentUserName: StateFlow<String?> = _currentUserName.asStateFlow()

    private val authListener = FirebaseAuth.AuthStateListener { fbAuth ->
        _currentUserId.value = fbAuth.currentUser?.uid
        _currentUserEmail.value = fbAuth.currentUser?.email
        _currentUserName.value = fbAuth.currentUser?.displayName
    }

    init {
        auth.addAuthStateListener(authListener)
    }

    override fun onCleared() {
        auth.removeAuthStateListener(authListener)
        super.onCleared()
    }

    val appMode: StateFlow<AppMode> = repo.prefs.appModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppMode.CUSTOMER)

    val adConfig: StateFlow<AdConfig> = repo.prefs.adConfigFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AdConfig())

    val profile: StateFlow<UserProfileModel> = _currentUserId
        .flatMapLatest { uid -> repo.observeProfile(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserProfileModel())

    val products: StateFlow<List<ProductModel>> = _currentUserId
        .flatMapLatest { uid -> repo.observeProducts(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val bills: StateFlow<List<BillModel>> = _currentUserId
        .flatMapLatest { uid -> repo.observeBills(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val udhaarList: StateFlow<List<UdhaarModel>> = _currentUserId
        .flatMapLatest { uid -> repo.observeUdhaar(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val receipts: StateFlow<List<ReceiptModel>> = _currentUserId
        .flatMapLatest { uid -> repo.observeReceipts(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val shoppingItems: StateFlow<List<ShoppingItemModel>> = _currentUserId
        .flatMapLatest { uid -> repo.observeShoppingItems(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _customerTab = MutableStateFlow(CustomerTab.HOME)
    val customerTab: StateFlow<CustomerTab> = _customerTab.asStateFlow()

    private val _ownerTab = MutableStateFlow(OwnerTab.HOME)
    val ownerTab: StateFlow<OwnerTab> = _ownerTab.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    // Billing cart state
    private val _cart = MutableStateFlow<List<BillLineItem>>(emptyList())
    val cart: StateFlow<List<BillLineItem>> = _cart.asStateFlow()

    private val _lastSavedBill = MutableStateFlow<BillModel?>(null)
    val lastSavedBill: StateFlow<BillModel?> = _lastSavedBill.asStateFlow()

    private val _showInterstitialAd = MutableStateFlow(false)
    val showInterstitialAd: StateFlow<Boolean> = _showInterstitialAd.asStateFlow()

    // Nearby real GPS places
    private val _nearbyPlaces = MutableStateFlow<List<NearbyPlace>>(emptyList())
    val nearbyPlaces: StateFlow<List<NearbyPlace>> = _nearbyPlaces.asStateFlow()

    private val _nearbyCategory = MutableStateFlow(PlaceCategory.ALL)
    val nearbyCategory: StateFlow<PlaceCategory> = _nearbyCategory.asStateFlow()

    private val _nearbyLoading = MutableStateFlow(false)
    val nearbyLoading: StateFlow<Boolean> = _nearbyLoading.asStateFlow()

    private val _nearbyError = MutableStateFlow<String?>(null)
    val nearbyError: StateFlow<String?> = _nearbyError.asStateFlow()

    private val _lastLocation = MutableStateFlow<Pair<Double, Double>?>(null)
    val lastLocation: StateFlow<Pair<Double, Double>?> = _lastLocation.asStateFlow()

    // AI States
    private val _parchiAiState = MutableStateFlow<AiResultState<List<ParsedParchiItem>>>(AiResultState.Idle)
    val parchiAiState: StateFlow<AiResultState<List<ParsedParchiItem>>> = _parchiAiState.asStateFlow()

    private val _profitAiState = MutableStateFlow<AiResultState<String>>(AiResultState.Idle)
    val profitAiState: StateFlow<AiResultState<String>> = _profitAiState.asStateFlow()

    private val _restockAiState = MutableStateFlow<AiResultState<String>>(AiResultState.Idle)
    val restockAiState: StateFlow<AiResultState<String>> = _restockAiState.asStateFlow()

    private val _udhaarReminderState = MutableStateFlow<AiResultState<Pair<UdhaarModel, String>>>(AiResultState.Idle)
    val udhaarReminderState: StateFlow<AiResultState<Pair<UdhaarModel, String>>> = _udhaarReminderState.asStateFlow()

    private val _shoppingAiState = MutableStateFlow<AiResultState<String>>(AiResultState.Idle)
    val shoppingAiState: StateFlow<AiResultState<String>> = _shoppingAiState.asStateFlow()

    private val _itemFinderAiState = MutableStateFlow<AiResultState<String>>(AiResultState.Idle)
    val itemFinderAiState: StateFlow<AiResultState<String>> = _itemFinderAiState.asStateFlow()

    fun setAppMode(mode: AppMode) {
        viewModelScope.launch { repo.prefs.setAppMode(mode) }
    }

    fun setCustomerTab(tab: CustomerTab) {
        _customerTab.value = tab
    }

    fun setOwnerTab(tab: OwnerTab) {
        _ownerTab.value = tab
    }

    fun setNearbyCategory(category: PlaceCategory) {
        _nearbyCategory.value = category
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun dismissInterstitial() {
        _showInterstitialAd.value = false
    }

    fun clearLastSavedBill() {
        _lastSavedBill.value = null
    }

    fun clearUdhaarReminder() {
        _udhaarReminderState.value = AiResultState.Idle
    }

    fun saveProfile(shopName: String, shopWhatsapp: String, currency: String) {
        viewModelScope.launch {
            val updated = profile.value.copy(
                shopName = shopName.trim().ifBlank { "My Shop" },
                shopWhatsapp = shopWhatsapp.trim(),
                currencySymbol = currency.trim().ifBlank { "Rs" }
            )
            val res = repo.saveProfile(updated, _currentUserId.value)
            _statusMessage.value = if (res.isSuccess) "Shop profile saved!" else res.exceptionOrNull()?.localizedMessage ?: "Failed to save profile"
        }
    }

    fun saveAdConfig(config: AdConfig) {
        viewModelScope.launch {
            repo.prefs.saveAdConfig(config)
            _statusMessage.value = "Ad configuration updated!"
        }
    }

    fun claimDailyCheckIn() {
        val today = System.currentTimeMillis() / 86_400_000L
        val cur = profile.value
        if (cur.lastCheckInDay >= today) {
            _statusMessage.value = "Already claimed today! Come back tomorrow."
            return
        }
        val newStreak = if (cur.lastCheckInDay == today - 1L) cur.streakDays + 1 else 1
        val bonus = 10 + (newStreak.coerceAtMost(7) * 2)
        viewModelScope.launch {
            val res = repo.saveProfile(
                cur.copy(
                    loyaltyPoints = cur.loyaltyPoints + bonus,
                    streakDays = newStreak,
                    lastCheckInDay = today
                ),
                _currentUserId.value
            )
            _statusMessage.value = if (res.isSuccess) "+$bonus Loyalty Points! Streak: $newStreak days" else "Could not update points"
        }
    }

    // --- Inventory CRUD ---
    fun saveProduct(product: ProductModel) {
        if (product.name.isBlank()) {
            _statusMessage.value = "Please enter product name."
            return
        }
        viewModelScope.launch {
            val res = repo.saveProduct(product, _currentUserId.value)
            _statusMessage.value = if (res.isSuccess) "Product saved!" else res.exceptionOrNull()?.localizedMessage ?: "Failed to save product"
        }
    }

    fun deleteProduct(productId: String) {
        viewModelScope.launch {
            val res = repo.deleteProduct(productId, _currentUserId.value)
            if (res.isFailure) _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Delete failed"
        }
    }

    // --- Billing / Cart ---
    fun addQuickPriceItem(label: String, price: Double, qty: Int = 1) {
        if (price <= 0.0) return
        val name = label.trim().ifBlank { "Item #${_cart.value.size + 1}" }
        _cart.value = _cart.value + BillLineItem(
            productId = "",
            name = name,
            quantity = qty.coerceAtLeast(1),
            unitPrice = price
        )
    }

    fun addProductToCart(product: ProductModel) {
        val existingIndex = _cart.value.indexOfFirst { it.productId == product.id && product.id.isNotBlank() }
        if (existingIndex >= 0) {
            val list = _cart.value.toMutableList()
            val current = list[existingIndex]
            list[existingIndex] = current.copy(quantity = current.quantity + 1)
            _cart.value = list
        } else {
            _cart.value = _cart.value + BillLineItem(
                productId = product.id,
                name = product.name,
                quantity = 1,
                unitPrice = product.discountedPrice,
                costPrice = product.costPrice
            )
        }
    }

    fun updateCartItemQty(index: Int, delta: Int) {
        val list = _cart.value.toMutableList()
        if (index !in list.indices) return
        val updatedQty = list[index].quantity + delta
        if (updatedQty <= 0) list.removeAt(index) else list[index] = list[index].copy(quantity = updatedQty)
        _cart.value = list
    }

    fun clearCart() {
        _cart.value = emptyList()
    }

    fun generateAndSaveBill(
        customerName: String,
        customerPhone: String,
        discountAmount: Double,
        paymentMethod: PaymentMethod
    ) {
        val lines = _cart.value
        if (lines.isEmpty()) {
            _statusMessage.value = "Add at least one item or price first."
            return
        }
        viewModelScope.launch {
            val num = repo.prefs.incrementBillCounter()
            val curProfile = profile.value
            val subtotal = lines.sumOf { it.lineTotal }
            val safeDiscount = discountAmount.coerceIn(0.0, subtotal)
            val total = (subtotal - safeDiscount).coerceAtLeast(0.0)
            val profit = (lines.sumOf { it.lineProfit } - safeDiscount)
            val summary = lines.joinToString("\n") {
                "${it.quantity}x ${it.name} @ ${curProfile.currencySymbol} ${it.unitPrice.toInt()} = ${curProfile.currencySymbol} ${it.lineTotal.toInt()}"
            }
            val bill = BillModel(
                id = UUID.randomUUID().toString().replace("-", ""),
                billNumber = "SH-$num",
                shopName = curProfile.shopName.ifBlank { "My Shop" },
                shopWhatsapp = curProfile.shopWhatsapp,
                customerName = customerName.trim().ifBlank { "Walk-in Customer" },
                customerPhone = customerPhone.trim(),
                itemsSummary = summary,
                subtotal = subtotal,
                discount = safeDiscount,
                total = total,
                estimatedProfit = profit,
                paymentMethod = paymentMethod,
                createdEpochMs = System.currentTimeMillis()
            )
            val res = repo.saveBill(bill, _currentUserId.value)
            if (res.isSuccess) {
                val saved = res.getOrNull() ?: bill
                // Decrement stock and increment soldCount for linked inventory products
                val currentProducts = products.value
                lines.forEach { line ->
                    if (line.productId.isNotBlank()) {
                        val prod = currentProducts.find { it.id == line.productId }
                        if (prod != null) {
                            repo.saveProduct(
                                prod.copy(
                                    quantity = (prod.quantity - line.quantity).coerceAtLeast(0),
                                    soldCount = prod.soldCount + line.quantity
                                ),
                                _currentUserId.value
                            )
                        }
                    }
                }
                // Auto-create Udhaar entry when payment is UDHAAR
                if (paymentMethod == PaymentMethod.UDHAAR && total > 0) {
                    repo.saveUdhaar(
                        UdhaarModel(
                            customerName = bill.customerName,
                            phone = bill.customerPhone,
                            amountDue = total,
                            note = "Bill ${bill.billNumber}",
                            dueDateEpochMs = System.currentTimeMillis() + 7L * 86_400_000L,
                            settled = false
                        ),
                        _currentUserId.value
                    )
                }
                // Mirror into customer receipt vault for instant synergy
                repo.saveReceipt(
                    ReceiptModel(
                        title = "Bill ${bill.billNumber}",
                        shopName = bill.shopName,
                        amount = bill.total,
                        category = "Shopping",
                        warrantyExpiryEpochMs = 0L,
                        notes = bill.itemsSummary.take(240),
                        createdEpochMs = bill.createdEpochMs
                    ),
                    _currentUserId.value
                )
                _lastSavedBill.value = saved
                _cart.value = emptyList()
                // Safe frequency-capped interstitial after every 3rd bill
                if (adConfig.value.adsEnabled && num % 3 == 0) {
                    _showInterstitialAd.value = true
                }
            } else {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to save bill"
            }
        }
    }

    fun deleteBill(billId: String) {
        viewModelScope.launch { repo.deleteBill(billId, _currentUserId.value) }
    }

    // --- Udhaar CRUD ---
    fun saveUdhaar(entry: UdhaarModel) {
        if (entry.customerName.isBlank()) {
            _statusMessage.value = "Please enter customer name."
            return
        }
        viewModelScope.launch {
            val res = repo.saveUdhaar(entry, _currentUserId.value)
            _statusMessage.value = if (res.isSuccess) "Khata entry saved!" else res.exceptionOrNull()?.localizedMessage ?: "Save failed"
        }
    }

    fun toggleUdhaarSettled(entry: UdhaarModel) {
        viewModelScope.launch {
            repo.saveUdhaar(
                entry.copy(settled = !entry.settled),
                _currentUserId.value
            )
        }
    }

    fun deleteUdhaar(entryId: String) {
        viewModelScope.launch { repo.deleteUdhaar(entryId, _currentUserId.value) }
    }

    // --- Receipt Vault CRUD ---
    fun saveReceipt(receipt: ReceiptModel) {
        if (receipt.title.isBlank()) {
            _statusMessage.value = "Please enter receipt title."
            return
        }
        viewModelScope.launch {
            val res = repo.saveReceipt(receipt, _currentUserId.value)
            _statusMessage.value = if (res.isSuccess) "Receipt saved to vault!" else res.exceptionOrNull()?.localizedMessage ?: "Save failed"
        }
    }

    fun deleteReceipt(receiptId: String) {
        viewModelScope.launch { repo.deleteReceipt(receiptId, _currentUserId.value) }
    }

    // --- Shopping List CRUD ---
    fun saveShoppingItem(item: ShoppingItemModel) {
        if (item.name.isBlank()) return
        viewModelScope.launch {
            repo.saveShoppingItem(item, _currentUserId.value)
        }
    }

    fun toggleShoppingItem(item: ShoppingItemModel) {
        viewModelScope.launch {
            repo.saveShoppingItem(item.copy(checked = !item.checked), _currentUserId.value)
        }
    }

    fun deleteShoppingItem(itemId: String) {
        viewModelScope.launch { repo.deleteShoppingItem(itemId, _currentUserId.value) }
    }

    // --- Real Nearby Shops & Hotels (GPS + Overpass API) ---
    @SuppressLint("MissingPermission")
    fun refreshNearbyPlaces() {
        viewModelScope.launch {
            _nearbyLoading.value = true
            _nearbyError.value = null
            try {
                val fused = LocationServices.getFusedLocationProviderClient(getApplication<Application>())
                val loc: Location? = try {
                    fused.lastLocation.await() ?: run {
                        val cts = CancellationTokenSource()
                        fused.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token).await()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }

                if (loc == null) {
                    _nearbyLoading.value = false
                    _nearbyError.value = "Location unavailable. Turn on GPS and tap Retry."
                    return@launch
                }

                _lastLocation.value = loc.latitude to loc.longitude
                val result = placesService.fetchNearbyPlaces(loc.latitude, loc.longitude)
                result.onSuccess { list ->
                    _nearbyPlaces.value = list
                    if (list.isEmpty()) {
                        _nearbyError.value = "No shops or hotels found within 2.5 km on OpenStreetMap."
                    }
                }.onFailure { err ->
                    _nearbyError.value = err.localizedMessage ?: "Failed to load nearby places. Check internet and retry."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _nearbyError.value = e.localizedMessage ?: "Location error occurred."
            } finally {
                _nearbyLoading.value = false
            }
        }
    }

    // --- AI Actions ---
    fun runParchiScan(noteText: String, bitmap: Bitmap?) {
        if (noteText.isBlank() && bitmap == null) {
            _statusMessage.value = "Add text or pick a parchi photo first."
            return
        }
        viewModelScope.launch {
            _parchiAiState.value = AiResultState.Loading
            val res = aiRepo.parseParchiToItems(noteText, bitmap)
            _parchiAiState.value = res.fold(
                onSuccess = { AiResultState.Success(it) },
                onFailure = { AiResultState.Error(it.localizedMessage ?: "Could not scan note.") }
            )
        }
    }

    fun loadParchiItemsIntoCart(items: List<ParsedParchiItem>) {
        val mapped = items.map {
            BillLineItem(
                productId = "",
                name = it.name,
                quantity = it.quantity.coerceAtLeast(1),
                unitPrice = it.unitPrice.coerceAtLeast(0.0)
            )
        }
        _cart.value = _cart.value + mapped
        _ownerTab.value = OwnerTab.BILLING
        _statusMessage.value = "${mapped.size} items added to Billing!"
    }

    fun runProfitReport() {
        viewModelScope.launch {
            _profitAiState.value = AiResultState.Loading
            val res = aiRepo.generateProfitSummary(
                shopName = profile.value.shopName,
                currency = profile.value.currencySymbol,
                bills = bills.value,
                products = products.value
            )
            _profitAiState.value = res.fold(
                onSuccess = { AiResultState.Success(it) },
                onFailure = { AiResultState.Error(it.localizedMessage ?: "Could not generate report.") }
            )
        }
    }

    fun runRestockPredictor() {
        viewModelScope.launch {
            _restockAiState.value = AiResultState.Loading
            val res = aiRepo.generateRestockPlan(profile.value.shopName, products.value)
            _restockAiState.value = res.fold(
                onSuccess = { AiResultState.Success(it) },
                onFailure = { AiResultState.Error(it.localizedMessage ?: "Could not generate restock plan.") }
            )
        }
    }

    fun runUdhaarReminder(entry: UdhaarModel) {
        viewModelScope.launch {
            _udhaarReminderState.value = AiResultState.Loading
            val res = aiRepo.draftUdhaarReminder(profile.value.shopName, profile.value.currencySymbol, entry)
            _udhaarReminderState.value = res.fold(
                onSuccess = { AiResultState.Success(entry to it) },
                onFailure = { AiResultState.Error(it.localizedMessage ?: "Could not draft reminder.") }
            )
        }
    }

    fun runShoppingAdvisor() {
        viewModelScope.launch {
            _shoppingAiState.value = AiResultState.Loading
            val deals = products.value.filter { it.flashDeal || it.isExpiringSoon || it.discountPercent > 0 }
            val res = aiRepo.compareShoppingList(profile.value.currencySymbol, shoppingItems.value, deals)
            _shoppingAiState.value = res.fold(
                onSuccess = { AiResultState.Success(it) },
                onFailure = { AiResultState.Error(it.localizedMessage ?: "Could not analyze list.") }
            )
        }
    }

    fun runItemFinder(query: String, bitmap: Bitmap?) {
        if (query.isBlank() && bitmap == null) {
            _statusMessage.value = "Type an item name or pick a photo."
            return
        }
        viewModelScope.launch {
            _itemFinderAiState.value = AiResultState.Loading
            val res = aiRepo.identifyItemAndShops(query, bitmap)
            _itemFinderAiState.value = res.fold(
                onSuccess = { AiResultState.Success(it) },
                onFailure = { AiResultState.Error(it.localizedMessage ?: "Could not identify item.") }
            )
        }
    }
}
