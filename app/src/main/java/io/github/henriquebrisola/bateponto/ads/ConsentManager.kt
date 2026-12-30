package io.github.henriquebrisola.bateponto.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Coordinates Google User Messaging Platform (UMP) consent gathering and Mobile Ads SDK
 * initialization so ads are only requested when legally permitted and privacy options
 * are exposed in the menu whenever required (e.g. EEA / UK / Switzerland).
 */
class ConsentManager(context: Context) {

    private val consentInformation: ConsentInformation =
        UserMessagingPlatform.getConsentInformation(context.applicationContext)

    private val isMobileAdsInitialized = AtomicBoolean(false)

    private val _canRequestAds = MutableStateFlow(consentInformation.canRequestAds())
    val canRequestAds: StateFlow<Boolean> = _canRequestAds.asStateFlow()

    private val _isPrivacyOptionsRequired = MutableStateFlow(
        consentInformation.privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
    )
    val isPrivacyOptionsRequired: StateFlow<Boolean> = _isPrivacyOptionsRequired.asStateFlow()

    fun gatherConsentAndInitializeAds(activity: Activity) {
        val params = ConsentRequestParameters.Builder()
            .setTagForUnderAgeOfConsent(false)
            .build()

        consentInformation.requestConsentInfoUpdate(
            activity,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                    refreshConsentFlags(activity)
                }
            },
            {
                // Even if offline or consent update fails, reflect current SDK state safely
                refreshConsentFlags(activity)
            }
        )

        if (consentInformation.canRequestAds()) {
            initializeMobileAdsIfNeeded(activity)
        }
    }

    fun showPrivacyOptionsForm(activity: Activity, onDismissed: () -> Unit = {}) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) {
            refreshConsentFlags(activity)
            onDismissed()
        }
    }

    private fun refreshConsentFlags(context: Context) {
        val allowed = consentInformation.canRequestAds()
        _canRequestAds.value = allowed
        _isPrivacyOptionsRequired.value =
            consentInformation.privacyOptionsRequirementStatus ==
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        if (allowed) {
            initializeMobileAdsIfNeeded(context)
        }
    }

    private fun initializeMobileAdsIfNeeded(context: Context) {
        if (isMobileAdsInitialized.compareAndSet(false, true)) {
            MobileAds.initialize(context.applicationContext) {}
        }
    }
}
