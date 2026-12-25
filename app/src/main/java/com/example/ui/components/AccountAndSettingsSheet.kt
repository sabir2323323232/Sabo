package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.core.onGoogleSignInClicked
import com.example.core.signOutGoogle
import com.example.data.AdConfig
import com.example.data.UserProfileModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSyncSheet(
    userEmail: String?,
    userName: String?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (userEmail != null) Icons.Outlined.CloudDone else Icons.Outlined.CloudOff,
                    contentDescription = null,
                    tint = if (userEmail != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = if (userEmail != null) "Firebase Cloud Sync Active" else "Optional Cloud Sync",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = if (userEmail != null) "${userName ?: "User"} ($userEmail)" else "Guest Mode works offline for free.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (userEmail != null)
                        "Your products, bills, khata (udhaar), receipts, and shopping list sync in real time with Firebase Firestore."
                    else
                        "Sign in with Google anytime to back up and sync all your shop and customer records in real time across devices.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
            if (!errorMsg.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = errorMsg!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Spacer(Modifier.height(18.dp))
            if (userEmail == null) {
                Button(
                    onClick = {
                        isLoading = true
                        errorMsg = null
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            scope = scope,
                            onAuthSuccess = {
                                isLoading = false
                                onDismiss()
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                errorMsg = msg
                            },
                            onAuthCancelled = { isLoading = false }
                        )
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("google_sign_in_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Sign in with Google")
                }
            } else {
                OutlinedButton(
                    onClick = {
                        signOutGoogle(credentialManager, scope) {
                            onDismiss()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sign_out_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out (Switch to Guest Mode)")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAndAdConfigSheet(
    profile: UserProfileModel,
    adConfig: AdConfig,
    onSaveProfile: (String, String, String) -> Unit,
    onSaveAdConfig: (AdConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var shopName by remember(profile.shopName) { mutableStateOf(profile.shopName) }
    var shopWhatsapp by remember(profile.shopWhatsapp) { mutableStateOf(profile.shopWhatsapp) }
    var currency by remember(profile.currencySymbol) { mutableStateOf(profile.currencySymbol) }

    var adsEnabled by remember(adConfig.adsEnabled) { mutableStateOf(adConfig.adsEnabled) }
    var banner by remember(adConfig.bannerUrlOrHtml) { mutableStateOf(adConfig.bannerUrlOrHtml) }
    var nativeAd by remember(adConfig.nativeUrlOrHtml) { mutableStateOf(adConfig.nativeUrlOrHtml) }
    var directLink by remember(adConfig.directLinkUrl) { mutableStateOf(adConfig.directLinkUrl) }
    var interstitial by remember(adConfig.interstitialUrlOrHtml) { mutableStateOf(adConfig.interstitialUrlOrHtml) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Shop Profile & Receipt Details", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = shopName,
                onValueChange = { shopName = it },
                label = { Text("Shop Name (prints on bill)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = shopWhatsapp,
                    onValueChange = { shopWhatsapp = it },
                    label = { Text("WhatsApp Number") },
                    modifier = Modifier.weight(2f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = currency,
                    onValueChange = { currency = it },
                    label = { Text("Currency") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }
            Button(
                onClick = { onSaveProfile(shopName, shopWhatsapp, currency) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_shop_profile_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Save Shop Profile")
            }

            Spacer(Modifier.height(6.dp))
            HorizontalDivider()
            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Adsterra Ad Slots", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Paste your real links/snippets when ready.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = adsEnabled, onCheckedChange = { adsEnabled = it })
            }
            OutlinedTextField(
                value = banner,
                onValueChange = { banner = it },
                label = { Text("Banner 320×50 URL or HTML Snippet") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3
            )
            OutlinedTextField(
                value = nativeAd,
                onValueChange = { nativeAd = it },
                label = { Text("Native Banner URL or HTML Snippet") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3
            )
            OutlinedTextField(
                value = directLink,
                onValueChange = { directLink = it },
                label = { Text("Direct Link (Smartlink) URL") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = interstitial,
                onValueChange = { interstitial = it },
                label = { Text("Post-Bill Interstitial URL/HTML") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3
            )
            Button(
                onClick = {
                    onSaveAdConfig(
                        AdConfig(
                            bannerUrlOrHtml = banner,
                            nativeUrlOrHtml = nativeAd,
                            directLinkUrl = directLink,
                            interstitialUrlOrHtml = interstitial,
                            adsEnabled = adsEnabled
                        )
                    )
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_ad_config_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Save Ad Config")
            }
        }
    }
}
