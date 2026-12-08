package gonzalez.carlos.myapplication.data.mapers

import gonzalez.carlos.myapplication.data.dtos.ClothDTO
import gonzalez.carlos.myapplication.data.dtos.DailyOutfitDTO
import gonzalez.carlos.myapplication.data.local.entity.ClothingEntity
import gonzalez.carlos.myapplication.data.local.entity.DailyOutfitEntity

class DailyMappers {
    fun DailyOutfitDTO.toEntity(): DailyOutfitEntity = DailyOutfitEntity(
        id = id,
        userEmail = userEmail.ifBlank { "current_user" },
        date = date,
        clothingItemIds = clothingItemIds
    )

    fun DailyOutfitEntity.toDto(): DailyOutfitDTO = DailyOutfitDTO(
        documentId = id.toString(),
        id = id,
        userEmail = userEmail,
        date = date,
        clothingItemIds = clothingItemIds
    )
}