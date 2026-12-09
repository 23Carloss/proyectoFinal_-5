package gonzalez.carlos.myapplication.data.dtos

import kotlinx.serialization.Serializable

@Serializable
data class UserProfileDTO(
    val uid: String,
    val name: String,
    val email: String,
    val phone: String,
    val isBiometricsEnabled: Boolean,
    val streakDays: Int,
    val pfpUri: String
)
