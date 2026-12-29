package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PeopleOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TaskSubmissionEntity
import com.example.ui.TaskFreeViewModel
import com.example.ui.components.AccessibleTaskDetailDialog
import com.example.ui.components.AccessibleTaskExecutionDialog
import com.example.ui.components.easyTaskSubtypeLabel
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySecondary
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusRejected
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.AppLanguage
import com.example.util.LaunchMode
import com.example.util.LocalizationHelper
import com.example.util.SecurityUtils
import com.example.util.TaskFreeAudioPlayer

@Composable
fun TaskMarketplaceScreen(
    viewModel: TaskFreeViewModel,
    onNavigateToTaskStatus: () -> Unit
) {
    val rawTasks by viewModel.filteredTasks.collectAsState()
    val currentLaunchMode by viewModel.currentLaunchMode.collectAsState()
    val tasks = remember(rawTasks, currentLaunchMode) {
        if (currentLaunchMode.allowsDemoTasks) rawTasks else rawTasks.filter { !it.isDemoTask }
    }
    val searchQuery by viewModel.taskSearchQuery.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val sortOption by viewModel.taskSortOption.collectAsState()
    val rewardRange by viewModel.selectedRewardRange.collectAsState()
    val dbCategories by viewModel.activeCategories.collectAsState()
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val lowDataMode by viewModel.lowDataMode.collectAsState()
    val modeFilter by viewModel.selectedTaskModeFilter.collectAsState()
    val easySubtypeFilter by viewModel.selectedEasySubtypeFilter.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val userSubmissions by viewModel.userSubmissions.collectAsState()
    val selectedTaskFromVm by viewModel.selectedTask.collectAsState()

    val context = LocalContext.current
    val audioPlayer = remember(context) { TaskFreeAudioPlayer(context) }
    DisposableEffect(Unit) {
        onDispose { audioPlayer.release() }
    }

    var activeTaskForDetail by remember { mutableStateOf<TaskEntity?>(null) }
    var activeTaskForExecution by remember { mutableStateOf<TaskEntity?>(null) }
    var submissionSuccessDialog by remember { mutableStateOf<TaskSubmissionEntity?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedTaskFromVm) {
        if (selectedTaskFromVm != null) {
            activeTaskForDetail = selectedTaskFromVm
            viewModel.selectTask(null)
        }
    }

    val categories = remember(dbCategories) {
        val categoryNames = dbCategories.map { it.name }
        if (categoryNames.isNotEmpty()) {
            listOf("All") + categoryNames
        } else {
            listOf(
                "All", "Easy Tasks", "Watch & Earn", "Answer & Earn",
                "Voice Tasks", "Photo Tasks", "Simple Surveys",
                "Educational Games", "Listen & Answer", "Translation",
                "Graphic Design", "Video Editing", "Writing",
                "Online Research", "Virtual Assistance", "Data Entry", "Surveys", "App Testing"
            )
        }
    }

    val sortOptions = listOf(
        "NEWEST" to if (currentLanguage == AppLanguage.HAUSA) "Sabbi" else "Newest First",
        "HIGHEST_REWARD" to if (currentLanguage == AppLanguage.HAUSA) "Mafi Girman Lada" else "Highest Reward",
        "CLOSING_SOON" to if (currentLanguage == AppLanguage.HAUSA) "Kusan Rufewa" else "Closing Soon"
    )

    val rewardRanges = listOf(
        "ALL" to "Any Reward",
        "UNDER_1000" to "< ₦1,000",
        "1000_2000" to "₦1,000 - ₦2,000",
        "ABOVE_2000" to "> ₦2,000"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(16.dp)
    ) {
        // 1. Header & Language / Low-Data Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = LocalizationHelper.get("tasks", currentLanguage),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = if (currentLanguage == AppLanguage.HAUSA) {
                        "Zaɓi Ayyuka Masu Sauƙi ko na Ƙwarewa masu tallafin kuɗi"
                    } else {
                        "Choose Easy Tasks (no schooling needed) or Skill Tasks with funded rewards"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (lowDataMode) GreenAccent.copy(alpha = 0.2f) else DarkSurface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, if (lowDataMode) GreenAccent else DarkBorder),
                    modifier = Modifier
                        .clickable { viewModel.toggleLowDataMode() }
                        .testTag("marketplace_low_data_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.DataSaverOn,
                            contentDescription = "Low Data",
                            tint = if (lowDataMode) GreenAccent else StatusBlue,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (lowDataMode) "LITE" else "Data",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (lowDataMode) GreenAccent else TextPrimary
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NavySecondary,
                    border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder),
                    modifier = Modifier
                        .clickable { viewModel.toggleLanguage() }
                        .testTag("marketplace_language_toggle")
                ) {
                    Text(
                        text = if (currentLanguage == AppLanguage.HAUSA) "🇳🇬 HA" else "🇬🇧 EN",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = GreenAccent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Dual Launch Mode Transparency Strip
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (currentLaunchMode.isSandboxTestingActive) StatusPending.copy(alpha = 0.12f) else GreenAccent.copy(alpha = 0.12f),
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                if (currentLaunchMode.isSandboxTestingActive) StatusPending.copy(alpha = 0.5f) else GreenAccent.copy(alpha = 0.5f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("marketplace_launch_mode_banner")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (currentLaunchMode.isSandboxTestingActive) {
                        "${currentLaunchMode.shortBadge} — Demo tasks credit Sandbox Wallet (Non-Withdrawable)"
                    } else {
                        "${currentLaunchMode.shortBadge} — Verified Funded Advertiser Tasks"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (currentLaunchMode.isSandboxTestingActive) StatusPending else GreenAccent
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 1.25 Task Mode Switcher: All Tasks | Easy Tasks | Skill Tasks
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "ALL" to LocalizationHelper.get("all_tasks", currentLanguage),
                "EASY" to LocalizationHelper.get("easy_tasks", currentLanguage),
                "SKILL" to LocalizationHelper.get("skill_tasks", currentLanguage)
            ).forEach { (key, label) ->
                val isSelected = modeFilter == key
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) GreenAccent else DarkSurface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, if (isSelected) GreenAccent else DarkBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clickable { viewModel.setTaskModeFilter(key) }
                        .testTag("mode_filter_${key.lowercase()}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) NavyPrimary else TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (modeFilter == "EASY") {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val subtypes = listOf("ALL" to (if (currentLanguage == AppLanguage.HAUSA) "Duka Masu Sauƙi" else "All Easy")) +
                    TaskEntity.EASY_SUBTYPES.map { it to easyTaskSubtypeLabel(it, currentLanguage) }
                subtypes.forEach { (subtypeKey, label) ->
                    val isSelected = easySubtypeFilter == subtypeKey
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.setEasySubtypeFilter(subtypeKey) },
                        label = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) NavyPrimary else TextPrimary
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GreenAccent,
                            containerColor = NavySecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            borderColor = if (isSelected) GreenAccent else DarkBorder,
                            selectedBorderColor = GreenAccent,
                            enabled = true,
                            selected = isSelected
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { viewModel.setSearchQuery(it) },
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    text = if (currentLanguage == AppLanguage.HAUSA) "Nemo aiki da Hausa ko Turanci..." else "Search by title, Hausa, sponsor, keywords...",
                    color = TextMuted
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search",
                    tint = TextSecondary
                )
            },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { viewModel.setSearchQuery("") }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear", tint = TextSecondary)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = DarkSurface,
                unfocusedContainerColor = DarkSurface,
                focusedBorderColor = GreenAccent,
                unfocusedBorderColor = DarkBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            )
        )

        Spacer(modifier = Modifier.height(10.dp))

        // 2. Category Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categories.forEach { category ->
                val isSelected = selectedCategory == category
                FilterChip(
                    selected = isSelected,
                    onClick = { viewModel.setCategory(category) },
                    label = {
                        Text(
                            text = category,
                            color = if (isSelected) NavyPrimary else TextPrimary,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = GreenAccent,
                        containerColor = DarkSurface
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        borderColor = if (isSelected) GreenAccent else DarkBorder,
                        selectedBorderColor = GreenAccent,
                        enabled = true,
                        selected = isSelected
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 2b. Sorting & Reward Filter Chips (E13)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Sort Dropdown / Chips
            sortOptions.forEach { (key, label) ->
                val isSelected = sortOption == key
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) NavySecondary else DarkSurface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, if (isSelected) GreenAccent else DarkBorder),
                    modifier = Modifier.clickable { viewModel.setTaskSortOption(key) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sort,
                            contentDescription = null,
                            tint = if (isSelected) GreenAccent else TextMuted,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) GreenAccent else TextSecondary
                        )
                    }
                }
            }

            // Reward range chips
            rewardRanges.filter { it.first != "ALL" }.forEach { (key, label) ->
                val isSelected = rewardRange == key
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) NavySecondary else DarkSurface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, if (isSelected) GreenAccent else DarkBorder),
                    modifier = Modifier.clickable {
                        viewModel.setRewardRange(if (isSelected) "ALL" else key)
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Payments,
                            contentDescription = null,
                            tint = if (isSelected) GreenAccent else TextMuted,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) GreenAccent else TextSecondary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 3. Task List
        if (tasks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.AssignmentTurnedIn,
                        contentDescription = "No Tasks",
                        tint = TextMuted,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No tasks found in this category.",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(tasks, key = { it.id }) { task ->
                    MarketplaceTaskCard(
                        task = task,
                        currentLanguage = currentLanguage,
                        onSpeakInstructions = {
                            audioPlayer.speak(task.displayAudioScript(currentLanguage), currentLanguage)
                        },
                        onClick = { activeTaskForDetail = task }
                    )
                }
            }
        }
    }

    // Accessible Task Details Modal Dialog (Hausa + English + Audio + Sponsor Transparency)
    activeTaskForDetail?.let { task ->
        AccessibleTaskDetailDialog(
            task = task,
            currentUser = currentUser,
            existingSubmissions = userSubmissions,
            currentLanguage = currentLanguage,
            lowDataMode = lowDataMode,
            audioPlayer = audioPlayer,
            onDismiss = { activeTaskForDetail = null },
            onStartTask = {
                activeTaskForDetail = null
                activeTaskForExecution = task
            }
        )
    }

    // Interactive Task Execution & Proof Modal Dialog (7 Easy Types + Skill Tasks)
    activeTaskForExecution?.let { task ->
        AccessibleTaskExecutionDialog(
            task = task,
            currentLanguage = currentLanguage,
            lowDataMode = lowDataMode,
            audioPlayer = audioPlayer,
            onDismiss = { activeTaskForExecution = null },
            onSubmitProof = { startTime, answer, proof, notes ->
                viewModel.submitTaskProof(
                    taskId = task.id,
                    startTime = startTime,
                    textAnswer = answer,
                    proofAttachment = proof,
                    notes = notes,
                    onSuccess = { sub ->
                        activeTaskForExecution = null
                        submissionSuccessDialog = sub
                    },
                    onError = { err ->
                        errorMessage = err
                    }
                )
            }
        )
    }

    // Submission Confirmation Dialog (matches user prompt requirement)
    submissionSuccessDialog?.let { sub ->
        AlertDialog(
            onDismissRequest = { submissionSuccessDialog = null },
            containerColor = NavyCard,
            icon = {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Success",
                    tint = GreenAccent,
                    modifier = Modifier.size(48.dp)
                )
            },
            title = {
                Text(
                    text = "Submission received! Your task is under review.",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            },
            text = {
                Column {
                    Text(
                        text = "Your submission has been securely recorded. An administrator will review your answers and proof.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = NavySecondary,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "Tracking ID: ${sub.id}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = GreenAccent
                            )
                            Text(
                                text = "Reward: ${SecurityUtils.formatNaira(sub.rewardAmount)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "Status: ${sub.status}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        submissionSuccessDialog = null
                        onNavigateToTaskStatus()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
                ) {
                    Text("View My Tasks", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { submissionSuccessDialog = null }) {
                    Text("Close", color = TextSecondary)
                }
            }
        )
    }

    // Error Alert
    errorMessage?.let { err ->
        AlertDialog(
            onDismissRequest = { errorMessage = null },
            containerColor = NavyCard,
            title = { Text("Submission Error", color = StatusRejected) },
            text = { Text(err, color = TextPrimary) },
            confirmButton = {
                Button(
                    onClick = { errorMessage = null },
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
                ) {
                    Text("OK")
                }
            }
        )
    }
}

@Composable
fun MarketplaceTaskCard(
    task: TaskEntity,
    currentLanguage: AppLanguage = AppLanguage.ENGLISH,
    onSpeakInstructions: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("marketplace_task_card_${task.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = NavyCard),
        border = androidx.compose.foundation.BorderStroke(1.dp, if (task.isEasyTask()) GreenAccent.copy(alpha = 0.45f) else DarkBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (task.isEasyTask()) GreenAccent.copy(alpha = 0.16f) else NavySecondary
                    ) {
                        Text(
                            text = if (task.isEasyTask()) {
                                "${LocalizationHelper.get("easy_tasks", currentLanguage)} • ${easyTaskSubtypeLabel(task.easyTaskType, currentLanguage)}"
                            } else {
                                "${LocalizationHelper.get("skill_tasks", currentLanguage)} • ${task.category}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (task.isEasyTask()) GreenAccent else StatusBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    if (task.isDemoTask) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = StatusPending.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = "TEST ONLY",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = StatusPending,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    } else if (!task.campaignId.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = GreenAccent.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "FUNDED",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = GreenAccent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = SecurityUtils.formatNaira(task.reward),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = GreenAccent
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = task.displayTitle(currentLanguage),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (onSpeakInstructions != null) {
                    IconButton(
                        onClick = onSpeakInstructions,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("speak_task_${task.id}")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = LocalizationHelper.get("listen_instructions", currentLanguage),
                            tint = StatusBlue
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = task.displayDescription(currentLanguage),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Shield, contentDescription = null, tint = StatusBlue, modifier = Modifier.size(13.dp))
                Text(
                    text = "${task.sponsorName} • ~${task.dataUsageMb} MB",
                    style = MaterialTheme.typography.labelSmall,
                    color = StatusBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AccessTime,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${task.estimatedMinutes} mins",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Icon(
                        imageVector = Icons.Default.PeopleOutline,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${task.totalSlots - task.completedSlots} slots left",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = GreenAccent.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = "${LocalizationHelper.get("start_task", currentLanguage)} →",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = GreenAccent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}
