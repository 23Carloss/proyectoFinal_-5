package gonzalez.carlos.myapplication.data.dtos

import androidx.room.PrimaryKey
import com.google.firebase.firestore.DocumentId
import kotlinx.serialization.Serializable

@Serializable
data class DailyOutfitDTO (
    @DocumentId
    val documentId: String = "",
    val id: String="",
    val userEmail: String = "",
    val ownerUid: String = "",
    val date: String="",
    val clothingItemIds: List<String> = emptyList()
)
