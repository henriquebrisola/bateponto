package com.bateponto.app.billing

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.entitlementDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "bateponto_entitlements"
)

interface AdEntitlementStore {
    suspend fun isAdsRemoved(): Boolean
    suspend fun setAdsRemoved(removed: Boolean)
}

class DataStoreAdEntitlementRepository(
    private val context: Context,
) : AdEntitlementStore {

    override suspend fun isAdsRemoved(): Boolean {
        val prefs = context.entitlementDataStore.data.first()
        return prefs[KEY_ADS_REMOVED] ?: false
    }

    override suspend fun setAdsRemoved(removed: Boolean) {
        context.entitlementDataStore.edit { prefs ->
            prefs[KEY_ADS_REMOVED] = removed
        }
    }

    companion object {
        private val KEY_ADS_REMOVED = booleanPreferencesKey("ads_removed")
    }
}
