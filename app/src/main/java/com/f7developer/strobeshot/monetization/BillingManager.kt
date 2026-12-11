package com.f7developer.strobeshot.monetization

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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class BillingUiState(
    val connected: Boolean = false,
    val removeAdsOwned: Boolean = false,
    val priceText: String = MonetizationConfig.REMOVE_ADS_PRICE_USD,
    val productAvailable: Boolean = false,
    val message: String? = null,
)

/** Google Play Billing owner for the non-consumable Remove Ads purchase. */
class BillingManager(
    context: Context,
    private val onOwnershipChanged: (Boolean) -> Unit,
) {
    private val appContext = context.applicationContext
    private var productDetails: ProductDetails? = null

    private val _state = MutableStateFlow(BillingUiState())
    val state: StateFlow<BillingUiState> = _state.asStateFlow()

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> processPurchases(purchases.orEmpty())
            BillingClient.BillingResponseCode.USER_CANCELED -> setMessage("Purchase canceled.")
            else -> setMessage("Billing error ${billingResult.responseCode}: ${billingResult.debugMessage}")
        }
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()
        )
        .enableAutoServiceReconnection()
        .build()

    fun start() {
        if (billingClient.isReady) {
            queryProductDetails()
            restorePurchases()
            return
        }
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                val connected = billingResult.responseCode == BillingClient.BillingResponseCode.OK
                _state.value = _state.value.copy(connected = connected)
                if (connected) {
                    queryProductDetails()
                    restorePurchases()
                } else {
                    setMessage("Google Play Billing is unavailable.")
                }
            }

            override fun onBillingServiceDisconnected() {
                _state.value = _state.value.copy(connected = false)
            }
        })
    }

    fun end() {
        runCatching { billingClient.endConnection() }
    }

    fun launchRemoveAdsPurchase(activity: Activity) {
        val details = productDetails
        if (!billingClient.isReady || details == null) {
            setMessage("Remove Ads is not available yet. Try again in a moment.")
            start()
            return
        }
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(details)
                        .build()
                )
            )
            .build()
        val result = billingClient.launchBillingFlow(activity, params)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            setMessage("Unable to open Google Play purchase flow.")
        }
    }

    fun restorePurchases() {
        if (!billingClient.isReady) {
            start()
            return
        }
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        billingClient.queryPurchasesAsync(params) { billingResult, purchases ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                processPurchases(purchases)
            } else {
                setMessage("Restore failed: ${billingResult.debugMessage}")
            }
        }
    }

    private fun queryProductDetails() {
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(MonetizationConfig.REMOVE_ADS_PRODUCT_ID)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                )
            )
            .build()
        billingClient.queryProductDetailsAsync(params) { billingResult, queryProductDetailsResult ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val details = queryProductDetailsResult.productDetailsList.firstOrNull()
                productDetails = details
                val price = details?.oneTimePurchaseOfferDetails?.formattedPrice
                    ?: MonetizationConfig.REMOVE_ADS_PRICE_USD
                _state.value = _state.value.copy(
                    productAvailable = details != null,
                    priceText = price,
                )
            } else {
                _state.value = _state.value.copy(productAvailable = false)
            }
        }
    }

    private fun processPurchases(purchases: List<Purchase>) {
        val owned = purchases.any { purchase ->
            purchase.products.contains(MonetizationConfig.REMOVE_ADS_PRODUCT_ID) &&
                purchase.purchaseState == Purchase.PurchaseState.PURCHASED
        }
        purchases.forEach { purchase ->
            if (purchase.products.contains(MonetizationConfig.REMOVE_ADS_PRODUCT_ID) &&
                purchase.purchaseState == Purchase.PurchaseState.PURCHASED &&
                !purchase.isAcknowledged
            ) {
                val params = AcknowledgePurchaseParams.newBuilder()
                    .setPurchaseToken(purchase.purchaseToken)
                    .build()
                billingClient.acknowledgePurchase(params) { }
            }
        }
        _state.value = _state.value.copy(removeAdsOwned = owned)
        onOwnershipChanged(owned)
        if (owned) setMessage("Ads removed. Thank you.")
    }

    private fun setMessage(message: String) {
        _state.value = _state.value.copy(message = message)
    }
}
