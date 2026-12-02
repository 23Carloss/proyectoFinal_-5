package gonzalez.carlos.myapplication.ui.utilities

data class EditClothUiState(
    val clothName: String = "",
    val category: String = "",
    val size: String = "",
    val color: String = "",
    val purchaseLink: String = "",
    val isEstampado: Boolean = false,
    val temporada: String = "",
    val tags: List<String> = emptyList(),
    val brand: String ="",
    val formalidad: String ="",
    val isSaving: Boolean = false,
    val pasoActual: Int = 1
)
