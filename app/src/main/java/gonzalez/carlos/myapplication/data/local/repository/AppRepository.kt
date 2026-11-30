package gonzalez.carlos.myapplication.data.local.repository

import gonzalez.carlos.myapplication.data.local.AppDatabase
import gonzalez.carlos.myapplication.data.local.entity.ClothingEntity
import gonzalez.carlos.myapplication.data.local.entity.OutfitEntity
import gonzalez.carlos.myapplication.data.local.entity.UserEntity
import kotlinx.coroutines.flow.Flow
class AppRepository(
    private val database: AppDatabase
){
    val allClothing:  Flow<List<ClothingEntity>> =
        database.clothingDao().getAllClothing("current_user")
    suspend fun saveClothing(clothing: ClothingEntity){
        database.clothingDao().insertClothing(clothing)
    }
    suspend fun deleteClothing(clothing: ClothingEntity){
        database.clothingDao().deleteClothing(clothing)
    }

    val allOutfits: Flow<List<OutfitEntity>> =
        database.outfitDao().getAllOutfits("current_user")

    suspend fun saveOutfit(outfit: OutfitEntity){
        database.outfitDao().insertOutfit(outfit)
    }

    suspend fun deleteOutfit(outfit: OutfitEntity){
        database.outfitDao().deleteOutfit(outfit)
    }
    val userProfile: Flow<UserEntity?> = database.userDao().getUser()

    suspend fun saveUserProfile(user: UserEntity){
        database.userDao().insertOrUpdateUser(user)
    }
}
