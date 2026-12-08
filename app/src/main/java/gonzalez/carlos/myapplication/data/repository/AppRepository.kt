package gonzalez.carlos.myapplication.data.repository

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.room.withTransaction
import gonzalez.carlos.myapplication.R
import gonzalez.carlos.myapplication.data.ClothingItem
import gonzalez.carlos.myapplication.data.ClothingCategories
import gonzalez.carlos.myapplication.data.OutfitItem
import gonzalez.carlos.myapplication.data.UserProfile
import gonzalez.carlos.myapplication.data.local.AppDatabase
import gonzalez.carlos.myapplication.data.local.entity.ClothingEntity
import gonzalez.carlos.myapplication.data.local.entity.OutfitEntity
import gonzalez.carlos.myapplication.data.local.entity.UserEntity
import gonzalez.carlos.myapplication.data.local.entity.DailyOutfitEntity
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class AppRepository(private val database: AppDatabase) {

    companion object {
        private val currentUserFlow = MutableStateFlow<UserEntity?>(
            UserEntity(id = "current_user", name = "Usuario", email = "usuario@cloudcloset.com", phone = "", password = "")
        )
        private val registeredUsers = mutableListOf<UserEntity>(
            UserEntity(id = "current_user", name = "Usuario", email = "usuario@cloudcloset.com", phone = "", password = "")
        )

        private fun getCurrentUserEntity(): UserEntity? = currentUserFlow.value

        private fun insertOrUpdateUserEntity(user: UserEntity) {
            currentUserFlow.value = user
            val index = registeredUsers.indexOfFirst { it.email.equals(user.email, ignoreCase = true) }
            if (index != -1) {
                registeredUsers[index] = user
            } else {
                registeredUsers.add(user)
            }
        }

        private fun getUserByEmailEntity(email: String): UserEntity? {
            return registeredUsers.find { it.email.equals(email.trim(), ignoreCase = true) }
        }

        private fun getUserFlow(): Flow<UserEntity?> = currentUserFlow
    }

    suspend fun registerDailyOutfit(itemIds: List<String>, date: LocalDate = LocalDate.now()): Boolean {
        return database.withTransaction {
            val user = getCurrentUserEntity() ?: return@withTransaction false
            val selectedIds = itemIds.filter(String::isNotBlank).distinct()
            val dateKey = date.toString()
            val saved = database.dailyOutfitDao().insert(
                DailyOutfitEntity(
                    id = UUID.randomUUID().toString(),
                    userEmail = user.email,
                    date = dateKey,
                    clothingItemIds = selectedIds
                )
            ) != -1L
            if (!saved) return@withTransaction false

            syncClothingUsageStats(user.email, selectedIds, date)

            val dates = database.dailyOutfitDao().getDates(user.email).toSet()
            val yesterday = date.minusDays(1).toString()
            val streak = if (yesterday in dates) {
                generateSequence(date) { it.minusDays(1) }.takeWhile { it.toString() in dates }.count()
            } else 0
            insertOrUpdateUserEntity(user.copy(streakDays = streak))
            true
        }
    }

    suspend fun refreshClothingUsageStats(clothingItemId: String) {
        database.withTransaction {
            val user = getCurrentUserEntity() ?: return@withTransaction
            syncClothingUsageStats(user.email, listOf(clothingItemId), LocalDate.now())
        }
    }

    private suspend fun syncClothingUsageStats(email: String, itemIds: List<String>, date: LocalDate) {
        val ids = itemIds.mapNotNull(String::toIntOrNull).distinct()
        if (ids.isEmpty()) return
        val history = database.dailyOutfitDao().getAllOutfits(email)
        val recentHistory = history.filter { it.date >= date.minusDays(29).toString() && it.date <= date.toString() }
        ids.forEach { id ->
            val idText = id.toString()
            val totalUses = history.count { idText in it.clothingItemIds }
            val monthlyUses = recentHistory.count { idText in it.clothingItemIds }
            database.clothingDao().updateUsageStats(email, id, totalUses, monthlyUses.toString())
        }
    }

    val allClothing: Flow<List<ClothingItem>> = getUserFlow().map { it?.email ?: "" }.flatMapLatest { email ->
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

    val allOutfits: Flow<List<OutfitItem>> = getUserFlow().map { it?.email ?: "" }.flatMapLatest { email ->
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

    val userProfile: Flow<UserProfile?> = getUserFlow().map { entity ->
        entity?.let {
            val defaultPfp = "android.resource://gonzalez.carlos.myapplication/${R.drawable.profile2}"
            UserProfile(
                name = it.name,
                email = it.email,
                phone = it.phone,
                isBiometricsEnabled = it.isBiometricsEnabled,
                streakDays = it.streakDays,
                pfpUri = it.pfpUri?.takeIf { uri -> uri.isNotBlank() } ?: defaultPfp
            )
        }
    }

    suspend fun saveClothing(item: ClothingItem) {
        val user = getCurrentUserEntity()
        val email = user?.email ?: ""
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
    }

    suspend fun editClothing(item: ClothingItem){
        val user = getCurrentUserEntity()
        val email = user?.email ?: ""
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
        database.clothingDao().updateClothing(entity)
    }

    suspend fun deleteClothing(item: ClothingItem) {
        val user = getCurrentUserEntity()
        val email = user?.email ?: ""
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
    }

    suspend fun saveOutfit(item: OutfitItem) {
        val user = getCurrentUserEntity()
        val email = user?.email ?: ""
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
    }

    suspend fun deleteOutfit(item: OutfitItem) {
        val user = getCurrentUserEntity()
        val email = user?.email ?: ""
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
    }

    suspend fun saveUser(user: UserProfile, password: String = "") {
        val entity = UserEntity(
            id = "current_user",
            name = user.name,
            email = user.email,
            phone = user.phone,
            password = password,
            isBiometricsEnabled = user.isBiometricsEnabled,
            streakDays = user.streakDays,
            pfpUri = user.pfpUri
        )
        insertOrUpdateUserEntity(entity)
    }

    suspend fun registerUser(name: String, email: String, password: String) {
        val existing = getUserByEmailEntity(email)
        val defaultPfp = "android.resource://gonzalez.carlos.myapplication/${R.drawable.profilepfp}"
        val userEntity = UserEntity(
            id = "current_user",
            name = name.ifBlank { existing?.name ?: email.substringBefore("@") },
            email = email,
            phone = existing?.phone ?: "",
            password = password,
            isBiometricsEnabled = existing?.isBiometricsEnabled ?: false,
            streakDays = existing?.streakDays ?: 0,
            pfpUri = existing?.pfpUri?.takeIf { it.isNotBlank() } ?: defaultPfp
        )
        insertOrUpdateUserEntity(userEntity)
    }

    suspend fun loginUser(email: String, password: String): Boolean {
        val existing = getUserByEmailEntity(email.trim())
        if (existing != null) {
            if (existing.password.isBlank() || existing.password == password) {
                insertOrUpdateUserEntity(existing.copy(id = "current_user"))
                return true
            }
        }
        return false
    }

    suspend fun resetPassword(email: String, newPassword: String): Boolean {
        val existing = getUserByEmailEntity(email.trim())
        if (existing != null) {
            val updatedUser = existing.copy(password = newPassword)
            insertOrUpdateUserEntity(updatedUser)
            val currentUser = getCurrentUserEntity()
            if (currentUser?.email == existing.email) {
                insertOrUpdateUserEntity(currentUser.copy(password = newPassword))
            }
            return true
        }
        return false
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
