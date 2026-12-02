package com.craftbill.invoice.billing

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

data class SubscriptionPlan(
    val productId: String,
    val title: String,
    val formattedPrice: String,
    val offerToken: String,
    val productDetails: ProductDetails
)

class BillingManager(context: Context) : PurchasesUpdatedListener {

    companion object {
        const val PRODUCT_PRO_MONTHLY = "craftbill_pro_monthly"
        const val PRODUCT_PRO_ANNUAL = "craftbill_pro_annual"
        const val FREE_DOCUMENT_LIMIT = 3
    }

    private val _isPro = MutableStateFlow(false)
    val isPro: StateFlow<Boolean> = _isPro.asStateFlow()

    fun setTestProMode(enabled: Boolean) {
        _isPro.value = enabled
    }

    private val _plans = MutableStateFlow<List<SubscriptionPlan>>(emptyList())
    val plans: StateFlow<List<SubscriptionPlan>> = _plans.asStateFlow()

    private val _billingStatus = MutableStateFlow<String?>(null)
    val billingStatus: StateFlow<String?> = _billingStatus.asStateFlow()

    private val billingClient: BillingClient = BillingClient.newBuilder(context)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()
        )
        .build()

    init {
        connect()
    }

    fun connect() {
        if (billingClient.isReady) {
            querySubscriptions()
            queryActivePurchases()
            return
        }
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    querySubscriptions()
                    queryActivePurchases()
                }
            }

            override fun onBillingServiceDisconnected() {
                // Will reconnect on next user action
            }
        })
    }

    private fun querySubscriptions() {
        val productList = listOf(PRODUCT_PRO_MONTHLY, PRODUCT_PRO_ANNUAL).map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        billingClient.queryProductDetailsAsync(params) { result, detailsList ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                val mapped = detailsList.mapNotNull { details ->
                    val offer = details.subscriptionOfferDetails?.firstOrNull() ?: return@mapNotNull null
                    val phase = offer.pricingPhases.pricingPhaseList.lastOrNull() ?: return@mapNotNull null
                    SubscriptionPlan(
                        productId = details.productId,
                        title = details.name,
                        formattedPrice = phase.formattedPrice,
                        offerToken = offer.offerToken,
                        productDetails = details
                    )
                }
                _plans.value = mapped
            }
        }
    }

    fun queryActivePurchases() {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()

        billingClient.queryPurchasesAsync(params) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                val hasActive = purchases.any {
                    it.purchaseState == Purchase.PurchaseState.PURCHASED
                }
                _isPro.value = hasActive
                purchases.filter {
                    it.purchaseState == Purchase.PurchaseState.PURCHASED && !it.isAcknowledged
                }.forEach { acknowledge(it) }
            }
        }
    }

    fun launchSubscription(activity: Activity, plan: SubscriptionPlan) {
        val productDetailsParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(plan.productDetails)
            .setOfferToken(plan.offerToken)
            .build()
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productDetailsParams))
            .build()
        billingClient.launchBillingFlow(activity, flowParams)
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: List<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases?.forEach { purchase ->
                    if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                        _isPro.value = true
                        if (!purchase.isAcknowledged) {
                            acknowledge(purchase)
                        }
                        _billingStatus.value = "CraftBill Pro activated!"
                    }
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _billingStatus.value = "Purchase canceled"
            }
            else -> {
                _billingStatus.value = "Billing error: ${result.debugMessage}"
            }
        }
    }

    private fun acknowledge(purchase: Purchase) {
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        billingClient.acknowledgePurchase(params) { }
    }

    fun clearStatus() {
        _billingStatus.value = null
    }
}
