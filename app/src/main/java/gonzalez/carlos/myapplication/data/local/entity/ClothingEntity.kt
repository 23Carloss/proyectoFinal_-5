package gonzalez.carlos.myapplication.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "clothing_items")
data class ClothingEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val userEmail: String = "current_user",
    val title: String,
    val category: String,
    val brand: String,
    val size: String,
    val tags: List<String>,
    val purchaseLink: String? = "",
    val totalUses: Int = 0,
    val dotColorHex: String? = null,
    val avgUsesPerMonth: String? = null,
    val imageUri: String? = null
)
