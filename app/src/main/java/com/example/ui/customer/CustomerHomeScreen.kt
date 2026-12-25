package com.example.ui.customer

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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.formatMoney
import com.example.data.AdConfig
import com.example.data.CustomerTab
import com.example.data.ProductModel
import com.example.data.ReceiptModel
import com.example.data.ShoppingItemModel
import com.example.data.UserProfileModel
import com.example.ui.components.AdBannerSlot
import com.example.ui.theme.MonoFontFamily

@Composable
fun CustomerHomeScreen(
    profile: UserProfileModel,
    products: List<ProductModel>,
    receipts: List<ReceiptModel>,
    shoppingItems: List<ShoppingItemModel>,
    adConfig: AdConfig,
    onNavigateTab: (CustomerTab) -> Unit,
    onClaimDailyPoints: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dealsCount = products.count { it.flashDeal || it.isExpiringSoon || it.discountPercent > 0 }
    val pendingListTotal = shoppingItems.filter { !it.checked }.sumOf { it.estimatedPrice }
    val today = System.currentTimeMillis() / 86_400_000L
    val alreadyClaimed = profile.lastCheckInDay >= today
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_customer_hero_1798170040907) else null

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = R.drawable.img_customer_hero_1798170040907,
                        contentDescription = "Local neighborhood shops and cafes illustration",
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
                                        Color(0xE80B4637),
                                        Color(0x9A0B6B53),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(18.dp)
                            .fillMaxWidth(0.68f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                "CUSTOMER MODE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Discover real shops, deals & save daily",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "GPS shops & hotels, receipt vault & AI shopping helper.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }

        // Loyalty Points & Daily Streak Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.secondary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Stars,
                                contentDescription = "Loyalty points",
                                tint = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "${profile.loyaltyPoints} Points",
                                style = MaterialTheme.typography.titleLarge,
                                fontFamily = MonoFontFamily,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "${profile.streakDays}-day streak • Check in daily",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                    Button(
                        onClick = onClaimDailyPoints,
                        enabled = !alreadyClaimed,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("claim_daily_points_button")
                    ) {
                        if (alreadyClaimed) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Claimed")
                        } else {
                            Text("Claim +10")
                        }
                    }
                }
            }
        }

        // Quick Metrics Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricMiniCard(
                    label = "Flash Deals",
                    value = "$dealsCount",
                    accent = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onNavigateTab(CustomerTab.DEALS) }
                )
                MetricMiniCard(
                    label = "Receipts",
                    value = "${receipts.size}",
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onNavigateTab(CustomerTab.VAULT) }
                )
                MetricMiniCard(
                    label = "Est. List",
                    value = formatMoney(pendingListTotal, profile.currencySymbol),
                    accent = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onNavigateTab(CustomerTab.LIST_AI) }
                )
            }
        }

        item {
            Text(
                "Explore Customer Tools",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val wide = maxWidth >= 680.dp
                if (wide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        QuickActionTile(
                            title = "Nearby Shops",
                            subtitle = "Real GPS stores, hotels & cafes",
                            icon = Icons.Rounded.LocationOn,
                            container = MaterialTheme.colorScheme.primaryContainer,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            onClick = { onNavigateTab(CustomerTab.NEARBY) },
                            modifier = Modifier.weight(1f).testTag("cust_quick_nearby")
                        )
                        QuickActionTile(
                            title = "Flash Deals",
                            subtitle = "20–50% off near-expiry stock",
                            icon = Icons.Rounded.LocalOffer,
                            container = MaterialTheme.colorScheme.secondaryContainer,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            onClick = { onNavigateTab(CustomerTab.DEALS) },
                            modifier = Modifier.weight(1f).testTag("cust_quick_deals")
                        )
                        QuickActionTile(
                            title = "Receipt Vault",
                            subtitle = "Bills, expenses & warranty dates",
                            icon = Icons.Rounded.ReceiptLong,
                            container = MaterialTheme.colorScheme.tertiaryContainer,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            onClick = { onNavigateTab(CustomerTab.VAULT) },
                            modifier = Modifier.weight(1f).testTag("cust_quick_vault")
                        )
                        QuickActionTile(
                            title = "AI List & Finder",
                            subtitle = "Compare prices & scan any item",
                            icon = Icons.Rounded.AutoAwesome,
                            container = MaterialTheme.colorScheme.surfaceVariant,
                            tint = MaterialTheme.colorScheme.primary,
                            onClick = { onNavigateTab(CustomerTab.LIST_AI) },
                            modifier = Modifier.weight(1f).testTag("cust_quick_ai")
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            QuickActionTile(
                                title = "Nearby Shops",
                                subtitle = "Real GPS stores, hotels & cafes",
                                icon = Icons.Rounded.LocationOn,
                                container = MaterialTheme.colorScheme.primaryContainer,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                onClick = { onNavigateTab(CustomerTab.NEARBY) },
                                modifier = Modifier.weight(1f).testTag("cust_quick_nearby")
                            )
                            QuickActionTile(
                                title = "Flash Deals",
                                subtitle = "20–50% off near-expiry stock",
                                icon = Icons.Rounded.LocalOffer,
                                container = MaterialTheme.colorScheme.secondaryContainer,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                onClick = { onNavigateTab(CustomerTab.DEALS) },
                                modifier = Modifier.weight(1f).testTag("cust_quick_deals")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            QuickActionTile(
                                title = "Receipt Vault",
                                subtitle = "Bills, expenses & warranty dates",
                                icon = Icons.Rounded.ReceiptLong,
                                container = MaterialTheme.colorScheme.tertiaryContainer,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                onClick = { onNavigateTab(CustomerTab.VAULT) },
                                modifier = Modifier.weight(1f).testTag("cust_quick_vault")
                            )
                            QuickActionTile(
                                title = "AI List & Finder",
                                subtitle = "Compare prices & scan any item",
                                icon = Icons.Rounded.AutoAwesome,
                                container = MaterialTheme.colorScheme.surfaceVariant,
                                tint = MaterialTheme.colorScheme.primary,
                                onClick = { onNavigateTab(CustomerTab.LIST_AI) },
                                modifier = Modifier.weight(1f).testTag("cust_quick_ai")
                            )
                        }
                    }
                }
            }
        }

        item {
            AdBannerSlot(
                adConfig = adConfig,
                placementLabel = "Ad Space • Customer Home Banner"
            )
        }
    }
}

@Composable
private fun MetricMiniCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(accent)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun QuickActionTile(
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
