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
import gonzalez.carlos.myapplication.data.ProfileState
import gonzalez.carlos.myapplication.data.UserProfile
import gonzalez.carlos.myapplication.data.local.AppDatabase
import gonzalez.carlos.myapplication.data.repository.AppRepository
import kotlinx.coroutines.launch

class ProfileViewModel(private val repository: AppRepository): ViewModel() {
    var uiState by mutableStateOf(ProfileState())
        private set

    init {
        observeProfile()
    }
    private fun observeProfile(){
        viewModelScope.launch {
            repository.userProfile.collect { profile ->
                uiState=uiState.copy(
                    userProfile=profile,
                    isLoading = false
                )
            }
        }
    }
    fun saveProfile(updateProfile: UserProfile){
        viewModelScope.launch {
            try {
                repository.saveUser(updateProfile)
                uiState=uiState.copy(
                    saveSuccess = true,
                    error = null
                )
            }catch (e: Exception){
                uiState=uiState.copy(saveSuccess = false)
            }
        }
    }
    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = (this[APPLICATION_KEY] as Application)
                val database = AppDatabase.getDatabase(application)
                val repository = AppRepository(database)
                ProfileViewModel(repository = repository)
            }
        }
    }
}