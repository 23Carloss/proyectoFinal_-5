package gonzalez.carlos.myapplication.data.remote.firebase

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import gonzalez.carlos.myapplication.data.dtos.DailyOutfitDTO
import kotlinx.coroutines.tasks.await

class FirebaseDailyOutfitDataSource {
    private val db=FirebaseFirestore.getInstance()
    private val collection=db.collection("daily_outfits")

    suspend fun getDailyOutfit(ownerUid: String): List<DailyOutfitDTO> =
        collection.whereEqualTo("ownerUid", ownerUid).get(Source.SERVER).await()
            .documents.mapNotNull { document ->
                document.toObject(DailyOutfitDTO::class.java)?.copy(documentId = document.id)
            }

    suspend fun insertDailyOutfit(dailyOu:DailyOutfitDTO){
        collection.document(dailyOu.documentId.ifBlank { dailyOu.id }).set(
            mapOf(
                "id" to dailyOu.id,
                "userEmail" to dailyOu.userEmail,
                "ownerUid" to dailyOu.ownerUid,
                "date" to dailyOu.date,
                "clothingItemIds" to dailyOu.clothingItemIds
            )
        ).await()
    }

    suspend fun deleteDailyOutfit(id:String){
        collection.document(id).delete().await()
    }
}
