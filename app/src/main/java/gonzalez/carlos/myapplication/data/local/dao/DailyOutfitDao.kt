package gonzalez.carlos.myapplication.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import gonzalez.carlos.myapplication.data.local.entity.DailyOutfitEntity

@Dao
interface DailyOutfitDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(item: DailyOutfitEntity): Long

    @Upsert
    suspend fun upsert(item: DailyOutfitEntity)

    @Query("SELECT * FROM daily_outfits WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DailyOutfitEntity?

    @Query("SELECT date FROM daily_outfits WHERE userEmail = :email ORDER BY date DESC")
    suspend fun getDates(email: String): List<String>

    @Query("SELECT * FROM daily_outfits WHERE userEmail = :email AND date >= :startDate ORDER BY date DESC")
    suspend fun getOutfitsSince(email: String, startDate: String): List<DailyOutfitEntity>

    @Query("SELECT * FROM daily_outfits WHERE userEmail = :email")
    suspend fun getAllOutfits(email: String): List<DailyOutfitEntity>
}
