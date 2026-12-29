package com.example.monetization

import android.app.Activity
import android.content.Context
import android.util.Log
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
import com.example.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class BillingUiState(
    val isConnected: Boolean = false,
    val productLoaded: Boolean = false,
    val localizedPlayPrice: String? = null,
    val hasActiveSubscription: Boolean = false,
    val statusNote: String = "Google Play Billing aún no conectado (modo prueba activo).",
    val productId: String = BuildConfig.VIP_PRODUCT_ID
)

/**
 * Manages real Google Play Billing subscriptions (Billing Library 9.x).
 * Queries the real localized monthly price from Google Play once the app and
 * subscription SKU (`uno_mas_vip_monthly`) are configured in Play Console.
 * Outside Play Store, the UI cleanly falls back to the preview demo mode.
 */
class BillingManager(
    context: Context,
    private val scope: CoroutineScope,
    private val onVerifiedLocalSubscription: (Boolean) -> Unit,
    private val onBillingMessage: (String) -> Unit
) : PurchasesUpdatedListener {
    private val appContext = context.applicationContext
    private val vipProductId: String = BuildConfig.VIP_PRODUCT_ID

    private val _state = MutableStateFlow(BillingUiState())
    val state: StateFlow<BillingUiState> = _state.asStateFlow()

    private var cachedProductDetails: ProductDetails? = null
    private var cachedOfferToken: String? = null

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .build()

    fun startConnection() {
        if (billingClient.isReady) {
            scope.launch { refreshProductsAndPurchases() }
            return
        }
        try {
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                        _state.value = _state.value.copy(
                            isConnected = true,
                            statusNote = "Conectado con Google Play Store."
                        )
                        scope.launch { refreshProductsAndPurchases() }
                    } else {
                        _state.value = _state.value.copy(
                            isConnected = false,
                            productLoaded = false,
                            statusNote = "Google Play no disponible aquí (modo prueba activo)."
                        )
                    }
                }

                override fun onBillingServiceDisconnected() {
                    _state.value = _state.value.copy(
                        isConnected = false,
                        statusNote = "Conexión con Google Play pausada."
                    )
                }
            })
        } catch (e: Exception) {
            Log.w(TAG, "Billing startConnection error: ${e.message}")
            _state.value = _state.value.copy(
                isConnected = false,
                statusNote = "Google Play no disponible en este entorno (modo prueba activo)."
            )
        }
    }

    private suspend fun refreshProductsAndPurchases() {
        try {
            val productList = listOf(
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(vipProductId)
                    .setProductType(BillingClient.ProductType.SUBS)
                    .build()
            )
            val params = QueryProductDetailsParams.newBuilder()
                .setProductList(productList)
                .build()

            val result = withContext(Dispatchers.IO) {
                billingClient.queryProductDetails(params)
            }
            val details = result.productDetailsList?.firstOrNull()
            if (result.billingResult.responseCode == BillingClient.BillingResponseCode.OK && details != null) {
                val offer = details.subscriptionOfferDetails?.firstOrNull()
                val firstPhase = offer?.pricingPhases?.pricingPhaseList?.firstOrNull()
                cachedProductDetails = details
                cachedOfferToken = offer?.offerToken
                _state.value = _state.value.copy(
                    productLoaded = true,
                    localizedPlayPrice = firstPhase?.formattedPrice,
                    statusNote = "Precio real de Google Play cargado."
                )
            } else {
                cachedProductDetails = null
                cachedOfferToken = null
                _state.value = _state.value.copy(
                    productLoaded = false,
                    statusNote = "Suscripción '$vipProductId' aún no publicada en Play Console (modo prueba activo)."
                )
            }

            // Restore active subscriptions on startup
            val purchasesResult = withContext(Dispatchers.IO) {
                billingClient.queryPurchasesAsync(
                    QueryPurchasesParams.newBuilder()
                        .setProductType(BillingClient.ProductType.SUBS)
                        .build()
                )
            }
            if (purchasesResult.billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val activeVip = purchasesResult.purchasesList.any { purchase ->
                    purchase.purchaseState == Purchase.PurchaseState.PURCHASED &&
                        purchase.products.contains(vipProductId)
                }
                purchasesResult.purchasesList.forEach { purchase ->
                    if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED && !purchase.isAcknowledged) {
                        acknowledgePurchase(purchase)
                    }
                }
                _state.value = _state.value.copy(hasActiveSubscription = activeVip)
                if (activeVip) onVerifiedLocalSubscription(true)
            }
        } catch (e: Exception) {
            Log.w(TAG, "refreshProductsAndPurchases failed: ${e.message}")
        }
    }

    fun launchVipPurchase(activity: Activity?) {
        val details = cachedProductDetails
        val token = cachedOfferToken
        if (activity == null || !billingClient.isReady || details == null || token == null) {
            onBillingMessage(
                "La suscripción real se activará al subir el juego y crear '$vipProductId' en Google Play Console. Usa el botón demo para probarla ahora."
            )
            return
        }
        val productDetailsParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .setOfferToken(token)
            .build()
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productDetailsParams))
            .build()
        val res = billingClient.launchBillingFlow(activity, flowParams)
        if (res.responseCode != BillingClient.BillingResponseCode.OK) {
            onBillingMessage("No se pudo abrir Google Play (${res.debugMessage.ifBlank { res.responseCode }}).")
        }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases?.forEach { purchase ->
                    if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED &&
                        purchase.products.contains(vipProductId)
                    ) {
                        scope.launch {
                            acknowledgePurchase(purchase)
                            _state.value = _state.value.copy(hasActiveSubscription = true)
                            onVerifiedLocalSubscription(true)
                            onBillingMessage("👑 ¡Suscripción VIP activa! Gracias por tu apoyo.")
                        }
                    } else if (purchase.purchaseState == Purchase.PurchaseState.PENDING) {
                        onBillingMessage("Tu pago está pendiente en Google Play. Se activará al confirmarse.")
                    }
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                onBillingMessage("Compra cancelada.")
            }
            else -> {
                onBillingMessage("Google Play no completó el pago: ${result.debugMessage.ifBlank { "código ${result.responseCode}" }}")
            }
        }
    }

    private suspend fun acknowledgePurchase(purchase: Purchase) {
        try {
            val params = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()
            withContext(Dispatchers.IO) {
                billingClient.acknowledgePurchase(params)
            }
        } catch (e: Exception) {
            Log.w(TAG, "acknowledgePurchase failed: ${e.message}")
        }
    }

    fun endConnection() {
        try {
            if (billingClient.isReady) billingClient.endConnection()
        } catch (_: Exception) {
        }
    }

    companion object {
        private const val TAG = "BillingManager"
    }
}
