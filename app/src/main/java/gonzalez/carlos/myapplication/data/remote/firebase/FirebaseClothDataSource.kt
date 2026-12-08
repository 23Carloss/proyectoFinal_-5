package gonzalez.carlos.myapplication.data.remote.firebase

import com.google.firebase.firestore.FirebaseFirestore
import gonzalez.carlos.myapplication.data.dtos.ClothDTO
import kotlinx.coroutines.tasks.await

class FirebaseClothDataSource {
    private val db=FirebaseFirestore.getInstance()
    private val collection=db.collection("clothing_items")

    suspend fun getCloths():List<ClothDTO>{
        val snapshot=collection.get().await()
        return snapshot.documents.mapNotNull { cloth->
            cloth.toObject(ClothDTO::class.java)
        }
    }

    suspend fun insertCloth(cloth:ClothDTO){
        collection.document(Integer.toString(cloth.id)).set(
            mapOf(
                "id" to cloth.id,
                "userEmail" to cloth.userEmail,
                "title" to cloth.title,
                "category" to cloth.category,
                "brand" to cloth.brand,
                "size" to cloth.size,
                "tags" to cloth.tags,
                "purchaseLink" to cloth.purchaseLink,
                "totalUses" to cloth.totalUses,
                "dotColorHex" to cloth.dotColorHex,
                "avgUsesPerMonth" to cloth.avgUsesPerMonth,
                "imageUri" to cloth.imageUri
            )
        ).await()
    }

    suspend fun updateCloth(cloth:ClothDTO){
        val clothId = cloth.documentId.ifBlank { cloth.id.toString() }
        collection.document(clothId).set(cloth).await()
    }

    suspend fun deleteCloth(id:String){
        collection.document(id).delete().await()
    }
}