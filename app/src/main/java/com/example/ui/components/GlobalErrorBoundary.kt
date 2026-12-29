package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.AppErrorLogEntity
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySecondary
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusRejected
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.AppErrorLogger
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Controller class managing the active state of an Error Boundary.
 */
class ErrorBoundaryController(
    val reportError: (Throwable, String?) -> Unit,
    val clearError: () -> Unit,
    val currentError: AppErrorLogEntity?
)

val LocalErrorBoundary = compositionLocalOf<ErrorBoundaryController> {
    ErrorBoundaryController(
        reportError = { _, _ -> },
        clearError = { },
        currentError = null
    )
}

/**
 * Global Error Boundary Composable.
 * Catches or receives application-side exceptions, logs them persistently through AppErrorLogger,
 * and presents an un-intrusive, production-grade fallback recovery screen without crashing.
 */
@Composable
fun TaskFreeErrorBoundary(
    modifier: Modifier = Modifier,
    currentRoute: String? = null,
    userId: String? = null,
    onNavigateToHome: () -> Unit = {},
    content: @Composable () -> Unit
) {
    var caughtError by remember { mutableStateOf<AppErrorLogEntity?>(null) }
    val lastLoggerBoundaryError by AppErrorLogger.lastBoundaryError.collectAsState()

    // Sync if logger recorded a boundary error from outside
    LaunchedEffect(lastLoggerBoundaryError) {
        if (lastLoggerBoundaryError != null && caughtError == null) {
            caughtError = lastLoggerBoundaryError
        }
    }

    val controller = remember(caughtError, currentRoute, userId) {
        ErrorBoundaryController(
            reportError = { throwable, customContext ->
                val entity = AppErrorLogger.recordError(
                    tag = "UI_BOUNDARY",
                    message = throwable.message ?: throwable.javaClass.simpleName,
                    throwable = throwable,
                    severity = "CRITICAL",
                    operationContext = customContext ?: "Route: ${currentRoute ?: "App"}",
                    userId = userId
                )
                caughtError = entity
            },
            clearError = {
                caughtError = null
                AppErrorLogger.clearBoundaryError()
            },
            currentError = caughtError
        )
    }

    CompositionLocalProvider(LocalErrorBoundary provides controller) {
        val activeError = caughtError
        if (activeError != null) {
            ErrorBoundaryFallbackScreen(
                errorEntity = activeError,
                onRetry = {
                    caughtError = null
                    AppErrorLogger.clearBoundaryError()
                },
                onGoHome = {
                    caughtError = null
                    AppErrorLogger.clearBoundaryError()
                    onNavigateToHome()
                }
            )
        } else {
            Box(modifier = modifier) {
                content()
            }
        }
    }
}

@Composable
fun ErrorBoundaryFallbackScreen(
    errorEntity: AppErrorLogEntity,
    onRetry: () -> Unit,
    onGoHome: () -> Unit
) {
    val context = LocalContext.current
    var showDetails by remember { mutableStateOf(false) }
    val formattedTime = remember(errorEntity.timestamp) {
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(errorEntity.timestamp))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Icon
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(StatusRejected.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.WarningAmber,
                    contentDescription = "Error Alert",
                    tint = StatusRejected,
                    modifier = Modifier.size(38.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Something Went Wrong",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "An application error was caught and safely contained. Financial balances and tasks were protected by database isolation.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Reference Badge Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = NavyCard),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Incident Reference", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                text = errorEntity.id,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = GreenAccent
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = StatusRejected.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = errorEntity.severity,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = StatusRejected,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Scope: ${errorEntity.tag}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Text(
                            text = formattedTime,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }

                    if (errorEntity.operationContext.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Context: ${errorEntity.operationContext}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Expandable Technical Diagnostics
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = NavySecondary),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Technical Diagnostics",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = ClipData.newPlainText(
                                        "Error Diagnostics",
                                        "Reference: ${errorEntity.id}\nTag: ${errorEntity.tag}\nMessage: ${errorEntity.message}\nContext: ${errorEntity.operationContext}\n\nStackTrace:\n${errorEntity.stackTrace}"
                                    )
                                    clipboard.setPrimaryClip(clip)
                                    Toast.makeText(context, "Diagnostics copied to clipboard", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy Details", tint = GreenAccent, modifier = Modifier.size(16.dp))
                            }

                            IconButton(
                                onClick = { showDetails = !showDetails },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    if (showDetails) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Toggle Details",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = errorEntity.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusPending,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    AnimatedVisibility(visible = showDetails) {
                        Column {
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(DarkBackground, RoundedCornerShape(8.dp))
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = if (errorEntity.stackTrace.isNotBlank()) errorEntity.stackTrace else "No further stacktrace provided.",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = TextMuted,
                                    lineHeight = 14.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Action Buttons
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Try Again / Reload View", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onGoHome,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Return to Home Dashboard")
            }
        }
    }
}
