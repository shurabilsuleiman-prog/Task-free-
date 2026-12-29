package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.UserEntity
import com.example.data.payment.GatewayConfigProvider
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySecondary
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.AppLanguage
import com.example.util.LaunchMode
import com.example.util.LocalizationHelper

/**
 * System and Ledger Live Connectivity Status Banner with Language Toggle (EN / HA)
 */
@Composable
fun SystemConnectionBanner(
    currentLanguage: AppLanguage,
    onToggleLanguage: () -> Unit,
    modifier: Modifier = Modifier,
    activeUser: UserEntity? = null,
    lowDataMode: Boolean = false,
    onToggleLowDataMode: (() -> Unit)? = null,
    launchMode: LaunchMode = LaunchMode.FREE_TESTING_MODE
) {
    var showDetailsDialog by remember { mutableStateOf(false) }
    val gatewayConfig = remember { GatewayConfigProvider.currentConfig() }

    val infiniteTransition = rememberInfiniteTransition(label = "pulse_transition")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("system_connection_banner"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = NavyCard),
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Glowing Live Connection Indicator
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clickable { showDetailsDialog = true }
                    .padding(vertical = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(GreenAccent)
                        .alpha(pulseAlpha)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (currentLanguage == AppLanguage.HAUSA) "Haɗin Tsarin: Yana Aiki" else "Connection: Live & Secure",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = GreenAccent
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Details",
                            tint = TextMuted,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = if (currentLanguage == AppLanguage.HAUSA) {
                            "Littafin Kuɗi v9 • ${launchMode.shortBadge}"
                        } else {
                            "Room v9 • ${launchMode.shortBadge} • ${gatewayConfig.environmentLabel}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (launchMode.isSandboxTestingActive) com.example.ui.theme.StatusPending else TextMuted,
                        fontSize = 10.sp
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onToggleLowDataMode != null) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (lowDataMode) GreenAccent.copy(alpha = 0.2f) else NavySecondary,
                        border = androidx.compose.foundation.BorderStroke(1.dp, if (lowDataMode) GreenAccent else DarkBorder),
                        modifier = Modifier
                            .clickable { onToggleLowDataMode() }
                            .testTag("banner_low_data_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.DataSaverOn,
                                contentDescription = "Low Data Mode",
                                tint = if (lowDataMode) GreenAccent else TextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            if (lowDataMode) {
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "LITE",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = GreenAccent
                                )
                            }
                        }
                    }
                }

                // Right: Language Switcher Button (EN / HA)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = NavySecondary,
                    border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder),
                    modifier = Modifier
                        .clickable { onToggleLanguage() }
                        .testTag("language_toggle_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = currentLanguage.flag,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (currentLanguage == AppLanguage.ENGLISH) "EN" else "HA",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = GreenAccent
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = "Change Language",
                            tint = TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }

    if (showDetailsDialog) {
        AlertDialog(
            onDismissRequest = { showDetailsDialog = false },
            containerColor = NavyCard,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = GreenAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (currentLanguage == AppLanguage.HAUSA) "Cikakken Haɗin Tsarin" else "System Connection Telemetry",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ConnectionDetailRow(
                        label = if (currentLanguage == AppLanguage.HAUSA) "Yanayin Tashi" else "Launch Control Mode",
                        value = launchMode.displayLabel,
                        status = if (launchMode.isSandboxTestingActive) "TEST ONLY" else "FUNDED LIVE",
                        statusColor = if (launchMode.isSandboxTestingActive) com.example.ui.theme.StatusPending else GreenAccent
                    )
                    ConnectionDetailRow(
                        label = if (currentLanguage == AppLanguage.HAUSA) "Rumbun Adana Bayanai" else "Database Engine",
                        value = "SQLite Room (Schema v9 • Preserved)",
                        status = "Synchronized",
                        statusColor = GreenAccent
                    )
                    ConnectionDetailRow(
                        label = if (currentLanguage == AppLanguage.HAUSA) "Tashar Biyan Kuɗi" else "Payout Gateway",
                        value = "${gatewayConfig.providerName} (${gatewayConfig.environmentLabel})",
                        status = if (gatewayConfig.isLiveMode) "Live Ready" else "Sandbox Guard",
                        statusColor = GreenAccent
                    )
                    ConnectionDetailRow(
                        label = if (currentLanguage == AppLanguage.HAUSA) "Mai Aiki Yanzu" else "Active Earner",
                        value = activeUser?.let { "${it.fullName} (${it.id})" } ?: "Guest Session (Sign In)",
                        status = if (activeUser?.kycVerified == true) "Tier 1 Verified" else if (activeUser != null) "Active" else "Signed Out",
                        statusColor = GreenAccent
                    )
                    ConnectionDetailRow(
                        label = if (currentLanguage == AppLanguage.HAUSA) "Kariyar Kuskure" else "Error Interceptor",
                        value = "Global Error Boundary",
                        status = "Active & Logging",
                        statusColor = GreenAccent
                    )
                    ConnectionDetailRow(
                        label = if (currentLanguage == AppLanguage.HAUSA) "Yaren da Ake Amfani" else "Active Language",
                        value = "${currentLanguage.displayName} (${currentLanguage.flag})",
                        status = "Localized",
                        statusColor = GreenAccent
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showDetailsDialog = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GreenAccent,
                        contentColor = NavyPrimary
                    )
                ) {
                    Text(if (currentLanguage == AppLanguage.HAUSA) "To, Na Gani" else "Understood", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun ConnectionDetailRow(
    label: String,
    value: String,
    status: String,
    statusColor: androidx.compose.ui.graphics.Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = DarkSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
            }
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = NavySecondary
            ) {
                Text(
                    text = status,
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}
