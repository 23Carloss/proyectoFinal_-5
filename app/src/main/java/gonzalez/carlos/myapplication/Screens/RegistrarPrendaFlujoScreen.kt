package gonzalez.carlos.myapplication.screens

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import gonzalez.carlos.myapplication.viewModel.ClothViewModel

@Composable
fun RegistrarPrendaFlujoScreen(viewModel: ClothViewModel,
                               onCancelarOFinalizar: () -> Unit) {

    val state = viewModel.uiState

    //este es para manejar el boton de atras de android
    BackHandler {
        if (!state.isSaving) {
            if (state.pasoActual > 1) viewModel.pasoAnterior() else onCancelarOFinalizar()
        }
    }

    when (state.pasoActual) {
        1 -> RegistrarPrendaScreen(
            state = state,
            onStateChange = { viewModel.actualizarEstado(it) },
            onAtrasClick = onCancelarOFinalizar,
            onContinuarClick = { viewModel.siguientePaso() }
        )
        2 -> RegistrarPrendaPaso2(
            state = state,
            onStateChange = { viewModel.actualizarEstado(it) },
            onAtrasClick = { viewModel.pasoAnterior() },
            onContinuarClick = { viewModel.siguientePaso() }
        )
        3 -> RegistrarPrendaPaso3(
            state = state,
            onStateChange = { viewModel.actualizarEstado(it) },
            onAtrasClick = { viewModel.pasoAnterior() },
            onSaveNewCloth = { viewModel.guardarPrenda(onSuccess = onCancelarOFinalizar) }
        )
    }
}
