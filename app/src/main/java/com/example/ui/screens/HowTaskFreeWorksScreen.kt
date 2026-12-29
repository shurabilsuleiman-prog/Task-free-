package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WavingHand
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.TaskFreeViewModel
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySecondary
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusPending
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.AppLanguage
import com.example.util.LocalizationHelper
import com.example.util.TaskFreeAudioPlayer
import kotlinx.coroutines.delay

private data class EducationTopic(
    val number: Int,
    val icon: ImageVector,
    val titleEn: String,
    val titleHa: String,
    val summaryEn: String,
    val summaryHa: String,
    val audioScriptEn: String,
    val audioScriptHa: String
)

private val EDUCATION_TOPICS = listOf(
    EducationTopic(
        1, Icons.Default.WavingHand,
        "Welcome to TASK FREE", "Barka da zuwa TASK FREE",
        "TASK FREE helps everyone—with or without formal schooling—complete honest, funded micro-tasks and earn transparent rewards.",
        "TASK FREE tana taimaka wa kowa—ko da bai yi karatun boko ba—ya yi ayyuka masu sauƙi na gaskiya ya sami lada a bayyane.",
        "Welcome to TASK FREE. Everyone can participate using Easy Tasks or Skill Tasks in Hausa or English.",
        "Barka da zuwa TASK FREE. Kowa zai iya shiga don yin ayyuka masu sauƙi cikin Hausa ko Turanci."
    ),
    EducationTopic(
        2, Icons.Default.HowToReg,
        "How to Create an Account", "Yadda Ake Buɗe Asusu",
        "Sign up with your name, email, phone number, and password. You never pay any fee to join TASK FREE.",
        "Yi rajista da sunanka, imel, lambar waya da kalmar sirri. Ba a biyan ko sisi don shiga TASK FREE.",
        "Creating a free account takes one minute. Never pay anyone a fee or share your password.",
        "Buɗe asusu kyauta ne. Kada ka taɓa biyan kuɗi ko ba wani kalmar sirrinka."
    ),
    EducationTopic(
        3, Icons.Default.Search,
        "How to Find Tasks", "Yadda Ake Samun Ayyuka",
        "Open the Tasks tab. Choose 'Easy Tasks' for voice, video, photo, and picture games, or 'Skill Tasks' for professional gigs.",
        "Buɗe shafin Ayyuka. Zaɓi 'Ayyuka Masu Sauƙi' don murya, bidiyo, hoto da wasanni, ko 'Ayyukan Ƙwarewa'.",
        "Tap Tasks at the bottom. Pick Easy Tasks if you prefer short Hausa audio, video, or picture tasks.",
        "Danna Ayyuka a ƙasa. Zaɓi Ayyuka Masu Sauƙi don ayyukan murya, bidiyo, ko hotuna cikin Hausa."
    ),
    EducationTopic(
        4, Icons.Default.Bolt,
        "How to Complete Tasks", "Yadda Ake Yin Ayyuka",
        "Listen to the Hausa audio instructions, follow the clear steps carefully, and check the reward sponsor and budget before starting.",
        "Saurari bayanin Hausa, bi matakan a hankali, kuma ka duba mai ɗaukar nauyi da kuɗin lada kafin ka fara.",
        "Always tap Listen first if reading is difficult, then complete each step honestly.",
        "Danna Saurara kafin ka fara idan kana son jagorar murya, sannan ka bi matakan gaskiya."
    ),
    EducationTopic(
        5, Icons.Default.UploadFile,
        "How to Submit Proof", "Yadda Ake Aika Shaidar Aiki",
        "Record your Hausa voice, pick a safe product photo, answer a quiz, or type your details, then tap Submit For Review.",
        "Naɗi muryar Hausa, zaɓi hoton kaya (banda fuskar mutum), amsa tambaya, sannan ka danna Aika.",
        "Submit only clear, honest proof. Never include bank PINs, OTPs, or private faces.",
        "Ka aika shaidar gaskiya kaɗai. Kada ka haɗa da lambar sirri, OTP, ko fuskar mutum."
    ),
    EducationTopic(
        6, Icons.Default.VerifiedUser,
        "How Verification Works", "Yadda Ake Duba Aiki",
        "Reviewed submissions wait in 'Under Review' until an authorized verifier checks your proof and confirms quality.",
        "Ayyukan da aka aika suna zama a 'Ana Dubawa' har sai mai dubawa ya tabbatar da ingancinsu.",
        "Once submitted, administrators inspect your proof against the task checklist before unlocking rewards.",
        "Bayan ka aika, masu dubawa suna tabbatar da cewa shaidar ta yi daidai da ƙa'idar aikin."
    ),
    EducationTopic(
        7, Icons.Default.AccountBalanceWallet,
        "How Rewards Enter Wallet", "Yadda Lada Ke Shiga Asusun Kuɗi",
        "When approved, the reward moves from Pending Balance into your Available Balance with a unique ledger reference.",
        "Idan an amince da aikin, lada zai shiga cikin 'Kuɗin da ke Akwai' tare da lambar shaida a littafin kuɗi.",
        "Approved rewards immediately credit your Available Balance from the funded task sponsor budget.",
        "Da zaran an amince, kuɗin lada yana shiga asusun kuɗinka kai tsaye daga asusun mai ɗaukar nauyi."
    ),
    EducationTopic(
        8, Icons.Default.Shield,
        "How Withdrawals Work", "Yadda Ake Cire Kuɗi Zuwa Banki",
        "Adult eligible accounts (18+) can add verified Nigerian banks (Kuda, OPay, Moniepoint, GTBank, Access) and request payouts.",
        "Masu shekaru 18 zuwa sama za su iya saka asusun bankin Najeriya (Kuda, OPay, GTBank) su nemi cire kuɗi.",
        "Verify your Nigerian bank account inside Wallet or Profile, then request withdrawal once you reach the minimum threshold.",
        "Tabbatar da asusun bankinka a shafin Asusun Kuɗi, sannan ka nemi cire kuɗi idan ya kai mafi ƙanƙanta."
    ),
    EducationTopic(
        9, Icons.Default.People,
        "How Referrals Work", "Yadda Gayyato Abokai Ke Aiki",
        "Share your referral code with friends. Referral bonuses unlock only after your friend qualifies honestly (e.g. first approved task).",
        "Tura lambar gayyatarka ga abokai. Ana ba da kyautar gayyata bayan aboki ya kammala aikin gaskiya na farko.",
        "Invite real friends using your referral code to earn verified bonuses when they complete their first approved task.",
        "Gayyato abokai na gaskiya da lambarka don samun kyauta bayan sun kammala aikinsu na farko."
    ),
    EducationTopic(
        10, Icons.Default.SupportAgent,
        "How to Contact Support", "Yadda Ake Tuntuɓar Tallafi",
        "Need help? Open Profile -> Help & Support Desk to message our support team directly.",
        "Kana buƙatar taimako? Je zuwa Bayanai na -> Tallafi don tuntuɓar ma'aikatanmu kai tsaye.",
        "Our Help & Support Desk inside Profile lets you send questions directly to verified administrators.",
        "Idan kana da tambaya, shiga shafin Tallafi daga Bayanai na don tuntuɓar masu kula."
    )
)

