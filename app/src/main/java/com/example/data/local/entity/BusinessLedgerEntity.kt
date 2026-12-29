package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "business_ledger",
    indices = [
        Index(value = ["category"]),
        Index(value = ["campaignId"]),
        Index(value = ["advertiserId"]),
        Index(value = ["timestamp"])
    ]
)
data class BusinessLedgerEntity(
    @PrimaryKey
    val id: String,
    val category: String,
    val direction: String, // INFLOW, OUTFLOW, ALLOCATION, RELEASE
    val amount: Double,
    val referenceId: String,
    val campaignId: String? = null,
    val advertiserId: String? = null,
    val taskId: String? = null,
    val userId: String? = null,
    val description: String,
    val recordedByAdminId: String,
    val timestamp: Long = System.currentTimeMillis()
) {
    companion object {
        const val CAT_ADMIN_CAPITAL = "ADMIN_CAPITAL"
        const val CAT_ADVERTISER_FUNDS = "ADVERTISER_FUNDS"
        const val CAT_RESERVED_USER_REWARDS = "RESERVED_USER_REWARDS"
        const val CAT_APPROVED_USER_REWARDS = "APPROVED_USER_REWARDS"
        const val CAT_PAID_USER_REWARDS = "PAID_USER_REWARDS"
        const val CAT_CAMPAIGN_EXPENSES = "CAMPAIGN_EXPENSES"
        const val CAT_PLATFORM_SERVICE_REVENUE = "PLATFORM_SERVICE_REVENUE"
        const val CAT_OPERATING_EXPENSES = "OPERATING_EXPENSES"
        const val CAT_EMERGENCY_RESERVE = "EMERGENCY_RESERVE"

        const val DIR_INFLOW = "INFLOW"
        const val DIR_OUTFLOW = "OUTFLOW"
        const val DIR_ALLOCATION = "ALLOCATION"
        const val DIR_RELEASE = "RELEASE"
    }
}
