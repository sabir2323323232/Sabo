package com.example.ui.customer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Share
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.core.formatDate
import com.example.core.formatMoney
import com.example.core.shareToWhatsApp
import com.example.data.AdConfig
import com.example.data.ProductModel
import com.example.data.UserProfileModel
import com.example.ui.components.AdNativeCardSlot
import com.example.ui.theme.MonoFontFamily

@Composable
fun CustomerDealsScreen(
    products: List<ProductModel>,
    profile: UserProfileModel,
    adConfig: AdConfig,
    onSwitchToOwner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val deals = remember(products) {
        products.filter { it.flashDeal || it.isExpiringSoon || it.discountPercent > 0 }
            .sortedBy { it.daysToExpiry ?: Long.MAX_VALUE }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Flash Deals & Near-Expiry Discounts", style = MaterialTheme.typography.titleLarge)
            Text(
                "Save 20%–50% on fresh near-expiry products published from Shop Owner inventory.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (deals.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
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
                            Icons.Outlined.LocalOffer,
                            contentDescription = null,
                            modifier = Modifier.size(44.dp),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(Modifier.height(10.dp))
                        Text("No Active Flash Deals Yet", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Switch to Shop Owner mode and add a product expiring within 14 days (or set a discount %) to see it featured live here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(onClick = onSwitchToOwner, shape = RoundedCornerShape(12.dp)) {
                            Text("Open Shop Owner Inventory")
                        }
                    }
                }
            }
            item {
                AdNativeCardSlot(
                    adConfig = adConfig,
                    placementLabel = "Flash Deals Sponsor • Native Ad Slot"
                )
            }
        } else {
            itemsIndexed(deals, key = { _, p -> p.id }) { index, product ->
                val effectiveDiscount = if (product.discountPercent > 0) product.discountPercent else 25
                val dealPrice = product.sellPrice * (1.0 - effectiveDiscount / 100.0)
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "-$effectiveDiscount%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(product.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "${product.category} • Qty left: ${product.quantity}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (product.expiryEpochMs > 0L) {
                                    Text(
                                        text = if (product.isExpired) "EXPIRED ${formatDate(product.expiryEpochMs)}"
                                        else "Exp: ${formatDate(product.expiryEpochMs)} (${product.daysToExpiry}d left)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (product.isExpired) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    formatMoney(dealPrice, profile.currencySymbol),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    formatMoney(product.sellPrice, profile.currencySymbol),
                                    style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.LineThrough),
                                    fontFamily = MonoFontFamily,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                val msg = "Assalam-o-Alaikum! I saw *${product.name}* at *$effectiveDiscount% off* (${formatMoney(dealPrice, profile.currencySymbol)}) on Sabo Helper. Is it available at ${profile.shopName}?"
                                shareToWhatsApp(context, profile.shopWhatsapp, msg)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Claim / Ask on WhatsApp")
                        }
                    }
                }
                // Native Ad Card after every 4th deal
                if ((index + 1) % 4 == 0) {
                    Spacer(Modifier.height(12.dp))
                    AdNativeCardSlot(
                        adConfig = adConfig,
                        placementLabel = "Flash Deals Sponsor • Native Ad Slot"
                    )
                }
            }
        }
    }
}
