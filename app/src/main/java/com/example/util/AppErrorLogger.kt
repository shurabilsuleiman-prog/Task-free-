package com.example.util

import android.content.Context
import android.util.Log
import com.example.data.local.AppDatabase
import com.example.data.local.entity.AppErrorLogEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Production-ready persistent logging and exception tracking engine for TaskFree.
 * Ensures critical failures in wallet transactions, task verifications, and UI boundaries
 * are persisted locally to SQLite Room and disk, and exposed for developer/admin debugging.
 */
object AppErrorLogger {

    private const val TAG = "TaskFreeErrorLogger"
    private val scope = CoroutineScope(Dispatchers.IO)
    private var database: AppDatabase? = null
    private var logsDirectory: File? = null
    private val isHandlerInstalled = AtomicBoolean(false)

    // In-memory hot cache of recent logs for instant UI display & error boundary queries
    private val _recentLogs = MutableStateFlow<List<AppErrorLogEntity>>(emptyList())
    val recentLogs: StateFlow<List<AppErrorLogEntity>> = _recentLogs.asStateFlow()

    // Last caught critical boundary exception
    private val _lastBoundaryError = MutableStateFlow<AppErrorLogEntity?>(null)
    val lastBoundaryError: StateFlow<AppErrorLogEntity?> = _lastBoundaryError.asStateFlow()

    fun init(context: Context, db: AppDatabase? = null) {
        if (db != null) {
            this.database = db
        } else {
            this.database = AppDatabase.getInstance(context)
        }
        try {
            val dir = File(context.filesDir, "diagnostics_logs")
            if (!dir.exists()) dir.mkdirs()
            logsDirectory = dir
        } catch (e: Exception) {
            safeLog("ERROR", "Failed to create diagnostics log directory", e)
        }
    }

    fun setDatabase(db: AppDatabase) {
        this.database = db
    }

