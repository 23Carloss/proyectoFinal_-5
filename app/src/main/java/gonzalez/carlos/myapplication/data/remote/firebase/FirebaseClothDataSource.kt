package gonzalez.carlos.myapplication.data.remote.firebase

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import gonzalez.carlos.myapplication.data.dtos.ClothDTO
import kotlinx.coroutines.tasks.await

class FirebaseClothDataSource {
    private val db=FirebaseFirestore.getInstance()
    private val collection=db.collection("clothing_items")

    suspend fun getCloths(ownerUid: String): List<ClothDTO> =
        collection.whereEqualTo("ownerUid", ownerUid).get(Source.SERVER).await()
            .documents.mapNotNull { document ->
                document.toObject(ClothDTO::class.java)?.copy(documentId = document.id)
            }

    suspend fun insertCloth(cloth:ClothDTO){
        collection.document(cloth.documentId).set(
            mapOf(
                "userEmail" to cloth.userEmail,
                "ownerUid" to cloth.ownerUid,
                "title" to cloth.title,
                "category" to cloth.category,
                "brand" to cloth.brand,
                "size" to cloth.size,
                "tags" to cloth.tags,
                "purchaseLink" to cloth.purchaseLink,
                "totalUses" to cloth.totalUses,
                "dotColorHex" to cloth.dotColorHex,
                "avgUsesPerMonth" to cloth.avgUsesPerMonth,
                "isEstampado" to cloth.isEstampado,
                "temporada" to cloth.temporada,
                "formalidad" to cloth.formalidad
            )
        ).await()
    }

    suspend fun deleteCloth(id:String){
        collection.document(id).delete().await()
    }
}
