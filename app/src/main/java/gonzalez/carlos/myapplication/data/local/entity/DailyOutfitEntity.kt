package gonzalez.carlos.myapplication.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_outfits")
data class DailyOutfitEntity(
    @PrimaryKey val id: String,
    val userEmail: String,
    val date: String,
    val clothingItemIds: List<String>
)
