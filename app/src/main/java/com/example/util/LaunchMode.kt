package com.example.util

import java.net.URLDecoder
import java.net.URLEncoder
import kotlin.math.roundToLong

/**
 * Controls TASK FREE Dual Launch operational phases without ever wiping database records
 * or bypassing financial / gateway safeguards.
 */
enum class LaunchMode(
    val key: String,
    val displayLabel: String,
    val shortBadge: String,
    val description: String,
    val isSandboxTestingActive: Boolean,
    val allowsDemoTasks: Boolean,
    val allowsSandboxWithdrawals: Boolean,
    val allowsAdvertiserAcquisition: Boolean,
    val allowsRealFundedCampaignTasks: Boolean
) {
    DEVELOPMENT_MODE(
        key = "DEVELOPMENT_MODE",
        displayLabel = "DEVELOPMENT MODE",
        shortBadge = "DEV MODE",
        description = "Internal engineering & QA mode. Demo tasks (TEST ONLY), sandbox wallet, diagnostics, and advertiser drafts active. Live payouts blocked.",
        isSandboxTestingActive = true,
        allowsDemoTasks = true,
        allowsSandboxWithdrawals = true,
        allowsAdvertiserAcquisition = true,
        allowsRealFundedCampaignTasks = false
    ),
    FREE_TESTING_MODE(
        key = "FREE_TESTING_MODE",
        displayLabel = "FREE TESTING MODE",
        shortBadge = "FREE TESTING • TEST ONLY",
        description = "Mode 1 (Free Technical Launch): Testers browse TEST ONLY demo tasks, test submissions, sandbox wallet & sandbox withdrawals, and advertiser drafts safely.",
        isSandboxTestingActive = true,
        allowsDemoTasks = true,
        allowsSandboxWithdrawals = true,
        allowsAdvertiserAcquisition = true,
        allowsRealFundedCampaignTasks = false
    ),
    ADVERTISER_ACQUISITION_MODE(
        key = "ADVERTISER_ACQUISITION_MODE",
        displayLabel = "ADVERTISER ACQUISITION MODE",
        shortBadge = "ADVERTISER RECRUITMENT",
        description = "Mode 2 (Parallel Advertiser Acquisition): Onboards sponsors, collects campaign drafts & budgets, issues escrow payment instructions, and prepares campaigns before public launch.",
        isSandboxTestingActive = true,
        allowsDemoTasks = true,
        allowsSandboxWithdrawals = true,
        allowsAdvertiserAcquisition = true,
        allowsRealFundedCampaignTasks = false
    ),
    FUNDED_PUBLIC_LAUNCH_MODE(
        key = "FUNDED_PUBLIC_LAUNCH_MODE",
        displayLabel = "FUNDED PUBLIC LAUNCH MODE",
        shortBadge = "FUNDED LIVE",
        description = "Mode 3 (Funded Public Launch): Publishes verified funded advertiser tasks to earners, credits real available balances from isolated pools, and requires live Paystack safeguards for real payouts.",
        isSandboxTestingActive = false,
        allowsDemoTasks = false,
        allowsSandboxWithdrawals = false,
        allowsAdvertiserAcquisition = true,
        allowsRealFundedCampaignTasks = true
    );

    companion object {
        const val SETTING_KEY = "platform_launch_mode"

        fun fromKey(raw: String?): LaunchMode {
            val clean = raw?.trim()?.uppercase().orEmpty()
            return entries.firstOrNull { it.key == clean } ?: FREE_TESTING_MODE
        }
    }
}

data class LaunchReadinessSnapshot(
    val currentMode: LaunchMode,
    val verifiedFundedCampaignsCount: Int,
    val pendingFundingCampaignsCount: Int,
    val gatewayLiveKeysConfigured: Boolean,
    val webhookSecretConfigured: Boolean,
    val productionDisbursementReady: Boolean
)

