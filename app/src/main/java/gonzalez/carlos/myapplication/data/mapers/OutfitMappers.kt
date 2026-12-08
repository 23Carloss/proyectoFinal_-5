package gonzalez.carlos.myapplication.data.mapers

import gonzalez.carlos.myapplication.data.dtos.ClothDTO
import gonzalez.carlos.myapplication.data.dtos.OutfitDTO
import gonzalez.carlos.myapplication.data.local.entity.ClothingEntity
import gonzalez.carlos.myapplication.data.local.entity.OutfitEntity

class OutfitMappers {
    fun OutfitDTO.toEntity(): OutfitEntity = OutfitEntity(
        id = id,
        userEmail = userEmail.ifBlank { "current_user" },
        title = title,
        category = category,
        itemsCountText = itemsCountText,
        tags = tags,
        dotColorHex=dotColorHex,
        isFavorite= isFavorite,
        isMine=isMine,
        isPublic=isPublic,
        author = author,
        purchaseLink = purchaseLink,
        imageUri = imageUri,
        clothingItemIds = clothingItemIds
    )

    fun OutfitEntity.toDto(): OutfitDTO = OutfitDTO(
        documentId = id.toString(),
        id = id,
        userEmail = userEmail,
        title = title,
        category = category,
        itemsCountText = itemsCountText,
        tags = tags,
        dotColorHex=dotColorHex,
        isFavorite= isFavorite,
        isMine=isMine,
        isPublic=isPublic,
        author = author,
        purchaseLink = purchaseLink,
        imageUri = imageUri,
        clothingItemIds = clothingItemIds
    )
}