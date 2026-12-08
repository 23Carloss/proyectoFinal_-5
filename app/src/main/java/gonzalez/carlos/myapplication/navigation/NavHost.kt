package gonzalez.carlos.myapplication.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import androidx.compose.ui.graphics.Color
import androidx.fragment.app.FragmentActivity
import gonzalez.carlos.myapplication.ui.utilities.BiometricHelper
import gonzalez.carlos.myapplication.data.ClothingItem
import gonzalez.carlos.myapplication.data.UserProfile
import gonzalez.carlos.myapplication.screens.*
import gonzalez.carlos.myapplication.viewModel.AuthViewModel
import gonzalez.carlos.myapplication.viewModel.ClothViewModel
import gonzalez.carlos.myapplication.viewModel.OutfitViewModel
import gonzalez.carlos.myapplication.viewModel.ProfileViewModel
import kotlin.collections.emptyList

@Composable
fun AppNavigation(
    innerPadding: PaddingValues = PaddingValues(),
    navController: NavHostController = rememberNavController()
) {
    val context = LocalContext.current
    val profileViewModel: ProfileViewModel=viewModel(factory = ProfileViewModel.Factory)
    val outfitViewModel: OutfitViewModel =viewModel(factory = OutfitViewModel.Factory)
    val authViewModel: AuthViewModel=viewModel(factory = AuthViewModel.Factory)
    val clothViewModel: ClothViewModel=viewModel(factory = ClothViewModel.Factory)

    val profileState= profileViewModel.uiState
    val clothState=clothViewModel.uiState
    val outfitState= outfitViewModel.uiState
    val authState=authViewModel.uiState

    val activeOutfitList= outfitState.outfits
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

            var loginError by remember { mutableStateOf<String?>(null) }
            LoginScreen(

                onNavigateToRegister = {
                    navController.navigate(RegisterRoute)
                },
                onForgotPassword = {
                    navController.navigate(ForgotPasswordRoute)
                },
                onLoginSuccess = { email, password ->
                    authViewModel.login(email,password)
                }
                ,
                onBiometricAuth = {
                    val activity = context as? FragmentActivity
                    if (activity != null && BiometricHelper.isBiometricAvailable(activity)) {
                        BiometricHelper.showBiometricPrompt(
                            activity = activity,
                            title = "Acceso Biométrico",
                            subtitle = "Escanea tu huella digital para iniciar sesión",
                            onSuccess = {
                                loginError = null
                                navController.navigate(InicioRoute) {
                                    popUpTo<LoginRoute> { inclusive = true }
                                }
                            },
                            onError = { err ->
                                loginError = err
                            }
                        )
                    } else {
                        loginError = "La autenticación biométrica no está disponible o configurada en este dispositivo."
                    }
                },
                loginError = loginError
            )

            LaunchedEffect(authState.loginSuccess){
                if(authState.loginSuccess){
                    navController.navigate(InicioRoute) {
                        popUpTo<LoginRoute> { inclusive = true }
                    }
                }
                authViewModel.clearState()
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

                }
            )
            LaunchedEffect(authState.registrerSuccess) {
                if(authState.registrerSuccess==true){
                    navController.navigate(LoginRoute) {
                        popUpTo<RegisterRoute> { inclusive = true }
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
            val item = clothViewModel.getClothingById(detail.itemId) ?: activeClothingList.firstOrNull() ?: ClothingItem(
                id = detail.itemId, title = "Prenda", category = "General", brand = "", size = "", tags = emptyList(), dotColor = Color.Gray, totalUses = 0, avgUsesPerMonth = "0"
            )

            DetallePrendaScreen(
                item = item,
                onBackClick = { navController.popBackStack() },
                onEditClick = { navController.navigate(EditarPrendaRoute(item.id)) },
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
            val item = clothViewModel.getClothPrenda(detail.itemId)
            //val viewModel: ClothViewModel = viewModel(factory = ClothViewModel.Factory)

            EditarPrendaScreen(
                item = item,
                onBackClick = { navController.popBackStack() },
                onSaveSuccess = { navController.popBackStack() },
                selectedNavTab = 0,
                onNavTabSelected = navigateToTab,
                viewModel = clothViewModel
            )
        }

        composable<RegistrarPrendaRoute> {
            //val viewModel: ClothViewModel = viewModel(factory = ClothViewModel.Factory)
            RegistrarPrendaFlujoScreen(
                viewModel = clothViewModel,
                onCancelarOFinalizar = {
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
                    navController.navigate(LoginRoute) {
                        popUpTo<LoginRoute> { inclusive = true }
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
                onFavoriteChange = { outfitViewModel.toggleFavorite(it)},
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
                onFavoriteChange = { outfitViewModel.toggleFavorite(it)},
                onAddClick = { navController.navigate(CrearOutfitRoute) },
                onProfileClick = { navigateToTab(3) },
                selectedNavTab = 1,
                onNavTabSelected = navigateToTab
            )
        }

        composable<DetalleOutfitRoute> { backStackEntry ->
            val detail: DetalleOutfitRoute = backStackEntry.toRoute()
            // Esto de aqui abajo no va va en los models,ya hice el getOutfitById y el getClothById
            /*
            val outfit = outfitViewModel.getOutfitById(detail.outfitId) ?: activeOutfitList.firstOrNull() ?: OutfitItem(
                id = detail.outfitId, title = "Outfit", category = "General", itemsCountText = "0 prendas", tags = emptyList()
            )*/
            // Esto es una posibilidad
            val outfit=outfitViewModel.getOutfit(detail.outfitId)

            DetalleOutfitScreen(
                outfit = outfit,
                clothingItems = activeClothingList,
                onBackClick = { navController.popBackStack() },
                onEditClick = { navController.navigate(EditarOutfitRoute(outfit.id)) },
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

            val outfit=outfitViewModel.getOutfit(detail.outfitId)

            EditarOutfitScreen(
                outfit = outfit,
                availableItems = activeClothingList,
                onBackClick = { navController.popBackStack() },
                onSaveSuccess = {
                    outfitViewModel.saveOutfit(it)
                    navController.popBackStack()
                },
                selectedNavTab = 1,
                onNavTabSelected = navigateToTab
            )
        }

        composable<CrearOutfitRoute> {
            CrearOutfitScreen(
                availableItems = activeClothingList,
                selectedIdsFromCloset = outfitState.selectedClothingsIds,
                onBackClick = { navController.popBackStack() },
                onSaveSuccess = {
                    outfitViewModel.saveOutfit(it)
                    outfitViewModel.setSelectedClothingsIds(
                        emptyList()
                    )
                    navController.popBackStack()
                },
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
                    navController.navigate(InicioRoute)
                    outfitViewModel.clearDailyOutfitState()
                }
            }
        }
    }
}
