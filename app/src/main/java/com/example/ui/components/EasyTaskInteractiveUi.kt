package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PeopleOutline
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TaskSubmissionEntity
import com.example.data.local.entity.UserEntity
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySecondary
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusRejected
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.AppLanguage
import com.example.util.EasyTaskPayloadParser
import com.example.util.LocalizationHelper
import com.example.util.SecurityUtils
import com.example.util.TaskFreeAudioPlayer
import com.example.util.TaskModelValidator
import com.example.util.VoiceQualityReport
import com.example.util.VoiceRecorderManager
import kotlinx.coroutines.delay
import java.io.File

@DrawableRes
fun resolveTaskIllustrationRes(task: TaskEntity): Int {
    return when (task.easyTaskType ?: task.illustrationKey.uppercase()) {
        TaskEntity.EASY_WATCH_EARN, "WATCH" -> R.drawable.img_watch_earn_1795513955837
        TaskEntity.EASY_VOICE_TASK, TaskEntity.EASY_LISTEN_ANSWER, "VOICE" -> R.drawable.img_voice_listen_1795513955187
        TaskEntity.EASY_PHOTO_TASK, TaskEntity.EASY_ANSWER_EARN, TaskEntity.EASY_SIMPLE_SURVEY, "PHOTO" -> R.drawable.img_photo_survey_1795513956163
        TaskEntity.EASY_EDUCATIONAL_GAME, "GAMES" -> R.drawable.img_games_learn_1795513956609
        else -> R.drawable.img_education_guide_1795513957135
    }
}

fun resolveEasyTaskIcon(task: TaskEntity): ImageVector {
    return when (task.easyTaskType) {
        TaskEntity.EASY_WATCH_EARN -> Icons.Default.Videocam
        TaskEntity.EASY_ANSWER_EARN -> Icons.Default.QuestionAnswer
        TaskEntity.EASY_VOICE_TASK -> Icons.Default.Mic
        TaskEntity.EASY_PHOTO_TASK -> Icons.Default.PhotoCamera
        TaskEntity.EASY_SIMPLE_SURVEY -> Icons.Default.Info
        TaskEntity.EASY_EDUCATIONAL_GAME -> Icons.Default.Extension
        TaskEntity.EASY_LISTEN_ANSWER -> Icons.Default.Headphones
        else -> Icons.Default.Bolt
    }
}

fun easyTaskSubtypeLabel(type: String?, language: AppLanguage): String {
    return when (type) {
        TaskEntity.EASY_WATCH_EARN -> LocalizationHelper.get("watch_earn", language)
        TaskEntity.EASY_ANSWER_EARN -> LocalizationHelper.get("answer_earn", language)
        TaskEntity.EASY_VOICE_TASK -> LocalizationHelper.get("voice_tasks", language)
        TaskEntity.EASY_PHOTO_TASK -> LocalizationHelper.get("photo_tasks", language)
        TaskEntity.EASY_SIMPLE_SURVEY -> LocalizationHelper.get("simple_surveys", language)
        TaskEntity.EASY_EDUCATIONAL_GAME -> LocalizationHelper.get("educational_games", language)
        TaskEntity.EASY_LISTEN_ANSWER -> LocalizationHelper.get("listen_answer", language)
        else -> LocalizationHelper.get("skill_tasks", language)
    }
}

