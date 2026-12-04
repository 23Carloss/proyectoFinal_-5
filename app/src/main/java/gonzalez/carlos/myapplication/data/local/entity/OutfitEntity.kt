package gonzalez.carlos.myapplication.data.local.entity

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey

@Entity(tableName = "outfit_items")
data class OutfitEntity(
    @PrimaryKey val id: String,
    val userEmail: String = "current_user",
    val title: String,
    val category: String,
    val itemsCountText: String,
    val tags: List<String>,
    val dotColorHex: String,
    val isFavorite: Boolean,
    val isMine: Boolean,
    @ColumnInfo(defaultValue = "0") val isPublic: Boolean = false,
    val author: String,
    val purchaseLink: String? = null,
    val imageUri: String? = null,
    @ColumnInfo(defaultValue = "''") val clothingItemIds: List<String> = emptyList()
)
