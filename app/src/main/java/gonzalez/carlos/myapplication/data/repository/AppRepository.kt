package gonzalez.carlos.myapplication.data.repository

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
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
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class AppRepository(private val database: AppDatabase) {

    suspend fun registerDailyOutfit(itemIds: List<String>, date: LocalDate = LocalDate.now()): Boolean {
        val user = database.userDao().getCurrentUser() ?: return false
        val dateKey = date.toString()
        val saved = database.dailyOutfitDao().insert(
            DailyOutfitEntity(
                id = UUID.randomUUID().toString(),
                userEmail = user.email,
                date = dateKey,
                clothingItemIds = itemIds.distinct()
            )
        ) != -1L
        if (!saved) return false

        val dates = database.dailyOutfitDao().getDates(user.email).toSet()
        val yesterday = date.minusDays(1).toString()
        val streak = if (yesterday in dates) {
            generateSequence(date) { it.minusDays(1) }.takeWhile { it.toString() in dates }.count()
        } else 1
        database.userDao().insertOrUpdateUser(user.copy(streakDays = streak))
        return true
    }

    val allClothing: Flow<List<ClothingItem>> = database.userDao().getUser().map { it?.email ?: "" }.flatMapLatest { email ->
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

    val allOutfits: Flow<List<OutfitItem>> = database.userDao().getUser().map { it?.email ?: "" }.flatMapLatest { email ->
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
                author = entity.author,
                purchaseLink = entity.purchaseLink,
                imageUri = entity.imageUri,
                clothingItemIds = entity.clothingItemIds
            )
        }
    }

    val userProfile: Flow<UserProfile?> = database.userDao().getUser().map { entity ->
        entity?.let {
            UserProfile(
                name = it.name,
                email = it.email,
                phone = it.phone,
                isBiometricsEnabled = it.isBiometricsEnabled,
                streakDays = it.streakDays,
                pfpUri = it.pfpUri
            )
        }
    }

    suspend fun saveClothing(item: ClothingItem) {
        val user = database.userDao().getCurrentUser()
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
        val user = database.userDao().getCurrentUser()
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
        val user = database.userDao().getCurrentUser()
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
        val user = database.userDao().getCurrentUser()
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
            author = item.author,
            purchaseLink = item.purchaseLink,
            imageUri = item.imageUri,
            clothingItemIds = item.clothingItemIds
        )
        database.outfitDao().insertOutfit(entity)
    }

    suspend fun deleteOutfit(item: OutfitItem) {
        val user = database.userDao().getCurrentUser()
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
        database.userDao().insertOrUpdateUser(entity)
    }

    suspend fun registerUser(name: String, email: String, password: String) {
        val existing = database.userDao().getUserByEmail(email)
        val userEntity = UserEntity(
            id = "current_user",
            name = name.ifBlank { existing?.name ?: email.substringBefore("@") },
            email = email,
            phone = existing?.phone ?: "",
            password = password,
            isBiometricsEnabled = existing?.isBiometricsEnabled ?: false,
            streakDays = existing?.streakDays ?: 1
        )
        database.userDao().insertOrUpdateUser(userEntity)
    }

    suspend fun loginUser(email: String, password: String): Boolean {
        val existing = database.userDao().getUserByEmail(email.trim())
        if (existing != null) {
            if (existing.password.isBlank() || existing.password == password) {
                database.userDao().insertOrUpdateUser(existing.copy(id = "current_user"))
                return true
            }
        }
        return false
    }

    suspend fun resetPassword(email: String, newPassword: String): Boolean {
        val existing = database.userDao().getUserByEmail(email.trim())
        if (existing != null) {
            val updatedUser = existing.copy(password = newPassword)
            database.userDao().insertOrUpdateUser(updatedUser)
            val currentUser = database.userDao().getCurrentUser()
            if (currentUser?.email == existing.email) {
                database.userDao().insertOrUpdateUser(currentUser.copy(password = newPassword))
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
