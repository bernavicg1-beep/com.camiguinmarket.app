package com.camiguinmarket.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.camiguinmarket.app.ui.screens.AdminScreen
import com.camiguinmarket.app.ui.screens.AuthScreen
import com.camiguinmarket.app.ui.screens.CartScreen
import com.camiguinmarket.app.ui.screens.ChatListScreen
import com.camiguinmarket.app.ui.screens.ChatRoomScreen
import com.camiguinmarket.app.ui.screens.CheckoutScreen
import com.camiguinmarket.app.ui.screens.HomeScreen
import com.camiguinmarket.app.ui.screens.NotificationsScreen
import com.camiguinmarket.app.ui.screens.OrdersScreen
import com.camiguinmarket.app.ui.screens.PickupScreen
import com.camiguinmarket.app.ui.screens.ProductDetailScreen
import com.camiguinmarket.app.ui.screens.ProfileScreen
import com.camiguinmarket.app.ui.screens.SearchScreen
import com.camiguinmarket.app.ui.screens.SellerDashboardScreen
import com.camiguinmarket.app.ui.screens.SplashScreen
import com.camiguinmarket.app.ui.screens.StorageScreen
import com.camiguinmarket.app.ui.screens.StorefrontScreen

object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val CART = "cart"
    const val ORDERS = "orders"
    const val PROFILE = "profile"
    const val CHATS = "chats"
    const val CHAT_ROOM = "chat-room"
    const val CHECKOUT = "checkout"
    const val SELLER = "seller"
    const val ADMIN = "admin"
    const val STORAGE = "storage"
    const val PICKUP = "pickup"
    const val NOTIFICATIONS = "notifications"
    const val PRODUCT = "product"
    const val STOREFRONT = "storefront"
}

@Composable
fun CamiguinRoot(viewModel: MarketViewModel = viewModel()) {
    val booting by viewModel.booting.collectAsState()
    val session by viewModel.session.collectAsState()

    when {
        booting -> SplashScreen()
        session == null -> AuthScreen(viewModel)
        else -> MainShell(viewModel)
    }
}

@Composable
private fun MainShell(viewModel: MarketViewModel) {
    val navController = rememberNavController()
    val cart by viewModel.cart.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val message by viewModel.message.collectAsState()
    val chats by viewModel.chats.collectAsState()

    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            MainBottomBar(
                navController = navController,
                cartCount = cart.lines.sumOf { it.quantity },
                unread = chats.threads.sumOf { it.unread }
            )
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            NavHost(navController = navController, startDestination = Routes.HOME) {
                composable(Routes.HOME) {
                    HomeScreen(
                        viewModel = viewModel,
                        onProduct = { navController.navigate("${Routes.PRODUCT}/${it.id}") },
                        onSearch = { navController.navigate(Routes.SEARCH) },
                        onChats = { navController.navigate(Routes.CHATS) }
                    )
                }
                composable(Routes.SEARCH) {
                    SearchScreen(
                        viewModel = viewModel,
                        onProduct = { navController.navigate("${Routes.PRODUCT}/${it.id}") }
                    )
                }
                composable(Routes.CART) {
                    CartScreen(
                        viewModel = viewModel,
                        onCheckout = { navController.navigate(Routes.CHECKOUT) },
                        onProduct = { navController.navigate("${Routes.PRODUCT}/$it") }
                    )
                }
                composable(Routes.ORDERS) {
                    OrdersScreen(viewModel)
                }
                composable(Routes.PROFILE) {
                    ProfileScreen(
                        viewModel = viewModel,
                        onSeller = { navController.navigate(Routes.SELLER) },
                        onAdmin = { navController.navigate(Routes.ADMIN) },
                        onStorage = { navController.navigate(Routes.STORAGE) },
                        onPickup = { navController.navigate(Routes.PICKUP) },
                        onNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                        onChats = { navController.navigate(Routes.CHATS) }
                    )
                }
                composable("${Routes.PRODUCT}/{id}") { entry ->
                    ProductDetailScreen(
                        viewModel = viewModel,
                        productId = entry.arguments?.getString("id").orEmpty(),
                        onBack = { navController.popBackStack() },
                        onChat = { navController.navigate(Routes.CHAT_ROOM) },
                        onSeller = { sellerId -> navController.navigate("${Routes.STOREFRONT}/$sellerId") }
                    )
                }
                composable("${Routes.STOREFRONT}/{sellerId}") { entry ->
                    StorefrontScreen(
                        viewModel = viewModel,
                        sellerId = entry.arguments?.getString("sellerId").orEmpty(),
                        onProduct = { navController.navigate("${Routes.PRODUCT}/${it.id}") },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Routes.CHECKOUT) {
                    CheckoutScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onDone = {
                            navController.popBackStack(Routes.HOME, false)
                            navController.navigate(Routes.ORDERS)
                        }
                    )
                }
                composable(Routes.CHATS) {
                    ChatListScreen(
                        viewModel = viewModel,
                        onOpen = {
                            viewModel.openThread(it)
                            navController.navigate(Routes.CHAT_ROOM)
                        }
                    )
                }
                composable(Routes.CHAT_ROOM) {
                    ChatRoomScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                }
                composable(Routes.SELLER) {
                    SellerDashboardScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onPickup = { navController.navigate(Routes.PICKUP) }
                    )
                }
                composable(Routes.ADMIN) {
                    AdminScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                }
                composable(Routes.STORAGE) {
                    StorageScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                }
                composable(Routes.PICKUP) {
                    PickupScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                }
                composable(Routes.NOTIFICATIONS) {
                    NotificationsScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                }
            }
        }
    }
}

@Composable
private fun MainBottomBar(navController: NavHostController, cartCount: Int, unread: Int) {
    val backStack by navController.currentBackStackEntryAsState()
    val route = backStack?.destination?.route.orEmpty()
    val items = listOf(
        Triple(Routes.HOME, "Home", Icons.Outlined.Home),
        Triple(Routes.SEARCH, "Search", Icons.Outlined.Search),
        Triple(Routes.CART, "Cart", Icons.Outlined.ShoppingCart),
        Triple(Routes.ORDERS, "Orders", Icons.Outlined.ReceiptLong),
        Triple(Routes.PROFILE, "Profile", Icons.Outlined.Person)
    )
    NavigationBar {
        items.forEach { (target, label, icon) ->
            NavigationBarItem(
                selected = route == target,
                onClick = {
                    if (route != target) {
                        navController.navigate(target) {
                            popUpTo(Routes.HOME) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                icon = {
                    if (target == Routes.CART && cartCount > 0) {
                        BadgedBox(badge = { Badge { Text(cartCount.toString()) } }) {
                            Icon(icon, contentDescription = label)
                        }
                    } else {
                        Icon(icon, contentDescription = label)
                    }
                },
                label = { Text(label) }
            )
        }
    }
}
