package com.example.ui.customer

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.core.decodeSampledBitmap
import com.example.core.formatMoney
import com.example.data.AdConfig
import com.example.data.ShoppingItemModel
import com.example.data.UserProfileModel
import com.example.ui.AiResultState
import com.example.ui.components.AdRewardedAiButton
import com.example.ui.theme.MonoFontFamily

@Composable
fun CustomerListAiScreen(
    items: List<ShoppingItemModel>,
    profile: UserProfileModel,
    adConfig: AdConfig,
    shoppingAiState: AiResultState<String>,
    itemFinderAiState: AiResultState<String>,
    onAddItem: (ShoppingItemModel) -> Unit,
    onToggleItem: (ShoppingItemModel) -> Unit,
    onDeleteItem: (String) -> Unit,
    onRunShoppingAdvisor: () -> Unit,
    onRunItemFinder: (String, Bitmap?) -> Unit,
    onOpenNearby: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var newName by remember { mutableStateOf("") }
    var newQty by remember { mutableStateOf("1") }
    var newPrice by remember { mutableStateOf("") }

    var finderQuery by remember { mutableStateOf("") }
    var pickedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pickedBitmap = decodeSampledBitmap(context, uri)
    }

    val totalBudget = remember(items) { items.filter { !it.checked }.sumOf { it.estimatedPrice } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("AI Smart Shopping List", style = MaterialTheme.typography.titleLarge)
            Text(
                "Plan groceries, track budget & ask AI where items are cheapest.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Quick Add Row
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newName,
                            onValueChange = { newName = it },
                            label = { Text("Item name") },
                            modifier = Modifier.weight(2f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = newQty,
                            onValueChange = { newQty = it },
                            label = { Text("Qty") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newPrice,
                            onValueChange = { newPrice = it },
                            label = { Text("Est. Price (${profile.currencySymbol})") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        Button(
                            onClick = {
                                if (newName.isNotBlank()) {
                                    onAddItem(
                                        ShoppingItemModel(
                                            name = newName.trim(),
                                            quantityText = newQty.trim().ifBlank { "1" },
                                            estimatedPrice = newPrice.toDoubleOrNull() ?: 0.0
                                        )
                                    )
                                    newName = ""
                                    newQty = "1"
                                    newPrice = ""
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(54.dp).testTag("add_shopping_item_button")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null)
                            Text("Add")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Remaining Est. Budget",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            formatMoney(totalBudget, profile.currencySymbol),
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        items(items, key = { it.id }) { item ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = item.checked,
                        onCheckedChange = { onToggleItem(item) }
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            item.name,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            "Qty: ${item.quantityText}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (item.estimatedPrice > 0) {
                        Text(
                            formatMoney(item.estimatedPrice, profile.currencySymbol),
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    IconButton(onClick = { onDeleteItem(item.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete item")
                    }
                }
            }
        }

        // AI Price Compare & Budget Advisor
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                )
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("AI Price Compare & Budget Advisor", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Compare your list with near-expiry deals and get smart money-saving swaps.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AdRewardedAiButton(
                        adConfig = adConfig,
                        label = "Analyze List with AI",
                        onProceed = onRunShoppingAdvisor
                    )
                    AiOutputBox(state = shoppingAiState)
                }
            }
        }

        // AI Food / Item Finder (Text or Photo)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("AI Food / Item Finder (Text or Photo)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Ask where to buy any dish, spice, medicine, or gadget near you.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = finderQuery,
                        onValueChange = { finderQuery = it },
                        label = { Text("e.g. Organic honey, Biryani masala, Thermometer") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (pickedBitmap != null) "Change Photo" else "Pick Photo")
                        }
                        OutlinedButton(
                            onClick = onOpenNearby,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open Map")
                        }
                    }
                    if (pickedBitmap != null) {
                        Image(
                            bitmap = pickedBitmap!!.asImageBitmap(),
                            contentDescription = "Picked item photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                    AdRewardedAiButton(
                        adConfig = adConfig,
                        label = "Find Where to Buy",
                        onProceed = { onRunItemFinder(finderQuery, pickedBitmap) }
                    )
                    AiOutputBox(state = itemFinderAiState)
                }
            }
        }
    }
}

@Composable
fun AiOutputBox(state: AiResultState<String>) {
    when (state) {
        AiResultState.Idle -> Unit
        AiResultState.Loading -> {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text("Sabo AI is thinking...", style = MaterialTheme.typography.bodySmall)
            }
        }
        is AiResultState.Success -> {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = state.data,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        is AiResultState.Error -> {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}
