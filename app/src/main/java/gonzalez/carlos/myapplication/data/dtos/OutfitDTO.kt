package gonzalez.carlos.myapplication.data.dtos

import androidx.compose.ui.graphics.Color
import androidx.room.ColumnInfo
import com.google.firebase.firestore.DocumentId

data class OutfitDTO (
    @DocumentId
    val documentId: String = "",
    val id: String = "",
    val userEmail: String = "",
    val title: String = "",
    val category: String = "",
    val itemsCountText: String = "",
    val tags: List<String> =emptyList(),
    val dotColorHex: String= "",
    val isFavorite: Boolean = false,
    val isMine: Boolean = true,
    val isPublic: Boolean = false,
    val author: String="",
    val purchaseLink: String? = null,
    val imageUri: String? = null,
    val clothingItemIds: List<String> = emptyList()
)