@Composable
fun TaskIllustrationBanner(
    task: TaskEntity,
    lowDataMode: Boolean,
    currentLanguage: AppLanguage,
    modifier: Modifier = Modifier
) {
    if (lowDataMode) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = NavySecondary,
            border = BorderStroke(1.dp, DarkBorder),
            modifier = modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(GreenAccent.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = resolveEasyTaskIcon(task),
                        contentDescription = task.category,
                        tint = GreenAccent,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (currentLanguage == AppLanguage.HAUSA) "Yanayin Rage Data (Hoto mai sauƙi)" else "Low-Data Preview Active",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = StatusBlue
                    )
                    Text(
                        text = "${easyTaskSubtypeLabel(task.easyTaskType, currentLanguage)} • ~${task.dataUsageMb} MB",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }
    } else {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(132.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(NavySecondary)
        ) {
            Image(
                painter = painterResource(id = resolveTaskIllustrationRes(task)),
                contentDescription = task.displayTitle(currentLanguage),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = NavyPrimary.copy(alpha = 0.85f)
                ) {
                    Text(
                        text = if (task.isEasyTask()) easyTaskSubtypeLabel(task.easyTaskType, currentLanguage) else task.category,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = GreenAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = NavyPrimary.copy(alpha = 0.85f)
                ) {
                    Text(
                        text = "~${task.dataUsageMb} MB",
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusBlue,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AudioGuideButton(
    script: String,
    currentLanguage: AppLanguage,
    audioPlayer: TaskFreeAudioPlayer,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    var isSpeaking by remember { mutableStateOf(false) }

    Button(
        onClick = {
            if (isSpeaking) {
                audioPlayer.stop()
                isSpeaking = false
            } else {
                audioPlayer.speak(script, currentLanguage) { active ->
                    isSpeaking = active
                }
            }
        },
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isSpeaking) StatusPending else StatusBlue.copy(alpha = 0.22f),
            contentColor = if (isSpeaking) NavyPrimary else StatusBlue
        ),
        shape = RoundedCornerShape(12.dp),
        contentPadding = if (compact) PaddingValues(horizontal = 10.dp, vertical = 8.dp) else PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = modifier
            .height(48.dp)
            .testTag("audio_instructions_button")
    ) {
        Icon(
            imageVector = if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
            contentDescription = LocalizationHelper.get("listen_instructions", currentLanguage),
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = if (isSpeaking) {
                LocalizationHelper.get("stop_audio", currentLanguage)
            } else if (compact) {
                if (currentLanguage == AppLanguage.HAUSA) "Saurara" else "Listen"
            } else {
                LocalizationHelper.get("listen_instructions", currentLanguage)
            },
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * Section 4 & Section 6: Accessible Task Detail Dialog
 * Displays illustration, Hausa explanation, English explanation, Audio Play button,
 * Estimated time, Data usage, Sponsor/Funding transparency, Requirements, Steps & Submission status.
 */
@Composable
fun AccessibleTaskDetailDialog(
    task: TaskEntity,
    currentUser: UserEntity?,
    existingSubmissions: List<TaskSubmissionEntity>,
    currentLanguage: AppLanguage,
    lowDataMode: Boolean,
    audioPlayer: TaskFreeAudioPlayer,
    onDismiss: () -> Unit,
    onStartTask: () -> Unit
) {
    val now = System.currentTimeMillis()
    val isExpired = now > task.deadline
    val hasSlots = task.completedSlots < task.totalSlots
    val hasBudget = task.hasFundedBudget()
    val ageCheck = currentUser?.let { TaskModelValidator.validateUserTaskEligibility(task, it) } ?: Result.success(Unit)
    val userTaskSubs = existingSubmissions.filter { it.taskId == task.id }
    val latestSub = userTaskSubs.maxByOrNull { it.submittedAt ?: it.startedAt }
    val isAvailable = task.taskStatus.equals("Active", ignoreCase = true) && !isExpired && hasSlots && hasBudget && ageCheck.isSuccess

    AlertDialog(
        onDismissRequest = {
            audioPlayer.stop()
            onDismiss()
        },
        containerColor = NavyCard,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(shape = RoundedCornerShape(6.dp), color = NavySecondary) {
                        Text(
                            text = if (task.isEasyTask()) "${LocalizationHelper.get("easy_tasks", currentLanguage)} • ${easyTaskSubtypeLabel(task.easyTaskType, currentLanguage)}" else task.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = GreenAccent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isAvailable) GreenAccent.copy(alpha = 0.16f) else StatusRejected.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = if (isAvailable) (if (currentLanguage == AppLanguage.HAUSA) "AKWAI" else "AVAILABLE") else "RESTRICTED",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isAvailable) GreenAccent else StatusRejected,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = task.displayTitle(currentLanguage),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    TaskIllustrationBanner(
                        task = task,
                        lowDataMode = lowDataMode,
                        currentLanguage = currentLanguage
                    )
                }

                // Reward + Audio Play CTA row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (currentLanguage == AppLanguage.HAUSA) "LADA" else "REWARD",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            Text(
                                text = SecurityUtils.formatNaira(task.reward),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = GreenAccent
                            )
                        }
                        AudioGuideButton(
                            script = task.displayAudioScript(currentLanguage),
                            currentLanguage = currentLanguage,
                            audioPlayer = audioPlayer,
                            compact = true
                        )
                    }
                }

                // Existing submission status badge if any
                if (latestSub != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = StatusBlue.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, StatusBlue.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Verified, null, tint = StatusBlue, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (currentLanguage == AppLanguage.HAUSA) {
                                        "Matsayinka: ${latestSub.status} (${latestSub.id})"
                                    } else {
                                        "Your Submission Status: ${latestSub.status} (${latestSub.id})"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = StatusBlue
                                )
                            }
                        }
                    }
                }

                // Age eligibility warning if restricted
                ageCheck.exceptionOrNull()?.let { err ->
                    item {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = StatusRejected.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, StatusRejected),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = err.message ?: "Age eligibility restriction.",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusRejected,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }

                // Both Hausa and English Explanations
                item {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = DarkSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (task.hausaDescription.isNotBlank()) {
                                Text(
                                    text = "🇳🇬 ${LocalizationHelper.get("hausa_explanation", currentLanguage)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = GreenAccent
                                )
                                Text(
                                    text = task.hausaDescription,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                            Text(
                                text = "🇬🇧 ${LocalizationHelper.get("english_explanation", currentLanguage)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = StatusBlue
                            )
                            Text(
                                text = task.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }

                // Step-by-step instructions
                item {
                    Text(
                        text = if (currentLanguage == AppLanguage.HAUSA) "Matakan Aiki (Step-by-Step)" else "Step-by-Step Instructions",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = task.displayInstructions(currentLanguage),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                // Section 6: Reward Transparency & Requirements Panel
                item {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = DarkSurface,
                        border = BorderStroke(1.dp, DarkBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = "🛡️ ${LocalizationHelper.get("reward_transparency", currentLanguage)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = GreenAccent
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Shield, null, tint = StatusBlue, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("${LocalizationHelper.get("sponsor_source", currentLanguage)}: ${task.sponsorName} (${task.fundingSource})", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                            if (task.rewardBudgetTotal > 0.0) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CheckCircle, null, tint = GreenAccent, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("${LocalizationHelper.get("budget_remaining", currentLanguage)}: ${SecurityUtils.formatNaira(task.rewardBudgetRemaining)}", style = MaterialTheme.typography.labelSmall, color = GreenAccent)
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Timer, null, tint = GreenAccent, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Time: ${task.estimatedMinutes} mins • Data: ~${task.dataUsageMb} MB", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.PeopleOutline, null, tint = GreenAccent, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Slots Left: ${task.totalSlots - task.completedSlots} / ${task.totalSlots} • Age ${task.minAgeRequired}+", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Event, null, tint = GreenAccent, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Deadline: ${SecurityUtils.formatDate(task.deadline)}", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                            if (task.approvalConditions.isNotBlank()) {
                                Text(
                                    text = "${LocalizationHelper.get("approval_conditions", currentLanguage)}: ${task.approvalConditions}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    audioPlayer.stop()
                    onStartTask()
                },
                enabled = isAvailable,
                colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("start_task_confirm_button")
            ) {
                Text(
                    text = if (isAvailable) LocalizationHelper.get("start_task", currentLanguage) else "Unavailable",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    audioPlayer.stop()
                    onDismiss()
                },
                modifier = Modifier.height(48.dp)
            ) {
                Text(LocalizationHelper.get("cancel", currentLanguage), color = TextSecondary)
            }
        }
    )
}

/**
 * Interactive Task Execution Dialog supporting all 7 Easy Task types + Skill Tasks.
 */
@Composable
fun AccessibleTaskExecutionDialog(
    task: TaskEntity,
    currentLanguage: AppLanguage,
    lowDataMode: Boolean,
    audioPlayer: TaskFreeAudioPlayer,
    onDismiss: () -> Unit,
    onSubmitProof: (startTime: Long, answer: String, proofAttachment: String, notes: String) -> Unit
) {
    val context = LocalContext.current
    val startTime = remember { System.currentTimeMillis() }
    val payload = remember(task.id, task.interactivePayloadJson) {
        EasyTaskPayloadParser.parse(task.interactivePayloadJson)
    }

    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var textAnswer by remember { mutableStateOf("") }
    var proofAttachment by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    // Interactive state for Watch & Earn
    var isWatchingVideo by remember { mutableStateOf(false) }
    var watchedSeconds by remember { mutableIntStateOf(0) }
    val requiredWatchSec = remember(task) {
        task.minCompletionSeconds.coerceAtMost(task.videoDurationSeconds.takeIf { it > 0 } ?: 15).coerceAtLeast(8)
    }

    // Interactive state for MCQ / Surveys / Listen & Answer
    var selectedOptionIndex by remember { mutableIntStateOf(-1) }
    var audioClipPlayed by remember { mutableStateOf(false) }

    // Interactive state for Voice Tasks
    val recorderManager = remember { VoiceRecorderManager(context) }
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    var isRecording by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var currentAmplitude by remember { mutableIntStateOf(0) }
    var recordedVoiceFile by remember { mutableStateOf<File?>(null) }
    var voiceQuality by remember { mutableStateOf<VoiceQualityReport?>(null) }
    var isPlayingRecording by remember { mutableStateOf(false) }
    var micPermissionDeniedHint by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        micPermissionDeniedHint = !granted
    }

    // Zero-permission Photo Picker for Photo Tasks & Skill Tasks
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val fileName = uri.lastPathSegment?.substringAfterLast('/')?.take(24) ?: "${System.currentTimeMillis() % 10000}"
            proofAttachment = "picker_photo_${fileName}.jpg"
        }
    }

    // Educational Game state: Picture Matching
    val pairs = payload.matchingPairs
    val shuffledRight = remember(task.id) { pairs.map { it.second }.reversed() }
    var selectedLeft by remember { mutableStateOf<String?>(null) }
    val matchedPairs = remember { mutableStateMapOf<String, String>() }
    var matchMistakeHint by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            audioPlayer.stop()
            recorderManager.release()
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            elapsedSeconds = ((System.currentTimeMillis() - startTime) / 1000).toInt()
            if (isWatchingVideo) {
                watchedSeconds += 1
            }
            if (isRecording) {
                recordingSeconds += 1
                currentAmplitude = recorderManager.sampleAmplitude()
            }
        }
    }

    val easyType = task.easyTaskType
    val canSubmit = when (easyType) {
        TaskEntity.EASY_WATCH_EARN -> {
            val watchDone = watchedSeconds >= requiredWatchSec
            val quizOk = payload.optionsEn.isEmpty() || selectedOptionIndex >= 0
            watchDone && quizOk
        }
        TaskEntity.EASY_ANSWER_EARN, TaskEntity.EASY_SIMPLE_SURVEY -> {
            selectedOptionIndex >= 0 || textAnswer.isNotBlank()
        }
        TaskEntity.EASY_LISTEN_ANSWER -> {
            audioClipPlayed && selectedOptionIndex >= 0
        }
        TaskEntity.EASY_VOICE_TASK -> {
            voiceQuality?.isAcceptable == true && proofAttachment.isNotBlank()
        }
        TaskEntity.EASY_PHOTO_TASK -> {
            proofAttachment.isNotBlank() && (selectedOptionIndex >= 0 || textAnswer.isNotBlank())
        }
        TaskEntity.EASY_EDUCATIONAL_GAME -> {
            if (pairs.isNotEmpty()) matchedPairs.size >= pairs.size else selectedOptionIndex >= 0 || textAnswer.isNotBlank()
        }
        else -> textAnswer.isNotBlank() && proofAttachment.isNotBlank()
    }

    AlertDialog(
        onDismissRequest = {
            audioPlayer.stop()
            recorderManager.release()
            onDismiss()
        },
        containerColor = NavyCard,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (task.isEasyTask()) easyTaskSubtypeLabel(easyType, currentLanguage) else "Task Execution & Proof",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = task.displayTitle(currentLanguage),
                        style = MaterialTheme.typography.labelSmall,
                        color = GreenAccent
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = "Timer",
                        tint = if (elapsedSeconds < task.minCompletionSeconds) StatusPending else GreenAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${elapsedSeconds}s",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (elapsedSeconds < task.minCompletionSeconds) StatusPending else GreenAccent
                    )
                }
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Quick Audio Guidance Bar inside every task
                item {
                    AudioGuideButton(
                        script = task.displayAudioScript(currentLanguage),
                        currentLanguage = currentLanguage,
                        audioPlayer = audioPlayer,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // === 1. WATCH & EARN ===
                if (easyType == TaskEntity.EASY_WATCH_EARN) {
                    item {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = DarkSurface),
                            border = BorderStroke(1.dp, if (isWatchingVideo) GreenAccent else DarkBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (lowDataMode) "Audio-First Video Mode (Low-Data)" else "Manual Video Player (No Autoplay)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = StatusBlue
                                    )
                                    Text(
                                        text = "${watchedSeconds}s / ${requiredWatchSec}s",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (watchedSeconds >= requiredWatchSec) GreenAccent else StatusPending
                                    )
                                }

                                if (!lowDataMode && isWatchingVideo && !task.videoUrl.isNullOrBlank()) {
                                    AndroidView(
                                        factory = { ctx ->
                                            VideoView(ctx).apply {
                                                setVideoURI(Uri.parse(task.videoUrl))
                                                setOnPreparedListener { mp ->
                                                    mp.isLooping = false
                                                    start()
                                                }
                                                setOnErrorListener { _, _, _ -> true }
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(140.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(110.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(NavySecondary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(10.dp)) {
                                            Icon(
                                                imageVector = if (isWatchingVideo) Icons.Default.GraphicEq else Icons.Default.Videocam,
                                                contentDescription = null,
                                                tint = GreenAccent,
                                                modifier = Modifier.size(34.dp)
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = if (isWatchingVideo) {
                                                    if (currentLanguage == AppLanguage.HAUSA) "Bidiyo yana tafiya... Ci gaba da kallo/sauraro" else "Lesson Playing... Keep watching/listening"
                                                } else {
                                                    if (currentLanguage == AppLanguage.HAUSA) "Danna Play don farawa (Ba ya farawa da kansa)" else "Tap Play to start (Autoplay disabled)"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }

                                LinearProgressIndicator(
                                    progress = { (watchedSeconds.toFloat() / requiredWatchSec.toFloat()).coerceIn(0f, 1f) },
                                    color = GreenAccent,
                                    trackColor = NavySecondary,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Button(
                                    onClick = {
                                        isWatchingVideo = !isWatchingVideo
                                        if (isWatchingVideo) {
                                            audioPlayer.speak(task.displayAudioScript(currentLanguage), currentLanguage)
                                        } else {
                                            audioPlayer.stop()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isWatchingVideo) StatusPending else GreenAccent,
                                        contentColor = NavyPrimary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Icon(if (isWatchingVideo) Icons.Default.Pause else Icons.Default.PlayArrow, null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isWatchingVideo) "Pause Lesson" else "Play Lesson",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // === 2. LISTEN & ANSWER AUDIO PLAYER ===
                if (easyType == TaskEntity.EASY_LISTEN_ANSWER) {
                    item {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = DarkSurface),
                            border = BorderStroke(1.dp, if (audioClipPlayed) GreenAccent else StatusBlue),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = if (currentLanguage == AppLanguage.HAUSA) "1. Saurari Labarin Hausa:" else "1. Play Hausa Audio Story:",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                val clipText = if (currentLanguage == AppLanguage.HAUSA) {
                                    payload.listenAudioScriptHa.ifBlank { task.hausaAudioScript }
                                } else {
                                    payload.listenAudioScriptHa.ifBlank { payload.listenAudioScriptEn }
                                }
                                Button(
                                    onClick = {
                                        audioClipPlayed = true
                                        audioPlayer.speak(clipText, AppLanguage.HAUSA)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                ) {
                                    Icon(Icons.Default.Headphones, null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (audioClipPlayed) "Replay Hausa Audio Clip" else "Play Hausa Audio Clip",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = if (currentLanguage == AppLanguage.HAUSA) payload.listenAudioScriptHa else "${payload.listenAudioScriptHa}\n(${payload.listenAudioScriptEn})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                // === 3. VOICE TASK RECORDER ===
                if (easyType == TaskEntity.EASY_VOICE_TASK) {
                    item {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = DarkSurface),
                            border = BorderStroke(1.dp, if (isRecording) StatusRejected else GreenAccent.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = if (currentLanguage == AppLanguage.HAUSA) "Jimlar da za ka karanta:" else "Read This Hausa Sentence Aloud:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                                Surface(shape = RoundedCornerShape(10.dp), color = NavySecondary, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "“${payload.voiceSentenceHa.ifBlank { "Sannu da zuwa TASK FREE" }}”",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = GreenAccent
                                        )
                                        if (payload.voiceSentenceEn.isNotBlank()) {
                                            Text(text = payload.voiceSentenceEn, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        }
                                    }
                                }

                                if (micPermissionDeniedHint) {
                                    Text(
                                        text = "Microphone permission is needed for Voice Tasks. Please grant microphone access to record.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StatusRejected
                                    )
                                }

                                Button(
                                    onClick = {
                                        if (!hasMicPermission) {
                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        } else if (!isRecording) {
                                            recordingSeconds = 0
                                            recorderManager.startRecording(task.id).onSuccess {
                                                isRecording = true
                                                voiceQuality = null
                                            }
                                        } else {
                                            isRecording = false
                                            val (file, quality) = recorderManager.stopAndEvaluate()
                                            recordedVoiceFile = file
                                            voiceQuality = quality
                                            if (quality.isAcceptable && file != null) {
                                                proofAttachment = file.name
                                                textAnswer = "Hausa voice recorded (${quality.durationSeconds}s): ${payload.voiceSentenceHa}"
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isRecording) StatusRejected else GreenAccent,
                                        contentColor = if (isRecording) TextPrimary else NavyPrimary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                ) {
                                    Icon(if (isRecording) Icons.Default.Stop else Icons.Default.Mic, null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isRecording) {
                                            "${LocalizationHelper.get("stop_recording", currentLanguage)} (${recordingSeconds}s)"
                                        } else {
                                            LocalizationHelper.get("record_voice", currentLanguage)
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                voiceQuality?.let { q ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (q.isAcceptable) StatusSuccess.copy(alpha = 0.14f) else StatusRejected.copy(alpha = 0.14f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Text(
                                                text = if (currentLanguage == AppLanguage.HAUSA) q.feedbackHa else q.feedbackEn,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (q.isAcceptable) GreenAccent else StatusRejected
                                            )
                                            if (q.isAcceptable && recordedVoiceFile != null) {
                                                TextButton(
                                                    onClick = {
                                                        if (isPlayingRecording) {
                                                            recorderManager.stopPlayback()
                                                            isPlayingRecording = false
                                                        } else {
                                                            recordedVoiceFile?.let { voiceFile ->
                                                                isPlayingRecording = true
                                                                recorderManager.playRecordedFile(voiceFile) {
                                                                    isPlayingRecording = false
                                                                }
                                                            }
                                                        }
                                                    }
                                                ) {
                                                    Text(if (isPlayingRecording) "Stop Playback" else "▶ Play Back My Voice", color = StatusBlue)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // === 4. PHOTO TASK (Privacy Notice + Photo Picker) ===
                if (easyType == TaskEntity.EASY_PHOTO_TASK) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = StatusPending.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, StatusPending),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.PrivacyTip, null, tint = StatusPending, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = LocalizationHelper.get("privacy_notice_photo", currentLanguage),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }

                // === 5. EDUCATIONAL GAME (Picture & Hausa Word Matching) ===
                if (easyType == TaskEntity.EASY_EDUCATIONAL_GAME && pairs.isNotEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = DarkSurface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = if (currentLanguage == AppLanguage.HAUSA) payload.questionHa.ifBlank { "Haɗa kalmomi da hotuna:" } else payload.questionEn.ifBlank { "Match each pair:" },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Matched: ${matchedPairs.size} / ${pairs.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (matchedPairs.size == pairs.size) GreenAccent else StatusBlue,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        pairs.forEach { (left, _) ->
                                            val isMatched = matchedPairs.containsKey(left)
                                            val isSelected = selectedLeft == left
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = when {
                                                    isMatched -> GreenAccent.copy(alpha = 0.2f)
                                                    isSelected -> StatusBlue.copy(alpha = 0.25f)
                                                    else -> NavySecondary
                                                },
                                                border = BorderStroke(1.dp, if (isSelected || isMatched) GreenAccent else DarkBorder),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .clickable(enabled = !isMatched) { selectedLeft = left }
                                            ) {
                                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                                    Text(left, fontWeight = FontWeight.Bold, color = if (isMatched) GreenAccent else TextPrimary)
                                                }
                                            }
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        shuffledRight.forEach { right ->
                                            val isMatched = matchedPairs.containsValue(right)
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (isMatched) GreenAccent.copy(alpha = 0.2f) else NavySecondary,
                                                border = BorderStroke(1.dp, if (isMatched) GreenAccent else DarkBorder),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .clickable(enabled = !isMatched && selectedLeft != null) {
                                                        val leftChoice = selectedLeft ?: return@clickable
                                                        val correctRight = pairs.firstOrNull { it.first == leftChoice }?.second
                                                        if (correctRight == right) {
                                                            matchedPairs[leftChoice] = right
                                                            selectedLeft = null
                                                            matchMistakeHint = null
                                                        } else {
                                                            matchMistakeHint = if (currentLanguage == AppLanguage.HAUSA) "Ba daidai ba — sake gwadawa!" else "Not a match — try another card!"
                                                        }
                                                    }
                                            ) {
                                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                                    Text(right, fontWeight = FontWeight.Medium, color = if (isMatched) GreenAccent else TextPrimary)
                                                }
                                            }
                                        }
                                    }
                                }
                                matchMistakeHint?.let {
                                    Text(it, style = MaterialTheme.typography.labelSmall, color = StatusPending)
                                }
                            }
                        }
                    }
                }

                // === SHARED MCQ / COMPREHENSION / SURVEY OPTIONS ===
                if (payload.optionsEn.isNotEmpty() && easyType != TaskEntity.EASY_VOICE_TASK && easyType != TaskEntity.EASY_EDUCATIONAL_GAME) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (payload.pictureHintEmoji.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(NavySecondary, RoundedCornerShape(10.dp))
                                        .padding(10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = payload.pictureHintEmoji, fontSize = 32.sp)
                                }
                            }
                            val qText = if (currentLanguage == AppLanguage.HAUSA && payload.questionHa.isNotBlank()) {
                                payload.questionHa
                            } else {
                                payload.questionEn
                            }
                            if (qText.isNotBlank()) {
                                Text(text = qText, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                            }
                            val opts = if (currentLanguage == AppLanguage.HAUSA && payload.optionsHa.size == payload.optionsEn.size) {
                                payload.optionsHa
                            } else {
                                payload.optionsEn
                            }
                            opts.forEachIndexed { idx, optLabel ->
                                val selected = selectedOptionIndex == idx
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) GreenAccent.copy(alpha = 0.18f) else DarkSurface,
                                    border = BorderStroke(1.dp, if (selected) GreenAccent else DarkBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedOptionIndex = idx
                                            textAnswer = "Selected Option ${idx + 1}: $optLabel"
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (selected) GreenAccent else NavySecondary,
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = ('A' + idx).toString(),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (selected) NavyPrimary else TextPrimary
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = optLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (selected) GreenAccent else TextPrimary,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // === STANDARD TEXT PROOF (for Skill Tasks + optional feedback) ===
                if (!task.isEasyTask() || easyType == TaskEntity.EASY_SIMPLE_SURVEY) {
                    item {
                        OutlinedTextField(
                            value = textAnswer,
                            onValueChange = { textAnswer = it },
                            label = {
                                Text(
                                    if (task.isEasyTask()) "Optional Short Comment" else LocalizationHelper.get("completed_details", currentLanguage) + " *",
                                    color = TextSecondary
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = if (task.isEasyTask()) 2 else 3,
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = DarkSurface,
                                unfocusedContainerColor = DarkSurface,
                                focusedBorderColor = GreenAccent,
                                unfocusedBorderColor = DarkBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )
                    }
                }

                // === ZERO-PERMISSION ANDROID PHOTO PICKER (Photo Tasks & Skill Tasks) ===
                if (!task.isEasyTask() || easyType == TaskEntity.EASY_PHOTO_TASK) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = proofAttachment,
                                onValueChange = { proofAttachment = it },
                                label = { Text("Proof Attachment *", color = TextSecondary) },
                                leadingIcon = { Icon(Icons.Default.AttachFile, null, tint = GreenAccent) },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = DarkSurface,
                                    unfocusedContainerColor = DarkSurface,
                                    focusedBorderColor = GreenAccent,
                                    unfocusedBorderColor = DarkBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                )
                            )
                            Button(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NavySecondary, contentColor = GreenAccent),
                                border = BorderStroke(1.dp, GreenAccent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Default.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(LocalizationHelper.get("pick_photo", currentLanguage), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text(if (currentLanguage == AppLanguage.HAUSA) "Ƙarin bayani (Ba dole ba)" else "Additional notes (Optional)", color = TextSecondary) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = DarkSurface,
                            unfocusedContainerColor = DarkSurface,
                            focusedBorderColor = GreenAccent,
                            unfocusedBorderColor = DarkBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalAnswer = when (easyType) {
                        TaskEntity.EASY_WATCH_EARN -> "Watch Verified (${watchedSeconds}s). $textAnswer".trim()
                        TaskEntity.EASY_LISTEN_ANSWER -> "Hausa Audio Verified. $textAnswer".trim()
                        TaskEntity.EASY_EDUCATIONAL_GAME -> {
                            if (pairs.isNotEmpty()) {
                                "Game Completed (${matchedPairs.size}/${pairs.size} matched): " +
                                    matchedPairs.entries.joinToString(", ") { "${it.key}=${it.value}" }
                            } else textAnswer
                        }
                        else -> textAnswer
                    }.ifBlank { "Easy Task (${easyType ?: "SKILL"}) completed." }

                    val finalProof = proofAttachment.ifBlank {
                        when (easyType) {
                            TaskEntity.EASY_WATCH_EARN -> "watch_verified_${watchedSeconds}s.log"
                            TaskEntity.EASY_ANSWER_EARN, TaskEntity.EASY_SIMPLE_SURVEY -> "quiz_choice_${selectedOptionIndex + 1}.json"
                            TaskEntity.EASY_LISTEN_ANSWER -> "audio_quiz_${selectedOptionIndex + 1}.json"
                            TaskEntity.EASY_EDUCATIONAL_GAME -> "game_matched_${matchedPairs.size}_of_${pairs.size}.json"
                            else -> "task_proof_${System.currentTimeMillis() % 10000}.txt"
                        }
                    }

                    audioPlayer.stop()
                    recorderManager.release()
                    onSubmitProof(startTime, finalAnswer, finalProof, notes)
                },
                enabled = canSubmit,
                colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("submit_proof_button")
            ) {
                Text(LocalizationHelper.get("submit_task", currentLanguage), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    audioPlayer.stop()
                    recorderManager.release()
                    onDismiss()
                },
                modifier = Modifier.height(48.dp)
            ) {
                Text(LocalizationHelper.get("cancel", currentLanguage), color = TextSecondary)
            }
        }
    )
}
