package gonzalez.carlos.myapplication.viewModel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import gonzalez.carlos.myapplication.data.ClothingItem
import gonzalez.carlos.myapplication.data.ClothingCategories
import gonzalez.carlos.myapplication.data.repository.AppRepository
import gonzalez.carlos.myapplication.component.clothingColorOptions
import gonzalez.carlos.myapplication.ui.utilities.ClothingUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class ClothViewModel(private val repository: AppRepository) : ViewModel () {

    var uiState by mutableStateOf(ClothingUiState(isLoading = true))
        private set

    init {
        observableClothes()
    }

    private fun observableClothes(){
        viewModelScope.launch {
            repository.allClothing.collect { clothes->
                uiState = uiState.copy(clothingItems = clothes, isLoading = false)
            }
        }
    }

    fun deleteClothing(item: ClothingItem, onSuccess: (() -> Unit)?=null){
        viewModelScope.launch {
            try {
                repository.deleteClothing(item)
                onSuccess?.invoke()
            }catch (e: Exception){
                uiState=uiState.copy(error = e.message)
            }
        }
    }

    fun getClothingById(id:String): ClothingItem? {
        return uiState.clothingItems.find { it.id==id}
    }

    fun selectCloth(cloth: ClothingItem){
        uiState=uiState.copy(selectedCloth =cloth)
    }

    fun refreshUstats(itemId: String){
        viewModelScope.launch { repository.refreshClothingUsageStats(itemId) }
    }

    fun clearForm(){
        uiState = ClothingUiState(clothingItems = uiState.clothingItems, pasoActual = 1)
    }
    fun onClothNameChange(newName: String) {
        uiState = uiState.copy(clothName = newName)
    }

    fun onPurchaseLinkChange(newLink: String) {
        uiState = uiState.copy(purchaseLink = newLink)
    }

    fun onColorChange(newColor: String) {
        uiState = uiState.copy(color = newColor)
    }

    fun onIsEstampadoChange(isEstampado: Boolean) {
        uiState = uiState.copy(isEstampado = isEstampado)
    }

    fun onTemporadaChange(newTemporada: String) {
        uiState = uiState.copy(temporada = newTemporada)
    }

    fun onTagsSelectedChange(newTags: List<String>) {
        uiState = uiState.copy(tags = newTags)
    }

    fun getClothCamisa(id:String): ClothingItem{
        val camisa=getClothingById(id)?: uiState.clothingItems.firstOrNull() ?: ClothingItem(
            id = id, title = "Camisa", category = "Camisas", brand = "", size = "", tags = emptyList(), dotColor = Color.Gray, totalUses = 0, avgUsesPerMonth = "0"
        )
        return camisa
    }

    fun getClothPantalon(id:String): ClothingItem{
        val pantalon=getClothingById(id)?: uiState.clothingItems.firstOrNull() ?: ClothingItem(
            id = id, title = "Pantalón", category = "Pantalones", brand = "", size = "", tags = emptyList(), dotColor = Color.Gray, totalUses = 0, avgUsesPerMonth = "0"
        )
        return pantalon
    }

    fun onMarcaChange(newMarca: String) {
        uiState = uiState.copy(brand = newMarca)
    }

    fun onSizeChange(newSize: String) {
        uiState = uiState.copy(size = newSize)
    }

    fun onCategoryChange(newCategory: String) {
        uiState = uiState.copy(category = ClothingCategories.canonical(newCategory))
    }

    fun onFormalidadChange(newFormalidad: String) {
        uiState = uiState.copy(formalidad = newFormalidad)
    }

    fun actualizarEstado(nuevoEstado: ClothingUiState) {
        if (uiState.isSaving) return
        uiState = nuevoEstado.copy(clothingItems = uiState.clothingItems, error = null)
    }

    fun clearSaveError() {
        uiState = uiState.copy(error = null)
    }

    fun guardarPrenda(onSuccess: () -> Unit) {
        val draft = uiState
        val item = ClothingItem(
            id = "",
            title = draft.clothName.trim(),
            category = ClothingCategories.canonical(draft.category),
            brand = draft.brand.trim(),
            size = draft.size.trim(),
            tags = draft.tags,
            dotColor = clothingColorOptions[draft.color] ?: Color(0xFFC87A4B),
            totalUses = 0,
            avgUsesPerMonth = "0",
            purchaseLink = draft.purchaseLink.trim().ifBlank { null },
            imageUri = draft.imageUri,
            isEstampado = draft.isEstampado,
            temporada = draft.temporada,
            formalidad = draft.formalidad
        )
        saveClothing(item, onSuccess)
    }

    fun editClothing(item: ClothingItem, onSuccess: () -> Unit) {
        saveClothing(item, onSuccess)
    }

    private fun saveClothing(item: ClothingItem, onSuccess: () -> Unit) {
        if (uiState.isSaving) return
        if (item.title.isBlank() || item.category.isBlank()) {
            uiState = uiState.copy(error = "Escribe un nombre y selecciona una categoría.")
            return
        }
        uiState = uiState.copy(isSaving = true, error = null)
        viewModelScope.launch {
            try {
                if (item.id.isBlank()) repository.saveClothing(item) else repository.editClothing(item)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                uiState = uiState.copy(error = e.message ?: "No se pudo guardar la prenda.")
                return@launch
            } finally {
                uiState = uiState.copy(isSaving = false)
            }
            onSuccess()
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = (this[APPLICATION_KEY] as Application)
                val repository = AppRepository.getInstance(application)
                ClothViewModel(repository = repository)
            }
        }
    }

    fun siguientePaso() {
        if (uiState.isSaving) return
        if (uiState.pasoActual == 1 && (uiState.clothName.isBlank() || uiState.category.isBlank())) {
            uiState = uiState.copy(error = "Escribe un nombre y selecciona una categoría.")
            return
        }
        if (uiState.pasoActual < 3) {
            uiState = uiState.copy(pasoActual = uiState.pasoActual + 1, error = null)
        }
    }

    fun pasoAnterior() {
        if (!uiState.isSaving && uiState.pasoActual > 1) {
            uiState = uiState.copy(pasoActual = uiState.pasoActual - 1, error = null)
        }
    }
}
