package gonzalez.carlos.myapplication.viewModel

import android.app.Application
import android.util.Log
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
import gonzalez.carlos.myapplication.data.local.AppDatabase
import gonzalez.carlos.myapplication.data.repository.AppRepository
import gonzalez.carlos.myapplication.ui.utilities.AddClothingUiState
import gonzalez.carlos.myapplication.ui.utilities.EditClothUiState
import kotlinx.coroutines.launch

class ClothViewModel(private val repository: AppRepository) : ViewModel () {

    var uiState by mutableStateOf(AddClothingUiState())
        private set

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

    fun onMarcaChange(newMarca: String) {
        uiState = uiState.copy(brand = newMarca)
    }

    fun onSizeChange(newSize: String) {
        uiState = uiState.copy(size = newSize)
    }

    fun onCategoryChange(newCategory: String) {
        uiState = uiState.copy(category = newCategory)
    }

    fun onFormalidadChange(newFormalidad: String) {
        uiState = uiState.copy(formalidad = newFormalidad)
    }

    fun actualizarEstado(nuevoEstado: AddClothingUiState) {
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
                category = uiState.category,
                brand = uiState.brand,
                size = uiState.size,
                tags = uiState.tags,
                dotColor = colorParsed,
                totalUses = 0,
                avgUsesPerMonth = "0",
                purchaseLink = uiState.purchaseLink
            )

            try {
                repository.saveClothing(nuevaPrenda)
                Log.d("REGISTRO_PRENDA", "Prenda guardada con exito en Room con usuario actual")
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

    fun editarPrenda(onSuccess: () -> Unit, idCloth: Int) {
        viewModelScope.launch {
            val colorParsed = try {
                Color(android.graphics.Color.parseColor(uiState.color))
            } catch (e: Exception) {
                Color(0xFFC87A4B)
            }
            val prendaEditada = ClothingItem(
                id = idCloth.toString(),
                title = uiState.clothName,
                category = uiState.category,
                brand = uiState.brand,
                size = uiState.size,
                tags = uiState.tags,
                dotColor = colorParsed,
                totalUses = 0,
                avgUsesPerMonth = "0",
                purchaseLink = uiState.purchaseLink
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

