package com.example.ui.owner

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.core.formatMoney
import com.example.core.sendExpiryNotification
import com.example.data.AdConfig
import com.example.data.BillModel
import com.example.data.OwnerTab
import com.example.data.ProductModel
import com.example.data.UdhaarModel
import com.example.data.UserProfileModel
import com.example.ui.components.AdBannerSlot
import com.example.ui.theme.MonoFontFamily

@Composable
fun OwnerHomeScreen(
    profile: UserProfileModel,
    products: List<ProductModel>,
    bills: List<BillModel>,
    udhaarList: List<UdhaarModel>,
    adConfig: AdConfig,
    onNavigateTab: (OwnerTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val totalSales = remember(bills) { bills.sumOf { it.total } }
    val totalProfit = remember(bills) { bills.sumOf { it.estimatedProfit } }
    val pendingUdhaar = remember(udhaarList) { udhaarList.filter { !it.settled }.sumOf { it.amountDue } }
    val expiringProducts = remember(products) { products.filter { it.isExpired || it.isExpiringSoon } }
    val lowStockCount = remember(products) { products.count { it.isLowStock } }
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_owner_hero_1798170041870) else null

    val notifyPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && expiringProducts.isNotEmpty()) {
            val names = expiringProducts.take(4).joinToString(", ") { it.name }
            sendExpiryNotification(
                context,
                "${expiringProducts.size} Product(s) Expiring Soon!",
                "Check stock: $names"
            )
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = R.drawable.img_owner_hero_1798170041870,
                        contentDescription = "Shop owner counter with smart billing and analytics",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xEC0A2E24),
                                        Color(0xA60B6B53),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(18.dp)
                            .fillMaxWidth(0.7f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                "SHOP OWNER • DUKANDAR",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            profile.shopName.ifBlank { "My Smart Shop" },
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Instant billing, expiry alerts, digital khata & AI profit reports.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }

        // Expiry Alert Banner if any expiring/expired stock
        if (expiringProducts.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.WarningAmber,
                            contentDescription = "Expiry alert",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                "${expiringProducts.size} product(s) near expiry / expired",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                expiringProducts.take(2).joinToString(", ") { it.name },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        Button(
                            onClick = {
                                val canNotify = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                                if (canNotify) {
                                    val names = expiringProducts.take(4).joinToString(", ") { it.name }
                                    sendExpiryNotification(
                                        context,
                                        "${expiringProducts.size} Product(s) Expiring Soon!",
                                        "Check stock: $names"
                                    )
                                } else {
                                    notifyPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Alert")
                        }
                    }
                }
            }
        }

        // KPI Grid
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val wide = maxWidth >= 680.dp
                if (wide) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OwnerKpiCard(
                            label = "Total Sales",
                            value = formatMoney(totalSales, profile.currencySymbol),
                            sub = "${bills.size} bills",
                            modifier = Modifier.weight(1f)
                        )
                        OwnerKpiCard(
                            label = "Est. Profit",
                            value = formatMoney(totalProfit, profile.currencySymbol),
                            sub = "Munafa",
                            modifier = Modifier.weight(1f)
                        )
                        OwnerKpiCard(
                            label = "Pending Udhaar",
                            value = formatMoney(pendingUdhaar, profile.currencySymbol),
                            sub = "${udhaarList.count { !it.settled }} accounts",
                            modifier = Modifier.weight(1f).clickable { onNavigateTab(OwnerTab.KHATA) }
                        )
                        OwnerKpiCard(
                            label = "Low Stock",
                            value = "$lowStockCount items",
                            sub = "${products.size} total products",
                            modifier = Modifier.weight(1f).clickable { onNavigateTab(OwnerTab.INVENTORY) }
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OwnerKpiCard(
                                label = "Total Sales",
                                value = formatMoney(totalSales, profile.currencySymbol),
                                sub = "${bills.size} bills",
                                modifier = Modifier.weight(1f)
                            )
                            OwnerKpiCard(
                                label = "Est. Profit",
                                value = formatMoney(totalProfit, profile.currencySymbol),
                                sub = "Munafa",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OwnerKpiCard(
                                label = "Pending Udhaar",
                                value = formatMoney(pendingUdhaar, profile.currencySymbol),
                                sub = "${udhaarList.count { !it.settled }} accounts",
                                modifier = Modifier.weight(1f).clickable { onNavigateTab(OwnerTab.KHATA) }
                            )
                            OwnerKpiCard(
                                label = "Low Stock",
                                value = "$lowStockCount items",
                                sub = "${products.size} total products",
                                modifier = Modifier.weight(1f).clickable { onNavigateTab(OwnerTab.INVENTORY) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Text("Shop Owner Tools", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
        }

        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val wide = maxWidth >= 680.dp
                if (wide) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OwnerActionTile(
                            title = "Fast Billing",
                            subtitle = "Price-only calc, WhatsApp & print",
                            icon = Icons.Rounded.PointOfSale,
                            container = MaterialTheme.colorScheme.primaryContainer,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            onClick = { onNavigateTab(OwnerTab.BILLING) },
                            modifier = Modifier.weight(1f).testTag("owner_quick_billing")
                        )
                        OwnerActionTile(
                            title = "Inventory",
                            subtitle = "Stock list, expiry dates & alerts",
                            icon = Icons.Rounded.Inventory2,
                            container = MaterialTheme.colorScheme.secondaryContainer,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            onClick = { onNavigateTab(OwnerTab.INVENTORY) },
                            modifier = Modifier.weight(1f).testTag("owner_quick_inventory")
                        )
                        OwnerActionTile(
                            title = "Digital Udhaar",
                            subtitle = "Khata & AI WhatsApp reminders",
                            icon = Icons.Rounded.AccountBalanceWallet,
                            container = MaterialTheme.colorScheme.tertiaryContainer,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            onClick = { onNavigateTab(OwnerTab.KHATA) },
                            modifier = Modifier.weight(1f).testTag("owner_quick_khata")
                        )
                        OwnerActionTile(
                            title = "AI Owner Suite",
                            subtitle = "Parchi scan, profit & restock",
                            icon = Icons.Rounded.AutoAwesome,
                            container = MaterialTheme.colorScheme.surfaceVariant,
                            tint = MaterialTheme.colorScheme.primary,
                            onClick = { onNavigateTab(OwnerTab.AI_TOOLS) },
                            modifier = Modifier.weight(1f).testTag("owner_quick_ai")
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OwnerActionTile(
                                title = "Fast Billing",
                                subtitle = "Price-only calc, WhatsApp & print",
                                icon = Icons.Rounded.PointOfSale,
                                container = MaterialTheme.colorScheme.primaryContainer,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                onClick = { onNavigateTab(OwnerTab.BILLING) },
                                modifier = Modifier.weight(1f).testTag("owner_quick_billing")
                            )
                            OwnerActionTile(
                                title = "Inventory",
                                subtitle = "Stock list, expiry dates & alerts",
                                icon = Icons.Rounded.Inventory2,
                                container = MaterialTheme.colorScheme.secondaryContainer,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                onClick = { onNavigateTab(OwnerTab.INVENTORY) },
                                modifier = Modifier.weight(1f).testTag("owner_quick_inventory")
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OwnerActionTile(
                                title = "Digital Udhaar",
                                subtitle = "Khata & AI WhatsApp reminders",
                                icon = Icons.Rounded.AccountBalanceWallet,
                                container = MaterialTheme.colorScheme.tertiaryContainer,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                onClick = { onNavigateTab(OwnerTab.KHATA) },
                                modifier = Modifier.weight(1f).testTag("owner_quick_khata")
                            )
                            OwnerActionTile(
                                title = "AI Owner Suite",
                                subtitle = "Parchi scan, profit & restock",
                                icon = Icons.Rounded.AutoAwesome,
                                container = MaterialTheme.colorScheme.surfaceVariant,
                                tint = MaterialTheme.colorScheme.primary,
                                onClick = { onNavigateTab(OwnerTab.AI_TOOLS) },
                                modifier = Modifier.weight(1f).testTag("owner_quick_ai")
                            )
                        }
                    }
                }
            }
        }

        item {
            AdBannerSlot(
                adConfig = adConfig,
                placementLabel = "Ad Space • Owner Home Banner"
            )
        }
    }
}

@Composable
private fun OwnerKpiCard(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(
                value,
                style = MaterialTheme.typography.titleLarge,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold
            )
            Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun OwnerActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    container: Color,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(container),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                minLines = 2
            )
        }
    }
}
