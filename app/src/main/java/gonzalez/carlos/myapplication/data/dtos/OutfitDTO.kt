package gonzalez.carlos.myapplication.data.dtos

import androidx.compose.ui.graphics.Color
import androidx.room.ColumnInfo
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName
import kotlinx.serialization.Serializable

@Serializable
data class OutfitDTO (
    @DocumentId
    val documentId: String = "",
    val id: String = "",
    val userEmail: String = "",
    val ownerUid: String = "",
    val title: String = "",
    val category: String = "",
    val itemsCountText: String = "",
    val tags: List<String> =emptyList(),
    val dotColorHex: String= "",
    @get:PropertyName("isFavorite") val isFavorite: Boolean = false,
    @get:PropertyName("isMine") val isMine: Boolean = true,
    @get:PropertyName("isPublic") val isPublic: Boolean = false,
    val author: String="",
    val purchaseLink: String? = null,
    val imageUri: String? = null,
    val clothingItemIds: List<String> = emptyList()
)
