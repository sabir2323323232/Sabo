package com.example.ui.owner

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import com.example.core.decodeSampledBitmap
import com.example.core.formatMoney
import com.example.core.shareToWhatsApp
import com.example.data.AdConfig
import com.example.data.ParsedParchiItem
import com.example.data.UserProfileModel
import com.example.ui.AiResultState
import com.example.ui.components.AdRewardedAiButton
import com.example.ui.customer.AiOutputBox
import com.example.ui.theme.MonoFontFamily

@Composable
fun OwnerAiToolsScreen(
    profile: UserProfileModel,
    adConfig: AdConfig,
    parchiState: AiResultState<List<ParsedParchiItem>>,
    profitState: AiResultState<String>,
    restockState: AiResultState<String>,
    onScanParchi: (String, Bitmap?) -> Unit,
    onLoadItemsIntoBilling: (List<ParsedParchiItem>) -> Unit,
    onRunProfitReport: () -> Unit,
    onRunRestockPlan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var noteText by remember { mutableStateOf("") }
    var parchiBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) parchiBitmap = decodeSampledBitmap(context, uri)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("AI Shop Owner Suite", style = MaterialTheme.typography.titleLarge)
            Text(
                "Smart tools powered by real Gemini AI via Firebase AI Logic.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 1. AI Photo / Text Billing (Parchi Scanner)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("1. AI Parchi Scanner (Photo / Text → Bill)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Take/pick a photo of a handwritten list or type quick notes like \"2 cheeni 150, 1 oil 550\" — AI extracts items straight into Billing!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("Paste or type order note...") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (parchiBitmap != null) "Change Parchi Photo" else "Pick Parchi Photo")
                    }
                    if (parchiBitmap != null) {
                        Image(
                            bitmap = parchiBitmap!!.asImageBitmap(),
                            contentDescription = "Selected parchi image",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                    AdRewardedAiButton(
                        adConfig = adConfig,
                        label = "Scan Note into Bill Items",
                        onProceed = { onScanParchi(noteText, parchiBitmap) }
                    )

                    when (parchiState) {
                        AiResultState.Idle -> Unit
                        AiResultState.Loading -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(10.dp))
                                Text("Reading parchi items...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        is AiResultState.Error -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    parchiState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                        is AiResultState.Success -> {
                            val items = parchiState.data
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        "Found ${items.size} item(s):",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    items.forEach { it ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("${it.quantity}× ${it.name}", style = MaterialTheme.typography.bodySmall)
                                            Text(
                                                formatMoney(it.unitPrice, profile.currencySymbol),
                                                style = MaterialTheme.typography.bodySmall,
                                                fontFamily = MonoFontFamily,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    if (items.isNotEmpty()) {
                                        Spacer(Modifier.height(4.dp))
                                        Button(
                                            onClick = { onLoadItemsIntoBilling(items) },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth().testTag("load_parchi_to_billing_button")
                                        ) {
                                            Icon(Icons.Outlined.PointOfSale, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Load into Bill Calculator")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. AI Daily Profit & Best-Seller Report (Munafa Tracker)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("2. AI Daily Profit & Best-Seller Report", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Get a crisp Munafa Tracker summary with top-selling items, expiring stock warnings & profit tips.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AdRewardedAiButton(
                        adConfig = adConfig,
                        label = "Generate Munafa Report",
                        onProceed = onRunProfitReport
                    )
                    AiOutputBox(state = profitState)
                }
            }
        }

        // 3. AI Low-Stock & Restock Predictor
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("3. AI Low-Stock & Restock Predictor", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Predict which items need urgent reordering and draft a ready WhatsApp order list for your wholesaler.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AdRewardedAiButton(
                        adConfig = adConfig,
                        label = "Predict & Draft Reorder List",
                        onProceed = onRunRestockPlan
                    )
                    AiOutputBox(state = restockState)
                    if (restockState is AiResultState.Success) {
                        OutlinedButton(
                            onClick = { shareToWhatsApp(context, "", restockState.data) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share Order to Wholesaler")
                        }
                    }
                }
            }
        }
    }
}
