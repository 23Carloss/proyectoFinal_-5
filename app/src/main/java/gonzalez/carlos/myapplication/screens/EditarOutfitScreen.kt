package gonzalez.carlos.myapplication.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gonzalez.carlos.myapplication.component.FotoPrenda
import gonzalez.carlos.myapplication.component.clothingColorOptions
import gonzalez.carlos.myapplication.data.ClothingItem
import gonzalez.carlos.myapplication.data.ClothingCategories
import gonzalez.carlos.myapplication.data.OutfitItem
import gonzalez.carlos.myapplication.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditarOutfitScreen(
    modifier: Modifier = Modifier,
    outfit: OutfitItem = OutfitItem("", "", "", "", emptyList(), Color.Gray),
    availableItems: List<ClothingItem> = emptyList(),
    onBackClick: () -> Unit = {},
    onSave: (OutfitItem) -> Unit = {},
    selectedNavTab: Int = 1,
    onNavTabSelected: (Int) -> Unit = {},
    isSaving: Boolean = false,
    saveError: String? = null
) {
    BackHandler(enabled = isSaving) {}
    var outfitName by rememberSaveable(outfit.id) { mutableStateOf(outfit.title) }
    var outfitImageUri by rememberSaveable(outfit.id) { mutableStateOf<String?>(outfit.imageUri) }
    var purchaseLink by rememberSaveable(outfit.id) { mutableStateOf(outfit.purchaseLink ?: "") }
    var category by rememberSaveable(outfit.id) {
        mutableStateOf(
            ClothingCategories.canonical(outfit.category).takeIf { it.isNotBlank() }
                ?: availableItems.firstOrNull { it.id in outfit.clothingItemIds }?.category?.let(ClothingCategories::canonical)
                ?: ClothingCategories.all.first()
        )
    }
    var outfitColor by rememberSaveable(outfit.id) { mutableStateOf(clothingColorOptions.entries.firstOrNull {
        it.value.toArgb() == outfit.dotColor.toArgb()
    }?.key.orEmpty()) }
    var tagsInput by rememberSaveable(outfit.id) { mutableStateOf(outfit.tags.joinToString(", ")) }
    var isPrivate by rememberSaveable(outfit.id) { mutableStateOf(!outfit.isPublic) }
    var saveToFavorites by rememberSaveable(outfit.id) { mutableStateOf(outfit.isFavorite) }

    var selectedItemIds by rememberSaveable(outfit.id) { mutableStateOf(ArrayList(outfit.clothingItemIds)) }
    var outfitNameError by remember { mutableStateOf<String?>(null) }

    var expandedCategoryMenu by remember { mutableStateOf(false) }
    val categoryOptions = ClothingCategories.all

    fun validateAndSave() {
        if (outfitName.isBlank()) {
            outfitNameError = "El nombre del outfit es requerido"
        } else {
            outfitNameError = null
            val parsedTags = tagsInput.split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }

            val selectedColor = clothingColorOptions[outfitColor] ?: outfit.dotColor

            val updatedOutfit = outfit.copy(
                title = outfitName.trim(),
                category = category,
                itemsCountText = "${selectedItemIds.size} prendas",
                tags = parsedTags,
                dotColor = selectedColor,
                isFavorite = saveToFavorites,
                isPublic = !isPrivate,
                purchaseLink = purchaseLink.trim().ifBlank { null },
                imageUri = outfitImageUri,
                clothingItemIds = selectedItemIds.toList()
            )
            onSave(updatedOutfit)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundCream)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBackClick,
                    enabled = !isSaving,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Regresar",
                        tint = DarkBrown,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Editar Outfit",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = DarkBrown,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.size(36.dp))
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                FotoPrenda(
                    imageUri = outfitImageUri,
                    onImageSelected = { outfitImageUri = it }
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Nombre del outfit",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = DarkBrown
                )
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = FieldBackground,
                    border = BorderStroke(
                        1.5.dp,
                        if (outfitNameError != null) Color(0xFFD32F2F) else LightBrownBorder
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (outfitName.isEmpty()) {
                            Text(
                                text = "Ej. Look de otoño",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 14.sp,
                                color = TextPlaceholder
                            )
                        }
                        BasicTextField(
                            value = outfitName,
                            onValueChange = {
                                outfitName = it
                                if (outfitNameError != null) outfitNameError = null
                            },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp,
                                color = DarkBrown
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                if (outfitNameError != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = outfitNameError!!,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        color = Color(0xFFD32F2F)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Categoría",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = DarkBrown
                )
                Spacer(modifier = Modifier.height(6.dp))

                ExposedDropdownMenuBox(
                    expanded = expandedCategoryMenu,
                    onExpandedChange = { expandedCategoryMenu = !expandedCategoryMenu },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true),
                        shape = RoundedCornerShape(12.dp),
                        color = FieldBackground,
                        border = BorderStroke(1.5.dp, LightBrownBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = category.ifEmpty { "Seleccionar categoría" },
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp,
                                color = if (category.isEmpty()) TextPlaceholder else DarkBrown
                            )

                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedCategoryMenu)
                        }
                    }

                    ExposedDropdownMenu(
                        expanded = expandedCategoryMenu,
                        onDismissRequest = { expandedCategoryMenu = false },
                        modifier = Modifier.background(BackgroundCream)
                    ) {
                        categoryOptions.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = option,
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 14.sp,
                                        color = DarkBrown
                                    )
                                },
                                onClick = {
                                    category = option
                                    expandedCategoryMenu = false
                                },
                                contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                gonzalez.carlos.myapplication.component.SelectorColores(
                    colorSeleccionado = outfitColor,
                    onColorSeleccionado = { outfitColor = it }
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Prendas seleccionadas",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = DarkBrown
                    )
                    Text(
                        text = "${selectedItemIds.size} seleccionadas",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        color = MediumBrown
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    availableItems.forEach { item ->
                        val isSelected = selectedItemIds.contains(item.id)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isSaving) {
                                    selectedItemIds = ArrayList(if (isSelected) {
                                        selectedItemIds - item.id
                                    } else {
                                        selectedItemIds + item.id
                                    })
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = FieldBackground,
                            border = BorderStroke(1.5.dp, if (isSelected) DarkBrown else LightBrownBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFEDE5DA)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Checkroom,
                                        contentDescription = null,
                                        tint = DarkBrown.copy(alpha = 0.4f),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = DarkBrown
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${ClothingCategories.canonical(item.category)} · ${item.brand}",
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.sp,
                                        color = MediumBrown
                                    )
                                }

                                Surface(
                                    modifier = Modifier.size(22.dp),
                                    shape = CircleShape,
                                    color = if (isSelected) DarkBrown else Color.Transparent,
                                    border = BorderStroke(1.5.dp, if (isSelected) DarkBrown else LightBrownBorder)
                                ) {
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(BackgroundCream)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (availableItems.isEmpty()) {
                        Text("Agrega prendas al clóset para poder incluirlas en este outfit.", color = MediumBrown, fontSize = 13.sp)
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Etiquetas",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = DarkBrown
                )
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = FieldBackground,
                    border = BorderStroke(1.5.dp, LightBrownBorder)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (tagsInput.isEmpty()) {
                            Text(
                                text = "Añadir etiquetas (casual, otoño...)",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 14.sp,
                                color = TextPlaceholder
                            )
                        }
                        BasicTextField(
                            value = tagsInput,
                            onValueChange = { tagsInput = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp,
                                color = DarkBrown
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Enlace de compra (Opcional)",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = DarkBrown
                )
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = FieldBackground,
                    border = BorderStroke(1.5.dp, LightBrownBorder)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (purchaseLink.isEmpty()) {
                            Text(
                                text = "Ej. https://www.tienda.com/outfit",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 14.sp,
                                color = TextPlaceholder
                            )
                        }
                        BasicTextField(
                            value = purchaseLink,
                            onValueChange = { purchaseLink = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp,
                                color = DarkBrown
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "Privacidad",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = DarkBrown
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { isPrivate = true },
                        shape = RoundedCornerShape(12.dp),
                        color = FieldBackground,
                        border = BorderStroke(1.5.dp, if (isPrivate) DarkBrown else LightBrownBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(if (isPrivate) DarkBrown else Color.Transparent)
                                    .border(1.5.dp, if (isPrivate) DarkBrown else LightBrownBorder, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isPrivate) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(BackgroundCream)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Column {
                                Text(
                                    text = "Privado",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = DarkBrown
                                )
                                Text(
                                    text = "Solo tú lo ves",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.sp,
                                    color = MediumBrown
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { isPrivate = false },
                        shape = RoundedCornerShape(12.dp),
                        color = FieldBackground,
                        border = BorderStroke(1.5.dp, if (!isPrivate) DarkBrown else LightBrownBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(if (!isPrivate) DarkBrown else Color.Transparent)
                                    .border(1.5.dp, if (!isPrivate) DarkBrown else LightBrownBorder, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!isPrivate) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(BackgroundCream)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Column {
                                Text(
                                    text = "Público",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = DarkBrown
                                )
                                Text(
                                    text = "Compartible",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.sp,
                                    color = MediumBrown
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clickable { saveToFavorites = !saveToFavorites },
                    shape = RoundedCornerShape(12.dp),
                    color = FieldBackground,
                    border = BorderStroke(1.5.dp, if (saveToFavorites) DarkBrown else LightBrownBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (saveToFavorites) Icons.Default.Star else Icons.Outlined.StarOutline,
                            contentDescription = null,
                            tint = if (saveToFavorites) Color(0xFFF1C40F) else DarkBrown,
                            modifier = Modifier.size(20.dp)
                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        Text(
                            text = "Guardar en favoritos",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = DarkBrown
                        )
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                saveError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { validateAndSave() },
                        enabled = !isSaving,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DarkBrown,
                            contentColor = BackgroundCream
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                    ) {
                        Text(
                            text = if (isSaving) "Guardando…" else "Guardar Cambios",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = BackgroundCream
                        )
                    }

                    OutlinedButton(
                        onClick = onBackClick,
                    enabled = !isSaving,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, MediumBrown),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MediumBrown
                        )
                    ) {
                        Text(
                            text = "Cancelar",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MediumBrown
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }

            AppBottomNavigation(
                selectedTab = selectedNavTab,
                onTabSelected = onNavTabSelected
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
fun EditarOutfitScreenPreview() {
    MyApplicationTheme {
        EditarOutfitScreen()
    }
}
