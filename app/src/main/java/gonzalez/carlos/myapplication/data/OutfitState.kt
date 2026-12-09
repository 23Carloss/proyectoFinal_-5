package gonzalez.carlos.myapplication.data

data class OutfitState(
    val outfits:List<OutfitItem> =emptyList(),
    val outfitItems: List<OutfitItem> = emptyList(),
    val currentOutfit: OutfitItem?=null,
    val selectedClothingsIds:List<String> =emptyList(),
    val isLoading: Boolean=false,
    val saveSuccess: Boolean=false,
    val error: String?=null,
    val isSavingForm: Boolean = false,
    val formError: String? = null
)
