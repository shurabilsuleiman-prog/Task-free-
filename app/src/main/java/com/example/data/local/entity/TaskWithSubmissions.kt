package com.example.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

/**
 * Relational Room projection linking a Task to all of its user submissions.
 */
data class TaskWithSubmissions(
    @Embedded
    val task: TaskEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "taskId"
    )
    val submissions: List<TaskSubmissionEntity>
) {
    val approvedCount: Int
        get() = submissions.count { it.status.equals("Approved", ignoreCase = true) }

    val pendingReviewCount: Int
        get() = submissions.count {
            it.status.equals("Under Review", ignoreCase = true) ||
                it.status.equals("More Information Required", ignoreCase = true)
        }

    val rejectedCount: Int
        get() = submissions.count { it.status.equals("Rejected", ignoreCase = true) }
}
