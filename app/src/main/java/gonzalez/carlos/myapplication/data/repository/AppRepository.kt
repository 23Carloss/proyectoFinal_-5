package gonzalez.carlos.myapplication.data.repository

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import gonzalez.carlos.myapplication.R
import gonzalez.carlos.myapplication.data.ClothingItem
import gonzalez.carlos.myapplication.data.ClothingCategories
import gonzalez.carlos.myapplication.data.OutfitItem
import gonzalez.carlos.myapplication.data.UserProfile
import gonzalez.carlos.myapplication.data.local.AppDatabase
import java.time.LocalDate
import java.util.UUID

class AppRepository {

    constructor(database: AppDatabase) {}
    constructor() {}

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    init {
        try {
            val settings = com.google.firebase.firestore.FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(
                    com.google.firebase.firestore.PersistentCacheSettings.newBuilder().build()
                )
                .build()
            db.firestoreSettings = settings
        } catch (e: Exception) {
            // Ignored if settings are already configured
        }
    }

    private val currentUserEmail: String
        get() = auth.currentUser?.email ?: "guest@cloudcloset.com"

    private val currentUserId: String
        get() = auth.currentUser?.uid ?: "guest_uid"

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

    val allClothing: Flow<List<ClothingItem>> = callbackFlow {
        val email = currentUserEmail
        val listener = db.collection("clothing_items")
            .whereEqualTo("userEmail", email)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val items = snapshot?.documents?.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    ClothingItem(
                        id = doc.id,
                        title = data["title"] as? String ?: "",
                        category = ClothingCategories.canonical(data["category"] as? String ?: ""),
                        brand = data["brand"] as? String ?: "",
                        size = data["size"] as? String ?: "",
                        tags = (data["tags"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                        dotColor = parseColor(data["dotColorHex"] as? String ?: ""),
                        totalUses = (data["totalUses"] as? Long)?.toInt() ?: 0,
                        avgUsesPerMonth = data["avgUsesPerMonth"] as? String ?: "0",
                        purchaseLink = data["purchaseLink"] as? String,
                        imageUri = data["imageUri"] as? String
                    )
                } ?: emptyList()
                trySend(items)
            }
        awaitClose { listener.remove() }
    }

    val allOutfits: Flow<List<OutfitItem>> = callbackFlow {
        val email = currentUserEmail
        val listener = db.collection("outfits")
            .whereEqualTo("userEmail", email)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val outfits = snapshot?.documents?.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    OutfitItem(
                        id = doc.id,
                        title = data["title"] as? String ?: "",
                        category = data["category"] as? String ?: "",
                        itemsCountText = data["itemsCountText"] as? String ?: "",
                        tags = (data["tags"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                        dotColor = parseColor(data["dotColorHex"] as? String ?: ""),
                        isFavorite = data["isFavorite"] as? Boolean ?: false,
                        isMine = data["isMine"] as? Boolean ?: true,
                        isPublic = data["isPublic"] as? Boolean ?: false,
                        author = data["author"] as? String ?: "",
                        purchaseLink = data["purchaseLink"] as? String,
                        imageUri = data["imageUri"] as? String,
                        clothingItemIds = (data["clothingItemIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                    )
                } ?: emptyList()
                trySend(outfits)
            }
        awaitClose { listener.remove() }
    }

    suspend fun saveClothing(item: ClothingItem) {
        val email = currentUserEmail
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
    }

    suspend fun editClothing(item: ClothingItem) {
        saveClothing(item)
    }

    suspend fun deleteClothing(item: ClothingItem) {
        if (item.id.isNotBlank()) {
            db.collection("clothing_items").document(item.id).delete().await()
        }
    }

    suspend fun saveOutfit(item: OutfitItem) {
        val email = currentUserEmail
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
    }

    suspend fun deleteOutfit(item: OutfitItem) {
        if (item.id.isNotBlank()) {
            db.collection("outfits").document(item.id).delete().await()
        }
    }

    suspend fun saveUser(user: UserProfile, password: String = "") {
        val uid = currentUserId
        val data = hashMapOf(
            "name" to user.name,
            "email" to user.email,
            "phone" to user.phone,
            "isBiometricsEnabled" to user.isBiometricsEnabled,
            "streakDays" to user.streakDays,
            "pfpUri" to (user.pfpUri ?: "")
        )
        db.collection("users").document(uid).set(data, SetOptions.merge()).await()
    }

    suspend fun registerUser(name: String, email: String, password: String) {
        val authResult = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val uid = authResult.user?.uid ?: return
        val defaultPfp = "android.resource://gonzalez.carlos.myapplication/${R.drawable.profile2}"
        val data = hashMapOf(
            "name" to name.ifBlank { email.substringBefore("@") },
            "email" to email.trim(),
            "phone" to "",
            "isBiometricsEnabled" to false,
            "streakDays" to 0,
            "pfpUri" to defaultPfp
        )
        db.collection("users").document(uid).set(data).await()
    }

    suspend fun loginUser(email: String, password: String): Boolean {
        return try {
            auth.signInWithEmailAndPassword(email.trim(), password).await()
            auth.currentUser != null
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

    suspend fun registerDailyOutfit(itemIds: List<String>, date: LocalDate = LocalDate.now()): Boolean {
        return try {
            val email = currentUserEmail
            val selectedIds = itemIds.filter(String::isNotBlank).distinct()
            val dateKey = date.toString()
            val dailyId = UUID.randomUUID().toString()
            val data = hashMapOf(
                "userEmail" to email,
                "date" to dateKey,
                "clothingItemIds" to selectedIds
            )
            db.collection("daily_outfits").document(dailyId).set(data).await()
            true
        } catch (e: Exception) {
            false
        }
    }

    suspend fun refreshClothingUsageStats(clothingItemId: String) {
        // Optional usage stats refresh in Firestore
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
