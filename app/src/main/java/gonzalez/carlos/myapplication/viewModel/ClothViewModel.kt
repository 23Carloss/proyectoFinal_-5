package gonzalez.carlos.myapplication.viewModel

import android.app.Application
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import gonzalez.carlos.myapplication.data.ClothingItem
import gonzalez.carlos.myapplication.data.ClothingCategories
import gonzalez.carlos.myapplication.data.local.AppDatabase
import gonzalez.carlos.myapplication.data.repository.AppRepository
import gonzalez.carlos.myapplication.navigation.OutfitDiarioPaso2Route
import gonzalez.carlos.myapplication.ui.utilities.ClothingUiState
import kotlinx.coroutines.launch

class ClothViewModel(private val repository: AppRepository) : ViewModel () {

    var uiState by mutableStateOf(ClothingUiState())
        private set

    init {
        observableClothes()
    }

    private fun observableClothes(){
        viewModelScope.launch {
            repository.allClothing.collect { clothes->
                uiState=uiState.copy(clothingItems = clothes)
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

    fun getClothPrenda(id:String): ClothingItem{
        val prenda=getClothingById(id)?: uiState.clothingItems.firstOrNull() ?: ClothingItem(
            id = id, title = "Prenda", category = "General", brand = "", size = "", tags = emptyList(), dotColor = Color.Gray, totalUses = 0, avgUsesPerMonth = "0"
        )
        return prenda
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
        uiState = nuevoEstado
    }

    fun guardarPrenda(onSuccess: () -> Unit) {
        viewModelScope.launch {
            val colorParsed = try {
                Color(android.graphics.Color.parseColor(uiState.color))
            } catch (e: Exception) {
                Color(0xFFC87A4B)
            }

            val nuevaPrenda = ClothingItem(
                id = "0",
                title = uiState.clothName,
                category = ClothingCategories.canonical(uiState.category),
                brand = uiState.brand,
                size = uiState.size,
                tags = uiState.tags,
                dotColor = colorParsed,
                totalUses = 0,
                avgUsesPerMonth = "0",
                purchaseLink = uiState.purchaseLink,
                imageUri = uiState.imageUri
            )

            try {
                repository.saveClothing(nuevaPrenda)
                Log.d("REGISTRO_PRENDA", "Prenda guardada con exito en Room con usuario actual")
                clearForm()
                onSuccess()
            } catch (e: Exception) {
                Log.e("REGISTRO_PRENDA", "Error al guardar en Room: ${e.message}", e)
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = (this[APPLICATION_KEY] as Application)
                val database = AppDatabase.getDatabase(application)
                val repository = AppRepository(database)
                ClothViewModel(repository = repository)
            }
        }
    }

    fun SetClothForEditing(cloth: ClothingItem) {
        val colorHex = String.format("#%08X", cloth.dotColor.toArgb())
        uiState = uiState.copy(
            clothName = cloth.title,
            category = ClothingCategories.canonical(cloth.category),
            brand = cloth.brand,
            size = cloth.size,
            tags = cloth.tags,
            color = colorHex,
            purchaseLink = cloth.purchaseLink.orEmpty(),
            imageUri = cloth.imageUri
        )
    }

    fun EditCloth(prendaOriginal: ClothingItem, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val colorParsed = try {
                Color(android.graphics.Color.parseColor(uiState.color))
            } catch (e: Exception) {
                prendaOriginal.dotColor
            }

            val prendaEditada = prendaOriginal.copy(
                title = uiState.clothName,
                category = ClothingCategories.canonical(uiState.category),
                brand = uiState.brand,
                size = uiState.size,
                tags = uiState.tags,
                dotColor = colorParsed,
                purchaseLink = uiState.purchaseLink,
                imageUri = uiState.imageUri
            )
            try {
                repository.editClothing(prendaEditada)
                Log.d("Editar Prenda", "Prenda editada con exito en Room con usuario actual")
                onSuccess()
            } catch (e: Exception) {
                Log.e("Editar Prenda", "Error al editar en Room: ${e.message}", e)

            }
        }
    }

        fun siguientePaso() {
            if (uiState.pasoActual == 1 && (uiState.clothName.isBlank() || uiState.category.isBlank())) {
                return
            }
            if (uiState.pasoActual < 3) {
                uiState = uiState.copy(pasoActual = uiState.pasoActual + 1)
            }
        }

        fun pasoAnterior() {
            if (uiState.pasoActual > 1) {
                uiState = uiState.copy(pasoActual = uiState.pasoActual - 1)
            }
        }
    }

