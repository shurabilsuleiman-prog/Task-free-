package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.entity.AdvertiserEntity
import com.example.data.local.entity.AppErrorLogEntity
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.BankAccountEntity
import com.example.data.local.entity.BusinessLedgerEntity
import com.example.data.local.entity.CampaignEntity
import com.example.data.local.entity.NotificationEntity
import com.example.data.local.entity.ReferralEntity
import com.example.data.local.entity.SupportTicketEntity
import com.example.data.local.entity.SystemSettingEntity
import com.example.data.local.entity.TaskCategoryEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TaskSubmissionEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.WalletEntity
import com.example.data.local.entity.WithdrawalEntity
import com.example.data.repository.AdminAnalyticsData
import com.example.data.repository.AdminUserDetails
import com.example.data.repository.BusinessAccountingSummary
import com.example.data.repository.PasswordResetChallenge
import com.example.data.repository.TaskFreeRepository
import com.example.util.AppErrorLogger
import com.example.util.AppLanguage
import com.example.util.LaunchMode
import com.example.util.LaunchReadinessSnapshot
import com.example.util.SecurityUtils
import com.example.util.TaskModelValidator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TaskFreeViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    val repository = TaskFreeRepository(db)

    // Current Authenticated User (Earner)
    private val _currentUser = MutableStateFlow<UserEntity?>(null)
    val currentUser: StateFlow<UserEntity?> = _currentUser.asStateFlow()

    // Explicit logout guard prevents auto-relogin from demo observer
    private var explicitlyLoggedOut = false

    // Current Authenticated Admin
    private val _currentAdmin = MutableStateFlow<UserEntity?>(null)
    val currentAdmin: StateFlow<UserEntity?> = _currentAdmin.asStateFlow()

    // Active Navigation Screen Route
    private val _currentRoute = MutableStateFlow("home")
    val currentRoute: StateFlow<String> = _currentRoute.asStateFlow()

    fun navigateTo(route: String) {
        _currentRoute.value = route
    }

    // Language Support (English / Hausa) & Low-Data Mode
    private val _currentLanguage = MutableStateFlow(AppLanguage.ENGLISH)
    val currentLanguage: StateFlow<AppLanguage> = _currentLanguage.asStateFlow()

    private val _lowDataMode = MutableStateFlow(false)
    val lowDataMode: StateFlow<Boolean> = _lowDataMode.asStateFlow()

    fun setLanguage(language: AppLanguage) {
        _currentLanguage.value = language
        viewModelScope.launch {
            repository.updateUserAccessibilityPreferences(
                userId = _currentUser.value?.id,
                preferredLanguage = language.code,
                lowDataMode = _lowDataMode.value
            ).onSuccess { updated ->
                if (updated != null) _currentUser.value = updated
            }
        }
    }

    fun toggleLanguage() {
        val next = if (_currentLanguage.value == AppLanguage.ENGLISH) {
            AppLanguage.HAUSA
        } else {
            AppLanguage.ENGLISH
        }
        setLanguage(next)
    }

    fun setLowDataMode(enabled: Boolean) {
        _lowDataMode.value = enabled
        viewModelScope.launch {
            repository.updateUserAccessibilityPreferences(
                userId = _currentUser.value?.id,
                preferredLanguage = _currentLanguage.value.code,
                lowDataMode = enabled
            ).onSuccess { updated ->
                if (updated != null) _currentUser.value = updated
            }
        }
    }

    fun toggleLowDataMode() {
        setLowDataMode(!_lowDataMode.value)
    }

    // Selected Task for Details
    private val _selectedTask = MutableStateFlow<TaskEntity?>(null)
    val selectedTask: StateFlow<TaskEntity?> = _selectedTask.asStateFlow()

    fun selectTask(task: TaskEntity?) {
        _selectedTask.value = task
    }

    // Selected Submission for Status / Review
    private val _selectedSubmission = MutableStateFlow<TaskSubmissionEntity?>(null)
    val selectedSubmission: StateFlow<TaskSubmissionEntity?> = _selectedSubmission.asStateFlow()

    fun selectSubmission(submission: TaskSubmissionEntity?) {
        _selectedSubmission.value = submission
    }

    // Task Marketplace Filters (E13 + Easy Tasks / Skill Tasks)
    private val _taskSearchQuery = MutableStateFlow("")
    val taskSearchQuery: StateFlow<String> = _taskSearchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    // Mode: "ALL", "EASY", "SKILL"
    private val _selectedTaskModeFilter = MutableStateFlow("ALL")
    val selectedTaskModeFilter: StateFlow<String> = _selectedTaskModeFilter.asStateFlow()

    // Easy subtype filter: "ALL" or one of TaskEntity.EASY_*
    private val _selectedEasySubtypeFilter = MutableStateFlow("ALL")
    val selectedEasySubtypeFilter: StateFlow<String> = _selectedEasySubtypeFilter.asStateFlow()

    // Sorting: "NEWEST", "HIGHEST_REWARD", "CLOSING_SOON"
    private val _taskSortOption = MutableStateFlow("NEWEST")
    val taskSortOption: StateFlow<String> = _taskSortOption.asStateFlow()

    // Reward Range: "ALL", "UNDER_1000", "1000_2000", "ABOVE_2000"
    private val _selectedRewardRange = MutableStateFlow("ALL")
    val selectedRewardRange: StateFlow<String> = _selectedRewardRange.asStateFlow()

    // Estimated time filter (minutes): null means no limit
    private val _maxEstimatedMinutes = MutableStateFlow<Int?>(null)
    val maxEstimatedMinutes: StateFlow<Int?> = _maxEstimatedMinutes.asStateFlow()

    fun setSearchQuery(query: String) {
        _taskSearchQuery.value = query
    }

    fun setCategory(category: String) {
        _selectedCategory.value = category
    }

    fun setTaskModeFilter(mode: String) {
        _selectedTaskModeFilter.value = mode
        if (mode != "EASY") {
            _selectedEasySubtypeFilter.value = "ALL"
        }
    }

    fun setEasySubtypeFilter(subtype: String) {
        _selectedEasySubtypeFilter.value = subtype
    }

    fun setTaskSortOption(sortOption: String) {
        _taskSortOption.value = sortOption
    }

    fun setRewardRange(range: String) {
        _selectedRewardRange.value = range
    }

    fun setMaxEstimatedMinutes(maxMinutes: Int?) {
        _maxEstimatedMinutes.value = maxMinutes
    }

    // Supported Nigerian Banks (synced with Paystack GET /bank when configured)
    private val _supportedBanks = MutableStateFlow(SecurityUtils.NIGERIAN_BANKS)
    val supportedBanks: StateFlow<List<SecurityUtils.BankInfo>> = _supportedBanks.asStateFlow()

    init {
        viewModelScope.launch {
            repository.fetchSupportedNigerianBanks().onSuccess { banks ->
                if (banks.isNotEmpty()) _supportedBanks.value = banks
            }
        }
    }

    // Active Tasks Flow
    val allActiveTasks: StateFlow<List<TaskEntity>> = repository.getActiveTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val systemSettings: StateFlow<List<SystemSettingEntity>> = repository.getSystemSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentLaunchMode: StateFlow<LaunchMode> = systemSettings
        .map { settings ->
            LaunchMode.fromKey(settings.firstOrNull { it.key == LaunchMode.SETTING_KEY }?.value)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LaunchMode.FREE_TESTING_MODE)

    val modeScopedActiveTasks: StateFlow<List<TaskEntity>> = combine(allActiveTasks, currentLaunchMode) { tasks, mode ->
        if (mode == LaunchMode.FUNDED_PUBLIC_LAUNCH_MODE) {
            tasks.filter { !it.isDemoTask }
        } else {
            tasks
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Filtered & Sorted Tasks (E13 + Easy/Skill Mode & Bilingual Search)
    val filteredTasks: StateFlow<List<TaskEntity>> = combine(
        modeScopedActiveTasks,
        _taskSearchQuery,
        _selectedCategory,
        _taskSortOption,
        combine(
            _selectedRewardRange,
            _maxEstimatedMinutes,
            _selectedTaskModeFilter,
            _selectedEasySubtypeFilter
        ) { range, maxMins, modeFilter, easySubtype ->
            listOf(range, maxMins, modeFilter, easySubtype)
        }
    ) { tasks, query, category, sortOption, extra ->
        val rewardRange = extra[0] as String
        val maxMins = extra[1] as Int?
        val modeFilter = extra[2] as String
        val easySubtype = extra[3] as String

        val filtered = tasks.filter { task ->
            val matchesMode = when (modeFilter) {
                "EASY" -> task.isEasyTask()
                "SKILL" -> !task.isEasyTask()
                else -> true
            }

            val matchesEasySubtype = easySubtype == "ALL" ||
                task.easyTaskType.equals(easySubtype, ignoreCase = true)

            val matchesCategory = category == "All" ||
                (category == "Easy Tasks" && task.isEasyTask()) ||
                task.category.equals(category, ignoreCase = true) ||
                (category.equals("Social Media", ignoreCase = true) && task.category.contains("Social", ignoreCase = true))

            val matchesQuery = query.isBlank() ||
                task.title.contains(query, ignoreCase = true) ||
                task.hausaTitle.contains(query, ignoreCase = true) ||
                task.description.contains(query, ignoreCase = true) ||
                task.hausaDescription.contains(query, ignoreCase = true) ||
                task.category.contains(query, ignoreCase = true) ||
                task.sponsorName.contains(query, ignoreCase = true) ||
                task.requirements.contains(query, ignoreCase = true) ||
                task.instructions.contains(query, ignoreCase = true)

            val matchesReward = when (rewardRange) {
                "UNDER_1000" -> task.reward < 1000.0
                "1000_2000" -> task.reward in 1000.0..2000.0
                "ABOVE_2000" -> task.reward > 2000.0
                else -> true
            }

            val matchesDuration = maxMins == null || task.estimatedMinutes <= maxMins

            matchesMode && matchesEasySubtype && matchesCategory && matchesQuery && matchesReward && matchesDuration
        }

        when (sortOption) {
            "HIGHEST_REWARD" -> filtered.sortedByDescending { it.reward }
            "CLOSING_SOON" -> filtered.sortedBy { it.deadline }
            else -> filtered.sortedByDescending { it.createdAt }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // User Submissions
    @OptIn(ExperimentalCoroutinesApi::class)
    val userSubmissions: StateFlow<List<TaskSubmissionEntity>> = _currentUser.flatMapLatest { user ->
        if (user == null) flowOf(emptyList())
        else repository.getUserSubmissions(user.id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // My Tasks Filter State
    private val _myTasksFilter = MutableStateFlow("All")
    val myTasksFilter: StateFlow<String> = _myTasksFilter.asStateFlow()

    fun setMyTasksFilter(filter: String) {
        _myTasksFilter.value = filter
    }

    val filteredUserSubmissions: StateFlow<List<TaskSubmissionEntity>> = combine(
        userSubmissions,
        _myTasksFilter
    ) { subs, filter ->
        if (filter == "All") subs
        else subs.filter { it.status.equals(filter, ignoreCase = true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Wallet, Submissions & Notifications of Current User
    @OptIn(ExperimentalCoroutinesApi::class)
    val userWallet: StateFlow<WalletEntity?> = _currentUser.flatMapLatest { user ->
        if (user == null) flowOf(null)
        else repository.observeWallet(user.id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val userTransactions: StateFlow<List<TransactionEntity>> = _currentUser.flatMapLatest { user ->
        if (user == null) flowOf(emptyList())
        else repository.getTransactions(user.id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val userWithdrawals: StateFlow<List<WithdrawalEntity>> = _currentUser.flatMapLatest { user ->
        if (user == null) flowOf(emptyList())
        else repository.getUserWithdrawals(user.id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val userNotifications: StateFlow<List<NotificationEntity>> = _currentUser.flatMapLatest { user ->
        if (user == null) flowOf(emptyList())
        else repository.getUserNotifications(user.id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val unreadNotifCount: StateFlow<Int> = _currentUser.flatMapLatest { user ->
        if (user == null) flowOf(0)
        else repository.getUnreadNotificationCount(user.id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val userBankAccounts: StateFlow<List<BankAccountEntity>> = _currentUser.flatMapLatest { user ->
        if (user == null) flowOf(emptyList())
        else repository.getUserBankAccounts(user.id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val userTickets: StateFlow<List<SupportTicketEntity>> = _currentUser.flatMapLatest { user ->
        if (user == null) flowOf(emptyList())
        else repository.getUserTickets(user.id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val userReferrals: StateFlow<List<ReferralEntity>> = _currentUser.flatMapLatest { user ->
        if (user == null) flowOf(emptyList())
        else repository.getUserReferrals(user.id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Admin Flows ---
    val allAdminCategories: StateFlow<List<TaskCategoryEntity>> = repository.getAllCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeCategories: StateFlow<List<TaskCategoryEntity>> = repository.getActiveCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAdminTasks: StateFlow<List<TaskEntity>> = repository.getAllTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adminSubmissions: StateFlow<List<TaskSubmissionEntity>> = repository.getAllSubmissions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adminPendingSubmissions: StateFlow<List<TaskSubmissionEntity>> = repository.getPendingSubmissions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAdminUsers: StateFlow<List<UserEntity>> = repository.getAllUsers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adminPendingWithdrawals: StateFlow<List<WithdrawalEntity>> = repository.getPendingWithdrawals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAdminWithdrawals: StateFlow<List<WithdrawalEntity>> = repository.getAllWithdrawals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAdminTransactions: StateFlow<List<TransactionEntity>> = repository.getAllTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAdminAuditLogs: StateFlow<List<AuditLogEntity>> = repository.getAllAuditLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAdminTickets: StateFlow<List<SupportTicketEntity>> = repository.getAllTickets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAdminReferrals: StateFlow<List<ReferralEntity>> = repository.getAllReferrals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalUsersCount: StateFlow<Int> = repository.getTotalUsersCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val activeUsersCount: StateFlow<Int> = repository.getActiveUsersCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val totalTasksCount: StateFlow<Int> = repository.getTotalTasksCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val pendingSubmissionsCount: StateFlow<Int> = repository.getPendingSubmissionsCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val approvedSubmissionsCount: StateFlow<Int> = repository.getApprovedSubmissionsCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val pendingWithdrawalsCount: StateFlow<Int> = repository.getPendingWithdrawalsCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val totalPlatformAvailable: StateFlow<Double> = repository.getTotalPlatformAvailableBalance()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val totalPlatformEarned: StateFlow<Double> = repository.getTotalPlatformEarned()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val totalPlatformWithdrawn: StateFlow<Double> = repository.getTotalPlatformWithdrawn()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentAdvertiserProfile: StateFlow<AdvertiserEntity?> = _currentUser.flatMapLatest { user ->
        if (user == null) flowOf(null)
        else repository.observeAdvertiserForUser(user.id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentAdvertiserCampaigns: StateFlow<List<CampaignEntity>> = currentAdvertiserProfile.flatMapLatest { adv ->
        if (adv == null) flowOf(emptyList())
        else repository.getCampaignsByAdvertiser(adv.id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _launchReadiness = MutableStateFlow<LaunchReadinessSnapshot?>(null)
    val launchReadiness: StateFlow<LaunchReadinessSnapshot?> = _launchReadiness.asStateFlow()

    fun refreshLaunchReadiness() {
        viewModelScope.launch {
            _launchReadiness.value = repository.getLaunchReadinessSnapshot()
        }
    }

    val reAuthForWithdrawals: StateFlow<Boolean> = combine(_currentUser, systemSettings) { user, settings ->
        if (user == null) {
            true
        } else {
            val key = "reauth_withdrawal_${user.id}"
            settings.firstOrNull { it.key == key }?.value?.toBooleanStrictOrNull() ?: true
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    // Diagnostics & Persistent Error Logs
    val allAppErrorLogs: StateFlow<List<AppErrorLogEntity>> = db.errorLogDao().getAllErrorLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val errorLogCount: StateFlow<Int> = db.errorLogDao().getErrorLogCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val criticalErrorCount: StateFlow<Int> = db.errorLogDao().getCriticalErrorCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun clearAllErrorLogs() {
        AppErrorLogger.clearAllLogs()
    }

    fun testTriggerErrorBoundary() {
        AppErrorLogger.recordBoundaryException(
            IllegalStateException("Production Diagnostics: Simulated runtime boundary exception for safety verification."),
            _currentRoute.value,
            _currentUser.value?.id
        )
    }

    private val _analyticsFilter = MutableStateFlow("All time")
    val analyticsFilter: StateFlow<String> = _analyticsFilter.asStateFlow()

    private val _adminAnalytics = MutableStateFlow<AdminAnalyticsData?>(null)
    val adminAnalytics: StateFlow<AdminAnalyticsData?> = _adminAnalytics.asStateFlow()

    // Advertiser, Campaign & 10-Category Business Accounting Flows
    val allAdvertisers: StateFlow<List<AdvertiserEntity>> = repository.getAllAdvertisers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCampaigns: StateFlow<List<CampaignEntity>> = repository.getAllCampaigns()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allBusinessLedgerEntries: StateFlow<List<BusinessLedgerEntity>> = repository.getAllBusinessLedgerEntries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _businessAccountingSummary = MutableStateFlow<BusinessAccountingSummary?>(null)
    val businessAccountingSummary: StateFlow<BusinessAccountingSummary?> = _businessAccountingSummary.asStateFlow()

    fun refreshBusinessAccounting() {
        viewModelScope.launch {
            _businessAccountingSummary.value = repository.computeBusinessAccountingSummary()
        }
    }

    fun setAnalyticsFilter(filter: String) {
        _analyticsFilter.value = filter
        refreshAdminAnalytics(filter)
    }

    fun refreshAdminAnalytics(filter: String = _analyticsFilter.value) {
        viewModelScope.launch {
            val data = repository.getAdminAnalytics(filter)
            _adminAnalytics.value = data
        }
    }

    // Helper: Observe individual task
    fun observeTask(taskId: String) = repository.observeTaskById(taskId)
    fun observeSubmission(submissionId: String) = repository.observeSubmissionById(submissionId)

    init {
        AppErrorLogger.init(application, db)
        // Auto-login default demo user for seamless preview
        viewModelScope.launch {
            // Check immediately
            val initialDemo = repository.getUserByEmail("user@taskfree.ng")
                ?: repository.getUserByEmail("shurabilsuleiman@gmail.com")
                ?: repository.getUserById("USR-DEMO-02")
            if (initialDemo != null) {
                if (initialDemo.fullName != "Shurabil Suleiman" || initialDemo.fullName.contains("Chinedu", ignoreCase = true)) {
                    val updated = initialDemo.copy(
                        fullName = "Shurabil Suleiman",
                        referralCode = "SHURABIL7"
                    )
                    repository.updateUser(updated)
                    repository.updateUserAssociatedRecords(initialDemo.id, "Shurabil Suleiman")
                    _currentUser.value = updated
                    _currentLanguage.value = AppLanguage.fromCode(updated.preferredLanguage)
                    _lowDataMode.value = updated.lowDataMode
                } else {
                    _currentUser.value = initialDemo
                    _currentLanguage.value = AppLanguage.fromCode(initialDemo.preferredLanguage)
                    _lowDataMode.value = initialDemo.lowDataMode
                }
            }

            // Also observe so if database seed completes slightly after ViewModel init, currentUser updates reactively (only if not explicitly logged out)
            repository.observeUserById("USR-DEMO-02").collect { demo ->
                if (demo != null && _currentUser.value == null && !explicitlyLoggedOut) {
                    _currentUser.value = demo
                    _currentLanguage.value = AppLanguage.fromCode(demo.preferredLanguage)
                    _lowDataMode.value = demo.lowDataMode
                }
            }
        }
    }

    // --- Authentication Actions ---
    fun login(email: String, pass: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val result = repository.loginUser(email, pass)
            result.onSuccess { user ->
                explicitlyLoggedOut = false
                _currentUser.value = user
                _currentAdmin.value = if (TaskModelValidator.isAuthorizedAdmin(user)) user else null
                _currentLanguage.value = AppLanguage.fromCode(user.preferredLanguage)
                _lowDataMode.value = user.lowDataMode
                onSuccess()
            }.onFailure { err ->
                onError(err.message ?: "Authentication failed.")
            }
        }
    }

    fun register(
        fullName: String,
        email: String,
        phone: String,
        pass: String,
        refCode: String?,
        birthYear: Int? = null,
        parentalGuardianName: String? = null,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.registerUser(
                fullName = fullName,
                email = email,
                phone = phone,
                password = pass,
                referralCodeInput = refCode,
                birthYear = birthYear,
                parentalGuardianName = parentalGuardianName,
                preferredLanguage = _currentLanguage.value.code
            )
            result.onSuccess { user ->
                explicitlyLoggedOut = false
                _currentUser.value = user
                _currentAdmin.value = null
                onSuccess()
            }.onFailure { err ->
                onError(err.message ?: "Registration failed.")
            }
        }
    }

    fun logout() {
        explicitlyLoggedOut = true
        _currentUser.value = null
        _currentAdmin.value = null
        _currentRoute.value = "login"
    }

    fun requestPasswordResetChallenge(
        email: String,
        phone: String,
        onCodeIssued: (PasswordResetChallenge) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.requestPasswordResetChallenge(email, phone)
            result.onSuccess { onCodeIssued(it) }
                .onFailure { onError(it.message ?: "Unable to verify account details.") }
        }
    }

    fun verifyAndResetPassword(
        email: String,
        phone: String,
        code: String,
        newPass: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.verifyAndResetPassword(email, phone, code, newPass)
            result.onSuccess { onSuccess() }
                .onFailure { onError(it.message ?: "Failed to verify code or reset password.") }
        }
    }

    fun changePassword(oldPass: String, newPass: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        val user = _currentUser.value ?: return onError("Please sign in first.")
        viewModelScope.launch {
            val result = repository.changePassword(user.id, oldPass, newPass)
            result.onSuccess { onSuccess() }.onFailure { onError(it.message ?: "Failed to change password.") }
        }
    }

    fun updateWithdrawalReAuthSetting(
        enabled: Boolean,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val user = _currentUser.value ?: return onError("Please sign in first.")
        viewModelScope.launch {
            val result = repository.setWithdrawalReAuthEnabled(user.id, enabled)
            result.onSuccess { onSuccess() }.onFailure { onError(it.message ?: "Unable to update security setting.") }
        }
    }

    fun verifyWithdrawalPassword(
        password: String,
        onVerified: () -> Unit,
        onError: (String) -> Unit
    ) {
        val user = _currentUser.value ?: return onError("Please sign in first.")
        viewModelScope.launch {
            val result = repository.verifyUserPassword(user.id, password)
            result.onSuccess { onVerified() }.onFailure { onError(it.message ?: "Verification failed.") }
        }
    }

    fun updateUserProfile(newFullName: String, newPhone: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        val user = _currentUser.value ?: return onError("Please sign in first.")
        viewModelScope.launch {
            val result = repository.updateUserProfile(user.id, newFullName, newPhone)
            result.onSuccess { updated ->
                _currentUser.value = updated
                onSuccess()
            }.onFailure { onError(it.message ?: "Failed to update profile.") }
        }
    }

    fun saveBankAccount(
        bankName: String,
        accountNumber: String,
        accountName: String,
        bankCode: String,
        setAsDefault: Boolean = true,
        existingAccountId: String? = null,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val user = _currentUser.value ?: return onError("Please sign in first.")
        viewModelScope.launch {
            val result = repository.saveBankAccount(
                userId = user.id,
                bankName = bankName,
                accountNumber = accountNumber,
                accountName = accountName,
                bankCode = bankCode,
                setAsDefault = setAsDefault,
                existingAccountId = existingAccountId
            )
            result.onSuccess { onSuccess() }.onFailure { onError(it.message ?: "Failed to save bank account.") }
        }
    }

    fun setDefaultBankAccount(
        accountId: String,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val user = _currentUser.value ?: return onError("Please sign in first.")
        viewModelScope.launch {
            repository.setDefaultBankAccount(user.id, accountId)
                .onSuccess { onSuccess() }
                .onFailure { onError(it.message ?: "Failed to update default bank account.") }
        }
    }

    fun deleteBankAccount(
        accountId: String,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val user = _currentUser.value ?: return onError("Please sign in first.")
        viewModelScope.launch {
            repository.deleteBankAccount(user.id, accountId)
                .onSuccess { onSuccess() }
                .onFailure { onError(it.message ?: "Failed to remove bank account.") }
        }
    }

    fun adminLogin(email: String, pass: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val result = repository.loginUser(email, pass)
            result.onSuccess { user ->
                if (TaskModelValidator.isAuthorizedAdmin(user)) {
                    _currentAdmin.value = user
                    onSuccess()
                } else {
                    onError("Access Denied: Account lacks active administrator privileges.")
                }
            }.onFailure { err ->
                onError(err.message ?: "Admin authentication failed.")
            }
        }
    }

    fun adminLogout() {
        _currentAdmin.value = null
        _currentRoute.value = "admin_login"
    }

    fun switchRoleToUser() {
        viewModelScope.launch {
            val user = repository.getUserByEmail("user@taskfree.ng")
                ?: repository.getUserByEmail("shurabilsuleiman@gmail.com")
                ?: repository.getUserById("USR-DEMO-02")
            if (user != null) {
                explicitlyLoggedOut = false
                val updated = if (user.fullName != "Shurabil Suleiman" || user.fullName.contains("Chinedu", ignoreCase = true)) {
                    val u = user.copy(fullName = "Shurabil Suleiman", referralCode = "SHURABIL7")
                    repository.updateUser(u)
                    repository.updateUserAssociatedRecords(user.id, "Shurabil Suleiman")
                    u
                } else user
                _currentUser.value = updated
                _currentRoute.value = "home"
            }
        }
    }

    // --- Advertiser, Campaign & 10-Category Business Finance Actions ---
    fun createAdvertiser(
        businessName: String,
        contactName: String,
        contactEmail: String,
        contactPhone: String,
        registrationNumber: String,
        category: String,
        notes: String,
        autoApprove: Boolean,
        onSuccess: (AdvertiserEntity) -> Unit,
        onError: (String) -> Unit
    ) {
        val admin = _currentAdmin.value ?: return onError("Admin session expired.")
        viewModelScope.launch {
            repository.createAdvertiser(
                adminUser = admin,
                businessName = businessName,
                contactName = contactName,
                contactEmail = contactEmail,
                contactPhone = contactPhone,
                registrationNumber = registrationNumber,
                category = category,
                notes = notes,
                autoApprove = autoApprove
            ).onSuccess {
                refreshBusinessAccounting()
                onSuccess(it)
            }.onFailure {
                onError(it.message ?: "Failed to register advertiser.")
            }
        }
    }

    fun verifyAdvertiserStatus(
        advertiserId: String,
        newStatus: String,
        notes: String = "",
        onSuccess: (AdvertiserEntity) -> Unit,
        onError: (String) -> Unit
    ) {
        val admin = _currentAdmin.value ?: return onError("Admin session expired.")
        viewModelScope.launch {
            repository.verifyAdvertiserStatus(admin, advertiserId, newStatus, notes)
                .onSuccess {
                    refreshBusinessAccounting()
                    onSuccess(it)
                }
                .onFailure { onError(it.message ?: "Failed to update advertiser status.") }
        }
    }

    fun recordAdvertiserDeposit(
        advertiserId: String,
        amount: Double,
        paymentReference: String,
        notes: String = "",
        onSuccess: (AdvertiserEntity) -> Unit,
        onError: (String) -> Unit
    ) {
        val admin = _currentAdmin.value ?: return onError("Admin session expired.")
        viewModelScope.launch {
            repository.recordAdvertiserEscrowDeposit(admin, advertiserId, amount, paymentReference, notes)
                .onSuccess {
                    refreshBusinessAccounting()
                    onSuccess(it)
                }
                .onFailure { onError(it.message ?: "Failed to credit advertiser escrow.") }
        }
    }

    fun createCampaign(
        advertiserId: String,
        title: String,
        campaignType: String,
        grossDepositAmount: Double,
        serviceFeeRate: Double,
        targetSlots: Int,
        rewardPerSlot: Double,
        deadlineDays: Int,
        taskCategory: String,
        taskDescription: String,
        taskInstructions: String,
        onSuccess: (CampaignEntity) -> Unit,
        onError: (String) -> Unit
    ) {
        val admin = _currentAdmin.value ?: return onError("Admin session expired.")
        val deadline = System.currentTimeMillis() + deadlineDays.coerceAtLeast(1) * 86_400_000L
        viewModelScope.launch {
            repository.createCampaign(
                adminUser = admin,
                advertiserId = advertiserId,
                title = title,
                campaignType = campaignType,
                grossDepositAmount = grossDepositAmount,
                serviceFeeRate = serviceFeeRate,
                targetSlots = targetSlots,
                rewardPerSlot = rewardPerSlot,
                deadline = deadline,
                taskCategory = taskCategory,
                taskDescription = taskDescription,
                taskInstructions = taskInstructions
            ).onSuccess {
                refreshBusinessAccounting()
                onSuccess(it)
            }.onFailure { onError(it.message ?: "Failed to create campaign.") }
        }
    }

    fun setCampaignStatus(
        campaignId: String,
        newStatus: String,
        notes: String = "",
        onSuccess: (CampaignEntity) -> Unit,
        onError: (String) -> Unit
    ) {
        val admin = _currentAdmin.value ?: return onError("Admin session expired.")
        viewModelScope.launch {
            repository.setCampaignStatus(admin, campaignId, newStatus, notes)
                .onSuccess {
                    refreshBusinessAccounting()
                    onSuccess(it)
                }
                .onFailure { onError(it.message ?: "Failed to update campaign status.") }
        }
    }

    fun recordBusinessLedgerEntry(
        category: String,
        direction: String,
        amount: Double,
        referenceId: String,
        description: String,
        onSuccess: (BusinessLedgerEntity) -> Unit,
        onError: (String) -> Unit
    ) {
        val admin = _currentAdmin.value ?: return onError("Admin session expired.")
        viewModelScope.launch {
            repository.recordBusinessLedgerEntry(
                adminUser = admin,
                category = category,
                direction = direction,
                amount = amount,
                referenceId = referenceId,
                description = description
            ).onSuccess {
                refreshBusinessAccounting()
                onSuccess(it)
            }.onFailure { onError(it.message ?: "Failed to record ledger entry.") }
        }
    }

    // --- Task Actions ---
    fun submitTaskProof(
        taskId: String,
        startTime: Long,
        textAnswer: String,
        proofAttachment: String,
        notes: String,
        onSuccess: (TaskSubmissionEntity) -> Unit,
        onError: (String) -> Unit
    ) {
        val user = _currentUser.value ?: return onError("Please sign in first.")
        viewModelScope.launch {
            val result = repository.submitTask(user.id, taskId, startTime, textAnswer, proofAttachment, notes)
            result.onSuccess { sub ->
                _selectedSubmission.value = sub
                onSuccess(sub)
            }.onFailure { err ->
                AppErrorLogger.recordTaskError(
                    operation = "TASK_SUBMISSION",
                    taskId = taskId,
                    submissionId = null,
                    userId = user.id,
                    throwable = err,
                    details = "Answer length: ${textAnswer.length}"
                )
                onError(err.message ?: "Submission failed.")
            }
        }
    }

    fun resubmitMoreInfo(
        submissionId: String,
        additionalAnswer: String,
        additionalProof: String,
        onSuccess: (TaskSubmissionEntity) -> Unit,
        onError: (String) -> Unit
    ) {
        val user = _currentUser.value ?: return onError("Please sign in first.")
        viewModelScope.launch {
            val result = repository.resubmitMoreInformation(submissionId, user.id, additionalAnswer, additionalProof)
            result.onSuccess { sub ->
                _selectedSubmission.value = sub
                onSuccess(sub)
            }.onFailure { err ->
                AppErrorLogger.recordTaskError(
                    operation = "TASK_RESUBMISSION",
                    taskId = null,
                    submissionId = submissionId,
                    userId = user.id,
                    throwable = err
                )
                onError(err.message ?: "Resubmission failed.")
            }
        }
    }

    // --- Admin Verification & Review Actions (E11) ---
    fun adminApproveSubmission(
        submissionId: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val admin = _currentAdmin.value ?: return onError("Admin session expired.")
        viewModelScope.launch {
            val result = repository.adminApproveSubmission(admin, submissionId)
            result.onSuccess {
                onSuccess()
            }.onFailure { err ->
                AppErrorLogger.recordTaskError(
                    operation = "ADMIN_APPROVE_SUBMISSION",
                    taskId = null,
                    submissionId = submissionId,
                    userId = admin.id,
                    throwable = err
                )
                onError(err.message ?: "Approval failed.")
            }
        }
    }

    fun adminRejectSubmission(
        submissionId: String,
        reason: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val admin = _currentAdmin.value ?: return onError("Admin session expired.")
        viewModelScope.launch {
            val result = repository.adminRejectSubmission(admin, submissionId, reason)
            result.onSuccess {
                onSuccess()
            }.onFailure { err ->
                AppErrorLogger.recordTaskError(
                    operation = "ADMIN_REJECT_SUBMISSION",
                    taskId = null,
                    submissionId = submissionId,
                    userId = admin.id,
                    throwable = err,
                    details = "Reason: $reason"
                )
                onError(err.message ?: "Rejection failed.")
            }
        }
    }

    fun adminRequestMoreInfo(
        submissionId: String,
        instructions: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val admin = _currentAdmin.value ?: return onError("Admin session expired.")
        viewModelScope.launch {
            val result = repository.adminRequestMoreInfo(admin, submissionId, instructions)
            result.onSuccess {
                onSuccess()
            }.onFailure { err ->
                onError(err.message ?: "Failed to request information.")
            }
        }
    }

    // --- Admin Task Management ---
    fun createOrUpdateTask(task: TaskEntity, onSuccess: () -> Unit, onError: (String) -> Unit) {
        val admin = _currentAdmin.value ?: return onError("Admin session expired.")
        viewModelScope.launch {
            val result = repository.createOrUpdateTask(task, admin)
            result.onSuccess { onSuccess() }.onFailure { onError(it.message ?: "Error saving task.") }
        }
    }

    fun setTaskStatus(taskId: String, status: String) {
        val admin = _currentAdmin.value ?: return
        viewModelScope.launch {
            repository.setTaskStatus(taskId, status, admin)
        }
    }

    fun deleteTask(taskId: String) {
        val admin = _currentAdmin.value ?: return
        viewModelScope.launch {
            repository.deleteTask(taskId, admin)
        }
    }

    fun adminTopUpTaskBudget(
        taskId: String,
        addedBudget: Double,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val admin = _currentAdmin.value ?: return onError("Admin session expired.")
        viewModelScope.launch {
            repository.adminTopUpTaskBudget(admin, taskId, addedBudget)
                .onSuccess { onSuccess() }
                .onFailure { onError(it.message ?: "Unable to top up task budget.") }
        }
    }

    // --- Admin Category Management (E12) ---
    fun createOrUpdateCategory(category: TaskCategoryEntity, onSuccess: () -> Unit, onError: (String) -> Unit) {
        val admin = _currentAdmin.value ?: return onError("Admin session expired.")
        viewModelScope.launch {
            val result = repository.createOrUpdateCategory(category, admin)
            result.onSuccess { onSuccess() }.onFailure { onError(it.message ?: "Error saving category.") }
        }
    }

    fun setCategoryStatus(categoryId: String, status: String) {
        val admin = _currentAdmin.value ?: return
        viewModelScope.launch {
            repository.setCategoryStatus(categoryId, status, admin)
        }
    }

    // --- Admin User Management (E14) ---
    fun setUserStatus(
        userId: String,
        status: String,
        reason: String?,
        onSuccess: (() -> Unit)? = null,
        onError: ((String) -> Unit)? = null
    ) {
        val admin = _currentAdmin.value ?: run {
            onError?.invoke("Unauthorized: Admin login required.")
            return
        }
        viewModelScope.launch {
            val result = repository.setUserStatus(admin, userId, status, reason)
            result.onSuccess { onSuccess?.invoke() }
                .onFailure { onError?.invoke(it.message ?: "Failed to update user status.") }
        }
    }

    fun adminUpdateUserProfile(
        userId: String,
        fullName: String,
        phone: String,
        role: String,
        kycVerified: Boolean,
        reason: String?,
        onSuccess: ((UserEntity) -> Unit)? = null,
        onError: ((String) -> Unit)? = null
    ) {
        val admin = _currentAdmin.value ?: run {
            onError?.invoke("Unauthorized: Admin login required.")
            return
        }
        viewModelScope.launch {
            val result = repository.adminUpdateUserProfile(admin, userId, fullName, phone, role, kycVerified, reason)
            result.onSuccess { updated -> onSuccess?.invoke(updated) }
                .onFailure { onError?.invoke(it.message ?: "Failed to update profile.") }
        }
    }

    fun loadAdminUserDetails(
        userId: String,
        onResult: (Result<AdminUserDetails>) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.getAdminUserDetails(userId)
            onResult(result)
        }
    }

    // --- Withdrawal & Payout Operations (E12) ---
    fun verifyBankAccount(
        bankCode: String,
        accountNumber: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val user = _currentUser.value
        viewModelScope.launch {
            val result = repository.resolveBankAccountName(bankCode, accountNumber, user?.fullName)
            result.onSuccess { resolvedName ->
                onSuccess(resolvedName)
            }.onFailure { err ->
                onError(err.message ?: "Could not resolve bank account details.")
            }
        }
    }

    fun requestWithdrawal(
        amount: Double,
        bankName: String,
        accNumber: String,
        accName: String,
        bankCode: String,
        saveBankToProfile: Boolean = false,
        onSuccess: (WithdrawalEntity) -> Unit,
        onError: (String) -> Unit
    ) {
        val user = _currentUser.value ?: return onError("Please sign in first.")
        viewModelScope.launch {
            val result = repository.requestWithdrawal(user.id, amount, bankName, accNumber, accName, bankCode)
            result.onSuccess { wth ->
                if (saveBankToProfile) {
                    repository.saveBankAccount(
                        userId = user.id,
                        bankName = bankName,
                        accountNumber = accNumber,
                        accountName = accName,
                        bankCode = bankCode,
                        setAsDefault = true
                    )
                }
                onSuccess(wth)
            }.onFailure { err ->
                AppErrorLogger.recordWalletError(
                    operation = "WITHDRAWAL_REQUEST",
                    amount = amount,
                    userId = user.id,
                    throwable = err,
                    details = "Bank: $bankName, Acc: ${SecurityUtils.maskAccountNumber(accNumber)}"
                )
                onError(err.message ?: "Withdrawal request failed.")
            }
        }
    }

    fun adminApproveAndPayWithdrawal(
        withdrawalId: String,
        gateway: String = "NIBSS",
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val admin = _currentAdmin.value ?: return onError("Admin session expired.")
        viewModelScope.launch {
            val result = repository.adminApproveAndPayWithdrawal(admin, withdrawalId, gateway)
            result.onSuccess { ref ->
                onSuccess(ref)
            }.onFailure { err ->
                AppErrorLogger.recordWalletError(
                    operation = "PAYOUT_DISBURSEMENT",
                    amount = null,
                    userId = admin.id,
                    throwable = err,
                    referenceId = withdrawalId,
                    details = "Gateway: $gateway"
                )
                onError(err.message ?: "Failed to process payment disbursement.")
            }
        }
    }

    fun adminVerifyWithdrawalStatus(
        withdrawalId: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val admin = _currentAdmin.value ?: return onError("Admin session expired.")
        viewModelScope.launch {
            repository.adminVerifyWithdrawalStatus(admin, withdrawalId)
                .onSuccess { msg -> onSuccess(msg) }
                .onFailure { err -> onError(err.message ?: "Unable to verify payout status.") }
        }
    }

    fun adminConfirmSandboxWebhook(
        withdrawalId: String,
        approve: Boolean,
        failureReason: String? = null,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val admin = _currentAdmin.value ?: return onError("Admin session expired.")
        viewModelScope.launch {
            repository.adminConfirmSandboxWebhookForTesting(admin, withdrawalId, approve, failureReason)
                .onSuccess { outcome -> onSuccess(outcome.message) }
                .onFailure { err -> onError(err.message ?: "Sandbox webhook confirmation failed.") }
        }
    }

    fun adminRejectAndRefundWithdrawal(
        withdrawalId: String,
        reason: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val admin = _currentAdmin.value ?: return onError("Admin session expired.")
        viewModelScope.launch {
            val result = repository.adminRejectAndRefundWithdrawal(admin, withdrawalId, reason)
            result.onSuccess {
                onSuccess()
            }.onFailure { err ->
                AppErrorLogger.recordWalletError(
                    operation = "REJECT_AND_REFUND",
                    amount = null,
                    userId = admin.id,
                    throwable = err,
                    referenceId = withdrawalId,
                    details = "Reason: $reason"
                )
                onError(err.message ?: "Failed to reject and refund withdrawal.")
            }
        }
    }

    fun adminProcessWithdrawal(
        id: String,
        status: String,
        ref: String?,
        reason: String?,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val admin = _currentAdmin.value ?: return onError("Admin session expired.")
        viewModelScope.launch {
            val result = repository.adminProcessWithdrawal(admin, id, status, ref, reason)
            result.onSuccess { onSuccess() }.onFailure { onError(it.message ?: "Failed to process withdrawal.") }
        }
    }

    fun adminAdjustUserWallet(
        targetUserId: String,
        amount: Double,
        reason: String,
        onSuccess: (TransactionEntity) -> Unit,
        onError: (String) -> Unit
    ) {
        val admin = _currentAdmin.value ?: return onError("Admin session expired.")
        viewModelScope.launch {
            val result = repository.adminAdjustUserWallet(admin, targetUserId, amount, reason)
            result.onSuccess { txn -> onSuccess(txn) }
                .onFailure { err -> onError(err.message ?: "Failed to adjust wallet balance.") }
        }
    }

    fun recordFailedPaymentAttempt(
        userId: String?,
        reference: String,
        amount: Double?,
        failureReason: String
    ) {
        viewModelScope.launch {
            repository.recordFailedPaymentAttempt(userId, reference, amount, failureReason)
        }
    }

    // --- Support & Notifications ---
    fun markNotificationRead(id: String) {
        viewModelScope.launch { repository.markNotificationAsRead(id) }
    }

    fun markAllNotificationsRead() {
        val user = _currentUser.value ?: return
        viewModelScope.launch { repository.markAllNotificationsAsRead(user.id) }
    }

    fun sendBroadcastNotification(title: String, message: String, targetUserId: String?, onSuccess: () -> Unit, onError: (String) -> Unit) {
        val admin = _currentAdmin.value ?: return onError("Admin session expired.")
        viewModelScope.launch {
            val result = repository.sendBroadcastNotification(admin, title, message, targetUserId)
            result.onSuccess { onSuccess() }.onFailure { onError(it.message ?: "Error sending announcement.") }
        }
    }

    fun createSupportTicket(subject: String, category: String, desc: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        val user = _currentUser.value ?: return onError("Please sign in first.")
        viewModelScope.launch {
            val result = repository.createSupportTicket(user.id, user.fullName, user.email, subject, category, desc)
            result.onSuccess { onSuccess() }.onFailure { onError(it.message ?: "Error creating ticket.") }
        }
    }

    fun replyToTicketAsUser(ticketId: String, message: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        val user = _currentUser.value ?: return onError("Please sign in first.")
        viewModelScope.launch {
            val result = repository.replyToTicketAsUser(user.id, user.fullName, ticketId, message)
            result.onSuccess { onSuccess() }.onFailure { onError(it.message ?: "Error replying to ticket.") }
        }
    }

    fun adminReplyTicket(ticketId: String, response: String, status: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        val admin = _currentAdmin.value ?: return onError("Admin session expired.")
        viewModelScope.launch {
            val result = repository.adminReplyToTicket(admin, ticketId, response, status)
            result.onSuccess { onSuccess() }.onFailure { onError(it.message ?: "Error responding to ticket.") }
        }
    }

    fun adminUpdateTicketStatus(ticketId: String, status: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        val admin = _currentAdmin.value ?: return onError("Admin session expired.")
        viewModelScope.launch {
            val result = repository.adminUpdateTicketStatus(admin, ticketId, status)
            result.onSuccess { onSuccess() }.onFailure { onError(it.message ?: "Error updating ticket status.") }
        }
    }

    // --- Referral Settings & Administration (E13) ---
    fun updateReferralSettings(
        enabled: Boolean,
        rewardAmount: Double,
        condition: String,
        maxRewards: Int,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val admin = _currentAdmin.value ?: return onError("Admin session expired.")
        viewModelScope.launch {
            val result = repository.updateReferralSettings(admin, enabled, rewardAmount, condition, maxRewards)
            result.onSuccess { onSuccess() }.onFailure { onError(it.message ?: "Failed to update referral rules.") }
        }
    }

    // --- System Settings (E16) ---
    fun updateSystemSetting(key: String, value: String, description: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        val admin = _currentAdmin.value ?: return onError("Admin session expired.")
        if (!TaskModelValidator.isAuthorizedAdmin(admin)) {
            return onError("Unauthorized: Active administrator credentials required.")
        }
        viewModelScope.launch {
            runCatching {
                db.systemSettingDao().insertOrUpdateSetting(SystemSettingEntity(key, value, description))
                if (key == "min_withdrawal") {
                    db.systemSettingDao().insertOrUpdateSetting(SystemSettingEntity("MIN_WITHDRAWAL_NGN", value, description))
                } else if (key == "MIN_WITHDRAWAL_NGN") {
                    db.systemSettingDao().insertOrUpdateSetting(SystemSettingEntity("min_withdrawal", value, description))
                }
                db.auditLogDao().insertAuditLog(
                    AuditLogEntity(
                        id = SecurityUtils.generateId("AUD"),
                        adminUserId = admin.id,
                        adminName = admin.fullName,
                        action = "SETTING_UPDATED",
                        targetEntity = "SYSTEM_SETTING",
                        targetId = key,
                        details = "Updated setting $key to $value",
                        timestamp = System.currentTimeMillis()
                    )
                )
            }.onSuccess { onSuccess() }.onFailure { onError(it.message ?: "Failed to update setting.") }
        }
    }

    // --- Notification Preferences (E14) ---
    fun updateNotificationPreferences(
        tasks: Boolean,
        wallet: Boolean,
        withdrawal: Boolean,
        referral: Boolean,
        support: Boolean,
        system: Boolean,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val user = _currentUser.value ?: return onError("User not logged in.")
        viewModelScope.launch {
            val result = repository.updateNotificationPreferences(user.id, tasks, wallet, withdrawal, referral, support, system)
            result.onSuccess {
                // Refresh local user state
                val updated = repository.getUserById(user.id)
                if (updated != null) _currentUser.value = updated
                onSuccess()
            }.onFailure { onError(it.message ?: "Failed to update notification preferences.") }
        }
    }

    fun broadcastAnnouncement(
        title: String,
        message: String,
        category: String = "Admin",
        targetRoute: String = "",
        onSuccess: (Int) -> Unit,
        onError: (String) -> Unit
    ) {
        val admin = _currentAdmin.value ?: return onError("Admin session expired.")
        viewModelScope.launch {
            val result = repository.adminCreateAnnouncement(admin, title, message, category, targetRoute)
            result.onSuccess { count -> onSuccess(count) }.onFailure { onError(it.message ?: "Failed to broadcast announcement.") }
        }
    }

    fun recordAdminExportAudit(
        exportType: String,
        recordCount: Int,
        filterDescription: String,
        onSuccess: (AuditLogEntity) -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val admin = _currentAdmin.value ?: return onError("Admin session required to export data.")
        viewModelScope.launch {
            val result = repository.recordAdminExportAudit(admin, exportType, recordCount, filterDescription)
            result.onSuccess { audit -> onSuccess(audit) }
                .onFailure { onError(it.message ?: "Failed to log export audit.") }
        }
    }

    // --- Dual Launch Control, Sandbox Withdrawal & Advertiser Acquisition ---
    fun setLaunchMode(
        mode: LaunchMode,
        notes: String = "",
        onSuccess: (LaunchMode) -> Unit,
        onError: (String) -> Unit
    ) {
        val admin = _currentAdmin.value ?: return onError("Admin session required to change launch mode.")
        viewModelScope.launch {
            repository.setLaunchMode(admin, mode, notes)
                .onSuccess { updated ->
                    refreshLaunchReadiness()
                    onSuccess(updated)
                }
                .onFailure { err -> onError(err.message ?: "Failed to update launch mode.") }
        }
    }

    fun sendTestNotification(
        title: String,
        message: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val user = _currentUser.value ?: return onError("Sign in required for notification test.")
        viewModelScope.launch {
            repository.sendTestNotification(user.id, title, message)
                .onSuccess { onSuccess() }
                .onFailure { onError(it.message ?: "Test notification failed.") }
        }
    }

    fun requestSandboxWithdrawal(
        amount: Double,
        bankName: String,
        accNumber: String,
        accName: String,
        bankCode: String,
        onSuccess: (WithdrawalEntity) -> Unit,
        onError: (String) -> Unit
    ) {
        val user = _currentUser.value ?: return onError("Please sign in first.")
        viewModelScope.launch {
            repository.requestSandboxWithdrawal(user.id, amount, bankName, accNumber, accName, bankCode)
                .onSuccess { wth -> onSuccess(wth) }
                .onFailure { err -> onError(err.message ?: "Sandbox withdrawal test failed.") }
        }
    }

    fun registerOrUpdateAdvertiserProfile(
        businessName: String,
        contactName: String,
        contactEmail: String,
        contactPhone: String,
        registrationNumber: String,
        category: String,
        notes: String = "",
        onSuccess: (AdvertiserEntity) -> Unit,
        onError: (String) -> Unit
    ) {
        val user = _currentUser.value ?: return onError("Sign in required to manage an advertiser profile.")
        viewModelScope.launch {
            repository.registerOrUpdateAdvertiserProfile(
                ownerUserId = user.id,
                businessName = businessName,
                contactName = contactName,
                contactEmail = contactEmail,
                contactPhone = contactPhone,
                registrationNumber = registrationNumber,
                category = category,
                notes = notes
            ).onSuccess { adv ->
                refreshLaunchReadiness()
                onSuccess(adv)
            }.onFailure { err ->
                onError(err.message ?: "Unable to save advertiser profile.")
            }
        }
    }

    fun saveOrSubmitCampaignDraft(
        advertiserId: String,
        existingCampaignId: String? = null,
        title: String,
        campaignType: String,
        grossBudget: Double,
        targetSlots: Int,
        rewardPerSlot: Double,
        deadline: Long,
        taskCategory: String,
        taskDescription: String,
        taskInstructions: String,
        submitForFundingReview: Boolean,
        onSuccess: (CampaignEntity) -> Unit,
        onError: (String) -> Unit
    ) {
        val user = _currentUser.value ?: return onError("Sign in required.")
        viewModelScope.launch {
            repository.saveOrSubmitCampaignDraft(
                actingUserId = user.id,
                advertiserId = advertiserId,
                existingCampaignId = existingCampaignId,
                title = title,
                campaignType = campaignType,
                grossBudget = grossBudget,
                targetSlots = targetSlots,
                rewardPerSlot = rewardPerSlot,
                deadline = deadline,
                taskCategory = taskCategory,
                taskDescription = taskDescription,
                taskInstructions = taskInstructions,
                submitForFundingReview = submitForFundingReview
            ).onSuccess { campaign ->
                refreshLaunchReadiness()
                onSuccess(campaign)
            }.onFailure { err ->
                onError(err.message ?: "Unable to save campaign draft.")
            }
        }
    }

    fun submitCampaignFundingProof(
        campaignId: String,
        paymentReference: String,
        onSuccess: (CampaignEntity) -> Unit,
        onError: (String) -> Unit
    ) {
        val user = _currentUser.value ?: return onError("Sign in required.")
        viewModelScope.launch {
            repository.submitCampaignFundingProof(user.id, campaignId, paymentReference)
                .onSuccess { campaign ->
                    refreshLaunchReadiness()
                    onSuccess(campaign)
                }
                .onFailure { err ->
                    onError(err.message ?: "Unable to submit funding proof.")
                }
        }
    }

    fun adminVerifyCampaignFundingAndActivate(
        campaignId: String,
        verifiedPaymentRef: String,
        confirmedGrossAmount: Double? = null,
        approvalNotes: String = "",
        onSuccess: (CampaignEntity) -> Unit,
        onError: (String) -> Unit
    ) {
        val admin = _currentAdmin.value ?: return onError("Admin session expired.")
        viewModelScope.launch {
            repository.adminVerifyCampaignFundingAndActivate(
                adminUser = admin,
                campaignId = campaignId,
                verifiedPaymentRef = verifiedPaymentRef,
                confirmedGrossAmount = confirmedGrossAmount,
                approvalNotes = approvalNotes
            ).onSuccess { campaign ->
                refreshBusinessAccounting()
                refreshLaunchReadiness()
                onSuccess(campaign)
            }.onFailure { err ->
                onError(err.message ?: "Failed to verify funding and activate campaign.")
            }
        }
    }
}