    /**
     * Installs global JVM UncaughtExceptionHandler to catch uncaught runtime crashes
     */
    fun installGlobalExceptionHandler(context: Context) {
        if (isHandlerInstalled.compareAndSet(false, true)) {
            val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                try {
                    val errorRef = generateErrorReference("CRASH")
                    val entity = AppErrorLogEntity(
                        id = errorRef,
                        tag = "UNCAUGHT_EXCEPTION",
                        severity = "CRITICAL",
                        message = "Fatal uncaught exception on thread [${thread.name}]: ${throwable.message ?: throwable.javaClass.simpleName}",
                        stackTrace = getStackTraceString(throwable),
                        operationContext = "Global Thread Uncaught Handler",
                        timestamp = System.currentTimeMillis()
                    )
                    // Write synchronously to disk file for survival across process termination
                    writeToEmergencyLogFile(entity)
                    // Push to in-memory state
                    prependLog(entity)
                    safeLog("CRITICAL", "FATAL CRASH CAPTURED: ${entity.id} - ${entity.message}", throwable)
                } catch (e: Exception) {
                    safeLog("ERROR", "Error in uncaught exception handler", e)
                } finally {
                    defaultHandler?.uncaughtException(thread, throwable)
                }
            }
            safeLog("INFO", "Global Uncaught Exception Handler successfully initialized.")
        }
    }

    /**
     * Record a general application exception
     */
    fun recordError(
        tag: String,
        message: String,
        throwable: Throwable? = null,
        severity: String = "ERROR",
        operationContext: String = "",
        userId: String? = null,
        referenceId: String? = null
    ): AppErrorLogEntity {
        val errorId = generateErrorReference(tag)
        val stackTrace = throwable?.let { getStackTraceString(it) } ?: ""

        val entity = AppErrorLogEntity(
            id = errorId,
            tag = tag,
            severity = severity,
            message = message,
            stackTrace = stackTrace,
            operationContext = operationContext,
            userId = userId,
            referenceId = referenceId,
            timestamp = System.currentTimeMillis()
        )

        logEntity(entity, throwable)
        return entity
    }

    /**
     * Captures wallet-specific critical failures (withdrawal processing, overdraw attempts, balance inconsistencies)
     */
    fun recordWalletError(
        operation: String,
        amount: Double?,
        userId: String?,
        throwable: Throwable?,
        referenceId: String? = null,
        details: String? = null
    ): AppErrorLogEntity {
        val contextInfo = buildString {
            append("Wallet Op: ").append(operation)
            if (amount != null) append(" | Amount: ₦").append(String.format(Locale.US, "%.2f", amount))
            if (!details.isNullOrBlank()) append(" | Details: ").append(details)
        }

        return recordError(
            tag = "WALLET_OP",
            message = "Wallet operation '$operation' failed: ${throwable?.message ?: "Unknown wallet fault"}",
            throwable = throwable,
            severity = "CRITICAL",
            operationContext = contextInfo,
            userId = userId,
            referenceId = referenceId
        )
    }

    /**
     * Captures task-specific critical failures (submission persistence failure, duplicate review error)
     */
    fun recordTaskError(
        operation: String,
        taskId: String?,
        submissionId: String?,
        userId: String?,
        throwable: Throwable?,
        details: String? = null
    ): AppErrorLogEntity {
        val contextInfo = buildString {
            append("Task Op: ").append(operation)
            if (!taskId.isNullOrBlank()) append(" | TaskId: ").append(taskId)
            if (!submissionId.isNullOrBlank()) append(" | SubId: ").append(submissionId)
            if (!details.isNullOrBlank()) append(" | Details: ").append(details)
        }

        return recordError(
            tag = "TASK_OP",
            message = "Task operation '$operation' failed: ${throwable?.message ?: "Task execution error"}",
            throwable = throwable,
            severity = "ERROR",
            operationContext = contextInfo,
            userId = userId,
            referenceId = submissionId ?: taskId
        )
    }

    /**
     * Captures UI Error Boundary catches
     */
    fun recordBoundaryException(
        throwable: Throwable,
        screenRoute: String?,
        userId: String? = null
    ): AppErrorLogEntity {
        val entity = recordError(
            tag = "UI_BOUNDARY",
            message = "Unhandled UI Boundary exception on route '$screenRoute': ${throwable.message ?: throwable.javaClass.simpleName}",
            throwable = throwable,
            severity = "CRITICAL",
            operationContext = "Screen Route: ${screenRoute ?: "Unknown"}",
            userId = userId
        )
        _lastBoundaryError.value = entity
        return entity
    }

    fun clearBoundaryError() {
        _lastBoundaryError.value = null
    }

    fun clearAllLogs() {
        _recentLogs.value = emptyList()
        scope.launch {
            try {
                database?.errorLogDao()?.clearAllLogs()
            } catch (e: Exception) {
                safeLog("ERROR", "Error clearing logs from database", e)
            }
        }
    }

    private fun logEntity(entity: AppErrorLogEntity, throwable: Throwable?) {
        // 1. Android Logcat / Console Fallback
        safeLog(entity.severity, "[${entity.id}] [${entity.tag}] ${entity.message}", throwable)

        // 2. Prepend to in-memory state
        prependLog(entity)

        // 3. Persist to Room SQLite asynchronously
        scope.launch {
            try {
                database?.errorLogDao()?.insertErrorLog(entity)
            } catch (e: Exception) {
                safeLog("ERROR", "Failed to persist error log into Room DB: ${e.message}", e)
                writeToEmergencyLogFile(entity)
            }
        }
    }

    private fun safeLog(severity: String, msg: String, throwable: Throwable? = null) {
        try {
            when (severity) {
                "CRITICAL", "ERROR" -> Log.e(TAG, msg, throwable)
                "WARNING" -> Log.w(TAG, msg, throwable)
                else -> Log.i(TAG, msg)
            }
        } catch (_: Throwable) {
            // Graceful console fallback for JVM unit test environments
            if (throwable != null) {
                System.err.println("[$TAG] [$severity] $msg")
            } else {
                println("[$TAG] [$severity] $msg")
            }
        }
    }

    private fun prependLog(entity: AppErrorLogEntity) {
        val current = _recentLogs.value.toMutableList()
        current.add(0, entity)
        if (current.size > 100) {
            _recentLogs.value = current.take(100)
        } else {
            _recentLogs.value = current
        }
    }

    private fun writeToEmergencyLogFile(entity: AppErrorLogEntity) {
        try {
            val dir = logsDirectory ?: return
            val file = File(dir, "emergency_errors.log")
            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date(entity.timestamp))
            val logLine = "[$timestamp] [${entity.severity}] [${entity.tag}] [${entity.id}] ${entity.message} (Ctx: ${entity.operationContext})\n${entity.stackTrace}\n---\n"
            file.appendText(logLine)
        } catch (e: Exception) {
            Log.e(TAG, "Emergency file logging failed", e)
        }
    }

    fun generateErrorReference(prefix: String = "ERR"): String {
        val cleanPrefix = prefix.replace("[^A-Za-z0-9]".toRegex(), "").take(6).uppercase()
        val randomSuffix = (1000..9999).random()
        val timestampShort = System.currentTimeMillis().toString().takeLast(6)
        return "ERR-$cleanPrefix-$timestampShort$randomSuffix"
    }

    fun getStackTraceString(throwable: Throwable): String {
        val sw = StringWriter()
        val pw = PrintWriter(sw)
        throwable.printStackTrace(pw)
        return sw.toString()
    }
}
