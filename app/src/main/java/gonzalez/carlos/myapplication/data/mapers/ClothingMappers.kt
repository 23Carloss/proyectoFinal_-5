package gonzalez.carlos.myapplication.data.mapers

import gonzalez.carlos.myapplication.data.dtos.ClothDTO
import gonzalez.carlos.myapplication.data.local.entity.ClothingEntity

class ClothingMappers {
    fun ClothDTO.toEntity(): ClothingEntity = ClothingEntity(
        id = documentId,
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
        imageUri = imageUri,
        isEstampado = isEstampado,
        temporada = temporada,
        formalidad = formalidad
    )

    fun ClothingEntity.toDto(): ClothDTO = ClothDTO(
        documentId = id,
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
        imageUri = imageUri?:"",
        isEstampado = isEstampado,
        temporada = temporada,
        formalidad = formalidad
    )
}
