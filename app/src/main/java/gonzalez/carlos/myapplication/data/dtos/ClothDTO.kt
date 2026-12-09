package gonzalez.carlos.myapplication.data.dtos

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName
import kotlinx.serialization.Serializable

@Serializable
data class ClothDTO (
    @DocumentId
    val documentId: String = "",
    val userEmail: String = "",
    val ownerUid: String = "",
    val title: String = "",
    val category: String = "",
    val brand: String = "",
    val size: String = "",
    val tags: List<String> = emptyList(),
    val purchaseLink: String = "",
    val totalUses: Int = 0,
    val dotColorHex: String = "",
    val avgUsesPerMonth: String = "",
    val imageUri: String = "",
    @get:PropertyName("isEstampado") val isEstampado: Boolean = false,
    val temporada: String = "",
    val formalidad: String = ""
)
