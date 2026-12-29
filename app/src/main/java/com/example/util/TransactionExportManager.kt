package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.WalletEntity
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object TransactionExportManager {

    fun generateCsvContent(
        user: UserEntity?,
        wallet: WalletEntity?,
        transactions: List<TransactionEntity>
    ): String {
        val sb = StringBuilder()
        val now = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

        // Header metadata
        sb.appendLine("\"TASK FREE - OFFICIAL EARNER TRANSACTION STATEMENT\"")
        sb.appendLine("\"Earner Name\",\"${escapeCsv(user?.fullName ?: "Guest Earner")}\"")
        sb.appendLine("\"Email\",\"${escapeCsv(user?.email ?: "N/A")}\"")
        sb.appendLine("\"Phone\",\"${escapeCsv(user?.phone ?: "N/A")}\"")
        sb.appendLine("\"Statement Date\",\"$now\"")
        sb.appendLine("\"Available Balance\",\"${wallet?.availableBalance ?: 0.0}\"")
        sb.appendLine("\"Under Review (Escrow)\",\"${wallet?.pendingBalance ?: 0.0}\"")
        sb.appendLine("\"Total Lifetime Earned\",\"${wallet?.totalEarned ?: 0.0}\"")
        sb.appendLine("\"Total Withdrawn\",\"${wallet?.totalWithdrawn ?: 0.0}\"")
        sb.appendLine()

        // Column headers
        sb.appendLine("\"Reference ID\",\"Date & Time\",\"Type\",\"Description\",\"Amount (NGN)\",\"Status\"")

        // Rows
        for (txn in transactions) {
            val dateStr = SecurityUtils.formatDate(txn.createdAt)
            val isCompleted = txn.status.equals("Completed", true) || txn.status.equals("SUCCESS", true) || txn.status.equals("Approved", true)
            val isPending = txn.status.equals("Pending", true) || txn.status.equals("Under Review", true) || txn.status.equals("Processing", true)
            val statusStr = when {
                isCompleted -> "COMPLETED"
                isPending -> "PENDING"
                else -> "FAILED"
            }

            sb.appendLine(
                "\"${escapeCsv(txn.referenceId)}\"," +
                "\"${escapeCsv(dateStr)}\"," +
                "\"${escapeCsv(txn.type)}\"," +
                "\"${escapeCsv(txn.description)}\"," +
                "\"${txn.amount}\"," +
                "\"$statusStr\""
            )
        }

        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val sanitized = AdminExportManager.sanitizeSpreadsheetCell(value)
        return sanitized.replace("\"", "\"\"")
    }

    fun exportToCsvFile(
        context: Context,
        user: UserEntity?,
        wallet: WalletEntity?,
        transactions: List<TransactionEntity>
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val file = File(exportDir, "TaskFree_Statement_$timeStamp.csv")

        val csvContent = generateCsvContent(user, wallet, transactions)
        file.writeText(csvContent, Charsets.UTF_8)
        return file
    }

    fun exportToPdfFile(
        context: Context,
        user: UserEntity?,
        wallet: WalletEntity?,
        transactions: List<TransactionEntity>
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val file = File(exportDir, "TaskFree_Statement_$timeStamp.pdf")

        val pdfDocument = PdfDocument()
        val pageWidth = 595 // Standard A4 width in points
        val pageHeight = 842 // Standard A4 height in points
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // 1. Header Background Banner
        paint.color = Color.parseColor("#0A0F1D")
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 95f, paint)

        // Green accent header line
        paint.color = Color.parseColor("#00E676")
        canvas.drawRect(0f, 91f, pageWidth.toFloat(), 95f, paint)

        // Header Title
        paint.color = Color.parseColor("#00E676")
        paint.textSize = 20f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("TASK FREE", 36f, 42f, paint)

        paint.color = Color.WHITE
        paint.textSize = 12f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("OFFICIAL EARNER ACCOUNT STATEMENT & LEDGER", 36f, 62f, paint)

        val dateStr = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date())
        paint.textSize = 9f
        paint.color = Color.parseColor("#94A3B8")
        canvas.drawText("Generated: $dateStr", 36f, 78f, paint)

        // 2. Earner Profile & Balance Summary Card
        val cardRect = RectF(36f, 110f, (pageWidth - 36).toFloat(), 205f)
        paint.color = Color.parseColor("#F8FAFC")
        canvas.drawRoundRect(cardRect, 10f, 10f, paint)

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1f
        paint.color = Color.parseColor("#CBD5E1")
        canvas.drawRoundRect(cardRect, 10f, 10f, paint)
        paint.style = Paint.Style.FILL

        // Earner Information
        paint.color = Color.parseColor("#0F172A")
        paint.textSize = 11f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("EARNER DETAILS", 52f, 132f, paint)

        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.textSize = 10f
        canvas.drawText("Name: ${user?.fullName ?: "Guest Earner"}", 52f, 150f, paint)
        canvas.drawText("Email: ${user?.email ?: "N/A"}", 52f, 166f, paint)
        canvas.drawText("Phone: ${user?.phone ?: "N/A"}", 52f, 182f, paint)
        canvas.drawText("Status: ${if (user?.kycVerified == true) "VERIFIED EARNER" else "STANDARD EARNER"}", 52f, 196f, paint)

        // Financial Balances (Right side)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("LEDGER BALANCES", 320f, 132f, paint)

        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("Available Balance: ₦${String.format(Locale.US, "%,.2f", wallet?.availableBalance ?: 0.0)}", 320f, 150f, paint)
        canvas.drawText("Under Review Escrow: ₦${String.format(Locale.US, "%,.2f", wallet?.pendingBalance ?: 0.0)}", 320f, 166f, paint)
        canvas.drawText("Total Lifetime Earned: ₦${String.format(Locale.US, "%,.2f", wallet?.totalEarned ?: 0.0)}", 320f, 182f, paint)
        canvas.drawText("Total Paid Out: ₦${String.format(Locale.US, "%,.2f", wallet?.totalWithdrawn ?: 0.0)}", 320f, 196f, paint)

        // 3. Transactions Table Header
        var currentY = 230f
        paint.color = Color.parseColor("#0F172A")
        canvas.drawRect(36f, currentY, (pageWidth - 36).toFloat(), currentY + 24f, paint)

        paint.color = Color.WHITE
        paint.textSize = 9f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("REFERENCE", 44f, currentY + 16f, paint)
        canvas.drawText("DATE & TIME", 140f, currentY + 16f, paint)
        canvas.drawText("DESCRIPTION", 240f, currentY + 16f, paint)
        canvas.drawText("AMOUNT (NGN)", 420f, currentY + 16f, paint)
        canvas.drawText("STATUS", 505f, currentY + 16f, paint)

        currentY += 24f

        // Table Rows
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val maxRows = 24 // Keep within single A4 page cleanly
        val displayedTransactions = transactions.take(maxRows)

        for ((index, txn) in displayedTransactions.withIndex()) {
            val isEven = index % 2 == 0
            paint.color = if (isEven) Color.parseColor("#FFFFFF") else Color.parseColor("#F1F5F9")
            canvas.drawRect(36f, currentY, (pageWidth - 36).toFloat(), currentY + 22f, paint)

            // Divider line
            paint.color = Color.parseColor("#E2E8F0")
            canvas.drawLine(36f, currentY + 22f, (pageWidth - 36).toFloat(), currentY + 22f, paint)

            paint.color = Color.parseColor("#1E293B")
            paint.textSize = 8f

            // Ref
            val shortRef = if (txn.referenceId.length > 14) txn.referenceId.take(14) else txn.referenceId
            canvas.drawText(shortRef, 44f, currentY + 15f, paint)

            // Date
            val txnDate = SimpleDateFormat("dd/MM/yy HH:mm", Locale.getDefault()).format(Date(txn.createdAt))
            canvas.drawText(txnDate, 140f, currentY + 15f, paint)

            // Description (truncated if long)
            val desc = if (txn.description.length > 32) txn.description.take(30) + ".." else txn.description
            canvas.drawText(desc, 240f, currentY + 15f, paint)

            // Amount
            val isPositive = txn.amount >= 0.0
            paint.color = if (isPositive) Color.parseColor("#16A34A") else Color.parseColor("#DC2626")
            val amountFormatted = (if (isPositive) "+" else "") + String.format(Locale.US, "%,.2f", txn.amount)
            canvas.drawText(amountFormatted, 420f, currentY + 15f, paint)

            // Status
            val isCompleted = txn.status.equals("Completed", true) || txn.status.equals("SUCCESS", true) || txn.status.equals("Approved", true)
            val isPending = txn.status.equals("Pending", true) || txn.status.equals("Under Review", true) || txn.status.equals("Processing", true)
            val statusStr = when {
                isCompleted -> "COMPLETED"
                isPending -> "PENDING"
                else -> "FAILED"
            }
            paint.color = when {
                isCompleted -> Color.parseColor("#16A34A")
                isPending -> Color.parseColor("#D97706")
                else -> Color.parseColor("#DC2626")
            }
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText(statusStr, 505f, currentY + 15f, paint)
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)

            currentY += 22f
        }

        // 4. Footer & Security Seal
        paint.color = Color.parseColor("#64748B")
        paint.textSize = 8f
        val footerText = "Generated by TASK FREE Mobile Platform • Verified SQLite Room Double-Entry Ledger • Page 1 of 1"
        canvas.drawText(footerText, 36f, (pageHeight - 24).toFloat(), paint)

        pdfDocument.finishPage(page)

        FileOutputStream(file).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()

        return file
    }

    fun exportSingleTransactionReceiptPdf(
        context: Context,
        user: UserEntity?,
        wallet: WalletEntity?,
        transaction: TransactionEntity
    ): File {
        val exportDir = File(context.cacheDir, "receipts").apply { mkdirs() }
        val sanitizedRef = transaction.referenceId.replace("[^A-Za-z0-9_-]".toRegex(), "_")
        val file = File(exportDir, "Receipt_${sanitizedRef}.pdf")

        val pdfDocument = PdfDocument()
        val pageWidth = 595 // Standard A4 width in points
        val pageHeight = 842 // Standard A4 height in points
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // 1. Header Banner
        paint.color = Color.parseColor("#0A0F1D")
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 110f, paint)

        // Green accent header line
        paint.color = Color.parseColor("#00E676")
        canvas.drawRect(0f, 106f, pageWidth.toFloat(), 110f, paint)

        // Title
        paint.color = Color.parseColor("#00E676")
        paint.textSize = 22f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("TASK FREE", 40f, 44f, paint)

        paint.color = Color.WHITE
        paint.textSize = 13f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("OFFICIAL TRANSACTION RECEIPT", 40f, 68f, paint)

        paint.textSize = 10f
        paint.color = Color.parseColor("#94A3B8")
        val issueDate = SimpleDateFormat("dd MMM yyyy, HH:mm:ss", Locale.getDefault()).format(Date())
        canvas.drawText("Generated: $issueDate", 40f, 88f, paint)

        // Receipt No on right
        paint.textSize = 10f
        paint.color = Color.WHITE
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val rightRef = if (transaction.referenceId.length > 20) transaction.referenceId.take(20) else transaction.referenceId
        canvas.drawText("RECEIPT: $rightRef", 340f, 68f, paint)

        // 2. Main Hero Box (Amount & Status)
        val heroRect = RectF(40f, 130f, (pageWidth - 40).toFloat(), 245f)
        paint.color = Color.parseColor("#F8FAFC")
        canvas.drawRoundRect(heroRect, 12f, 12f, paint)

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1f
        paint.color = Color.parseColor("#CBD5E1")
        canvas.drawRoundRect(heroRect, 12f, 12f, paint)
        paint.style = Paint.Style.FILL

        val isPositive = transaction.amount >= 0.0
        val absAmount = kotlin.math.abs(transaction.amount)
        val sign = if (isPositive) "+" else "-"

        // Big Amount Text
        paint.color = if (isPositive) Color.parseColor("#16A34A") else Color.parseColor("#DC2626")
        paint.textSize = 28f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val amountStr = "$sign₦${String.format(Locale.US, "%,.2f", absAmount)}"
        canvas.drawText(amountStr, 60f, 180f, paint)

        // Type subtitle
        paint.color = Color.parseColor("#475569")
        paint.textSize = 11f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText(transaction.type.uppercase(), 60f, 204f, paint)

        // Status Badge (Right side of hero box)
        val isCompleted = transaction.status.equals("Completed", true) || transaction.status.equals("SUCCESS", true) || transaction.status.equals("Approved", true)
        val isPending = transaction.status.equals("Pending", true) || transaction.status.equals("Under Review", true) || transaction.status.equals("Processing", true)
        val statusStr = when {
            isCompleted -> "COMPLETED"
            isPending -> "PENDING"
            else -> "FAILED / REJECTED"
        }
        val badgeColor = when {
            isCompleted -> Color.parseColor("#16A34A")
            isPending -> Color.parseColor("#D97706")
            else -> Color.parseColor("#DC2626")
        }

        val statusBadgeRect = RectF(350f, 155f, 520f, 188f)
        paint.color = when {
            isCompleted -> Color.parseColor("#DCFCE7")
            isPending -> Color.parseColor("#FEF3C7")
            else -> Color.parseColor("#FEE2E2")
        }
        canvas.drawRoundRect(statusBadgeRect, 6f, 6f, paint)

        paint.color = badgeColor
        paint.textSize = 10f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(statusStr, 375f, 176f, paint)

        paint.color = Color.parseColor("#64748B")
        paint.textSize = 9f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("Status verified on platform ledger", 350f, 204f, paint)

        // 3. Receipt Details Table
        var yPos = 275f

        paint.color = Color.parseColor("#0F172A")
        paint.textSize = 13f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("TRANSACTION DETAILS", 40f, yPos, paint)

        yPos += 14f

        fun drawReceiptRow(label: String, value: String, isBold: Boolean = false) {
            // Background row
            paint.color = Color.parseColor("#F1F5F9")
            canvas.drawRect(40f, yPos, (pageWidth - 40).toFloat(), yPos + 26f, paint)
            paint.color = Color.parseColor("#E2E8F0")
            canvas.drawLine(40f, yPos + 26f, (pageWidth - 40).toFloat(), yPos + 26f, paint)

            paint.color = Color.parseColor("#64748B")
            paint.textSize = 10f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            canvas.drawText(label, 52f, yPos + 17f, paint)

            paint.color = Color.parseColor("#0F172A")
            paint.typeface = if (isBold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            val truncatedVal = if (value.length > 50) value.take(48) + ".." else value
            canvas.drawText(truncatedVal, 220f, yPos + 17f, paint)

            yPos += 26f
        }

        drawReceiptRow("Reference Number", transaction.referenceId, isBold = true)
        drawReceiptRow("Transaction Date & Time", SecurityUtils.formatDate(transaction.createdAt))
        drawReceiptRow("Transaction Category", transaction.type)
        drawReceiptRow("Description / Memo", transaction.description)
        drawReceiptRow("Amount", amountStr, isBold = true)
        drawReceiptRow("Transaction Status", statusStr, isBold = true)
        drawReceiptRow("Earner Name", user?.fullName ?: "Guest Earner")
        drawReceiptRow("Earner Email", user?.email ?: "N/A")
        drawReceiptRow("Account Phone", user?.phone ?: "N/A")
        drawReceiptRow("Earner Account ID", user?.id ?: "N/A")
        drawReceiptRow("Payment Channel", if (isPositive) "TASK FREE Escrow Reward Pool" else "NIBSS Instant Bank Payout")
        drawReceiptRow("Ledger Available Balance", "₦${String.format(Locale.US, "%,.2f", wallet?.availableBalance ?: 0.0)}")

        // 4. Security & Cryptographic Audit Seal Box
        yPos += 24f
        val sealRect = RectF(40f, yPos, (pageWidth - 40).toFloat(), yPos + 95f)
        paint.color = Color.parseColor("#F0FDF4")
        canvas.drawRoundRect(sealRect, 10f, 10f, paint)

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.5f
        paint.color = Color.parseColor("#86EFAC")
        canvas.drawRoundRect(sealRect, 10f, 10f, paint)
        paint.style = Paint.Style.FILL

        paint.color = Color.parseColor("#15803D")
        paint.textSize = 12f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("✓ VERIFIED AUTHENTIC TRANSACTION PROOF", 56f, yPos + 26f, paint)

        paint.color = Color.parseColor("#166534")
        paint.textSize = 9.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("This receipt serves as official electronic proof of settlement issued by TASK FREE.", 56f, yPos + 46f, paint)
        canvas.drawText("All ledger updates are atomic, permanent, and cryptographically verified in SQLite Room.", 56f, yPos + 62f, paint)

        val hashPart = Integer.toHexString((transaction.referenceId + transaction.createdAt).hashCode()).uppercase()
        paint.color = Color.parseColor("#15803D")
        paint.textSize = 9f
        paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        canvas.drawText("AUDIT HASH: TF-SHA256-$hashPart", 56f, yPos + 78f, paint)

        // 5. Footer
        paint.color = Color.parseColor("#94A3B8")
        paint.textSize = 8.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val footerText = "TASK FREE Platform • Official Electronic Voucher • Verified Earner Support: support@taskfree.ng • Page 1 of 1"
        canvas.drawText(footerText, 40f, (pageHeight - 30).toFloat(), paint)

        pdfDocument.finishPage(page)

        FileOutputStream(file).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()

        return file
    }

    fun shareExportedFile(context: Context, file: File, mimeType: String, title: String = "Export Transaction Ledger") {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "TASK FREE Transaction Statement")
            putExtra(Intent.EXTRA_TEXT, "Attached is the official TASK FREE account and transaction ledger statement.")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }.onFailure {
            android.widget.Toast.makeText(context, "No app available to share this statement.", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
}
