package gonzalez.carlos.myapplication.data.dtos

import com.google.firebase.firestore.DocumentId

data class ClothDTO (
    @DocumentId
    val documentId: String = "",
    val id: Int = 0,
    val userEmail: String = "",
    val title: String = "",
    val category: String = "",
    val brand: String = "",
    val size: String = "",
    val tags: List<String> = emptyList(),
    val purchaseLink: String = "",
    val totalUses: Int = 0,
    val dotColorHex: String = "",
    val avgUsesPerMonth: String = "",
    val imageUri: String = ""
)