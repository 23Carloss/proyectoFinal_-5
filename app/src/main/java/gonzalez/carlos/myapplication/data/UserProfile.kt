package gonzalez.carlos.myapplication.data

import gonzalez.carlos.myapplication.R

data class UserProfile(
    val name: String,
    val email: String,
    val phone: String,
    val pfp: Int = R.drawable.profilepfp,
    val isBiometricsEnabled: Boolean = true,
    val streakDays: Int = 0,
    val pfpUri: String? = null
)

val sampleUserProfile = UserProfile(
    name = "",
    email = "",
    phone = "",
    pfp = R.drawable.profilepfp,
    isBiometricsEnabled = false,
    streakDays = 0
)
