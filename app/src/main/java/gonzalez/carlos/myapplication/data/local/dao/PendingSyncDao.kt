package gonzalez.carlos.myapplication.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import gonzalez.carlos.myapplication.data.local.entity.PendingSyncEntity

@Dao
interface PendingSyncDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(mutation: PendingSyncEntity)

    @Query("SELECT * FROM pending_sync WHERE ownerUid = :ownerUid ORDER BY rowid ASC")
    suspend fun getPending(ownerUid: String): List<PendingSyncEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM pending_sync WHERE ownerUid = :ownerUid AND collection = :collection AND documentId = :documentId)")
    suspend fun hasPending(ownerUid: String, collection: String, documentId: String): Boolean

    @Query("DELETE FROM pending_sync WHERE id = :id")
    suspend fun remove(id: String)
}
