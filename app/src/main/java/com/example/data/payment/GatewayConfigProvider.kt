package com.example.data.payment

import com.example.BuildConfig

/**
 * Provides runtime payment gateway configuration injected via BuildConfig (.env / AI Studio Secrets).
 * Never stores hardcoded secrets and never returns raw secret strings to UI layers.
 */
object GatewayConfigProvider {

    fun secretKeyOrNull(): String? = BuildConfig.PAYMENT_PROVIDER_SECRET_KEY.trim().takeIf { it.isNotEmpty() }

    fun publicKeyOrNull(): String? = BuildConfig.PAYMENT_PROVIDER_PUBLIC_KEY.trim().takeIf { it.isNotEmpty() }

    fun webhookSecretOrNull(): String? = BuildConfig.PAYMENT_PROVIDER_WEBHOOK_SECRET.trim().takeIf { it.isNotEmpty() }

    fun currentConfig(): PaymentGatewayConfig {
        return PaymentGatewayService.getGatewayConfig(
            secretKey = secretKeyOrNull(),
            publicKey = publicKeyOrNull(),
            webhookSecret = webhookSecretOrNull()
        )
    }

    fun isLiveConfigured(): Boolean = currentConfig().isLiveMode
}
