package gonzalez.carlos.myapplication.data.repository

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.room.withTransaction
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import gonzalez.carlos.myapplication.R
import gonzalez.carlos.myapplication.data.ClothingItem
import gonzalez.carlos.myapplication.data.ClothingCategories
import gonzalez.carlos.myapplication.data.OutfitItem
import gonzalez.carlos.myapplication.data.UserProfile
import gonzalez.carlos.myapplication.data.local.AppDatabase
import gonzalez.carlos.myapplication.data.local.entity.ClothingEntity
import gonzalez.carlos.myapplication.data.local.entity.OutfitEntity
import gonzalez.carlos.myapplication.data.local.entity.DailyOutfitEntity
import gonzalez.carlos.myapplication.data.remote.firebase.FirebaseClothDataSource
import gonzalez.carlos.myapplication.data.remote.firebase.FirebaseOutfitDataSource
import gonzalez.carlos.myapplication.data.remote.firebase.FirebaseDailyOutfitDataSource
import gonzalez.carlos.myapplication.data.mapers.ClothingMappers
import gonzalez.carlos.myapplication.data.mapers.OutfitMappers
import gonzalez.carlos.myapplication.data.dtos.DailyOutfitDTO
import java.time.LocalDate
import java.util.UUID

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class AppRepository(private val database: AppDatabase) {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private val fireCloth = FirebaseClothDataSource()
    private val fireOutfit = FirebaseOutfitDataSource()
    private val fireDailyOutfit = FirebaseDailyOutfitDataSource()

    private val clothingMappers = ClothingMappers()
    private val outfitMappers = OutfitMappers()

    private val currentUserEmailFlow = MutableStateFlow(auth.currentUser?.email ?: "guest@cloudcloset.com")
    private val currentUserUidFlow = MutableStateFlow(auth.currentUser?.uid)

    init {
        auth.addAuthStateListener { firebaseAuth ->
            currentUserEmailFlow.value = firebaseAuth.currentUser?.email ?: "guest@cloudcloset.com"
            currentUserUidFlow.value = firebaseAuth.currentUser?.uid
        }
    }

    val allClothing: Flow<List<ClothingItem>> = currentUserEmailFlow.flatMapLatest { email ->
        database.clothingDao().getAllClothing(email)
    }.map { entities ->
        entities.map { entity ->
            ClothingItem(
                id = entity.id.toString(),
                title = entity.title,
                category = ClothingCategories.canonical(entity.category),
                brand = entity.brand,
                size = entity.size,
                tags = entity.tags,
                dotColor = parseColor(entity.dotColorHex ?: ""),
                totalUses = entity.totalUses,
                avgUsesPerMonth = entity.avgUsesPerMonth ?: "0",
                purchaseLink = entity.purchaseLink,
                imageUri = entity.imageUri
            )
        }
    }

    val allOutfits: Flow<List<OutfitItem>> = currentUserEmailFlow.flatMapLatest { email ->
        database.outfitDao().getAllOutfits(email)
    }.map { entities ->
        entities.map { entity ->
            OutfitItem(
                id = entity.id,
                title = entity.title,
                category = entity.category,
                itemsCountText = entity.itemsCountText,
                tags = entity.tags,
                dotColor = parseColor(entity.dotColorHex),
                isFavorite = entity.isFavorite,
                isMine = entity.isMine,
                isPublic = entity.isPublic,
                author = entity.author,
                purchaseLink = entity.purchaseLink,
                imageUri = entity.imageUri,
                clothingItemIds = entity.clothingItemIds
            )
        }
    }

    val userProfile: Flow<UserProfile?> = currentUserUidFlow.flatMapLatest { uid ->
        callbackFlow {
            if (uid == null) {
                trySend(null)
                awaitClose { }
                return@callbackFlow
            }
            val listener = db.collection("users").document(uid)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(null)
                        return@addSnapshotListener
                    }
                    if (snapshot != null && snapshot.exists()) {
                        val data = snapshot.data
                        val defaultPfp = "android.resource://gonzalez.carlos.myapplication/${R.drawable.profile2}"
                        val profile = UserProfile(
                            name = data?.get("name") as? String ?: "",
                            email = data?.get("email") as? String ?: auth.currentUser?.email ?: "",
                            phone = data?.get("phone") as? String ?: "",
                            isBiometricsEnabled = data?.get("isBiometricsEnabled") as? Boolean ?: false,
                            streakDays = (data?.get("streakDays") as? Long)?.toInt() ?: 0,
                            pfpUri = (data?.get("pfpUri") as? String)?.takeIf { it.isNotBlank() } ?: defaultPfp
                        )
                        trySend(profile)
                    } else {
                        trySend(null)
                    }
                }
            awaitClose { listener.remove() }
        }
    }

    suspend fun syncAllFromCloud() {
        val email = currentUserEmailFlow.value
        if (email == "guest@cloudcloset.com") return
        runCatching {
            val remoteCloths = fireCloth.getCloths()
                .filter { it.userEmail == email }
                .map { with(clothingMappers) { it.toEntity() } }
            remoteCloths.forEach { database.clothingDao().insertClothing(it) }
        }
        runCatching {
            val remoteOutfits = fireOutfit.getOutfit()
                .filter { it.userEmail == email }
                .map { with(outfitMappers) { it.toEntity() } }
            remoteOutfits.forEach { database.outfitDao().insertOutfit(it) }
        }
        runCatching {
            val remoteDaily = fireDailyOutfit.getDailyOutfit()
                .filter { it.userEmail == email }
                .map { dto ->
                    DailyOutfitEntity(
                        id = dto.id.ifBlank { dto.documentId },
                        userEmail = dto.userEmail,
                        date = dto.date,
                        clothingItemIds = dto.clothingItemIds
                    )
                }
            remoteDaily.forEach { database.dailyOutfitDao().insert(it) }
        }
    }

    // --- CLOTHING ---

    suspend fun saveClothing(item: ClothingItem) {
        val email = currentUserEmailFlow.value
        val existingId = item.id.toIntOrNull() ?: 0
        val entity = item.toEntity(email, existingId)
        val insertedRowId = database.clothingDao().insertClothing(entity)
        val finalId = if (existingId != 0) existingId else insertedRowId.toInt()
        val savedEntity = entity.copy(id = finalId)
        runCatching {
            val dto = with(clothingMappers) {
                savedEntity.toDto().copy(
                    id = finalId,
                    documentId = finalId.toString()
                )
            }
            fireCloth.insertCloth(dto)
        }
    }

    suspend fun editClothing(item: ClothingItem) {
        saveClothing(item)
    }

    suspend fun deleteClothing(item: ClothingItem) {
        val email = currentUserEmailFlow.value
        val existingId = item.id.toIntOrNull() ?: return
        val entity = item.toEntity(email, existingId)
        database.clothingDao().deleteClothing(entity)
        runCatching {
            fireCloth.deleteCloth(existingId.toString())
        }
    }

    suspend fun saveOutfit(item: OutfitItem) {
        val email = currentUserEmailFlow.value
        val finalId = item.id.ifBlank { UUID.randomUUID().toString() }
        val entity = item.toEntity(email, finalId)
        database.outfitDao().insertOutfit(entity)
        runCatching {
            val dto = with(outfitMappers) {
                entity.toDto().copy(
                    id = finalId,
                    documentId = finalId
                )
            }
            fireOutfit.insertOutfit(dto)
        }
    }

    suspend fun deleteOutfit(item: OutfitItem) {
        if (item.id.isBlank()) return
        val email = currentUserEmailFlow.value
        val entity = item.toEntity(email, item.id)
        database.outfitDao().deleteOutfit(entity)
        runCatching {
            fireOutfit.deleteOutfit(item.id)
        }
    }

    suspend fun registerDailyOutfit(itemIds: List<String>, date: LocalDate = LocalDate.now()): Boolean {
        val email = currentUserEmailFlow.value
        val selectedIds = itemIds.filter(String::isNotBlank).distinct()
        val dateKey = date.toString()
        val sharedId = UUID.randomUUID().toString()
        val saved = database.dailyOutfitDao().insert(
            DailyOutfitEntity(
                id = sharedId,
                userEmail = email,
                date = dateKey,
                clothingItemIds = selectedIds
            )
        ) != -1L

        if (!saved) return false
        runCatching {
            val dto = DailyOutfitDTO(
                documentId = sharedId,
                id = sharedId,
                userEmail = email,
                date = dateKey,
                clothingItemIds = selectedIds
            )
            fireDailyOutfit.insertDailyOutfit(dto)
        }
        return true
    }

    suspend fun refreshClothingUsageStats(clothingItemId: String) {
        // Optional
    }

    suspend fun saveUser(user: UserProfile, password: String = "") {
        runCatching {
            val uid = auth.currentUser?.uid ?: return@runCatching
            val data = hashMapOf(
                "name" to user.name,
                "email" to user.email,
                "phone" to user.phone,
                "isBiometricsEnabled" to user.isBiometricsEnabled,
                "streakDays" to user.streakDays,
                "pfpUri" to (user.pfpUri ?: "")
            )
            db.collection("users").document(uid).set(data, SetOptions.merge()).await()
            currentUserEmailFlow.value = user.email
        }
    }

    suspend fun registerUser(name: String, email: String, password: String) {
        val authResult = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val uid = authResult.user?.uid ?: return
        val defaultPfp = "android.resource://gonzalez.carlos.myapplication/${R.drawable.profilepfp}"
        val data = hashMapOf(
            "name" to name.ifBlank { email.substringBefore("@") },
            "email" to email.trim(),
            "phone" to "",
            "isBiometricsEnabled" to false,
            "streakDays" to 0,
            "pfpUri" to defaultPfp
        )
        db.collection("users").document(uid).set(data).await()
        currentUserEmailFlow.value = email.trim()
        currentUserUidFlow.value = uid
    }

    suspend fun loginUser(email: String, password: String): Boolean {
        return try {
            val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
            currentUserEmailFlow.value = result.user?.email ?: email.trim()
            currentUserUidFlow.value = result.user?.uid
            syncAllFromCloud()
            true
        } catch (e: Exception) {
            false
        }
    }

    suspend fun resetPassword(email: String, newPassword: String): Boolean {
        return try {
            auth.sendPasswordResetEmail(email.trim()).await()
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun ClothingItem.toEntity(email: String, id: Int) = ClothingEntity(
        id = id,
        userEmail = email,
        title = title,
        category = ClothingCategories.canonical(category),
        brand = brand,
        size = size,
        tags = tags,
        dotColorHex = String.format("#%08X", dotColor.toArgb()),
        totalUses = totalUses,
        avgUsesPerMonth = avgUsesPerMonth,
        purchaseLink = purchaseLink,
        imageUri = imageUri
    )

    private fun OutfitItem.toEntity(email: String, id: String) = OutfitEntity(
        id = id,
        userEmail = email,
        title = title,
        category = ClothingCategories.canonical(category),
        itemsCountText = itemsCountText,
        tags = tags,
        dotColorHex = String.format("#%08X", dotColor.toArgb()),
        isFavorite = isFavorite,
        isMine = isMine,
        isPublic = isPublic,
        author = author,
        purchaseLink = purchaseLink,
        imageUri = imageUri,
        clothingItemIds = clothingItemIds
    )

    private fun parseColor(colorHex: String): Color {
        return try {
            Color(android.graphics.Color.parseColor(colorHex))
        } catch (e: Exception) {
            Color(0xFFC87A4B)
        }
    }
}
