package gonzalez.carlos.myapplication.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import gonzalez.carlos.myapplication.data.UserProfile
import gonzalez.carlos.myapplication.screens.*
import gonzalez.carlos.myapplication.viewModel.AuthViewModel
import gonzalez.carlos.myapplication.viewModel.ClothViewModel
import gonzalez.carlos.myapplication.viewModel.OutfitViewModel
import gonzalez.carlos.myapplication.viewModel.ProfileViewModel
import kotlin.collections.emptyList

@Composable
private fun ClosetItemUnavailable(isLoading: Boolean, message: String, onBack: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(if (isLoading) "Cargando…" else message)
        TextButton(onClick = onBack) { Text("Regresar") }
    }
}

@Composable
fun AppNavigation(
    innerPadding: PaddingValues = PaddingValues(),
    navController: NavHostController = rememberNavController()
) {
    val profileViewModel: ProfileViewModel=viewModel(factory = ProfileViewModel.Factory)
    val outfitViewModel: OutfitViewModel =viewModel(factory = OutfitViewModel.Factory)
    val authViewModel: AuthViewModel=viewModel(factory = AuthViewModel.Factory)
    val clothViewModel: ClothViewModel=viewModel(factory = ClothViewModel.Factory)

    val profileState= profileViewModel.uiState
    val clothState=clothViewModel.uiState
    val outfitState= outfitViewModel.uiState
    val authState=authViewModel.uiState

    val activeOutfitList= outfitState.outfitItems
    val activeUserProfile = profileState.userProfile ?: UserProfile(name="", email = "", phone = "", streakDays = 0)
    val activeClothingList = clothState.clothingItems

    val navigateToTab: (Int) -> Unit = { tabIndex ->
        val targetRoute: Any = when (tabIndex) {
            0 -> ArmarioRoute
            1 -> OutfitsRoute
            2 -> InicioRoute
            3 -> ProfileRoute
            else -> ArmarioRoute
        }
        navController.navigate(targetRoute) {
            popUpTo<ArmarioRoute> { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    NavHost(
        navController = navController,
        startDestination = LoginRoute,
        modifier = Modifier.padding(innerPadding)
    ) {
        composable<LoginRoute> {
            LoginScreen(
                isBiometricEnabled = authViewModel.hasAuthenticatedUser() &&
                    profileState.userProfile?.isBiometricsEnabled == true,
                onNavigateToRegister = {
                    navController.navigate(RegisterRoute)
                },
                onForgotPassword = {
                    navController.navigate(ForgotPasswordRoute)
                },
                onLoginSuccess = { email, password ->
                    authViewModel.login(email, password)
                },
                onBiometricSuccess = {
                    if (authViewModel.hasAuthenticatedUser()) {
                        navController.navigate(InicioRoute) {
                            popUpTo<LoginRoute> { inclusive = true }
                        }
                    }
                },
                loginError = authState.loginError
            )

            LaunchedEffect(authState.loginSuccess) {
                if (authState.loginSuccess) {
                    authViewModel.clearState()
                    navController.navigate(InicioRoute) {
                        popUpTo<LoginRoute> { inclusive = true }
                    }
                }
            }
        }
        
        composable<ForgotPasswordRoute> {

            ForgotPasswordScreen(
                onBackToLogin = { navController.popBackStack() },
                onResetPassword = { email, newPassword, onResult ->
                    authViewModel.resetPassword(email, newPassword)
                    onResult(authState.resetPasswordSuccess)
                }
            )
            /*
            LaunchedEffect(authstate.resetPasswordSuccess){
                onResult(authstate.resetPasswordSuccess)
            }*/
        }

        composable<RegisterRoute> {
            RegisterScreen(
                onNavigateToLogin = {
                    navController.popBackStack()
                },
                onRegisterSuccess = { name, email, password ->
                    authViewModel.register(name, email, password)
                },
                registerError = authState.registerError
            )
            LaunchedEffect(authState.registrerSuccess) {
                if (authState.registrerSuccess) {
                    authViewModel.clearState()
                    navController.navigate(InicioRoute) {
                        popUpTo<LoginRoute> { inclusive = true }
                    }
                }
            }
        }

        composable<ArmarioRoute> {
            ClosetScreen(
                userProfile = activeUserProfile,
                clothingList = activeClothingList,
                onItemClick = { item ->
                    navController.navigate(DetallePrendaRoute(item.id))
                },
                onAddClick = {
                    clothViewModel.clearForm()
                    navController.navigate(RegistrarPrendaRoute)
                },
                onProfileClick = {
                    navigateToTab(3)
                },
                selectedNavTab = 0,
                onNavTabSelected = navigateToTab
            )
        }

        composable<DetallePrendaRoute> { backStackEntry ->
            val detail: DetallePrendaRoute = backStackEntry.toRoute()
            LaunchedEffect(detail.itemId) { clothViewModel.refreshUstats(detail.itemId)}
            val item = clothViewModel.getClothingById(detail.itemId)
            if (item == null) {
                ClosetItemUnavailable(clothState.isLoading, "La prenda no está disponible.") { navController.popBackStack() }
                return@composable
            }

            DetallePrendaScreen(
                item = item,
                onBackClick = { navController.popBackStack() },
                onEditClick = {
                    clothViewModel.clearSaveError()
                    navController.navigate(EditarPrendaRoute(item.id))
                },
                onDeleteClick = {
                    clothViewModel.deleteClothing(item)
                    navController.popBackStack()
                },
                selectedNavTab = 0,
                onNavTabSelected = navigateToTab
            )
        }

        composable<EditarPrendaRoute> { backStackEntry ->
            val detail: EditarPrendaRoute = backStackEntry.toRoute()
            val item = clothViewModel.getClothingById(detail.itemId)
            if (item == null) {
                ClosetItemUnavailable(clothState.isLoading, "La prenda no está disponible.") { navController.popBackStack() }
                return@composable
            }

            EditarPrendaScreen(
                item = item,
                onBackClick = { navController.popBackStack() },
                onSave = { clothViewModel.editClothing(it) { navController.popBackStack() } },
                selectedNavTab = 0,
                onNavTabSelected = navigateToTab,
                isSaving = clothState.isSaving,
                saveError = clothState.error
            )
        }

        composable<RegistrarPrendaRoute> {
            //val viewModel: ClothViewModel = viewModel(factory = ClothViewModel.Factory)
            RegistrarPrendaFlujoScreen(
                viewModel = clothViewModel,
                onCancelarOFinalizar = {
                    clothViewModel.clearForm()
                    navController.navigate(ArmarioRoute) {
                        popUpTo<ArmarioRoute> { inclusive = false }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable<ProfileRoute> {
            ProfileScreen(
                userProfile = activeUserProfile,
                onBackClick = { navController.popBackStack() },
                onSaveProfile = {
                    profileViewModel.saveProfile(it)
                },
                onLogoutClick = {
                    profileViewModel.logout()
                    navController.clearBackStack(ArmarioRoute)
                    navController.clearBackStack(OutfitsRoute)
                    navController.clearBackStack(InicioRoute)
                    navController.clearBackStack(ProfileRoute)
                    navController.navigate(LoginRoute) {
                        popUpTo(navController.graph.id)
                    }
                },
                selectedNavTab = 3,
                onNavTabSelected = navigateToTab
            )
        }

        composable<InicioRoute> {
            MainScreen(
                userProfile = activeUserProfile,
                clothingList = activeClothingList,
                outfitList = activeOutfitList,
                onItemClick = { item ->
                    navController.navigate(DetallePrendaRoute(item.id))
                },
                onOutfitClick = { outfit ->
                    navController.navigate(DetalleOutfitRoute(outfit.id))
                },
                onFavoriteChange = { outfitViewModel.saveOutfit(it) },
                onSeeAllClothesClick = {
                    navigateToTab(0)
                },
                onSeeAllOutfitsClick = {
                    navigateToTab(1)
                },
                onAddClick = {
                    navController.navigate(OutfitDiarioPaso1Route)
                },
                onDailyOutfitClick = { navController.navigate(OutfitDiarioPaso1Route) },
                onProfileClick = {
                    navigateToTab(3)
                },
                selectedNavTab = 2,
                onNavTabSelected = navigateToTab
            )
        }

        composable<OutfitsRoute> {
            OutfitsScreen(
                userProfile = activeUserProfile,
                outfitsList = activeOutfitList,
                onOutfitClick = { outfit ->
                    navController.navigate(DetalleOutfitRoute(outfit.id))
                },
                onFavoriteChange = { outfitViewModel.saveOutfit(it) },
                onAddClick = {
                    outfitViewModel.setSelectedClothingsIds(emptyList())
                    outfitViewModel.clearFormError()
                    navController.navigate(CrearOutfitRoute)
                },
                onProfileClick = { navigateToTab(3) },
                selectedNavTab = 1,
                onNavTabSelected = navigateToTab
            )
        }

        composable<DetalleOutfitRoute> { backStackEntry ->
            val detail: DetalleOutfitRoute = backStackEntry.toRoute()
            val outfit = outfitViewModel.getOutfitById(detail.outfitId)
            if (outfit == null) {
                ClosetItemUnavailable(outfitState.isLoading, "El outfit no está disponible.") { navController.popBackStack() }
                return@composable
            }

            DetalleOutfitScreen(
                outfit = outfit,
                clothingItems = activeClothingList,
                onBackClick = { navController.popBackStack() },
                onEditClick = {
                    outfitViewModel.clearFormError()
                    navController.navigate(EditarOutfitRoute(outfit.id))
                },
                onFavoriteChange = { outfitViewModel.saveOutfit(it) },
                onDeleteClick = {
                    outfitViewModel.deleteOutfit(outfit)
                    navController.popBackStack()
                },
                onItemClick = { item -> navController.navigate(DetallePrendaRoute(item.id)) },
                selectedNavTab = 1,
                onNavTabSelected = navigateToTab
            )
        }

        composable<EditarOutfitRoute> { backStackEntry ->
            val detail: EditarOutfitRoute = backStackEntry.toRoute()

            val outfit = outfitViewModel.getOutfitById(detail.outfitId)
            if (outfit == null) {
                ClosetItemUnavailable(outfitState.isLoading, "El outfit no está disponible.") { navController.popBackStack() }
                return@composable
            }

            EditarOutfitScreen(
                outfit = outfit,
                availableItems = activeClothingList,
                onBackClick = { navController.popBackStack() },
                onSave = { outfitViewModel.saveOutfitFromForm(it) { navController.popBackStack() } },
                isSaving = outfitState.isSavingForm,
                saveError = outfitState.formError,
                selectedNavTab = 1,
                onNavTabSelected = navigateToTab
            )
        }

        composable<CrearOutfitRoute> {
            CrearOutfitScreen(
                availableItems = activeClothingList,
                selectedItemIds = outfitState.selectedClothingsIds,
                onSelectionChange = outfitViewModel::setSelectedClothingsIds,
                onBackClick = { navController.popBackStack() },
                onSave = {
                    outfitViewModel.saveOutfitFromForm(it) {
                        outfitViewModel.setSelectedClothingsIds(emptyList())
                        navController.popBackStack()
                    }
                },
                isSaving = outfitState.isSavingForm,
                saveError = outfitState.formError,
                onSelectFromClosetClick = { currentIds ->
                    outfitViewModel.setSelectedClothingsIds(currentIds)
                    navController.navigate(SeleccionarPrendaRoute)
                },
                selectedNavTab = 1,
                onNavTabSelected = navigateToTab
            )
        }

        composable<SeleccionarPrendaRoute> {
            SeleccionarPrenda(
                clothingItems = activeClothingList,
                onBackClick = { navController.popBackStack() },
                selectedItemIds = outfitState.selectedClothingsIds,
                onSelectionConfirmed = { ids ->
                    outfitViewModel.setSelectedClothingsIds(ids)
                    navController.popBackStack()
                },
                selectedNavTab = 1,
                onNavTabSelected = navigateToTab
            )
        }

        composable<OutfitDiarioPaso1Route> {
            OutfitDiarioPaso1Screen(
                clothingItems = activeClothingList,
                onBackClick = { navController.popBackStack() },
                onContinue = { camisa, pantalon ->
                    navController.navigate(OutfitDiarioPaso2Route(camisa.id, pantalon.id))
                }
            )
        }

        composable<OutfitDiarioPaso2Route> { backStackEntry ->
            val route: OutfitDiarioPaso2Route = backStackEntry.toRoute()
            //  estos 2 no van aqui
            // son posibilidades
            val camisa = clothViewModel.getClothCamisa(route.camisaId)
            /*
            val camisa = clothViewModel.getClothingById(route.camisaId)?: activeClothingList.firstOrNull() ?: ClothingItem(
                id = route.camisaId, title = "Camisa", category = "Camisas", brand = "", size = "", tags = emptyList(), dotColor = Color.Gray, totalUses = 0, avgUsesPerMonth = "0"
            )

            val pantalon = activeClothingList.find { it.id == route.pantalonId } ?: activeClothingList.firstOrNull() ?: ClothingItem(
                id = route.pantalonId, title = "Pantalón", category = "Pantalones", brand = "", size = "", tags = emptyList(), dotColor = Color.Gray, totalUses = 0, avgUsesPerMonth = "0"
            )*/
            val pantalon = clothViewModel.getClothPantalon(route.pantalonId)
            OutfitDiarioPaso2Screen(
                camisa = camisa,
                pantalon = pantalon,
                clothingItems = activeClothingList,
                onBackClick = { navController.popBackStack() },
                onSave = { zapato, accesorios ->
                    val selectedIds =
                        listOfNotNull(camisa.id, pantalon.id, zapato?.id)+accesorios.map{it.id}
                    outfitViewModel.registerDaily(selectedIds)
                }
            )
            LaunchedEffect(outfitViewModel.dailyOutfitRegistered) {
                if (outfitViewModel.dailyOutfitRegistered){
                    navController.navigate(InicioRoute) {
                        popUpTo<InicioRoute> {}
                        launchSingleTop = true
                    }
                    outfitViewModel.clearDailyOutfitState()
                }
            }
        }
    }
}
