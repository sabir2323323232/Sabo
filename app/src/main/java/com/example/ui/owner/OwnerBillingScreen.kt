package com.example.ui.owner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.core.buildBillShareText
import com.example.core.formatDateTime
import com.example.core.formatMoney
import com.example.core.printBillHtml
import com.example.core.shareToWhatsApp
import com.example.data.BillLineItem
import com.example.data.BillModel
import com.example.data.PaymentMethod
import com.example.data.ProductModel
import com.example.data.UserProfileModel
import com.example.ui.theme.MonoFontFamily

@Composable
fun OwnerBillingScreen(
    profile: UserProfileModel,
    products: List<ProductModel>,
    cart: List<BillLineItem>,
    recentBills: List<BillModel>,
    lastSavedBill: BillModel?,
    onAddQuickPrice: (String, Double, Int) -> Unit,
    onAddProductToCart: (ProductModel) -> Unit,
    onUpdateCartQty: (Int, Int) -> Unit,
    onClearCart: () -> Unit,
    onGenerateBill: (String, String, Double, PaymentMethod) -> Unit,
    onDismissSavedBill: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var quickLabel by remember { mutableStateOf("") }
    var quickPrice by remember { mutableStateOf("") }
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var discountInput by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }

    val subtotal = remember(cart) { cart.sumOf { it.lineTotal } }
    val discount = (discountInput.toDoubleOrNull() ?: 0.0).coerceIn(0.0, subtotal)
    val grandTotal = (subtotal - discount).coerceAtLeast(0.0)

    val addQuickEntry = {
        val priceVal = quickPrice.toDoubleOrNull() ?: 0.0
        if (priceVal > 0.0) {
            onAddQuickPrice(quickLabel, priceVal, 1)
            quickPrice = ""
            quickLabel = ""
        }
    }

    val submitBill = {
        onGenerateBill(customerName, customerPhone, discount, paymentMethod)
        customerName = ""
        customerPhone = ""
        discountInput = ""
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWidePos = maxWidth >= 800.dp

        if (isWidePos) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Left Pane: Fast Price Entry, Cart & Checkout
                LazyColumn(
                    modifier = Modifier.weight(1.15f),
                    contentPadding = PaddingValues(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item { BillingHeader() }
                    item {
                        QuickPriceEntryCard(
                            profile = profile,
                            products = products,
                            quickPrice = quickPrice,
                            quickLabel = quickLabel,
                            onQuickPriceChange = { quickPrice = it },
                            onQuickLabelChange = { quickLabel = it },
                            onAddQuickEntry = addQuickEntry,
                            onAddProductToCart = onAddProductToCart
                        )
                    }
                    if (cart.isNotEmpty()) {
                        item { CartHeaderRow(count = cart.size, onClearCart = onClearCart) }
                        itemsIndexed(cart) { idx, line ->
                            CartLineItemCard(
                                line = line,
                                currencySymbol = profile.currencySymbol,
                                onDecrease = { onUpdateCartQty(idx, -1) },
                                onIncrease = { onUpdateCartQty(idx, 1) }
                            )
                        }
                        item {
                            CheckoutSummaryCard(
                                currencySymbol = profile.currencySymbol,
                                customerName = customerName,
                                customerPhone = customerPhone,
                                discountInput = discountInput,
                                grandTotal = grandTotal,
                                paymentMethod = paymentMethod,
                                onCustomerNameChange = { customerName = it },
                                onCustomerPhoneChange = { customerPhone = it },
                                onDiscountChange = { discountInput = it },
                                onPaymentMethodChange = { paymentMethod = it },
                                onSubmitBill = submitBill
                            )
                        }
                    }
                }

                // Right Pane: Recent Bills History
                LazyColumn(
                    modifier = Modifier.weight(0.85f),
                    contentPadding = PaddingValues(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Recent Bills", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Direct WhatsApp share ya instant PDF print.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (recentBills.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.ReceiptLong,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Text(
                                        "Abhi koi bill save nahi hua",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        "Left panel se price add kar ke pehla bill banayein.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        itemsIndexed(recentBills.take(20), key = { _, b -> b.id }) { _, bill ->
                            RecentBillCard(bill = bill, currencySymbol = profile.currencySymbol)
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // NOTE: Intentionally ZERO ads inside this billing screen for safe, fast checkout!
                item { BillingHeader() }
                item {
                    QuickPriceEntryCard(
                        profile = profile,
                        products = products,
                        quickPrice = quickPrice,
                        quickLabel = quickLabel,
                        onQuickPriceChange = { quickPrice = it },
                        onQuickLabelChange = { quickLabel = it },
                        onAddQuickEntry = addQuickEntry,
                        onAddProductToCart = onAddProductToCart
                    )
                }
                if (cart.isNotEmpty()) {
                    item { CartHeaderRow(count = cart.size, onClearCart = onClearCart) }
                    itemsIndexed(cart) { idx, line ->
                        CartLineItemCard(
                            line = line,
                            currencySymbol = profile.currencySymbol,
                            onDecrease = { onUpdateCartQty(idx, -1) },
                            onIncrease = { onUpdateCartQty(idx, 1) }
                        )
                    }
                    item {
                        CheckoutSummaryCard(
                            currencySymbol = profile.currencySymbol,
                            customerName = customerName,
                            customerPhone = customerPhone,
                            discountInput = discountInput,
                            grandTotal = grandTotal,
                            paymentMethod = paymentMethod,
                            onCustomerNameChange = { customerName = it },
                            onCustomerPhoneChange = { customerPhone = it },
                            onDiscountChange = { discountInput = it },
                            onPaymentMethodChange = { paymentMethod = it },
                            onSubmitBill = submitBill
                        )
                    }
                }
                if (recentBills.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(4.dp))
                        Text("Recent Bills", style = MaterialTheme.typography.titleMedium)
                    }
                    itemsIndexed(recentBills.take(15), key = { _, b -> b.id }) { _, bill ->
                        RecentBillCard(bill = bill, currencySymbol = profile.currencySymbol)
                    }
                }
            }
        }
    }

    if (lastSavedBill != null) {
        AlertDialog(
            onDismissRequest = onDismissSavedBill,
            title = { Text("Bill ${lastSavedBill.billNumber} Saved!") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        lastSavedBill.shopName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (lastSavedBill.shopWhatsapp.isNotBlank()) {
                        Text("WhatsApp: ${lastSavedBill.shopWhatsapp}", style = MaterialTheme.typography.bodySmall)
                    }
                    HorizontalDivider()
                    Text(lastSavedBill.itemsSummary, style = MaterialTheme.typography.bodySmall, fontFamily = MonoFontFamily)
                    HorizontalDivider()
                    Text(
                        "Total: ${formatMoney(lastSavedBill.total, profile.currencySymbol)} (${lastSavedBill.paymentMethod.name})",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        shareToWhatsApp(
                            context,
                            lastSavedBill.customerPhone,
                            buildBillShareText(lastSavedBill, profile.currencySymbol)
                        )
                    }
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("WhatsApp")
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { printBillHtml(context, lastSavedBill, profile.currencySymbol) }) {
                        Text("Print")
                    }
                    TextButton(onClick = onDismissSavedBill) {
                        Text("Done")
                    }
                }
            }
        )
    }
}

