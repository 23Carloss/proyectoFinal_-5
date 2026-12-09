package gonzalez.carlos.myapplication.data.remote.firebase

import com.google.firebase.firestore.FirebaseFirestore
import gonzalez.carlos.myapplication.data.dtos.DailyOutfitDTO
import kotlinx.coroutines.tasks.await

class FirebaseDailyOutfitDataSource {
    private val db=FirebaseFirestore.getInstance()
    private val collection=db.collection("daily_outfits")

    suspend fun getDailyOutfit():List<DailyOutfitDTO>{
        val snapshot=collection.get().await()
        return snapshot.documents.mapNotNull { day->
            day.toObject(DailyOutfitDTO::class.java)
        }
    }

    suspend fun insertDailyOutfit(dailyOu:DailyOutfitDTO){
        collection.document(dailyOu.id).set(
            mapOf(
                "id" to dailyOu.id,
                "userEmail" to dailyOu.userEmail,
                "date" to dailyOu.date,
                "clothingItemIds" to dailyOu.clothingItemIds
            )
        ).await()
    }

    suspend fun updateDailyOutfit(dailyOu:DailyOutfitDTO){
        val dayId = dailyOu.documentId.ifBlank { dailyOu.id }
        collection.document(dayId).set(dailyOu).await()
    }

    suspend fun deleteDailyOutfit(id:String){
        collection.document(id).delete().await()
    }
}