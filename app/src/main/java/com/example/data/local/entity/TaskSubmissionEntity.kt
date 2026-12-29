package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "task_submissions",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["taskId"]),
        Index(value = ["userId"]),
        Index(value = ["taskId", "userId"]),
        Index(value = ["status"])
    ]
)
data class TaskSubmissionEntity(
    @PrimaryKey
    val id: String, // e.g. "TF-SUB-90214"
    val taskId: String,
    val taskTitle: String,
    val userId: String,
    val userFullName: String,
    val userEmail: String,
    val rewardAmount: Double,
    val startedAt: Long,
    val submittedAt: Long? = null,
    val completionDurationSeconds: Long = 0,
    val textAnswer: String = "",
    val proofAttachment: String = "",
    val proofFileType: String = "IMAGE/PNG",
    val proofFileSizeKb: Long = 128,
    val notes: String = "",
    val status: String = "Under Review", // Draft, Under Review, More Information Required, Approved, Rejected
    val rejectionReason: String? = null,
    val reviewedBy: String? = null,
    val reviewedAt: Long? = null,
    val fraudFlagged: Boolean = false,
    val fraudReason: String? = null,
    val submissionReference: String = id,
    val submittedAnswers: String = textAnswer,
    val uploadedProof: String = proofAttachment,
    val reviewedByAdminId: String? = reviewedBy,
    val requestedInformation: String? = null,
    val isSandbox: Boolean = false
)
