package xyz.physis.mobile.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "saved_views")
data class SavedView(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val query: String,
    val kind: String = "query",
    val createdAt: Long = System.currentTimeMillis()
)
