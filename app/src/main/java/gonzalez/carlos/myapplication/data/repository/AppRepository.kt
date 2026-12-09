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
import java.time.LocalDate
import java.util.UUID

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class AppRepository(private val database: AppDatabase) {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    // ejemplo 
    // private val firebCloth: FirebaseClothDataSource;
    // y cada que sea obtener o gestionar un Entidad, vas a poner primero el dao y lo que resulte del dao poner 
    // firebCloth.insertCloth(ClothItem);
    private val currentUserEmailFlow = MutableStateFlow(auth.currentUser?.email ?: "guest@cloudcloset.com")

    init {
        auth.addAuthStateListener { firebaseAuth ->
            currentUserEmailFlow.value = firebaseAuth.currentUser?.email ?: "guest@cloudcloset.com"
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

    val userProfile: Flow<UserProfile?> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(null)
            close()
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

    suspend fun saveClothing(item: ClothingItem) {
        val email = currentUserEmailFlow.value
        val entity = ClothingEntity(
            id = item.id.toIntOrNull() ?: 0,
            userEmail = email,
            title = item.title,
            category = ClothingCategories.canonical(item.category),
            brand = item.brand,
            size = item.size,
            tags = item.tags,
            dotColorHex = String.format("#%08X", item.dotColor.toArgb()),
            totalUses = item.totalUses,
            avgUsesPerMonth = item.avgUsesPerMonth,
            purchaseLink = item.purchaseLink,
            imageUri = item.imageUri
        )
        database.clothingDao().insertClothing(entity)

        try {
            val docId = if (item.id.isBlank() || item.id == "0") UUID.randomUUID().toString() else item.id
            val data = hashMapOf(
                "userEmail" to email,
                "title" to item.title,
                "category" to ClothingCategories.canonical(item.category),
                "brand" to item.brand,
                "size" to item.size,
                "tags" to item.tags,
                "dotColorHex" to String.format("#%08X", item.dotColor.toArgb()),
                "totalUses" to item.totalUses,
                "avgUsesPerMonth" to item.avgUsesPerMonth,
                "purchaseLink" to item.purchaseLink,
                "imageUri" to item.imageUri
            )
            db.collection("clothing_items").document(docId).set(data).await()
        } catch (e: Exception) {
            // Offline fallback
        }
    }

    suspend fun editClothing(item: ClothingItem) {
        saveClothing(item)
    }

    suspend fun deleteClothing(item: ClothingItem) {
        val email = currentUserEmailFlow.value
        val entity = ClothingEntity(
            id = item.id.toIntOrNull() ?: 0,
            userEmail = email,
            title = item.title,
            category = ClothingCategories.canonical(item.category),
            brand = item.brand,
            size = item.size,
            tags = item.tags,
            dotColorHex = String.format("#%08X", item.dotColor.toArgb()),
            totalUses = item.totalUses,
            avgUsesPerMonth = item.avgUsesPerMonth,
            purchaseLink = item.purchaseLink,
            imageUri = item.imageUri
        )
        database.clothingDao().deleteClothing(entity)

        try {
            if (item.id.isNotBlank()) {
                db.collection("clothing_items").document(item.id).delete().await()
            }
        } catch (e: Exception) {
            // Offline fallback
        }
    }

    suspend fun saveOutfit(item: OutfitItem) {
        val email = currentUserEmailFlow.value
        val entity = OutfitEntity(
            id = item.id,
            userEmail = email,
            title = item.title,
            category = ClothingCategories.canonical(item.category),
            itemsCountText = item.itemsCountText,
            tags = item.tags,
            dotColorHex = String.format("#%08X", item.dotColor.toArgb()),
            isFavorite = item.isFavorite,
            isMine = item.isMine,
            isPublic = item.isPublic,
            author = item.author,
            purchaseLink = item.purchaseLink,
            imageUri = item.imageUri,
            clothingItemIds = item.clothingItemIds
        )
        database.outfitDao().insertOutfit(entity)

        try {
            val docId = if (item.id.isBlank()) UUID.randomUUID().toString() else item.id
            val data = hashMapOf(
                "userEmail" to email,
                "title" to item.title,
                "category" to ClothingCategories.canonical(item.category),
                "itemsCountText" to item.itemsCountText,
                "tags" to item.tags,
                "dotColorHex" to String.format("#%08X", item.dotColor.toArgb()),
                "isFavorite" to item.isFavorite,
                "isMine" to item.isMine,
                "isPublic" to item.isPublic,
                "author" to item.author,
                "purchaseLink" to item.purchaseLink,
                "imageUri" to item.imageUri,
                "clothingItemIds" to item.clothingItemIds
            )
            db.collection("outfits").document(docId).set(data).await()
        } catch (e: Exception) {
            // Offline fallback
        }
    }

    suspend fun deleteOutfit(item: OutfitItem) {
        val email = currentUserEmailFlow.value
        val entity = OutfitEntity(
            id = item.id,
            userEmail = email,
            title = item.title,
            category = ClothingCategories.canonical(item.category),
            itemsCountText = item.itemsCountText,
            tags = item.tags,
            dotColorHex = String.format("#%08X", item.dotColor.toArgb()),
            isFavorite = item.isFavorite,
            isMine = item.isMine,
            isPublic = item.isPublic,
            author = item.author,
            purchaseLink = item.purchaseLink,
            imageUri = item.imageUri,
            clothingItemIds = item.clothingItemIds
        )
        database.outfitDao().deleteOutfit(entity)

        try {
            if (item.id.isNotBlank()) {
                db.collection("outfits").document(item.id).delete().await()
            }
        } catch (e: Exception) {
            // Offline fallback
        }
    }

    suspend fun registerDailyOutfit(itemIds: List<String>, date: LocalDate = LocalDate.now()): Boolean {
        return database.withTransaction {
            val email = currentUserEmailFlow.value
            val selectedIds = itemIds.filter(String::isNotBlank).distinct()
            val dateKey = date.toString()
            val saved = database.dailyOutfitDao().insert(
                DailyOutfitEntity(
                    id = UUID.randomUUID().toString(),
                    userEmail = email,
                    date = dateKey,
                    clothingItemIds = selectedIds
                )
            ) != -1L
            if (!saved) return@withTransaction false

            try {
                val dailyId = UUID.randomUUID().toString()
                val data = hashMapOf(
                    "userEmail" to email,
                    "date" to dateKey,
                    "clothingItemIds" to selectedIds
                )
                db.collection("daily_outfits").document(dailyId).set(data).await()
            } catch (e: Exception) {
                // Offline fallback
            }

            true
        }
    }

    suspend fun refreshClothingUsageStats(clothingItemId: String) {
        // Optional
    }

    suspend fun saveUser(user: UserProfile, password: String = "") {
        try {
            val uid = auth.currentUser?.uid ?: "guest_uid"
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
        } catch (e: Exception) {
            // Offline fallback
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
    }

    suspend fun loginUser(email: String, password: String): Boolean {
        return try {
            auth.signInWithEmailAndPassword(email.trim(), password).await()
            currentUserEmailFlow.value = auth.currentUser?.email ?: email.trim()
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

    private fun parseColor(colorHex: String): Color {
        return try {
            val colorInt = android.graphics.Color.parseColor(colorHex)
            Color(colorInt)
        } catch (e: Exception) {
            Color(0xFFC87A4B)
        }
    }
}
