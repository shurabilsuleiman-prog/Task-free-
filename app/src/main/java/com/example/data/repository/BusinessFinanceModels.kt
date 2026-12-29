package com.example.data.repository

/**
 * 10-Category Business Financial Accounting & P&L Summary.
 *
 * Strictly separates liabilities, escrow funds, capital injections, and reserves from true operating profit:
 * - Categories 1, 2, 3, 4, 9 are NEVER counted as business revenue or profit.
 * - Category 10 (Net Business Profit / Loss) = Platform Service Revenue (Cat 7) - Operating Expenses (Cat 8).
 */
data class BusinessAccountingSummary(
    // 1. Admin Capital (Owner / Treasury Capital Injections - NOT Profit)
    val adminCapitalTotal: Double = 0.0,
    // 2. Advertiser Funds (Escrow Deposits + Active Unspent Campaign Pools - Liability/Escrow, NOT Profit)
    val advertiserEscrowFundsTotal: Double = 0.0,
    // 3. Reserved User Rewards (Pending/Under-Review Submission Escrow - Liability)
    val reservedUserRewardsTotal: Double = 0.0,
    // 4. Approved User Rewards (Available Unpaid Balances + Processing Payouts + Historical Approved)
    val approvedUserRewardsUnpaidTotal: Double = 0.0,
    val totalApprovedRewardsLifetime: Double = 0.0,
    // 5. Paid User Rewards (Settled Bank Payouts)
    val paidUserRewardsTotal: Double = 0.0,
    // 6. Campaign Expenses (Approved Rewards Deducted from Campaign Pools / Task Disbursements)
    val campaignExpensesTotal: Double = 0.0,
    // 7. Platform Service Revenue (Verified Campaign Service Fees + Withdrawal Fees + Ledger Revenue)
    val platformServiceRevenueTotal: Double = 0.0,
    val campaignServiceFeesTotal: Double = 0.0,
    val withdrawalFeesTotal: Double = 0.0,
    // 8. Operating Expenses (Hosting, SMS/Data, Staff, Compliance, Gateway Charges)
    val operatingExpensesTotal: Double = 0.0,
    // 9. Emergency Reserve (Ring-Fenced Liquidity Buffer - NOT Spendable Profit)
    val emergencyReserveTotal: Double = 0.0,
    // 10. Net Business Profit / Loss = Category 7 (Platform Service Revenue) - Category 8 (Operating Expenses)
    val netBusinessProfitLoss: Double = 0.0,
    // Computed Solvency / Coverage Metrics
    val totalUserLiabilities: Double = 0.0,
    val totalLiquidityBacked: Double = 0.0,
    val solvencyBuffer: Double = 0.0,
    // Operational Counts
    val totalAdvertisers: Int = 0,
    val approvedAdvertisers: Int = 0,
    val activeCampaignsCount: Int = 0,
    val totalCampaignsCount: Int = 0
)

enum class BusinessReportType(val title: String, val filePrefix: String) {
    CAMPAIGN_EXPENSES("Campaign Expenses Report", "CampaignExpenses"),
    ADVERTISER_PAYMENTS("Advertiser Payments & Escrow Report", "AdvertiserPayments"),
    ADMIN_INVESTMENT("Admin Capital & Investment Records", "AdminCapital"),
    PLATFORM_REVENUE("Platform Service Revenue Report", "PlatformRevenue"),
    PROFIT_AND_LOSS("10-Category Profit & Loss (P&L) Report", "BusinessPnL")
}
