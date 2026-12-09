package gonzalez.carlos.myapplication.data.sync

import com.google.firebase.auth.FirebaseAuth
import gonzalez.carlos.myapplication.data.dtos.ClothDTO
import gonzalez.carlos.myapplication.data.dtos.DailyOutfitDTO
import gonzalez.carlos.myapplication.data.dtos.OutfitDTO
import gonzalez.carlos.myapplication.data.dtos.UserProfileDTO
import gonzalez.carlos.myapplication.data.local.AppDatabase
import gonzalez.carlos.myapplication.data.remote.firebase.FirebaseClothDataSource
import gonzalez.carlos.myapplication.data.remote.firebase.FirebaseDailyOutfitDataSource
import gonzalez.carlos.myapplication.data.remote.firebase.FirebaseOutfitDataSource
import kotlinx.serialization.json.Json
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

object PendingSyncProcessor {
    suspend fun flush(database: AppDatabase, ownerUid: String) {
        val auth = FirebaseAuth.getInstance()
        val dao = database.pendingSyncDao()
        val clothing = FirebaseClothDataSource()
        val outfits = FirebaseOutfitDataSource()
        val dailyOutfits = FirebaseDailyOutfitDataSource()
        val (legacyDeletes, orderedMutations) = dao.getPending(ownerUid).partition {
            it.collection == PendingSyncWorker.CLOTHING &&
                it.operation == PendingSyncWorker.DELETE &&
                it.documentId.toLongOrNull() != null
        }
        (orderedMutations + legacyDeletes).forEach { mutation ->
            check(auth.currentUser?.uid == ownerUid)
            check(mutation.operation == PendingSyncWorker.UPSERT || mutation.operation == PendingSyncWorker.DELETE)
            when (mutation.collection) {
                PendingSyncWorker.CLOTHING -> {
                    if (mutation.operation == PendingSyncWorker.DELETE) {
                        clothing.deleteCloth(mutation.documentId)
                    } else {
                        val payload = mutation.payload ?: error("Falta contenido de prenda")
                        val cloth = Json.decodeFromString<ClothDTO>(payload)
                        check(cloth.ownerUid == ownerUid)
                        clothing.insertCloth(cloth.copy(documentId = mutation.documentId))
                    }
                }
                PendingSyncWorker.OUTFITS -> {
                    if (mutation.operation == PendingSyncWorker.DELETE) {
                        outfits.deleteOutfit(mutation.documentId)
                    } else {
                        val payload = mutation.payload ?: error("Falta contenido de outfit")
                        val outfit = Json.decodeFromString<OutfitDTO>(payload)
                        check(outfit.ownerUid == ownerUid)
                        outfits.insertOutfit(outfit.copy(documentId = mutation.documentId, id = mutation.documentId))
                    }
                }
                PendingSyncWorker.DAILY -> {
                    if (mutation.operation == PendingSyncWorker.DELETE) {
                        dailyOutfits.deleteDailyOutfit(mutation.documentId)
                    } else {
                        val payload = mutation.payload ?: error("Falta contenido de outfit diario")
                        val outfit = Json.decodeFromString<DailyOutfitDTO>(payload)
                        check(outfit.ownerUid == ownerUid)
                        dailyOutfits.insertDailyOutfit(outfit.copy(documentId = mutation.documentId, id = mutation.documentId))
                    }
                }
                PendingSyncWorker.USERS -> {
                    check(mutation.operation == PendingSyncWorker.UPSERT && mutation.documentId == ownerUid)
                    val payload = mutation.payload ?: error("Falta contenido del perfil")
                    val profile = Json.decodeFromString<UserProfileDTO>(payload)
                    check(profile.uid == ownerUid)
                    val data = mapOf(
                        "name" to profile.name,
                        "email" to profile.email,
                        "phone" to profile.phone,
                        "isBiometricsEnabled" to profile.isBiometricsEnabled,
                        "streakDays" to profile.streakDays,
                        "pfpUri" to FieldValue.delete()
                    )
                    FirebaseFirestore.getInstance().collection("users").document(ownerUid)
                        .set(data, SetOptions.merge()).await()
                }
                else -> error("Colección de sincronización desconocida: ${mutation.collection}")
            }
            dao.remove(mutation.id)
        }
    }
}
