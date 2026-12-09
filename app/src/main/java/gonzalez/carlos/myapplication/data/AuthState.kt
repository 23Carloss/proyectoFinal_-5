package gonzalez.carlos.myapplication.data

data class AuthState (
    val isLoading: Boolean = false,
    val loginError: String? = null,
    val registerError: String? = null,
    val registrerSuccess: Boolean = false,
    val loginSuccess: Boolean = false,
    val resetPasswordSuccess: Boolean = false,
)