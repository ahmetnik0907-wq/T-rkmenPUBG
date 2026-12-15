package com.example.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.Listing
import com.example.data.ListingType
import com.example.data.MarketplaceRepository
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.UiState
import com.example.ui.theme.GlacierCyan
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RoyaleGold
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_MARKET = "market"
const val ROUTE_ORDERS = "orders"
const val ROUTE_SELLER = "seller"
const val ROUTE_PROFILE = "profile"

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val MarketplaceTabs = listOf(
    NavTab(ROUTE_MARKET, R.string.nav_market, Icons.Filled.Storefront, Icons.Outlined.Storefront),
    NavTab(ROUTE_ORDERS, R.string.nav_orders, Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong),
    NavTab(ROUTE_SELLER, R.string.nav_seller, Icons.Filled.Sell, Icons.Outlined.Sell),
    NavTab(ROUTE_PROFILE, R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person),
)

@Composable
fun MainAppScaffold(
    currentUserId: String,
    initialDisplayName: String,
    onSignedOut: () -> Unit,
) {
    val viewModel: MarketplaceViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MarketplaceViewModel(
                    repository = MarketplaceRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = initialDisplayName,
                )
            }
        },
    )

    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val filteredListingsState by viewModel.filteredListingsState.collectAsStateWithLifecycle()
    val myListingsState by viewModel.myListingsState.collectAsStateWithLifecycle()
    val myPurchasesState by viewModel.myPurchasesState.collectAsStateWithLifecycle()
    val sellerOrdersState by viewModel.sellerOrdersState.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIdsState.collectAsStateWithLifecycle()
    val allReviews by viewModel.allReviewsState.collectAsStateWithLifecycle()
    val sellerRatings by viewModel.sellerRatingsState.collectAsStateWithLifecycle()
    val reviewsByOrderId by viewModel.reviewsByOrderIdState.collectAsStateWithLifecycle()
    val activeChatMessagesState by viewModel.activeChatMessagesState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isActionBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var selectedListingForDetail by remember { mutableStateOf<Listing?>(null) }
    var activeChatOrder by remember { mutableStateOf<Order?>(null) }
    var showCreateScreen by remember { mutableStateOf(false) }
    var createInitialType by remember { mutableStateOf(ListingType.UC_PACK) }
    var editingListing by remember { mutableStateOf<Listing?>(null) }

    val profileData = (userProfileState as? UiState.Success)?.data
    val sellerDisplayName = profileData?.displayName?.ifBlank { initialDisplayName } ?: initialDisplayName
    val savedPlayerId = profileData?.pubgPlayerId.orEmpty()

    val pendingSellerOrdersCount = (sellerOrdersState as? UiState.Success)?.data
        ?.count { it.resolvedStatus() == OrderStatus.PENDING } ?: 0

    // Full-screen overlay flows with BackHandler
    if (showCreateScreen || editingListing != null) {
        CreateOrEditListingScreen(
            initialType = createInitialType,
            editingListing = editingListing,
            currentUserId = currentUserId,
            sellerDisplayName = sellerDisplayName,
            isBusy = isBusy,
            onBack = {
                showCreateScreen = false
                editingListing = null
            },
            onSubmitCreate = { listing ->
                viewModel.createListing(listing) {
                    showCreateScreen = false
                }
            },
            onSubmitUpdate = { listing ->
                viewModel.updateListing(listing) {
                    editingListing = null
                }
            },
        )
        return
    }

    activeChatOrder?.let { chatOrder ->
        OrderChatScreen(
            order = chatOrder,
            currentUserId = currentUserId,
            messagesState = activeChatMessagesState,
            isBusy = isBusy,
            onBack = {
                activeChatOrder = null
                viewModel.openOrderChat(null)
            },
            onSendMessage = { text, onSent ->
                viewModel.sendOrderMessage(chatOrder, text, onSent)
            },
        )
        return
    }

    selectedListingForDetail?.let { detailListing ->
        ListingDetailScreen(
            listing = detailListing,
            currentUserId = currentUserId,
            savedPubgPlayerId = savedPlayerId,
            isFavorite = favoriteIds.contains(detailListing.id),
            sellerRating = sellerRatings[detailListing.sellerId],
            sellerReviews = allReviews.filter { it.sellerId == detailListing.sellerId },
            isBusy = isBusy,
            onBack = { selectedListingForDetail = null },
            onToggleFavorite = { viewModel.toggleFavorite(detailListing.id) },
            onEditOwnListing = { own ->
                selectedListingForDetail = null
                editingListing = own
            },
            onConfirmOrder = { qty, playerId, note ->
                viewModel.placeOrder(
                    listing = detailListing,
                    quantity = qty,
                    pubgPlayerId = playerId,
                    buyerNote = note,
                ) {
                    selectedListingForDetail = null
                }
            },
        )
        return
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_MARKET

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBackground,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            floatingActionButton = {
                if (currentRoute == ROUTE_MARKET || currentRoute == ROUTE_SELLER) {
                    FloatingActionButton(
                        onClick = {
                            createInitialType = ListingType.UC_PACK
                            showCreateScreen = true
                        },
                        shape = CircleShape,
                        containerColor = RoyaleGold,
                        contentColor = ObsidianBackground,
                        modifier = Modifier.testTag("fab_create_listing"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.create_listing),
                        )
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    Column {
                        HorizontalDivider(thickness = 1.dp, color = ObsidianOutline)
                        NavigationBar(
                            containerColor = ObsidianSurface,
                            tonalElevation = 0.dp,
                        ) {
                            MarketplaceTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
                                        if (tab.route == ROUTE_ORDERS && pendingSellerOrdersCount > 0) {
                                            BadgedBox(
                                                badge = {
                                                    Badge { Text("$pendingSellerOrdersCount") }
                                                }
                                            ) {
                                                Icon(icon, contentDescription = stringResource(tab.labelRes))
                                            }
                                        } else {
                                            Icon(icon, contentDescription = stringResource(tab.labelRes))
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(tab.labelRes),
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ObsidianBackground,
                                        selectedTextColor = RoyaleGold,
                                        indicatorColor = RoyaleGold,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${tab.route}"),
                                )
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawRect(color = ObsidianBackground)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(RoyaleGold.copy(alpha = 0.06f), Color.Transparent),
                                center = Offset(size.width * 0.88f, size.height * 0.08f),
                                radius = size.width * 0.72f,
                            ),
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(GlacierCyan.copy(alpha = 0.045f), Color.Transparent),
                                center = Offset(size.width * 0.12f, size.height * 0.78f),
                                radius = size.width * 0.65f,
                            ),
                        )
                    }
                    .padding(innerPadding)
                    .statusBarsPadding(),
            ) {
                if (useRail) {
                    NavigationRail(containerColor = ObsidianSurface) {
                        MarketplaceTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
                                    if (tab.route == ROUTE_ORDERS && pendingSellerOrdersCount > 0) {
                                        BadgedBox(badge = { Badge { Text("$pendingSellerOrdersCount") } }) {
                                            Icon(icon, contentDescription = stringResource(tab.labelRes))
                                        }
                                    } else {
                                        Icon(icon, contentDescription = stringResource(tab.labelRes))
                                    }
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ObsidianBackground,
                                    selectedTextColor = RoyaleGold,
                                    indicatorColor = RoyaleGold,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            )
                        }
                    }
                    VerticalDivider(thickness = 1.dp, color = ObsidianOutline)
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_MARKET,
                    modifier = Modifier.weight(1f),
                ) {
                    composable(ROUTE_MARKET) {
                        MarketHomeScreen(
                            listingsState = filteredListingsState,
                            filterState = filterState,
                            currentUserId = currentUserId,
                            favoriteIds = favoriteIds,
                            sellerRatings = sellerRatings,
                            onSearchChange = viewModel::setSearchQuery,
                            onCategoryChange = viewModel::setCategory,
                            onRegionChange = viewModel::setRegionFilter,
                            onSortChange = viewModel::setSortOption,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onListingClick = { selectedListingForDetail = it },
                            onCreateClick = { type ->
                                createInitialType = type
                                showCreateScreen = true
                            },
                        )
                    }
                    composable(ROUTE_ORDERS) {
                        OrdersScreen(
                            myPurchasesState = myPurchasesState,
                            sellerOrdersState = sellerOrdersState,
                            reviewsByOrderId = reviewsByOrderId,
                            isBusy = isBusy,
                            onSellerUpdateOrder = viewModel::sellerUpdateOrder,
                            onBuyerUpdateOrder = viewModel::buyerUpdateOrderStatus,
                            onOpenChat = { order ->
                                activeChatOrder = order
                                viewModel.openOrderChat(order.id)
                            },
                            onSubmitReview = viewModel::submitReview,
                        )
                    }
                    composable(ROUTE_SELLER) {
                        SellerHubScreen(
                            myListingsState = myListingsState,
                            sellerOrdersState = sellerOrdersState,
                            myRating = sellerRatings[currentUserId],
                            isBusy = isBusy,
                            onCreateClick = { type ->
                                createInitialType = type
                                showCreateScreen = true
                            },
                            onEditListing = { editingListing = it },
                            onUpdateStatus = viewModel::updateListingStatus,
                            onDeleteListing = viewModel::deleteListing,
                        )
                    }
                    composable(ROUTE_PROFILE) {
                        ProfileScreen(
                            userProfileState = userProfileState,
                            myRating = sellerRatings[currentUserId],
                            isBusy = isBusy,
                            onSaveProfile = viewModel::updateProfile,
                            onSignedOut = onSignedOut,
                        )
                    }
                }
            }
        }
    }
}
