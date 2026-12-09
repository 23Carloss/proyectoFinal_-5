package gonzalez.carlos.myapplication.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pending_sync")
data class PendingSyncEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val collection: String,
    val documentId: String,
    val operation: String,
    val payload: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
