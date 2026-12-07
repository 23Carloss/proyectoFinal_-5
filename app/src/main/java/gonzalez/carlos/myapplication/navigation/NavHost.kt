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
import gonzalez.carlos.myapplication.data.local.AppDatabase
import gonzalez.carlos.myapplication.data.repository.AppRepository
import gonzalez.carlos.myapplication.data.sampleClothingItems
import gonzalez.carlos.myapplication.data.sampleOutfitItems
import gonzalez.carlos.myapplication.data.sampleUserProfile
import gonzalez.carlos.myapplication.screens.*
import gonzalez.carlos.myapplication.viewModel.AuthViewModel
import kotlinx.coroutines.launch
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
    //val database = remember { AppDatabase.getDatabase(context) }
    //val repository = remember { AppRepository(database) }
    val coroutineScope = rememberCoroutineScope()
    var selectedIdsForNewOutfit by remember { mutableStateOf<List<String>?>(null) }

    //val clothingListState by repository.allClothing.collectAsState(initial = emptyList())
    //val outfitListState by repository.allOutfits.collectAsState(initial = emptyList())
    //val userProfileState by repository.userProfile.collectAsState(initial = null)

    val profileViewModel: ProfileViewModel=viewModel(factory = ProfileViewModel.Factory)
    val outfitViewModel: OutfitViewModel =viewModel(factory = OutfitViewModel.Factory)
    val activeOutfitList= outfitViewModel.uiState.outfits
    val outfitState= outfitViewModel.uiState

    //val activeOutfitList = outfitListState
    val authViewModel: AuthViewModel=viewModel(factory = AuthViewModel.Factory)
    val authstate=authViewModel.uiState
    val clothViewModel: ClothViewModel=viewModel(factory = ClothViewModel.Factory)
    val clothstate=clothViewModel.uiState
    val activeUserProfile = profileViewModel.uiState.userProfile ?: sampleUserProfile
    val activeClothingList = clothstate.clothingItems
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
                    authViewModel.resetPassword(email, newPassword)
                    onResult(authstate.resetPasswordSuccess)
                }
            )
        }

        composable<RegisterRoute> {
            RegisterScreen(
                onNavigateToLogin = {
                    navController.popBackStack()
                },
                onRegisterSuccess = { name, email, password ->
                    authViewModel.register(name, email, password)
                    navController.navigate(LoginRoute) {
                        popUpTo<RegisterRoute> { inclusive = true }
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
            val item = activeClothingList.find { it.id == detail.itemId } ?: activeClothingList.firstOrNull() ?: ClothingItem(
                id = detail.itemId, title = "Prenda", category = "General", brand = "", size = "", tags = emptyList(), dotColor = Color.Gray, totalUses = 0, avgUsesPerMonth = "0"
            )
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
            val outfit = activeOutfitList.find { it.id == detail.outfitId } ?: activeOutfitList.firstOrNull() ?: OutfitItem(
                id = detail.outfitId, title = "Outfit", category = "General", itemsCountText = "0 prendas", tags = emptyList()
            )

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
            val outfit = activeOutfitList.find { it.id == detail.outfitId } ?: activeOutfitList.firstOrNull() ?: OutfitItem(
                id = detail.outfitId, title = "Outfit", category = "General", itemsCountText = "0 prendas", tags = emptyList()
            )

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
                selectedIdsFromCloset = selectedIdsForNewOutfit,
                onBackClick = { navController.popBackStack() },
                onSaveSuccess = {
                    outfitViewModel.saveOutfit(it)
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
                selectedItemIds = outfitState.selectedClothingsIds,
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
                    val selectedIds =
                        listOfNotNull(camisa.id, pantalon.id, zapato?.id)+accesorios.map{it.id}
                    outfitViewModel.registerDaily(selectedIds){registered ->
                        if(registered){
                            navController.navigate(InicioRoute){
                                popUpTo<InicioRoute> {
                                    inclusive = false
                                }
                                launchSingleTop = true
                            }
                        }
                    }
                }
            )
        }
    }
}
