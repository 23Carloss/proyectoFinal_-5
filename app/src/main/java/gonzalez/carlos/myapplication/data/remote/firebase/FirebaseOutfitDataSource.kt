package gonzalez.carlos.myapplication.data.remote.firebase

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import gonzalez.carlos.myapplication.data.dtos.OutfitDTO
import kotlinx.coroutines.tasks.await

class FirebaseOutfitDataSource {
    private val db=FirebaseFirestore.getInstance()
    private val collection=db.collection("outfit_items")

    suspend fun getOutfit(ownerUid: String): List<OutfitDTO> =
        collection.whereEqualTo("ownerUid", ownerUid).get(Source.SERVER).await()
            .documents.mapNotNull { document ->
                document.toObject(OutfitDTO::class.java)?.copy(documentId = document.id)
            }

    suspend fun insertOutfit(outfit:OutfitDTO){
        collection.document(outfit.documentId.ifBlank { outfit.id }).set(
            mapOf(
                "id" to outfit.id,
                "userEmail" to outfit.userEmail,
                "ownerUid" to outfit.ownerUid,
                "title" to outfit.title,
                "category" to outfit.category,
                "itemsCountText" to outfit.itemsCountText,
                "tags" to outfit.tags,
                "dotColorHex" to outfit.dotColorHex,
                "isFavorite" to outfit.isFavorite,
                "isMine" to outfit.isMine,
                "isPublic" to outfit.isPublic,
                "author" to outfit.author,
                "purchaseLink" to outfit.purchaseLink,
                "clothingItemIds" to outfit.clothingItemIds
            )
        ).await()
    }

    suspend fun deleteOutfit(id:String){
        collection.document(id).delete().await()
    }
}
