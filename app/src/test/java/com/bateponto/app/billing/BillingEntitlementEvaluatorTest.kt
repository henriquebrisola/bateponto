package com.bateponto.app.billing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BillingEntitlementEvaluatorTest {

    @Test
    fun `empty purchases keeps ads enabled`() {
        val result = BillingEntitlementEvaluator.evaluate(emptyList())

        assertFalse(result.isAdFree)
        assertFalse(result.isPurchasePending)
        assertTrue(result.tokensToAcknowledge.isEmpty())
    }

    @Test
    fun `unacknowledged remove_ads purchase unlocks ad-free and requests acknowledgement`() {
        val result = BillingEntitlementEvaluator.evaluate(
            listOf(
                PurchaseSnapshot(
                    products = listOf(BillingConfig.REMOVE_ADS_PRODUCT_ID),
                    isPurchased = true,
                    isPending = false,
                    isAcknowledged = false,
                    purchaseToken = "tok-123",
                )
            )
        )

        assertTrue(result.isAdFree)
        assertFalse(result.isPurchasePending)
        assertEquals(listOf("tok-123"), result.tokensToAcknowledge)
    }

    @Test
    fun `acknowledged remove_ads purchase unlocks ad-free without re-acknowledging`() {
        val result = BillingEntitlementEvaluator.evaluate(
            listOf(
                PurchaseSnapshot(
                    products = listOf(BillingConfig.REMOVE_ADS_PRODUCT_ID),
                    isPurchased = true,
                    isPending = false,
                    isAcknowledged = true,
                    purchaseToken = "tok-ack",
                )
            )
        )

        assertTrue(result.isAdFree)
        assertFalse(result.isPurchasePending)
        assertTrue(result.tokensToAcknowledge.isEmpty())
    }

    @Test
    fun `pending purchase does not unlock ad-free yet and flags pending`() {
        val result = BillingEntitlementEvaluator.evaluate(
            listOf(
                PurchaseSnapshot(
                    products = listOf(BillingConfig.REMOVE_ADS_PRODUCT_ID),
                    isPurchased = false,
                    isPending = true,
                    isAcknowledged = false,
                    purchaseToken = "tok-pending",
                )
            )
        )

        assertFalse(result.isAdFree)
        assertTrue(result.isPurchasePending)
        assertTrue(result.tokensToAcknowledge.isEmpty())
    }

    @Test
    fun `unrelated product purchase does not unlock remove_ads`() {
        val result = BillingEntitlementEvaluator.evaluate(
            listOf(
                PurchaseSnapshot(
                    products = listOf("other_product"),
                    isPurchased = true,
                    isPending = false,
                    isAcknowledged = false,
                    purchaseToken = "tok-other",
                )
            )
        )

        assertFalse(result.isAdFree)
        assertFalse(result.isPurchasePending)
        assertTrue(result.tokensToAcknowledge.isEmpty())
    }

    @Test
    fun `purchased entitlement takes precedence over stale pending entry`() {
        val result = BillingEntitlementEvaluator.evaluate(
            listOf(
                PurchaseSnapshot(
                    products = listOf(BillingConfig.REMOVE_ADS_PRODUCT_ID),
                    isPurchased = false,
                    isPending = true,
                    isAcknowledged = false,
                    purchaseToken = "tok-pending",
                ),
                PurchaseSnapshot(
                    products = listOf(BillingConfig.REMOVE_ADS_PRODUCT_ID),
                    isPurchased = true,
                    isPending = false,
                    isAcknowledged = false,
                    purchaseToken = "tok-paid",
                ),
            )
        )

        assertTrue(result.isAdFree)
        assertFalse(result.isPurchasePending)
        assertEquals(listOf("tok-paid"), result.tokensToAcknowledge)
    }
}
