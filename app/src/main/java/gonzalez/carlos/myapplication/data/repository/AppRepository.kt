package gonzalez.carlos.myapplication.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.room.withTransaction
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import gonzalez.carlos.myapplication.R
import gonzalez.carlos.myapplication.data.ClothingItem
import gonzalez.carlos.myapplication.data.ClothingCategories
import gonzalez.carlos.myapplication.data.OutfitItem
import gonzalez.carlos.myapplication.data.UserProfile
import gonzalez.carlos.myapplication.data.local.AppDatabase
import gonzalez.carlos.myapplication.data.local.entity.ClothingEntity
import gonzalez.carlos.myapplication.data.local.entity.OutfitEntity
import gonzalez.carlos.myapplication.data.local.entity.DailyOutfitEntity
import gonzalez.carlos.myapplication.data.local.entity.PendingSyncEntity
import gonzalez.carlos.myapplication.data.local.entity.UserEntity
import gonzalez.carlos.myapplication.data.remote.firebase.FirebaseClothDataSource
import gonzalez.carlos.myapplication.data.remote.firebase.FirebaseOutfitDataSource
import gonzalez.carlos.myapplication.data.remote.firebase.FirebaseDailyOutfitDataSource
import gonzalez.carlos.myapplication.data.mapers.ClothingMappers
import gonzalez.carlos.myapplication.data.mapers.OutfitMappers
import gonzalez.carlos.myapplication.data.dtos.DailyOutfitDTO
import gonzalez.carlos.myapplication.data.dtos.UserProfileDTO
import java.time.LocalDate
import java.util.UUID
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.Source
import gonzalez.carlos.myapplication.data.sync.PendingSyncWorker
import gonzalez.carlos.myapplication.data.sync.PendingSyncProcessor
import gonzalez.carlos.myapplication.data.sync.LocalImageCache
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class AppRepository private constructor(private val database: AppDatabase, context: Context) {

    private val appContext = context.applicationContext
    private val json = Json { encodeDefaults = true }

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private val fireCloth = FirebaseClothDataSource()
    private val fireOutfit = FirebaseOutfitDataSource()
    private val fireDailyOutfit = FirebaseDailyOutfitDataSource()

    private val clothingMappers = ClothingMappers()
    private val outfitMappers = OutfitMappers()

    private val session = MutableStateFlow(auth.currentUser)
    private val syncLock = Mutex()

    init {
        auth.addAuthStateListener { firebaseAuth ->
            session.value = firebaseAuth.currentUser
            firebaseAuth.currentUser?.uid?.let(::schedulePendingSync)
        }
    }

    fun hasAuthenticatedUser(): Boolean = auth.currentUser != null

    fun logout() {
        val uid = auth.currentUser?.uid
        auth.signOut()
        session.value = null
        if (uid != null) WorkManager.getInstance(appContext).cancelUniqueWork(syncWorkName(uid))
    }

    val allClothing: Flow<List<ClothingItem>> = session.flatMapLatest { user ->
        user?.email?.let { database.clothingDao().getAllClothing(it) } ?: flowOf(emptyList())
    }.map { entities ->
        entities.map { entity ->
            ClothingItem(
                id = entity.id,
                title = entity.title,
                category = ClothingCategories.canonical(entity.category),
                brand = entity.brand,
                size = entity.size,
                tags = entity.tags,
                dotColor = parseColor(entity.dotColorHex ?: ""),
                totalUses = entity.totalUses,
                avgUsesPerMonth = entity.avgUsesPerMonth ?: "0",
                purchaseLink = entity.purchaseLink,
                imageUri = entity.imageUri,
                isEstampado = entity.isEstampado,
                temporada = entity.temporada,
                formalidad = entity.formalidad
            )
        }
    }

    val allOutfits: Flow<List<OutfitItem>> = session.flatMapLatest { user ->
        user?.email?.let { database.outfitDao().getAllOutfits(it) } ?: flowOf(emptyList())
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

    val userProfile: Flow<UserProfile?> = session.flatMapLatest { user ->
        if (user == null) flowOf(null)
        else database.userDao().observe(user.uid).map {
            it?.toProfile() ?: UserProfile(
                name = user.displayName ?: user.email.orEmpty().substringBefore('@'),
                email = user.email.orEmpty(),
                phone = "",
                isBiometricsEnabled = false
            )
        }
    }

    internal suspend fun syncAllFromCloud(uid: String) = syncLock.withLock {
        val user = auth.currentUser?.takeIf { it.uid == uid } ?: return@withLock
        val email = user.email ?: return@withLock
        check(hasValidatedInternet()) { "La conexión todavía no está validada" }

        // Read a server snapshot before sending local edits. A queued delete must
        // also hide any matching numeric predecessor from the import.
        val clothes = fireCloth.getCloths(uid)
        ensureActiveAccount(uid)
        val outfits = fireOutfit.getOutfit(uid)
        ensureActiveAccount(uid)
        val dailyOutfits = fireDailyOutfit.getDailyOutfit(uid)
        ensureActiveAccount(uid)
        val profile = db.collection("users").document(uid).get(Source.SERVER).await()
        ensureActiveAccount(uid)

        database.withTransaction {
            ensureActiveAccount(uid)
            val queue = database.pendingSyncDao()
            val canonicalClothes = clothes.mapTo(mutableSetOf()) { it.documentId }
            val legacyDeletes = mutableListOf<String>()

            for (remote in clothes) {
                val oldId = remote.documentId
                val id = legacyClothingId(remote.userEmail.ifBlank { email }, oldId)
                val hasLocalChange = queue.hasPending(uid, PendingSyncWorker.CLOTHING, id)
                val moving = oldId != id
                if (moving && queue.hasPending(uid, PendingSyncWorker.CLOTHING, oldId)) continue

                if (!hasLocalChange && (!moving || id !in canonicalClothes)) {
                    val previous = database.clothingDao().getClothingById(id)
                    if (previous != null && previous.userEmail != email) continue

                    val upgraded = remote.copy(documentId = id, userEmail = email, imageUri = "")
                    val entity = with(clothingMappers) { upgraded.toEntity() }
                        .copy(imageUri = previous?.imageUri)
                    database.clothingDao().insertClothing(entity)
                    if (moving) {
                        enqueueCloudMutation(
                            uid, PendingSyncWorker.CLOTHING, id, PendingSyncWorker.UPSERT,
                            json.encodeToString(upgraded.copy(ownerUid = uid))
                        )
                    }
                }
                if (moving) legacyDeletes += oldId
            }

            for (remote in outfits) {
                val id = remote.documentId
                if (queue.hasPending(uid, PendingSyncWorker.OUTFITS, id)) continue
                val previous = database.outfitDao().getOutfitById(id)
                if (previous != null && previous.userEmail != email) continue
                val upgraded = remote.copy(
                    id = id,
                    userEmail = email,
                    ownerUid = uid,
                    imageUri = null,
                    clothingItemIds = remote.clothingItemIds.map {
                        legacyClothingId(remote.userEmail.ifBlank { email }, it)
                    }
                )
                val entity = with(outfitMappers) { upgraded.toEntity() }
                    .copy(imageUri = previous?.imageUri)
                database.outfitDao().insertOutfit(entity)
                if (upgraded.clothingItemIds != remote.clothingItemIds || id != remote.id) {
                    enqueueCloudMutation(uid, PendingSyncWorker.OUTFITS, id, PendingSyncWorker.UPSERT, json.encodeToString(upgraded))
                }
            }

            for (remote in dailyOutfits) {
                val id = remote.documentId
                if (queue.hasPending(uid, PendingSyncWorker.DAILY, id)) continue
                val previous = database.dailyOutfitDao().getById(id)
                if (previous != null && previous.userEmail != email) continue
                val upgraded = remote.copy(
                    id = id,
                    userEmail = email,
                    ownerUid = uid,
                    clothingItemIds = remote.clothingItemIds.map {
                        legacyClothingId(remote.userEmail.ifBlank { email }, it)
                    }
                )
                database.dailyOutfitDao().upsert(DailyOutfitEntity(id, email, upgraded.date, upgraded.clothingItemIds))
                if (upgraded.clothingItemIds != remote.clothingItemIds || id != remote.id) {
                    enqueueCloudMutation(uid, PendingSyncWorker.DAILY, id, PendingSyncWorker.UPSERT, json.encodeToString(upgraded))
                }
            }

            // Retire the old documents after queuing their replacements and references.
            legacyDeletes.forEach { oldId ->
                enqueueCloudMutation(uid, PendingSyncWorker.CLOTHING, oldId, PendingSyncWorker.DELETE)
            }

            if (profile.exists() && !queue.hasPending(uid, PendingSyncWorker.USERS, uid)) {
                val data = profile.data.orEmpty()
                database.userDao().upsert(
                    UserEntity(
                        id = uid,
                        name = data["name"] as? String ?: "",
                        email = email,
                        phone = data["phone"] as? String ?: "",
                        isBiometricsEnabled = data["isBiometricsEnabled"] as? Boolean ?: false,
                        streakDays = (data["streakDays"] as? Number)?.toInt() ?: 0,
                        pfpUri = database.userDao().get(uid)?.pfpUri
                    )
                )
            }
            ensureActiveAccount(uid)
        }
        PendingSyncProcessor.flush(database, uid)
    }

    private fun ensureActiveAccount(uid: String) {
        check(auth.currentUser?.uid == uid) { "La sesión cambió durante la sincronización" }
    }

    // --- CLOTHING ---

    suspend fun saveClothing(item: ClothingItem) {
        val user = requireAccount()
        val uid = user.uid
        val email = requireNotNull(user.email)
        val creating = item.id.isBlank() || item.id == "0"
        val stableId = if (creating) UUID.randomUUID().toString() else item.id
        val localItem = item.copy(
            imageUri = LocalImageCache.keepAvailableOffline(appContext, item.imageUri)
        )
        val savedEntity = localItem.toEntity(email, stableId)
        database.withTransaction {
            ensureActiveAccount(uid)
            val previous = database.clothingDao().getClothingById(stableId)
            check(creating || previous?.userEmail == email) { "La prenda ya no está disponible." }
            database.clothingDao().insertClothing(savedEntity)
            val dto = with(clothingMappers) {
                savedEntity.toDto().copy(ownerUid = uid, imageUri = "")
            }
            enqueueCloudMutation(uid, PendingSyncWorker.CLOTHING, stableId, PendingSyncWorker.UPSERT, json.encodeToString(dto))
        }
        schedulePendingSync(uid)
    }

    suspend fun editClothing(item: ClothingItem) {
        require(item.id.isNotBlank() && item.id != "0")
        saveClothing(item)
    }

    suspend fun deleteClothing(item: ClothingItem) {
        val user = requireAccount()
        val uid = user.uid
        database.withTransaction {
            ensureActiveAccount(uid)
            val entity = database.clothingDao().getClothingById(item.id)
                ?.takeIf { it.userEmail == user.email } ?: return@withTransaction
            database.clothingDao().deleteClothing(entity)
            enqueueCloudMutation(uid, PendingSyncWorker.CLOTHING, item.id, PendingSyncWorker.DELETE)
        }
        schedulePendingSync(uid)
    }

    suspend fun saveOutfit(item: OutfitItem) {
        val user = requireAccount()
        val uid = user.uid
        val email = requireNotNull(user.email)
        val creating = item.id.isBlank()
        val finalId = item.id.ifBlank { UUID.randomUUID().toString() }
        val localItem = item.copy(
            imageUri = LocalImageCache.keepAvailableOffline(appContext, item.imageUri)
        )
        val entity = localItem.toEntity(email, finalId)
        database.withTransaction {
            ensureActiveAccount(uid)
            val previous = database.outfitDao().getOutfitById(finalId)
            check(creating || previous?.userEmail == email) { "El outfit ya no está disponible." }
            database.outfitDao().insertOutfit(entity)
            val dto = with(outfitMappers) {
                entity.toDto().copy(ownerUid = uid, imageUri = null)
            }
            enqueueCloudMutation(uid, PendingSyncWorker.OUTFITS, finalId, PendingSyncWorker.UPSERT, json.encodeToString(dto))
        }
        schedulePendingSync(uid)
    }

    suspend fun deleteOutfit(item: OutfitItem) {
        if (item.id.isBlank()) return
        val user = requireAccount()
        val uid = user.uid
        database.withTransaction {
            ensureActiveAccount(uid)
            val entity = database.outfitDao().getOutfitById(item.id)
                ?.takeIf { it.userEmail == user.email } ?: return@withTransaction
            database.outfitDao().deleteOutfit(entity)
            enqueueCloudMutation(uid, PendingSyncWorker.OUTFITS, item.id, PendingSyncWorker.DELETE)
        }
        schedulePendingSync(uid)
    }

    suspend fun registerDailyOutfit(itemIds: List<String>, date: LocalDate = LocalDate.now()): Boolean {
        val user = requireAccount()
        val uid = user.uid
        val email = requireNotNull(user.email)
        val selectedIds = itemIds.filter(String::isNotBlank).distinct()
        val dateKey = date.toString()
        val sharedId = UUID.randomUUID().toString()
        val daily = DailyOutfitEntity(
                id = sharedId,
                userEmail = email,
                date = dateKey,
                clothingItemIds = selectedIds
            )
        val saved = database.withTransaction {
            ensureActiveAccount(uid)
            val inserted = database.dailyOutfitDao().insert(daily) != -1L
            if (inserted) {
                val dto = DailyOutfitDTO(
                    documentId = sharedId,
                    id = sharedId,
                    userEmail = email,
                    ownerUid = uid,
                    date = dateKey,
                    clothingItemIds = selectedIds
                )
                enqueueCloudMutation(uid, PendingSyncWorker.DAILY, sharedId, PendingSyncWorker.UPSERT, json.encodeToString(dto))
            }
            inserted
        }

        if (!saved) return false
        schedulePendingSync(uid)
        return true
    }

    suspend fun refreshClothingUsageStats(clothingItemId: String) {
        // Optional
    }

    suspend fun saveUser(user: UserProfile) = saveUserForAccount(requireAccount(), user)

    private suspend fun saveUserForAccount(account: FirebaseUser, user: UserProfile) {
        val uid = account.uid
        val email = requireNotNull(account.email)
        val entity = UserEntity(
            id = uid,
            name = user.name,
            email = email,
            phone = user.phone,
            password = "",
            isBiometricsEnabled = user.isBiometricsEnabled,
            streakDays = user.streakDays,
            pfpUri = LocalImageCache.keepAvailableOffline(appContext, user.pfpUri)
        )
        val dto = UserProfileDTO(
            uid = uid,
            name = user.name,
            email = email,
            phone = user.phone,
            isBiometricsEnabled = user.isBiometricsEnabled,
            streakDays = user.streakDays,
            pfpUri = ""
        )
        database.withTransaction {
            ensureActiveAccount(uid)
            database.userDao().upsert(entity)
            enqueueCloudMutation(uid, PendingSyncWorker.USERS, uid, PendingSyncWorker.UPSERT, json.encodeToString(dto))
        }
        schedulePendingSync(uid)
    }

    private fun requireAccount(): FirebaseUser = checkNotNull(auth.currentUser) { "Inicia sesión para guardar cambios" }

    private fun pending(
        ownerUid: String,
        collection: String,
        documentId: String,
        operation: String,
        payload: String? = null
    ) = PendingSyncEntity(
        id = UUID.randomUUID().toString(),
        ownerUid = ownerUid,
        collection = collection,
        documentId = documentId,
        operation = operation,
        payload = payload
    )

    private suspend fun enqueueCloudMutation(
        ownerUid: String,
        collection: String,
        documentId: String,
        operation: String,
        payload: String? = null
    ) {
        database.pendingSyncDao().enqueue(pending(ownerUid, collection, documentId, operation, payload))
    }

    private fun legacyClothingId(email: String, oldId: String): String {
        if (oldId.toLongOrNull() == null) return oldId
        return UUID.nameUUIDFromBytes("CloudCloset|$email|$oldId".toByteArray()).toString()
    }

    private fun schedulePendingSync(uid: String) {
        val request = OneTimeWorkRequestBuilder<PendingSyncWorker>()
            .setInputData(workDataOf(PendingSyncWorker.OWNER_UID to uid))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(appContext).enqueueUniqueWork(
            syncWorkName(uid),
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            request
        )
    }

    private fun syncWorkName(uid: String) = "cloudcloset-pending-sync-$uid"

    private fun hasValidatedInternet(): Boolean {
        val connectivity = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivity.activeNetwork ?: return false
        val capabilities = connectivity.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    suspend fun registerUser(name: String, email: String, password: String): Boolean {
        return try {
            val normalizedEmail = email.trim()
            val authResult = auth.createUserWithEmailAndPassword(normalizedEmail, password).await()
            val user = authResult.user ?: return false
            if (auth.currentUser?.uid != user.uid) return false
            val defaultPfp = "android.resource://gonzalez.carlos.myapplication/${R.drawable.profilepfp}"
            session.value = user
            saveUserForAccount(
                user,
                UserProfile(
                    name = name.ifBlank { normalizedEmail.substringBefore("@") },
                    email = normalizedEmail,
                    phone = "",
                    isBiometricsEnabled = false,
                    streakDays = 0,
                    pfpUri = defaultPfp
                )
            )
            true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun loginUser(email: String, password: String): Boolean {
        return try {
            val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
            val user = result.user ?: return false
            if (auth.currentUser?.uid != user.uid) return false
            session.value = user
            true
        } catch (e: CancellationException) {
            throw e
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

    private fun ClothingItem.toEntity(email: String, id: String) = ClothingEntity(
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
        imageUri = imageUri,
        isEstampado = isEstampado,
        temporada = temporada,
        formalidad = formalidad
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

    private fun UserEntity.toProfile() = UserProfile(
        name = name,
        email = email,
        phone = phone,
        isBiometricsEnabled = isBiometricsEnabled,
        streakDays = streakDays,
        pfpUri = pfpUri ?: "android.resource://gonzalez.carlos.myapplication/${R.drawable.profile2}"
    )

    companion object {
        @Volatile
        private var instance: AppRepository? = null

        fun getInstance(context: Context): AppRepository = instance ?: synchronized(this) {
            instance ?: AppRepository(AppDatabase.getDatabase(context), context).also { instance = it }
        }
    }
}
