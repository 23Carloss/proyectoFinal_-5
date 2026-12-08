package gonzalez.carlos.myapplication.data.remote.firebase

import com.google.firebase.firestore.FirebaseFirestore
import gonzalez.carlos.myapplication.data.dtos.OutfitDTO
import kotlinx.coroutines.tasks.await

class FirebaseOutfitDataSource {
    private val db=FirebaseFirestore.getInstance()
    private val collection=db.collection("outfit_items")

    suspend fun getOutfit():List<OutfitDTO>{
        val snapshot=collection.get().await()
        return snapshot.documents.mapNotNull { outfit->
            outfit.toObject(OutfitDTO::class.java)
        }
    }

    suspend fun insertOutfit(outfit:OutfitDTO){
        collection.document(outfit.id).set(
            mapOf(
                "id" to outfit.id,
                "userEmail" to outfit.userEmail,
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
                "imageUri" to outfit.imageUri,
                "clothingItemIds" to outfit.clothingItemIds
            )
        ).await()
    }

    suspend fun updateOutfit(outfit:OutfitDTO){
        val outfId = outfit.documentId.ifBlank { outfit.id }
        collection.document(outfId).set(outfit).await()
    }

    suspend fun deleteOutfit(id:String){
        collection.document(id).delete().await()
    }
}