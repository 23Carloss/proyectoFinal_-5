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
import gonzalez.carlos.myapplication.data.OutfitItem
import gonzalez.carlos.myapplication.data.OutfitState
import gonzalez.carlos.myapplication.data.local.AppDatabase
import gonzalez.carlos.myapplication.data.repository.AppRepository
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class OutfitViewModel(private val repository: AppRepository) : ViewModel() {

    var uiState by mutableStateOf(OutfitState())
        private set

    var dailyOutfitRegistered by mutableStateOf(false)
        private set

    init {
        observableOutfits()
    }

    private fun observableOutfits() {
        viewModelScope.launch {
            repository.allOutfits.collectLatest { outfits ->
                uiState = uiState.copy(outfits = outfits, outfitItems = outfits)
            }
        }
    }

    fun saveOutfit(outfit: OutfitItem, onSuccess: (() -> Unit)? = null) {
        viewModelScope.launch {
            try {
                repository.saveOutfit(outfit)
                uiState = uiState.copy(
                    saveSuccess = true,
                    error = null
                )
                onSuccess?.invoke()
            } catch (e: Exception) {
                uiState = uiState.copy(
                    error = e.message
                )
            }
        }
    }

    fun deleteOutfit(outfit: OutfitItem, onSuccess: (() -> Unit)? = null) {
        viewModelScope.launch {
            try {
                repository.deleteOutfit(outfit)
                onSuccess?.invoke()
            } catch (e: Exception) {
                uiState = uiState.copy(
                    error = e.message
                )
            }
        }
    }

    fun toggleFavorite(outfit: OutfitItem) {
        viewModelScope.launch {
            repository.saveOutfit(outfit.copy(isFavorite = !outfit.isFavorite))
        }
    }

    fun selectOutfit(outfit: OutfitItem) {
        uiState = uiState.copy(currentOutfit = outfit)
    }

    fun getOutfitById(id: String): OutfitItem? {
        return uiState.outfits.find { it.id == id } ?: uiState.outfitItems.find { it.id == id }
    }

    fun getOutfit(id: String): OutfitItem {
        return getOutfitById(id) ?: uiState.outfits.firstOrNull() ?: uiState.outfitItems.firstOrNull() ?: OutfitItem(
            id = id,
            title = "Outfit",
            category = "General",
            itemsCountText = "0 prendas",
            tags = emptyList()
        )
    }

    fun setSelectedClothingsIds(ids: List<String>) {
        uiState = uiState.copy(selectedClothingsIds = ids)
    }

    fun clearSaveState() {
        uiState = uiState.copy(saveSuccess = false)
    }

    fun registerDaily(itemsIds: List<String>) {
        viewModelScope.launch {
            try {
                dailyOutfitRegistered = repository.registerDailyOutfit(itemsIds)
            } catch (e: Exception) {
                dailyOutfitRegistered = false
            }
        }
    }

    fun clearDailyOutfitState() {
        dailyOutfitRegistered = false
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = (this[APPLICATION_KEY] as Application)
                val database = AppDatabase.getDatabase(application)
                val repository = AppRepository(database)
                OutfitViewModel(repository = repository)
            }
        }
    }
}