data class CampaignDraftSpec(
    val taskCategory: String = "Sponsored",
    val description: String = "",
    val instructions: String = "",
    val rewardPerSlot: Double = 0.0,
    val submittedProofRef: String = "",
    val adminNotes: String = ""
) {
    fun encode(): String {
        val pairs = listOf(
            "taskCategory" to taskCategory.trim().ifBlank { "Sponsored" },
            "description" to description.trim(),
            "instructions" to instructions.trim(),
            "rewardPerSlot" to rewardPerSlot.toString(),
            "submittedProofRef" to submittedProofRef.trim(),
            "adminNotes" to adminNotes.trim()
        ).joinToString("&") { (k, v) ->
            "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
        }
        return "$PREFIX$pairs"
    }

    companion object {
        private const val PREFIX = "DRAFT_SPEC|"

        fun decode(raw: String?, fallbackPool: Double = 0.0, fallbackSlots: Int = 1): CampaignDraftSpec {
            val trimmed = raw?.trim().orEmpty()
            if (!trimmed.startsWith(PREFIX)) {
                val perSlot = if (fallbackSlots > 0 && fallbackPool > 0.0) {
                    ((fallbackPool / fallbackSlots) * 100.0).roundToLong() / 100.0
                } else 0.0
                return CampaignDraftSpec(
                    rewardPerSlot = perSlot,
                    adminNotes = trimmed
                )
            }
            val payload = trimmed.removePrefix(PREFIX)
            return runCatching {
                if (payload.startsWith("{")) {
                    // Legacy JSON payload fallback via reflection when running on Android runtime
                    val jsonCls = Class.forName("org.json.JSONObject")
                    val obj = jsonCls.getConstructor(String::class.java).newInstance(payload)
                    val optStr = jsonCls.getMethod("optString", String::class.java, String::class.java)
                    val optDbl = jsonCls.getMethod("optDouble", String::class.java, Double::class.javaPrimitiveType)
                    CampaignDraftSpec(
                        taskCategory = (optStr.invoke(obj, "taskCategory", "Sponsored") as? String)?.ifBlank { "Sponsored" } ?: "Sponsored",
                        description = (optStr.invoke(obj, "description", "") as? String).orEmpty(),
                        instructions = (optStr.invoke(obj, "instructions", "") as? String).orEmpty(),
                        rewardPerSlot = (optDbl.invoke(obj, "rewardPerSlot", 0.0) as? Double) ?: 0.0,
                        submittedProofRef = (optStr.invoke(obj, "submittedProofRef", "") as? String).orEmpty(),
                        adminNotes = (optStr.invoke(obj, "adminNotes", "") as? String).orEmpty()
                    )
                } else {
                    val map = payload.split("&")
                        .mapNotNull { part ->
                            val idx = part.indexOf('=')
                            if (idx <= 0) null
                            else {
                                URLDecoder.decode(part.substring(0, idx), "UTF-8") to
                                    URLDecoder.decode(part.substring(idx + 1), "UTF-8")
                            }
                        }
                        .toMap()
                    CampaignDraftSpec(
                        taskCategory = map["taskCategory"]?.ifBlank { "Sponsored" } ?: "Sponsored",
                        description = map["description"].orEmpty(),
                        instructions = map["instructions"].orEmpty(),
                        rewardPerSlot = map["rewardPerSlot"]?.toDoubleOrNull() ?: 0.0,
                        submittedProofRef = map["submittedProofRef"].orEmpty(),
                        adminNotes = map["adminNotes"].orEmpty()
                    )
                }
            }.getOrElse {
                CampaignDraftSpec(adminNotes = trimmed)
            }
        }
    }
}

data class CampaignBudgetBreakdown(
    val grossDeposit: Double,
    val serviceFeeRate: Double,
    val serviceFeeAmount: Double,
    val rewardPoolAllocated: Double,
    val maxRewardPerSlot: Double
) {
    companion object {
        fun calculate(
            grossDeposit: Double,
            targetSlots: Int,
            serviceFeeRate: Double = 0.15
        ): CampaignBudgetBreakdown {
            val cleanGross = ((grossDeposit.coerceAtLeast(0.0)) * 100.0).roundToLong() / 100.0
            val cleanFee = ((cleanGross * serviceFeeRate) * 100.0).roundToLong() / 100.0
            val cleanPool = ((cleanGross - cleanFee).coerceAtLeast(0.0) * 100.0).roundToLong() / 100.0
            val maxPerSlot = if (targetSlots > 0) {
                ((cleanPool / targetSlots) * 100.0).roundToLong() / 100.0
            } else 0.0
            return CampaignBudgetBreakdown(
                grossDeposit = cleanGross,
                serviceFeeRate = serviceFeeRate,
                serviceFeeAmount = cleanFee,
                rewardPoolAllocated = cleanPool,
                maxRewardPerSlot = maxPerSlot
            )
        }
    }
}

