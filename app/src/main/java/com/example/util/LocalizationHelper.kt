package com.example.util

/**
 * Supported UI languages for TASK FREE
 */
enum class AppLanguage(val code: String, val displayName: String, val flag: String) {
    ENGLISH("en", "English", "🇬🇧"),
    HAUSA("ha", "Hausa", "🇳🇬");

    companion object {
        fun fromCode(code: String?): AppLanguage {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ENGLISH
        }
    }
}

/**
 * Real bilingual localization helper supporting English and Hausa
 */
object LocalizationHelper {

    private val translations = mapOf(
        "home" to mapOf(
            AppLanguage.ENGLISH to "Home",
            AppLanguage.HAUSA to "Babban Shafi"
        ),
        "tasks" to mapOf(
            AppLanguage.ENGLISH to "Tasks",
            AppLanguage.HAUSA to "Ayyuka"
        ),
        "my_tasks" to mapOf(
            AppLanguage.ENGLISH to "My Tasks",
            AppLanguage.HAUSA to "Ayyuka na"
        ),
        "wallet" to mapOf(
            AppLanguage.ENGLISH to "Wallet",
            AppLanguage.HAUSA to "Asusun Kuɗi"
        ),
        "profile" to mapOf(
            AppLanguage.ENGLISH to "Profile",
            AppLanguage.HAUSA to "Bayanai na"
        ),
        "available_tasks" to mapOf(
            AppLanguage.ENGLISH to "Available Tasks Feed",
            AppLanguage.HAUSA to "Ayyukan da ke Akwai"
        ),
        "claim" to mapOf(
            AppLanguage.ENGLISH to "Claim",
            AppLanguage.HAUSA to "Karɓa"
        ),
        "under_review" to mapOf(
            AppLanguage.ENGLISH to "Under Review",
            AppLanguage.HAUSA to "Ana Dubawa"
        ),
        "total_earned" to mapOf(
            AppLanguage.ENGLISH to "Lifetime Earned",
            AppLanguage.HAUSA to "Jimlar da aka Samu"
        ),
        "system_connected" to mapOf(
            AppLanguage.ENGLISH to "System Connected & Secured",
            AppLanguage.HAUSA to "Haɗin Tsarin Yana Aiki & Kariya"
        ),
        "instant_payout" to mapOf(
            AppLanguage.ENGLISH to "Instant Payout",
            AppLanguage.HAUSA to "Biya Kai Tsaye"
        ),
        "hello" to mapOf(
            AppLanguage.ENGLISH to "Hello",
            AppLanguage.HAUSA to "Sannu"
        ),
        "verified_earner" to mapOf(
            AppLanguage.ENGLISH to "Verified Earner",
            AppLanguage.HAUSA to "Wanda aka Tabbatar"
        ),
        "withdraw" to mapOf(
            AppLanguage.ENGLISH to "Withdraw",
            AppLanguage.HAUSA to "Cire Kuɗi"
        ),
        "ledger" to mapOf(
            AppLanguage.ENGLISH to "Ledger",
            AppLanguage.HAUSA to "Littafin Kuɗi"
        ),
        "referrals" to mapOf(
            AppLanguage.ENGLISH to "Referrals",
            AppLanguage.HAUSA to "Gayyato Abokai"
        ),
        "support" to mapOf(
            AppLanguage.ENGLISH to "Support",
            AppLanguage.HAUSA to "Tallafi"
        ),
        "recent_txns" to mapOf(
            AppLanguage.ENGLISH to "Recent Transactions",
            AppLanguage.HAUSA to "Mu'amalolin Baya-bayan nan"
        ),
        "see_all" to mapOf(
            AppLanguage.ENGLISH to "See All",
            AppLanguage.HAUSA to "Duba Duka"
        ),
        "start_task" to mapOf(
            AppLanguage.ENGLISH to "Start Task",
            AppLanguage.HAUSA to "Fara Aiki"
        ),
        "completed_details" to mapOf(
            AppLanguage.ENGLISH to "Your Answer / Completed Details",
            AppLanguage.HAUSA to "Amsarka / Cikakkun Bayanan da aka Kammala"
        ),
        "pick_photo" to mapOf(
            AppLanguage.ENGLISH to "Select Proof Image from Device",
            AppLanguage.HAUSA to "Zaɓi Hoton Tabbaci daga Na'ura"
        ),
        "search_tasks" to mapOf(
            AppLanguage.ENGLISH to "Search tasks by title or category...",
            AppLanguage.HAUSA to "Nemo ayyuka ko rukuni..."
        ),
        "all" to mapOf(
            AppLanguage.ENGLISH to "All",
            AppLanguage.HAUSA to "Duka"
        ),
        "surveys" to mapOf(
            AppLanguage.ENGLISH to "Surveys",
            AppLanguage.HAUSA to "Binciken Ra'ayi"
        ),
        "data_entry" to mapOf(
            AppLanguage.ENGLISH to "Data Entry",
            AppLanguage.HAUSA to "Shigar da Bayanai"
        ),
        "app_testing" to mapOf(
            AppLanguage.ENGLISH to "App Testing",
            AppLanguage.HAUSA to "Gwada Manhaja"
        ),
        "research" to mapOf(
            AppLanguage.ENGLISH to "Research",
            AppLanguage.HAUSA to "Bincike"
        ),
        "social_content" to mapOf(
            AppLanguage.ENGLISH to "Social/Content",
            AppLanguage.HAUSA to "Kafofin Sadarwa"
        ),
        "available_balance" to mapOf(
            AppLanguage.ENGLISH to "Available Balance",
            AppLanguage.HAUSA to "Kuɗin da ke Akwai"
        ),
        "pending_balance" to mapOf(
            AppLanguage.ENGLISH to "Pending Balance",
            AppLanguage.HAUSA to "Kuɗi Masu Jiran Amincewa"
        ),
        "request_withdrawal" to mapOf(
            AppLanguage.ENGLISH to "Request Withdrawal",
            AppLanguage.HAUSA to "Nemi Cire Kuɗi"
        ),
        "payout_history" to mapOf(
            AppLanguage.ENGLISH to "Payout History",
            AppLanguage.HAUSA to "Tarihin Cire Kuɗi"
        ),
        "status_approved" to mapOf(
            AppLanguage.ENGLISH to "Approved",
            AppLanguage.HAUSA to "An Amince"
        ),
        "status_rejected" to mapOf(
            AppLanguage.ENGLISH to "Rejected",
            AppLanguage.HAUSA to "An Ƙi"
        ),
        "status_pending" to mapOf(
            AppLanguage.ENGLISH to "Under Review",
            AppLanguage.HAUSA to "Ana Dubawa"
        ),
        "language_settings" to mapOf(
            AppLanguage.ENGLISH to "Language & Region",
            AppLanguage.HAUSA to "Harshe da Yanki"
        ),
        "language_subtitle" to mapOf(
            AppLanguage.ENGLISH to "Switch between English and Hausa",
            AppLanguage.HAUSA to "Sauya tsakanin Turanci da Harshen Hausa"
        ),
        "sign_out" to mapOf(
            AppLanguage.ENGLISH to "Sign Out of Account",
            AppLanguage.HAUSA to "Fita daga Asusun"
        ),
        "confirm" to mapOf(
            AppLanguage.ENGLISH to "Confirm",
            AppLanguage.HAUSA to "Tabbatar"
        ),
        "cancel" to mapOf(
            AppLanguage.ENGLISH to "Cancel",
            AppLanguage.HAUSA to "Soke"
        ),
        "security_pin" to mapOf(
            AppLanguage.ENGLISH to "Security PIN",
            AppLanguage.HAUSA to "Lambar Tsaro (PIN)"
        ),
        "bank_account" to mapOf(
            AppLanguage.ENGLISH to "Bank Account",
            AppLanguage.HAUSA to "Asusun Banki"
        ),
        "withdraw_title" to mapOf(
            AppLanguage.ENGLISH to "Withdraw to Nigerian Bank",
            AppLanguage.HAUSA to "Cire Kuɗi zuwa Asusun Banki"
        ),
        "withdraw_subtitle" to mapOf(
            AppLanguage.ENGLISH to "Disbursement Gateway payout to any commercial or microfinance bank",
            AppLanguage.HAUSA to "Tura kuɗi kai tsaye zuwa kowane bankin kasuwanci ko microfinance"
        ),
        "select_bank" to mapOf(
            AppLanguage.ENGLISH to "Select Destination Bank *",
            AppLanguage.HAUSA to "Zaɓi Banki *"
        ),
        "account_number" to mapOf(
            AppLanguage.ENGLISH to "10-Digit NUBAN Account Number *",
            AppLanguage.HAUSA to "Lambar Asusun Banki (NUBAN) mai lamba 10 *"
        ),
        "account_holder" to mapOf(
            AppLanguage.ENGLISH to "Verified Account Name",
            AppLanguage.HAUSA to "Sunan Mai Asusu da aka Tabbatar"
        ),
        "withdrawal_amount" to mapOf(
            AppLanguage.ENGLISH to "Withdrawal Amount (₦) *",
            AppLanguage.HAUSA to "Adadin Kuɗin da za a Cire (₦) *"
        ),
        "submit_payout" to mapOf(
            AppLanguage.ENGLISH to "Confirm & Submit Payout Request",
            AppLanguage.HAUSA to "Tabbatar & Nemi Biyan Kuɗi"
        ),
        "min_payout_badge" to mapOf(
            AppLanguage.ENGLISH to "Min Payout: ₦2,000.00",
            AppLanguage.HAUSA to "Mafi Ƙanƙanta: ₦2,000.00"
        ),
        "no_past_withdrawals" to mapOf(
            AppLanguage.ENGLISH to "No past withdrawal requests.",
            AppLanguage.HAUSA to "Babu tarihin cire kuɗi a baya."
        ),
        "easy_tasks" to mapOf(
            AppLanguage.ENGLISH to "Easy Tasks",
            AppLanguage.HAUSA to "Ayyuka Masu Sauƙi"
        ),
        "skill_tasks" to mapOf(
            AppLanguage.ENGLISH to "Skill Tasks",
            AppLanguage.HAUSA to "Ayyukan Ƙwarewa"
        ),
        "all_tasks" to mapOf(
            AppLanguage.ENGLISH to "All Tasks",
            AppLanguage.HAUSA to "Dukkan Ayyuka"
        ),
        "easy_tasks_subtitle" to mapOf(
            AppLanguage.ENGLISH to "Voice, video, photo & quiz tasks — no formal schooling needed",
            AppLanguage.HAUSA to "Ayyukan murya, bidiyo, hoto da tambayoyi — ba sai an yi boko ba"
        ),
        "watch_earn" to mapOf(
            AppLanguage.ENGLISH to "Watch & Earn",
            AppLanguage.HAUSA to "Kalla & Samu"
        ),
        "answer_earn" to mapOf(
            AppLanguage.ENGLISH to "Answer & Earn",
            AppLanguage.HAUSA to "Amsa & Samu"
        ),
        "voice_tasks" to mapOf(
            AppLanguage.ENGLISH to "Voice Tasks",
            AppLanguage.HAUSA to "Ayyukan Murya"
        ),
        "photo_tasks" to mapOf(
            AppLanguage.ENGLISH to "Photo Tasks",
            AppLanguage.HAUSA to "Ayyukan Hoto"
        ),
        "simple_surveys" to mapOf(
            AppLanguage.ENGLISH to "Simple Surveys",
            AppLanguage.HAUSA to "Tambayoyi Masu Sauƙi"
        ),
        "educational_games" to mapOf(
            AppLanguage.ENGLISH to "Educational Games",
            AppLanguage.HAUSA to "Wasannin Ilmantarwa"
        ),
        "listen_answer" to mapOf(
            AppLanguage.ENGLISH to "Listen & Answer",
            AppLanguage.HAUSA to "Saurara & Amsa"
        ),
        "how_it_works_title" to mapOf(
            AppLanguage.ENGLISH to "HOW TASK FREE WORKS",
            AppLanguage.HAUSA to "YADDA TASK FREE KE AIKI"
        ),
        "how_task_free_works" to mapOf(
            AppLanguage.ENGLISH to "How TASK FREE Works",
            AppLanguage.HAUSA to "Yadda TASK FREE Ke Aiki"
        ),
        "how_it_works_subtitle" to mapOf(
            AppLanguage.ENGLISH to "Step-by-step Hausa & English guide with voice help",
            AppLanguage.HAUSA to "Jagora mai sauƙi da hotuna da muryar Hausa"
        ),
        "education_center_desc" to mapOf(
            AppLanguage.ENGLISH to "Easy Hausa & English guides with voice help for every task",
            AppLanguage.HAUSA to "Jagora cikin Hausa da Turanci tare da taimakon murya ga kowane aiki"
        ),
        "listen_instructions" to mapOf(
            AppLanguage.ENGLISH to "Listen to Audio Guide",
            AppLanguage.HAUSA to "Saurari Bayani da Murya"
        ),
        "stop_audio" to mapOf(
            AppLanguage.ENGLISH to "Stop Audio",
            AppLanguage.HAUSA to "Tsayar da Murya"
        ),
        "low_data_mode" to mapOf(
            AppLanguage.ENGLISH to "Low-Data Mode",
            AppLanguage.HAUSA to "Yanayin Rage Data"
        ),
        "low_data_subtitle" to mapOf(
            AppLanguage.ENGLISH to "No autoplay • compressed visuals • audio priority",
            AppLanguage.HAUSA to "Ba bidiyo kai tsaye • ƙananan hotuna • fifita murya"
        ),
        "low_data_desc" to mapOf(
            AppLanguage.ENGLISH to "Save mobile data: disable autoplay and reduce large media previews",
            AppLanguage.HAUSA to "Ajiye data: hana bidiyo farawa da kansa da rage nauyin hotuna"
        ),
        "reward_transparency" to mapOf(
            AppLanguage.ENGLISH to "Reward Transparency",
            AppLanguage.HAUSA to "Bayanan Lada a Bayyane"
        ),
        "sponsor_source" to mapOf(
            AppLanguage.ENGLISH to "Sponsor / Funding",
            AppLanguage.HAUSA to "Mai Ɗaukar Nauyi"
        ),
        "budget_remaining" to mapOf(
            AppLanguage.ENGLISH to "Funded Budget Left",
            AppLanguage.HAUSA to "Kuɗin Lada da ya Rage"
        ),
        "data_usage" to mapOf(
            AppLanguage.ENGLISH to "Estimated Data",
            AppLanguage.HAUSA to "Kimanin Data"
        ),
        "approval_conditions" to mapOf(
            AppLanguage.ENGLISH to "Approval Conditions",
            AppLanguage.HAUSA to "Sharuɗɗan Amincewa"
        ),
        "submit_task" to mapOf(
            AppLanguage.ENGLISH to "Submit For Review",
            AppLanguage.HAUSA to "Aika don Dubawa"
        ),
        "hausa_explanation" to mapOf(
            AppLanguage.ENGLISH to "Hausa Explanation",
            AppLanguage.HAUSA to "Bayani da Hausa"
        ),
        "english_explanation" to mapOf(
            AppLanguage.ENGLISH to "English Explanation",
            AppLanguage.HAUSA to "Bayani da Turanci"
        ),
        "record_voice" to mapOf(
            AppLanguage.ENGLISH to "Record Hausa Voice",
            AppLanguage.HAUSA to "Naɗi Muryar Hausa"
        ),
        "stop_recording" to mapOf(
            AppLanguage.ENGLISH to "Stop Recording",
            AppLanguage.HAUSA to "Tsayar da Naɗa"
        ),
        "privacy_notice_photo" to mapOf(
            AppLanguage.ENGLISH to "Privacy Notice: Never take photos of people's faces, ID cards, or bank details.",
            AppLanguage.HAUSA to "Kariya: Kada ku ɗauki hoton fuskar mutum, katin shaida, ko bayanan banki."
        ),
        "photo_privacy_notice" to mapOf(
            AppLanguage.ENGLISH to "Privacy Notice: Never take photos of people's faces, ID cards, or bank details.",
            AppLanguage.HAUSA to "Kariya: Kada ku ɗauki hoton fuskar mutum, katin shaida, ko bayanan banki."
        ),
        "marketplace_title" to mapOf(
            AppLanguage.ENGLISH to "Task Marketplace",
            AppLanguage.HAUSA to "Kasuwar Ayyuka"
        ),
        "marketplace_subtitle" to mapOf(
            AppLanguage.ENGLISH to "Complete funded Easy Tasks or Skill Tasks — rewards paid after verification",
            AppLanguage.HAUSA to "Kammala ayyuka masu sauƙi ko na ƙwarewa — ana biyan lada bayan dubawa"
        ),
        "browse_tasks" to mapOf(
            AppLanguage.ENGLISH to "Browse Tasks",
            AppLanguage.HAUSA to "Duba Ayyuka"
        ),
        "recommended_tasks" to mapOf(
            AppLanguage.ENGLISH to "Recommended Tasks",
            AppLanguage.HAUSA to "Ayyukan da aka Ba da Shawara"
        ),
        "view_all" to mapOf(
            AppLanguage.ENGLISH to "View All",
            AppLanguage.HAUSA to "Duba Duka"
        )
    )

    fun get(key: String, language: AppLanguage, fallback: String? = null): String {
        val translated = translations[key]?.get(language)
        if (translated != null) return translated
        val englishFallback = translations[key]?.get(AppLanguage.ENGLISH)
        if (englishFallback != null) return englishFallback
        return fallback ?: key
    }
}