@Composable
fun HowTaskFreeWorksScreen(
    viewModel: TaskFreeViewModel,
    onBack: () -> Unit,
    onTryEasyTasks: () -> Unit,
    onNavigateToSupport: () -> Unit
) {
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val lowDataMode by viewModel.lowDataMode.collectAsState()
    val context = LocalContext.current
    val audioPlayer = remember { TaskFreeAudioPlayer(context) }

    var playingTopicIndex by remember { mutableIntStateOf(-1) }
    var walkthroughPlaying by remember { mutableStateOf(false) }
    var walkthroughStep by remember { mutableIntStateOf(0) }

    DisposableEffect(Unit) {
        onDispose { audioPlayer.release() }
    }

    LaunchedEffect(walkthroughPlaying) {
        while (walkthroughPlaying) {
            delay(3500)
            walkthroughStep = (walkthroughStep + 1) % 3
        }
    }

    val walkthroughScenes = remember(currentLanguage) {
        if (currentLanguage == AppLanguage.HAUSA) {
            listOf(
                "Mataki 1: Zaɓi aiki mai sauƙi ko saurari bayanin Hausa",
                "Mataki 2: Naɗi murya, ɗauki hoto, ko amsa tambaya",
                "Mataki 3: Idan an tabbatar, lada zai shiga asusunka"
            )
        } else {
            listOf(
                "Scene 1: Pick an Easy Task & tap Listen for Hausa guidance",
                "Scene 2: Record voice, pick safe photo, or play quiz",
                "Scene 3: Verified tasks credit your wallet transparently"
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(
                    onClick = {
                        audioPlayer.stop()
                        onBack()
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Column {
                    Text(
                        text = LocalizationHelper.get("how_it_works_title", currentLanguage),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary
                    )
                    Text(
                        text = LocalizationHelper.get("how_it_works_subtitle", currentLanguage),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = NavySecondary,
                    border = BorderStroke(1.dp, DarkBorder),
                    onClick = { viewModel.toggleLanguage() },
                    modifier = Modifier.height(40.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Language, null, tint = GreenAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (currentLanguage == AppLanguage.HAUSA) "HA" else "EN",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = GreenAccent
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hero Banner + Visual Walkthrough Player (No Autoplay, Low-Data friendly)
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = NavyCard),
                    border = BorderStroke(1.dp, DarkBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (!lowDataMode) {
                            Image(
                                painter = painterResource(id = R.drawable.img_education_guide_1795513957135),
                                contentDescription = LocalizationHelper.get("how_it_works_title", currentLanguage),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(145.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = NavySecondary,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.DataSaverOn, null, tint = StatusBlue, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (currentLanguage == AppLanguage.HAUSA) "Yanayin Rage Data Yana Kunne — Ana amfani da murya da rubutu mai sauƙi" else "Low-Data Mode On — Heavy images paused, audio guidance ready",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StatusBlue
                                    )
                                }
                            }
                        }

                        // Visual Walkthrough Step Box
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = DarkSurface,
                            border = BorderStroke(1.dp, if (walkthroughPlaying) GreenAccent else DarkBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = walkthroughScenes[walkthroughStep],
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = GreenAccent
                                )
                                LinearProgressIndicator(
                                    progress = { (walkthroughStep + 1) / 3f },
                                    color = GreenAccent,
                                    trackColor = NavySecondary,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    walkthroughPlaying = !walkthroughPlaying
                                    if (walkthroughPlaying) {
                                        val script = walkthroughScenes.joinToString(". ")
                                        audioPlayer.speak(script, currentLanguage)
                                    } else {
                                        audioPlayer.stop()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (walkthroughPlaying) StatusPending else GreenAccent,
                                    contentColor = NavyPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("education_play_walkthrough_button")
                            ) {
                                Icon(if (walkthroughPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (walkthroughPlaying) {
                                        if (currentLanguage == AppLanguage.HAUSA) "Tsayar" else "Pause Tour"
                                    } else {
                                        if (currentLanguage == AppLanguage.HAUSA) "Kunna Jagora" else "Play Tour"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            OutlinedButton(
                                onClick = { viewModel.toggleLowDataMode() },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = if (lowDataMode) GreenAccent else TextSecondary),
                                border = BorderStroke(1.dp, if (lowDataMode) GreenAccent else DarkBorder),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Default.DataSaverOn, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (lowDataMode) "Low-Data ON" else "Low-Data", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            // 10 Numbered Accessible Chapters
            itemsIndexed(EDUCATION_TOPICS) { idx, topic ->
                val isPlayingThis = playingTopicIndex == idx
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = NavyCard),
                    border = BorderStroke(1.dp, if (isPlayingThis) GreenAccent else DarkBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(GreenAccent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(topic.icon, contentDescription = null, tint = GreenAccent, modifier = Modifier.size(20.dp))
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "${topic.number}. ${if (currentLanguage == AppLanguage.HAUSA) topic.titleHa else topic.titleEn}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = if (currentLanguage == AppLanguage.HAUSA) topic.titleEn else topic.titleHa,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    if (isPlayingThis) {
                                        audioPlayer.stop()
                                        playingTopicIndex = -1
                                    } else {
                                        playingTopicIndex = idx
                                        val script = if (currentLanguage == AppLanguage.HAUSA) topic.audioScriptHa else topic.audioScriptEn
                                        audioPlayer.speak(script, currentLanguage) { active ->
                                            if (!active && playingTopicIndex == idx) playingTopicIndex = -1
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(if (isPlayingThis) GreenAccent else NavySecondary)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "Listen",
                                    tint = if (isPlayingThis) NavyPrimary else GreenAccent
                                )
                            }
                        }

                        Text(
                            text = if (currentLanguage == AppLanguage.HAUSA) topic.summaryHa else topic.summaryEn,
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 14.sp,
                            color = TextPrimary
                        )
                        Text(
                            text = if (currentLanguage == AppLanguage.HAUSA) topic.summaryEn else topic.summaryHa,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            // Bottom Action Buttons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onTryEasyTasks,
                        colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                    ) {
                        Text(
                            text = if (currentLanguage == AppLanguage.HAUSA) "Gwada Ayyuka Masu Sauƙi" else "Browse Easy Tasks",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = onNavigateToSupport,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusBlue),
                        border = BorderStroke(1.dp, StatusBlue),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Text(LocalizationHelper.get("support", currentLanguage), fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
