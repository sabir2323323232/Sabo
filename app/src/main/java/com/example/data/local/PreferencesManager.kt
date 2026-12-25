package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.AdConfig
import com.example.data.AppMode
import com.example.data.UserProfileModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.saboDataStore: DataStore<Preferences> by preferencesDataStore(name = "sabo_prefs")

class PreferencesManager(private val context: Context) {
    private object Keys {
        val APP_MODE = stringPreferencesKey("app_mode")
        val SHOP_NAME = stringPreferencesKey("shop_name")
        val SHOP_WHATSAPP = stringPreferencesKey("shop_whatsapp")
        val CURRENCY = stringPreferencesKey("currency")
        val LOYALTY_POINTS = intPreferencesKey("loyalty_points")
        val STREAK_DAYS = intPreferencesKey("streak_days")
        val LAST_CHECKIN_DAY = longPreferencesKey("last_checkin_day")
        val BILL_COUNTER = intPreferencesKey("bill_counter")
        val AD_BANNER = stringPreferencesKey("ad_banner")
        val AD_NATIVE = stringPreferencesKey("ad_native")
        val AD_DIRECT = stringPreferencesKey("ad_direct")
        val AD_INTERSTITIAL = stringPreferencesKey("ad_interstitial")
        val ADS_ENABLED = booleanPreferencesKey("ads_enabled")
    }

    val appModeFlow: Flow<AppMode> = context.saboDataStore.data.map { prefs ->
        AppMode.entries.firstOrNull { it.name == prefs[Keys.APP_MODE] } ?: AppMode.CUSTOMER
    }

    val profileFlow: Flow<UserProfileModel> = context.saboDataStore.data.map { prefs ->
        UserProfileModel(
            shopName = prefs[Keys.SHOP_NAME] ?: "My Shop",
            shopWhatsapp = prefs[Keys.SHOP_WHATSAPP] ?: "",
            currencySymbol = prefs[Keys.CURRENCY] ?: "Rs",
            loyaltyPoints = prefs[Keys.LOYALTY_POINTS] ?: 20,
            streakDays = prefs[Keys.STREAK_DAYS] ?: 1,
            lastCheckInDay = prefs[Keys.LAST_CHECKIN_DAY] ?: 0L
        )
    }

    val adConfigFlow: Flow<AdConfig> = context.saboDataStore.data.map { prefs ->
        AdConfig(
            bannerUrlOrHtml = prefs[Keys.AD_BANNER] ?: "",
            nativeUrlOrHtml = prefs[Keys.AD_NATIVE] ?: "",
            directLinkUrl = prefs[Keys.AD_DIRECT] ?: "",
            interstitialUrlOrHtml = prefs[Keys.AD_INTERSTITIAL] ?: "",
            adsEnabled = prefs[Keys.ADS_ENABLED] ?: true
        )
    }

    val billCounterFlow: Flow<Int> = context.saboDataStore.data.map { prefs ->
        prefs[Keys.BILL_COUNTER] ?: 1000
    }

    suspend fun setAppMode(mode: AppMode) {
        context.saboDataStore.edit { it[Keys.APP_MODE] = mode.name }
    }

    suspend fun saveProfile(profile: UserProfileModel) {
        context.saboDataStore.edit { prefs ->
            prefs[Keys.SHOP_NAME] = profile.shopName.ifBlank { "My Shop" }
            prefs[Keys.SHOP_WHATSAPP] = profile.shopWhatsapp
            prefs[Keys.CURRENCY] = profile.currencySymbol.ifBlank { "Rs" }
            prefs[Keys.LOYALTY_POINTS] = profile.loyaltyPoints
            prefs[Keys.STREAK_DAYS] = profile.streakDays
            prefs[Keys.LAST_CHECKIN_DAY] = profile.lastCheckInDay
        }
    }

    suspend fun saveAdConfig(config: AdConfig) {
        context.saboDataStore.edit { prefs ->
            prefs[Keys.AD_BANNER] = config.bannerUrlOrHtml.trim()
            prefs[Keys.AD_NATIVE] = config.nativeUrlOrHtml.trim()
            prefs[Keys.AD_DIRECT] = config.directLinkUrl.trim()
            prefs[Keys.AD_INTERSTITIAL] = config.interstitialUrlOrHtml.trim()
            prefs[Keys.ADS_ENABLED] = config.adsEnabled
        }
    }

    suspend fun incrementBillCounter(): Int {
        var next = 1001
        context.saboDataStore.edit { prefs ->
            val current = prefs[Keys.BILL_COUNTER] ?: 1000
            next = current + 1
            prefs[Keys.BILL_COUNTER] = next
        }
        return next
    }
}
