package gonzalez.carlos.myapplication.data.mapers

import gonzalez.carlos.myapplication.data.dtos.ClothDTO
import gonzalez.carlos.myapplication.data.local.entity.ClothingEntity

class ClothingMappers {
    fun ClothDTO.toEntity(): ClothingEntity = ClothingEntity(
        id = id.takeIf { it != 0 } ?: documentId.toIntOrNull() ?: 0,
        userEmail = userEmail.ifBlank { "current_user" },
        title = title,
        category = category,
        brand = brand,
        size = size,
        tags = tags,
        purchaseLink = purchaseLink,
        totalUses = totalUses,
        dotColorHex = dotColorHex,
        avgUsesPerMonth = avgUsesPerMonth,
        imageUri = imageUri
    )

    fun ClothingEntity.toDto(): ClothDTO = ClothDTO(
        documentId = id.toString(),
        id = id,
        userEmail = userEmail,
        title = title,
        category = category,
        brand = brand,
        size = size,
        tags = tags,
        purchaseLink = purchaseLink?:"",
        totalUses = totalUses,
        dotColorHex = dotColorHex?:"",
        avgUsesPerMonth = avgUsesPerMonth?:"",
        imageUri = imageUri?:""
    )
}