@Composable
private fun BillingHeader() {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("Instant Auto-Billing Calculator", style = MaterialTheme.typography.titleLarge)
        Text(
            "Sirf price dale ya product tap karein — total, bill, WhatsApp & print ready.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun QuickPriceEntryCard(
    profile: UserProfileModel,
    products: List<ProductModel>,
    quickPrice: String,
    quickLabel: String,
    onQuickPriceChange: (String) -> Unit,
    onQuickLabelChange: (String) -> Unit,
    onAddQuickEntry: () -> Unit,
    onAddProductToCart: (ProductModel) -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Quick Price Entry", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = quickPrice,
                    onValueChange = onQuickPriceChange,
                    label = { Text("Price (${profile.currencySymbol})") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("billing_quick_price_input")
                )
                OutlinedTextField(
                    value = quickLabel,
                    onValueChange = onQuickLabelChange,
                    label = { Text("Item (optional)") },
                    singleLine = true,
                    modifier = Modifier.weight(1.2f)
                )
                Button(
                    onClick = onAddQuickEntry,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(54.dp).testTag("billing_add_price_button")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add price")
                }
            }

            if (products.isNotEmpty()) {
                Text(
                    "Or tap inventory product:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    products.take(15).forEach { prod ->
                        FilterChip(
                            selected = false,
                            onClick = { onAddProductToCart(prod) },
                            label = {
                                Text("${prod.name} • ${formatMoney(prod.discountedPrice, profile.currencySymbol)}")
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CartHeaderRow(count: Int, onClearCart: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Current Bill Items ($count)", style = MaterialTheme.typography.titleMedium)
        TextButton(onClick = onClearCart) { Text("Clear") }
    }
}

@Composable
private fun CartLineItemCard(
    line: BillLineItem,
    currencySymbol: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(line.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "${formatMoney(line.unitPrice, currencySymbol)} each",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = MonoFontFamily,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDecrease) {
                Icon(Icons.Outlined.Remove, contentDescription = "Decrease quantity")
            }
            Text(
                "${line.quantity}",
                style = MaterialTheme.typography.titleMedium,
                fontFamily = MonoFontFamily,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            IconButton(onClick = onIncrease) {
                Icon(Icons.Outlined.Add, contentDescription = "Increase quantity")
            }
            Text(
                formatMoney(line.lineTotal, currencySymbol),
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun CheckoutSummaryCard(
    currencySymbol: String,
    customerName: String,
    customerPhone: String,
    discountInput: String,
    grandTotal: Double,
    paymentMethod: PaymentMethod,
    onCustomerNameChange: (String) -> Unit,
    onCustomerPhoneChange: (String) -> Unit,
    onDiscountChange: (String) -> Unit,
    onPaymentMethodChange: (PaymentMethod) -> Unit,
    onSubmitBill: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = customerName,
                    onValueChange = onCustomerNameChange,
                    label = { Text("Customer Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = onCustomerPhoneChange,
                    label = { Text("WhatsApp #") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = discountInput,
                    onValueChange = onDiscountChange,
                    label = { Text("Discount ($currencySymbol)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(1f)) {
                    Text("Grand Total", style = MaterialTheme.typography.labelSmall)
                    Text(
                        formatMoney(grandTotal, currencySymbol),
                        style = MaterialTheme.typography.headlineMedium,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PaymentMethod.entries.forEach { method ->
                    FilterChip(
                        selected = paymentMethod == method,
                        onClick = { onPaymentMethodChange(method) },
                        label = { Text(method.name) }
                    )
                }
            }
            Button(
                onClick = onSubmitBill,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("generate_bill_button")
            ) {
                Icon(Icons.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Generate & Save Bill")
            }
        }
    }
}

@Composable
private fun RecentBillCard(
    bill: BillModel,
    currencySymbol: String
) {
    val context = LocalContext.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("${bill.billNumber} • ${bill.customerName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "${formatDateTime(bill.createdEpochMs)} • ${bill.paymentMethod.name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    formatMoney(bill.total, currencySymbol),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        shareToWhatsApp(
                            context,
                            bill.customerPhone,
                            buildBillShareText(bill, currencySymbol)
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("WhatsApp")
                }
                OutlinedButton(
                    onClick = { printBillHtml(context, bill, currencySymbol) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Print / PDF")
                }
            }
        }
    }
}

