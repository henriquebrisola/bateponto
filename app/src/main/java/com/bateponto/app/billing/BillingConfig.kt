package com.bateponto.app.billing

object BillingConfig {
    /**
     * One-time non-consumable product ID configured in Google Play Console
     * (Monetize -> Products -> One-time products).
     */
    const val REMOVE_ADS_PRODUCT_ID = "remove_ads"

    /**
     * Preferred Purchase Option ID for the lifetime remove_ads product in Google Play Console.
     * BillingManager falls back to the first available offer if another ID is configured.
     */
    const val REMOVE_ADS_PURCHASE_OPTION_ID = "lifetime"
}

data class PurchaseSnapshot(
    val products: List<String>,
    val isPurchased: Boolean,
    val isPending: Boolean,
    val isAcknowledged: Boolean,
    val purchaseToken: String,
)

data class EntitlementEvaluation(
    val isAdFree: Boolean,
    val isPurchasePending: Boolean,
    val tokensToAcknowledge: List<String>,
)

object BillingEntitlementEvaluator {

    fun evaluate(
        purchases: List<PurchaseSnapshot>,
        productId: String = BillingConfig.REMOVE_ADS_PRODUCT_ID,
    ): EntitlementEvaluation {
        val matching = purchases.filter { productId in it.products }
        val purchased = matching.filter { it.isPurchased }
        val isAdFree = purchased.isNotEmpty()
        val isPending = !isAdFree && matching.any { it.isPending }
        val tokensToAcknowledge = purchased
            .filterNot { it.isAcknowledged }
            .map { it.purchaseToken }
            .filter { it.isNotBlank() }
            .distinct()

        return EntitlementEvaluation(
            isAdFree = isAdFree,
            isPurchasePending = isPending,
            tokensToAcknowledge = tokensToAcknowledge,
        )
    }
}
