package gonzalez.carlos.myapplication.viewModel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import gonzalez.carlos.myapplication.data.AuthState
import gonzalez.carlos.myapplication.data.repository.AppRepository
import kotlinx.coroutines.launch

class AuthViewModel(private val repository: AppRepository): ViewModel() {
    var uiState by mutableStateOf(AuthState())
        private set

    init {
        if (repository.hasAuthenticatedUser()) {
            uiState = uiState.copy(loginSuccess = true)
        }
    }

    fun hasAuthenticatedUser(): Boolean = repository.hasAuthenticatedUser()

    fun login(email:String, passw:String){
        viewModelScope.launch { uiState=uiState.copy(isLoading = true, loginError = null)
        val success=repository.loginUser(email,passw)
        uiState= uiState.copy(
            isLoading = false,
            loginSuccess = success,
            loginError =
                if(!success)"Usuario no Registrado o Contraseña Incorrecta"
                else null
        )}
    }

    fun register(name: String, email: String, passw: String) {
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, registerError = null)
            val success = repository.registerUser(name, email, passw)
            uiState = uiState.copy(
                isLoading = false,
                registrerSuccess = success,
                registerError = if (!success) "Error al registrar. Verifica la configuración de Firebase Email/Password." else null
            )
        }
    }

    fun resetPassword(email:String, newPassw:String){
        viewModelScope.launch {
            val success =repository.resetPassword(email,newPassw)
            uiState=uiState.copy(resetPasswordSuccess = success)
        }
    }

    fun clearState(){
        uiState= AuthState()
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = (this[APPLICATION_KEY] as Application)
                val repository = AppRepository.getInstance(application)
                AuthViewModel(repository = repository)
            }
        }
    }
}
