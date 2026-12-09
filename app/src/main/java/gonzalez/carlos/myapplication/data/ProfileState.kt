package gonzalez.carlos.myapplication.data

data class ProfileState(
    val userProfile: UserProfile?=null,
    val isLoading: Boolean=true,
    val saveSuccess: Boolean=false,
    val error: String?=null
)
