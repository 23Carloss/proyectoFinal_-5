package gonzalez.carlos.myapplication.data.local.entity

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey

@Entity(tableName = "clothing_items")
data class ClothingEntity(
    @PrimaryKey
    val id: String,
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
    val imageUri: String? = null,
    @ColumnInfo(defaultValue = "0") val isEstampado: Boolean = false,
    @ColumnInfo(defaultValue = "''") val temporada: String = "",
    @ColumnInfo(defaultValue = "''") val formalidad: String = ""
)
