package com.bateponto.app.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

data class BillingUiState(
    val isEntitlementLoaded: Boolean = false,
    val isAdFree: Boolean = false,
    val isPurchasePending: Boolean = false,
    val formattedPrice: String? = null,
    val isBusy: Boolean = false,
)

enum class BillingEvent {
    PURCHASE_SUCCESS,
    PURCHASE_PENDING,
    ALREADY_OWNED,
    PRODUCT_UNAVAILABLE,
    PURCHASE_FAILED,
    RESTORE_SUCCESS,
    RESTORE_NOTHING_FOUND,
}

class BillingManager(
    context: Context,
    private val entitlementStore: AdEntitlementStore = DataStoreAdEntitlementRepository(context),
) : PurchasesUpdatedListener {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _uiState = MutableStateFlow(BillingUiState())
    val uiState: StateFlow<BillingUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<BillingEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<BillingEvent> = _events.asSharedFlow()

    @Volatile
    private var removeAdsProductDetails: ProductDetails? = null

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .enableAutoServiceReconnection()
        .build()

    fun start() {
        scope.launch {
            val cachedAdFree = withContext(Dispatchers.IO) {
                entitlementStore.isAdsRemoved()
            }
            _uiState.update {
                it.copy(
                    isEntitlementLoaded = true,
                    isAdFree = cachedAdFree,
                )
            }
            if (ensureConnected()) {
                queryProductDetailsInternal()
                queryPurchasesInternal(userInitiated = false)
            }
        }
    }

    fun refreshPurchases(userInitiated: Boolean = false) {
        scope.launch {
            if (userInitiated) {
                _uiState.update { it.copy(isBusy = true) }
            }
            try {
                if (ensureConnected()) {
                    if (removeAdsProductDetails == null) {
                        queryProductDetailsInternal()
                    }
                    queryPurchasesInternal(userInitiated = userInitiated)
                } else if (userInitiated) {
                    _events.tryEmit(BillingEvent.PRODUCT_UNAVAILABLE)
                }
            } finally {
                if (userInitiated) {
                    _uiState.update { it.copy(isBusy = false) }
                }
            }
        }
    }

    fun launchRemoveAdsPurchase(activity: Activity) {
        if (_uiState.value.isAdFree) {
            _events.tryEmit(BillingEvent.ALREADY_OWNED)
            return
        }

        scope.launch {
            _uiState.update { it.copy(isBusy = true) }
            try {
                if (!ensureConnected()) {
                    _events.tryEmit(BillingEvent.PRODUCT_UNAVAILABLE)
                    return@launch
                }

                val details = removeAdsProductDetails ?: queryProductDetailsInternal()
                if (details == null) {
                    _events.tryEmit(BillingEvent.PRODUCT_UNAVAILABLE)
                    return@launch
                }

                val selectedOffer = selectOneTimeOffer(details)
                val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
                    .setProductDetails(details)
                val offerToken = selectedOffer?.offerToken
                if (!offerToken.isNullOrBlank()) {
                    productParamsBuilder.setOfferToken(offerToken)
                }

                val flowParams = BillingFlowParams.newBuilder()
                    .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
                    .build()

                val result = billingClient.launchBillingFlow(activity, flowParams)
                when (result.responseCode) {
                    BillingClient.BillingResponseCode.OK -> Unit
                    BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                        queryPurchasesInternal(userInitiated = false)
                        _events.tryEmit(BillingEvent.ALREADY_OWNED)
                    }
                    BillingClient.BillingResponseCode.USER_CANCELED -> Unit
                    else -> _events.tryEmit(BillingEvent.PURCHASE_FAILED)
                }
            } finally {
                _uiState.update { it.copy(isBusy = false) }
            }
        }
    }

    override fun onPurchasesUpdated(
        billingResult: BillingResult,
        purchases: MutableList<Purchase>?,
    ) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                if (!purchases.isNullOrEmpty()) {
                    scope.launch {
                        val wasAdFree = _uiState.value.isAdFree
                        val eval = applyPurchases(purchases)
                        if (eval.isAdFree && !wasAdFree) {
                            _events.tryEmit(BillingEvent.PURCHASE_SUCCESS)
                        } else if (eval.isPurchasePending) {
                            _events.tryEmit(BillingEvent.PURCHASE_PENDING)
                        }
                    }
                }
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                scope.launch {
                    if (ensureConnected()) {
                        queryPurchasesInternal(userInitiated = false)
                    }
                    _events.tryEmit(BillingEvent.ALREADY_OWNED)
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> Unit
            else -> {
                _events.tryEmit(BillingEvent.PURCHASE_FAILED)
            }
        }
    }

    fun destroy() {
        scope.cancel()
        runCatching { billingClient.endConnection() }
    }

    private suspend fun ensureConnected(): Boolean {
        if (billingClient.isReady) return true
        return suspendCancellableCoroutine { cont ->
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    if (cont.isActive) {
                        cont.resume(billingResult.responseCode == BillingClient.BillingResponseCode.OK)
                    }
                }

                override fun onBillingServiceDisconnected() {
                    if (cont.isActive) {
                        cont.resume(false)
                    }
                }
            })
        }
    }

    private suspend fun queryProductDetailsInternal(): ProductDetails? {
        val product = QueryProductDetailsParams.Product.newBuilder()
            .setProductId(BillingConfig.REMOVE_ADS_PRODUCT_ID)
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(listOf(product))
            .build()

        val result = withContext(Dispatchers.IO) {
            billingClient.queryProductDetails(params)
        }
        if (result.billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
            return null
        }

        val details = result.productDetailsList
            ?.firstOrNull { it.productId == BillingConfig.REMOVE_ADS_PRODUCT_ID }
        removeAdsProductDetails = details

        val price = details?.let { selectOneTimeOffer(it)?.formattedPrice }
        _uiState.update { it.copy(formattedPrice = price) }
        return details
    }

    private fun selectOneTimeOffer(
        details: ProductDetails,
    ): ProductDetails.OneTimePurchaseOfferDetails? {
        val offers = details.oneTimePurchaseOfferDetailsList.orEmpty()
        return offers.firstOrNull { it.purchaseOptionId == BillingConfig.REMOVE_ADS_PURCHASE_OPTION_ID }
            ?: offers.firstOrNull()
            ?: details.oneTimePurchaseOfferDetails
    }

    private suspend fun queryPurchasesInternal(userInitiated: Boolean) {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()

        val result = withContext(Dispatchers.IO) {
            billingClient.queryPurchasesAsync(params)
        }
        if (result.billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
            if (userInitiated) {
                _events.tryEmit(BillingEvent.PURCHASE_FAILED)
            }
            return
        }

        val evaluation = applyPurchases(result.purchasesList)
        if (userInitiated) {
            if (evaluation.isAdFree) {
                _events.tryEmit(BillingEvent.RESTORE_SUCCESS)
            } else if (evaluation.isPurchasePending) {
                _events.tryEmit(BillingEvent.PURCHASE_PENDING)
            } else {
                _events.tryEmit(BillingEvent.RESTORE_NOTHING_FOUND)
            }
        }
    }

    private suspend fun applyPurchases(purchases: List<Purchase>): EntitlementEvaluation {
        val snapshots = purchases.map { purchase ->
            PurchaseSnapshot(
                products = purchase.products,
                isPurchased = purchase.purchaseState == Purchase.PurchaseState.PURCHASED,
                isPending = purchase.purchaseState == Purchase.PurchaseState.PENDING,
                isAcknowledged = purchase.isAcknowledged,
                purchaseToken = purchase.purchaseToken,
            )
        }

        val evaluation = BillingEntitlementEvaluator.evaluate(snapshots)

        for (token in evaluation.tokensToAcknowledge) {
            val ackParams = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(token)
                .build()
            withContext(Dispatchers.IO) {
                billingClient.acknowledgePurchase(ackParams)
            }
        }

        withContext(Dispatchers.IO) {
            entitlementStore.setAdsRemoved(evaluation.isAdFree)
        }

        _uiState.update {
            it.copy(
                isEntitlementLoaded = true,
                isAdFree = evaluation.isAdFree,
                isPurchasePending = evaluation.isPurchasePending,
            )
        }

        return evaluation
    }
}
