package gonzalez.carlos.myapplication.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gonzalez.carlos.myapplication.data.ClothingItem
import gonzalez.carlos.myapplication.data.ClothingCategories
import gonzalez.carlos.myapplication.component.FotoPrenda
import gonzalez.carlos.myapplication.ui.theme.*
import gonzalez.carlos.myapplication.ui.utilities.ClothingUiState
import gonzalez.carlos.myapplication.component.GrupoOpcionesPrenda
import gonzalez.carlos.myapplication.component.SelectorColores
import gonzalez.carlos.myapplication.component.clothingColorOptions

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditarPrendaScreen(
    modifier: Modifier = Modifier,
    item: ClothingItem = ClothingItem("", "", "", "", "", emptyList(), Color.Gray, 0, "0"),
    onBackClick: () -> Unit = {},
    onSave: (ClothingItem) -> Unit = {},
    selectedNavTab: Int = 0,
    onNavTabSelected: (Int) -> Unit = {},
    isSaving: Boolean = false,
    saveError: String? = null
) {
    BackHandler(enabled = isSaving) {}
    var state by remember(item.id) {
        mutableStateOf(
            ClothingUiState(
                clothName = item.title,
                category = item.category,
                brand = item.brand,
                size = item.size,
                color = clothingColorOptions.entries.firstOrNull {
                    it.value.toArgb() == item.dotColor.toArgb()
                }?.key.orEmpty(),
                purchaseLink = item.purchaseLink.orEmpty(),
                imageUri = item.imageUri,
                isEstampado = item.isEstampado,
                temporada = item.temporada,
                formalidad = item.formalidad
            )
        )
    }
    var tagsInput by remember(item.id) { mutableStateOf(item.tags.joinToString(", ")) }
    var titleError by remember { mutableStateOf<String?>(null) }
    var categoryError by remember { mutableStateOf<String?>(null) }

    var expandedCategoryMenu by remember { mutableStateOf(false) }
    val categoryOptions = ClothingCategories.all

    fun validateAndSave() {
        var isValid = true

        if (state.clothName.isBlank()) {
            titleError = "El nombre de la prenda es requerido"
            isValid = false
        } else {
            titleError = null
        }

        if ( state.category.isBlank()) {
            categoryError = "Selecciona una categoría"
            isValid = false
        } else {
            categoryError = null
        }

        if (isValid) {
            onSave(
                item.copy(
                    title = state.clothName.trim(),
                    category = ClothingCategories.canonical(state.category),
                    brand = state.brand.trim(),
                    size = state.size.trim(),
                    tags = tagsInput.split(",").map(String::trim).filter(String::isNotEmpty).distinct(),
                    dotColor = clothingColorOptions[state.color] ?: item.dotColor,
                    purchaseLink = state.purchaseLink.trim().ifBlank { null },
                    imageUri = state.imageUri,
                    isEstampado = state.isEstampado,
                    temporada = state.temporada,
                    formalidad = state.formalidad
                )
            )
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
                        text = "Editar Prenda",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = DarkBrown,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Modifica los detalles de tu prenda",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = MediumBrown,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.size(36.dp))
            }

            // Formulario
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                // Foto de la prenda
                FotoPrenda(
                    imageUri = state.imageUri,
                    onImageSelected = { selected ->
                        state = state.copy(imageUri = selected)
                    }
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Nombre de la prenda
                CustomTextField(
                    label = "Nombre de la prenda",
                    value = state.clothName,
                    onValueChange = {
                        state = state.copy(clothName = it)
                        if (titleError != null) titleError = null
                    },
                    errorMessage = titleError
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Categoría
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Categoría",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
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
                            border = BorderStroke(1.5.dp, if (!categoryError.isNullOrEmpty()) Color(0xFFD32F2F) else LightBrownBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (state.category.isEmpty()) "Seleccionar categoría" else state.category,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.sp,
                                    color = if (state.category.isEmpty()) TextPlaceholder else DarkBrown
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
                                        state = state.copy(category = option)
                                        expandedCategoryMenu = false
                                        if (categoryError != null) categoryError = null
                                    },
                                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                                )
                            }
                        }
                    }

                    if (!categoryError.isNullOrEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = categoryError!!,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = Color(0xFFD32F2F)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                SelectorColores(state.color) { state = state.copy(color = it) }
                Spacer(modifier = Modifier.height(14.dp))
                GrupoOpcionesPrenda(
                    titulo = "¿Es estampada?",
                    opciones = listOf("No", "Sí"),
                    seleccionadas = listOf(if (state.isEstampado) "Sí" else "No"),
                    onOpcionSeleccionada = { state = state.copy(isEstampado = it == "Sí") }
                )
                Spacer(modifier = Modifier.height(14.dp))
                GrupoOpcionesPrenda(
                    titulo = "Temporada",
                    opciones = listOf("Primavera", "Verano", "Otoño", "Invierno"),
                    seleccionadas = listOf(state.temporada),
                    onOpcionSeleccionada = { state = state.copy(temporada = it.takeUnless { it == state.temporada }.orEmpty()) }
                )
                Spacer(modifier = Modifier.height(14.dp))
                GrupoOpcionesPrenda(
                    titulo = "Formalidad",
                    opciones = listOf("Casual", "Formal", "Deportivo"),
                    seleccionadas = listOf(state.formalidad),
                    onOpcionSeleccionada = { state = state.copy(formalidad = it.takeUnless { it == state.formalidad }.orEmpty()) }
                )
                Spacer(modifier = Modifier.height(14.dp))
                // Marca
                CustomTextField(
                    label = "Marca",
                    value = state.brand,
                    onValueChange = { state = state.copy(brand = it) }
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Talla
                CustomTextField(
                    label = "Talla",
                    value = state.size,
                    onValueChange = { state = state.copy(size = it) }
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Etiquetas
                CustomTextField(
                    label = "Etiquetas (separadas por coma)",
                    value = tagsInput,
                    onValueChange = {
                        tagsInput = it
                    }
                )

                CustomTextField(
                    label = "Enlace de compra (Opcional)",
                    value = state.purchaseLink,
                    onValueChange = { state = state.copy(purchaseLink = it) },
                    placeholder = "https://www.tienda.com/producto",
                    keyboardType = KeyboardType.Uri
                )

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
fun EditarPrendaScreenPreview() {
    MyApplicationTheme {
        EditarPrendaScreen()
    }
}
