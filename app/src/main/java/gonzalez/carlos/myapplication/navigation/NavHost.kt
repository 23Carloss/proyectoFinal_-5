package gonzalez.carlos.myapplication.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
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
import gonzalez.carlos.myapplication.data.OutfitItem
import gonzalez.carlos.myapplication.data.UserProfile
import gonzalez.carlos.myapplication.data.local.AppDatabase
import gonzalez.carlos.myapplication.data.repository.AppRepository
import gonzalez.carlos.myapplication.data.sampleClothingItems
import gonzalez.carlos.myapplication.data.sampleOutfitItems
import gonzalez.carlos.myapplication.data.sampleUserProfile
import gonzalez.carlos.myapplication.screens.*
import kotlinx.coroutines.launch
import gonzalez.carlos.myapplication.viewModel.ClothViewModel
import kotlin.collections.emptyList

@Composable
fun AppNavigation(
    innerPadding: PaddingValues = PaddingValues(),
    navController: NavHostController = rememberNavController()
) {
    val context = LocalContext.current
    val database = remember { AppDatabase.getDatabase(context) }
    val repository = remember { AppRepository(database) }
    val coroutineScope = rememberCoroutineScope()
    var selectedIdsForNewOutfit by remember { mutableStateOf<List<String>?>(null) }

    val clothingListState by repository.allClothing.collectAsState(initial = emptyList())
    val outfitListState by repository.allOutfits.collectAsState(initial = emptyList())
    val userProfileState by repository.userProfile.collectAsState(initial = null)

    val activeClothingList = clothingListState
    val activeOutfitList = outfitListState
    val activeUserProfile = userProfileState ?: UserProfile(name = "", email = "", phone = "", streakDays = 0)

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
                isBiometricEnabled = userProfileState?.isBiometricsEnabled == true,
                onNavigateToRegister = {
                    navController.navigate(RegisterRoute)
                },
                onForgotPassword = {
                    navController.navigate(ForgotPasswordRoute)
                },
                onLoginSuccess = { email, password ->
                    coroutineScope.launch {
                        val success = repository.loginUser(email, password)
                        if (success) {
                            loginError = null
                            navController.navigate(InicioRoute) {
                                popUpTo<LoginRoute> { inclusive = true }
                            }
                        } else {
                            loginError = "Usuario no registrado o contraseña incorrecta."
                        }
                    }
                },
                onBiometricAuth = {
                    val activity = context as? FragmentActivity
                    if (activity != null && BiometricHelper.isBiometricAvailable(activity)) {
                        BiometricHelper.showBiometricPrompt(
                            activity = activity,
                            title = "Acceso Biométrico",
                            subtitle = "Escanea tu huella digital para iniciar sesión",
                            onSuccess = {
                                coroutineScope.launch {
                                    loginError = null
                                    navController.navigate(InicioRoute) {
                                        popUpTo<LoginRoute> { inclusive = true }
                                    }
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
        }

        composable<ForgotPasswordRoute> {
            ForgotPasswordScreen(
                onBackToLogin = { navController.popBackStack() },
                onResetPassword = { email, newPassword, onResult ->
                    coroutineScope.launch {
                        val success = repository.resetPassword(email, newPassword)
                        onResult(success)
                    }
                }
            )
        }

        composable<RegisterRoute> {
            RegisterScreen(
                onNavigateToLogin = {
                    navController.popBackStack()
                },
                onRegisterSuccess = { name, email, password ->
                    coroutineScope.launch {
                        repository.registerUser(name, email, password)
                        navController.navigate(LoginRoute) {
                            popUpTo<RegisterRoute> { inclusive = true }
                        }
                    }
                }
            )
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
            LaunchedEffect(detail.itemId) { repository.refreshClothingUsageStats(detail.itemId) }
            val item = activeClothingList.find { it.id == detail.itemId } ?: activeClothingList.firstOrNull() ?: ClothingItem(
                id = detail.itemId, title = "Prenda", category = "General", brand = "", size = "", tags = emptyList(), dotColor = Color.Gray, totalUses = 0, avgUsesPerMonth = "0"
            )

            DetallePrendaScreen(
                item = item,
                onBackClick = { navController.popBackStack() },
                onEditClick = { navController.navigate(EditarPrendaRoute(item.id)) },
                onDeleteClick = {
                    coroutineScope.launch { repository.deleteClothing(item) }
                    navController.popBackStack()
                },
                selectedNavTab = 0,
                onNavTabSelected = navigateToTab
            )
        }

        composable<EditarPrendaRoute> { backStackEntry ->
            val detail: EditarPrendaRoute = backStackEntry.toRoute()
            val item = activeClothingList.find { it.id == detail.itemId } ?: activeClothingList.firstOrNull() ?: ClothingItem(
                id = detail.itemId, title = "Prenda", category = "General", brand = "", size = "", tags = emptyList(), dotColor = Color.Gray, totalUses = 0, avgUsesPerMonth = "0"
            )
            val viewModel: ClothViewModel = viewModel(factory = ClothViewModel.Factory)


            EditarPrendaScreen(
                item = item,
                onBackClick = { navController.popBackStack() },
                onSaveSuccess = { navController.popBackStack() },
                selectedNavTab = 0,
                onNavTabSelected = navigateToTab,
                viewModel = viewModel
            )
        }

        composable<RegistrarPrendaRoute> {
            val viewModel: ClothViewModel = viewModel(factory = ClothViewModel.Factory)
            RegistrarPrendaFlujoScreen(
                viewModel = viewModel,
                onCancelarOFinalizar = {
                    navController.navigate(ArmarioRoute) {
                        popUpTo<ArmarioRoute> { inclusive = false }
                        launchSingleTop = true
                    }
                }
            )
        }
//        composable<RegistrarPrendaRoute2> {
//            RegistrarPrendaPaso2(
//                onAtrasClick = { navController.popBackStack() },
//                onContinuarClick = { navController.navigate(RegistrarPrendaRoute3) }
//            )
//        }
//
//        composable<RegistrarPrendaRoute3> {
//            RegistrarPrendaPaso3(
//                onAtrasClick = { navController.popBackStack() },
//                onContinuarClick = {
//                    navController.navigate(ArmarioRoute) {
//                        popUpTo<ArmarioRoute> { inclusive = false }
//                        launchSingleTop = true
//                    }
//                }
//            )
//        }

        composable<ProfileRoute> {
            ProfileScreen(
                userProfile = activeUserProfile,
                onBackClick = { navController.popBackStack() },
                onSaveProfile = { updatedUser ->
                    coroutineScope.launch {
                        repository.saveUser(updatedUser)
                    }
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
                onFavoriteChange = { updatedOutfit -> coroutineScope.launch { repository.saveOutfit(updatedOutfit) } },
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
                onFavoriteChange = { updatedOutfit -> coroutineScope.launch { repository.saveOutfit(updatedOutfit) } },
                onAddClick = { navController.navigate(CrearOutfitRoute) },
                onProfileClick = { navigateToTab(3) },
                selectedNavTab = 1,
                onNavTabSelected = navigateToTab
            )
        }

        composable<DetalleOutfitRoute> { backStackEntry ->
            val detail: DetalleOutfitRoute = backStackEntry.toRoute()
            val outfit = activeOutfitList.find { it.id == detail.outfitId } ?: activeOutfitList.firstOrNull() ?: OutfitItem(
                id = detail.outfitId, title = "Outfit", category = "General", itemsCountText = "0 prendas", tags = emptyList()
            )

            DetalleOutfitScreen(
                outfit = outfit,
                clothingItems = activeClothingList,
                onBackClick = { navController.popBackStack() },
                onEditClick = { navController.navigate(EditarOutfitRoute(outfit.id)) },
                onFavoriteChange = { updatedOutfit -> coroutineScope.launch { repository.saveOutfit(updatedOutfit) } },
                onDeleteClick = {
                    coroutineScope.launch { repository.deleteOutfit(outfit) }
                    navController.popBackStack()
                },
                onItemClick = { item -> navController.navigate(DetallePrendaRoute(item.id)) },
                selectedNavTab = 1,
                onNavTabSelected = navigateToTab
            )
        }

        composable<EditarOutfitRoute> { backStackEntry ->
            val detail: EditarOutfitRoute = backStackEntry.toRoute()
            val outfit = activeOutfitList.find { it.id == detail.outfitId } ?: activeOutfitList.firstOrNull() ?: OutfitItem(
                id = detail.outfitId, title = "Outfit", category = "General", itemsCountText = "0 prendas", tags = emptyList()
            )

            EditarOutfitScreen(
                outfit = outfit,
                availableItems = activeClothingList,
                onBackClick = { navController.popBackStack() },
                onSaveSuccess = { updatedOutfit ->
                    coroutineScope.launch { repository.saveOutfit(updatedOutfit) }
                    navController.popBackStack()
                },
                selectedNavTab = 1,
                onNavTabSelected = navigateToTab
            )
        }

        composable<CrearOutfitRoute> {
            CrearOutfitScreen(
                availableItems = activeClothingList,
                selectedIdsFromCloset = selectedIdsForNewOutfit,
                onBackClick = { navController.popBackStack() },
                onSaveSuccess = { newOutfit ->
                    coroutineScope.launch { repository.saveOutfit(newOutfit) }
                    selectedIdsForNewOutfit = null
                    navController.popBackStack()
                },
                onSelectFromClosetClick = { currentIds ->
                    selectedIdsForNewOutfit = currentIds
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
                selectedItemIds = selectedIdsForNewOutfit.orEmpty(),
                onSelectionConfirmed = { ids ->
                    selectedIdsForNewOutfit = ids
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
            val camisa = activeClothingList.find { it.id == route.camisaId } ?: activeClothingList.firstOrNull() ?: ClothingItem(
                id = route.camisaId, title = "Camisa", category = "Camisas", brand = "", size = "", tags = emptyList(), dotColor = Color.Gray, totalUses = 0, avgUsesPerMonth = "0"
            )
            val pantalon = activeClothingList.find { it.id == route.pantalonId } ?: activeClothingList.firstOrNull() ?: ClothingItem(
                id = route.pantalonId, title = "Pantalón", category = "Pantalones", brand = "", size = "", tags = emptyList(), dotColor = Color.Gray, totalUses = 0, avgUsesPerMonth = "0"
            )
            OutfitDiarioPaso2Screen(
                camisa = camisa,
                pantalon = pantalon,
                clothingItems = activeClothingList,
                onBackClick = { navController.popBackStack() },
                onSave = { zapato, accesorios ->
                    coroutineScope.launch {
                        val registered = repository.registerDailyOutfit(
                            listOf(camisa.id, pantalon.id, zapato?.id.orEmpty()) + accesorios.map { it.id }
                        )
                        if (registered) {
                            navController.navigate(InicioRoute) {
                                popUpTo<InicioRoute> { inclusive = false }
                                launchSingleTop = true
                            }
                        }
                    }
                }
            )
        }
    }
}
