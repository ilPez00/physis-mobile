package xyz.physis.mobile.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

enum class TaskStatus { PENDING, RUNNING, BLOCKED, DONE, CANCELLED }
enum class TaskPriority { LOW, NORMAL, HIGH, URGENT }
enum class TaskWorkspace { WORK, RESEARCH, COMMERCIAL, RELEASE }

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String = "",
    val status: TaskStatus = TaskStatus.PENDING,
    val priority: TaskPriority = TaskPriority.NORMAL,
    val workspace: TaskWorkspace = TaskWorkspace.WORK,
    val linkedSessionId: String? = null,
    val blockedReason: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
