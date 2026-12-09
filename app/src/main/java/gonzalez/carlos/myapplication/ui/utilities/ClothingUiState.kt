package gonzalez.carlos.myapplication.ui.utilities

import gonzalez.carlos.myapplication.data.ClothingItem

data class ClothingUiState(
    val clothingItems: List<ClothingItem> = emptyList(),
    val selectedCloth: ClothingItem? = null,
    val clothName: String = "",
    val category: String = "",
    val size: String = "",
    val color: String = "",
    val purchaseLink: String = "",
    val imageUri: String? = null,
    val isEstampado: Boolean = false,
    val temporada: String = "",
    val tags: List<String> = emptyList(),
    val brand: String ="",
    val formalidad: String ="",
    val isSaving: Boolean = false,
    val pasoActual: Int = 1,
    val isLoading: Boolean = false,
    val saveSuccess: Boolean = false,
    val error: String? = null

    ){


}
