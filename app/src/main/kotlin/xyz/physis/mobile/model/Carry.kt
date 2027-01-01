package xyz.physis.mobile.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

enum class CarryKind { TEXT, URL, DOCUMENT, CONTACT, ENTITY, IMAGE }

@Entity(tableName = "carry")
data class CarriedObject(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val kind: CarryKind,
    val label: String,
    val payload: String,
    val provenance: String = "manual",
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "aliases")
data class Alias(
    @PrimaryKey val alias: String,
    val objectId: String,
    val objectType: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "intentions")
data class Intention(
    @PrimaryKey val id: String = java.util.UUID.randomUUID().toString(),
    val title: String,
    val collectedIds: String = "",   // comma-joined ids
    val pausedAt: Long = System.currentTimeMillis()
)
