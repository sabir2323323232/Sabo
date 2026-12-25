package com.example.ui.owner

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.formatDate
import com.example.core.formatMoney
import com.example.core.sendExpiryNotification
import com.example.data.AdConfig
import com.example.data.ProductModel
import com.example.data.UserProfileModel
import com.example.ui.components.AdBannerSlot
import com.example.ui.theme.MonoFontFamily

@Composable
fun OwnerInventoryScreen(
    products: List<ProductModel>,
    profile: UserProfileModel,
    adConfig: AdConfig,
    onSaveProduct: (ProductModel) -> Unit,
    onDeleteProduct: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var editingProduct by remember { mutableStateOf<ProductModel?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val expiringList = remember(products) { products.filter { it.isExpired || it.isExpiringSoon } }

    val notifyLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && expiringList.isNotEmpty()) {
            sendExpiryNotification(
                context,
                "Expiry Alert (${expiringList.size} items)",
                expiringList.take(5).joinToString(", ") { it.name }
            )
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Products & Expiry Alerts", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${products.size} products • ${expiringList.size} expiring soon",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (expiringList.isNotEmpty()) {
                    IconButton(onClick = {
                        val canNotify = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                        if (canNotify) {
                            sendExpiryNotification(
                                context,
                                "Expiry Alert (${expiringList.size} items)",
                                expiringList.take(5).joinToString(", ") { it.name }
                            )
                        } else {
                            notifyLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }) {
                        Icon(
                            Icons.Outlined.NotificationsActive,
                            contentDescription = "Send expiry notification",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
                Button(
                    onClick = {
                        editingProduct = null
                        showAddDialog = true
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("add_product_button")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }

        if (products.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Outlined.Inventory2,
                            contentDescription = null,
                            modifier = Modifier.size(42.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("No products added yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Add your items, prices, stock qty, and expiry dates to get alerts & instant billing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(products, key = { it.id }) { prod ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.Top) {
                            Column(Modifier.weight(1f)) {
                                Text(prod.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "${prod.category} • Stock: ${prod.quantity} • Sold: ${prod.soldCount}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (prod.isExpired) {
                                        StatusBadge("EXPIRED", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
                                    } else if (prod.isExpiringSoon) {
                                        StatusBadge("Exp in ${prod.daysToExpiry}d", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                                    }
                                    if (prod.isLowStock) {
                                        StatusBadge("LOW STOCK", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
                                    }
                                    if (prod.flashDeal || prod.discountPercent > 0) {
                                        StatusBadge("DEAL -${prod.discountPercent}%", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                                    }
                                }
                                if (prod.expiryEpochMs > 0L) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "Expiry: ${formatDate(prod.expiryEpochMs)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    formatMoney(prod.sellPrice, profile.currencySymbol),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "Cost ${formatMoney(prod.costPrice, profile.currencySymbol)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = MonoFontFamily,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row {
                                    IconButton(onClick = {
                                        editingProduct = prod
                                        showAddDialog = true
                                    }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "Edit product")
                                    }
                                    IconButton(onClick = { onDeleteProduct(prod.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete product", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            AdBannerSlot(
                adConfig = adConfig,
                placementLabel = "Ad Space • Inventory List Bottom Banner"
            )
        }
    }

    if (showAddDialog) {
        ProductEditorDialog(
            initial = editingProduct,
            onDismiss = { showAddDialog = false },
            onSave = {
                onSaveProduct(it)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun StatusBadge(text: String, bg: androidx.compose.ui.graphics.Color, fg: androidx.compose.ui.graphics.Color) {
    Surface(shape = RoundedCornerShape(6.dp), color = bg) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductEditorDialog(
    initial: ProductModel?,
    onDismiss: () -> Unit,
    onSave: (ProductModel) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "Grocery") }
    var cost by remember { mutableStateOf(initial?.costPrice?.takeIf { it > 0 }?.toString() ?: "") }
    var sell by remember { mutableStateOf(initial?.sellPrice?.takeIf { it > 0 }?.toString() ?: "") }
    var qty by remember { mutableStateOf((initial?.quantity ?: 10).toString()) }
    var lowLimit by remember { mutableStateOf((initial?.lowStockLimit ?: 5).toString()) }
    var discount by remember { mutableStateOf((initial?.discountPercent ?: 0).toString()) }
    var flashDeal by remember { mutableStateOf(initial?.flashDeal ?: false) }
    var expiryMs by remember { mutableStateOf(initial?.expiryEpochMs ?: 0L) }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Product" else "Edit Product") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Product Name") }, singleLine = true)
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = cost, onValueChange = { cost = it }, label = { Text("Cost Price") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = sell, onValueChange = { sell = it }, label = { Text("Sell Price") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("Stock Qty") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = lowLimit, onValueChange = { lowLimit = it }, label = { Text("Alert Qty") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (expiryMs > 0L) "Expiry: ${formatDate(expiryMs)}" else "Set Expiry Date (optional)")
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Publish as Customer Flash Deal", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = flashDeal, onCheckedChange = { flashDeal = it })
                }
                if (flashDeal) {
                    OutlinedTextField(value = discount, onValueChange = { discount = it }, label = { Text("Discount % (e.g. 25)") }, singleLine = true)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            ProductModel(
                                id = initial?.id ?: "",
                                name = name.trim(),
                                category = category.trim().ifBlank { "Grocery" },
                                costPrice = cost.toDoubleOrNull() ?: 0.0,
                                sellPrice = sell.toDoubleOrNull() ?: 0.0,
                                quantity = qty.toIntOrNull() ?: 0,
                                lowStockLimit = lowLimit.toIntOrNull() ?: 5,
                                expiryEpochMs = expiryMs,
                                discountPercent = (discount.toIntOrNull() ?: 0).coerceIn(0, 90),
                                flashDeal = flashDeal,
                                soldCount = initial?.soldCount ?: 0
                            )
                        )
                    }
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )

    if (showDatePicker) {
        val state = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    expiryMs = state.selectedDateMillis ?: 0L
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = state) }
    }
}
