package com.example.saleshub.views.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavController
import com.example.saleshub.viewmodel.*
import com.example.saleshub.ui.theme.*


@Composable
fun HomeScreen(
    navController: NavController,
    salesViewModel: SalesViewModel,
    productViewModel: ProductViewModel,
    clientViewModel: ClientViewModel
) {
    val homeViewModel: HomeViewModel = remember {
        ViewModelProvider(
            navController.context as androidx.lifecycle.ViewModelStoreOwner,
            HomeViewModelFactory(salesViewModel, productViewModel, clientViewModel)
        )[HomeViewModel::class.java]
    }

    val uiState by homeViewModel.uiState.collectAsState()
    val navigationEvent by homeViewModel.navigationEvent.collectAsState()

    LaunchedEffect(navigationEvent) {
        navigationEvent?.let { route ->
            navController.navigate(route)
            homeViewModel.clearNavigationEvent()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            AppNavigationBar(navController = navController)
        },
        containerColor = Color.White
    ) { paddingValues ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        uiState.errorMessage?.let {
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(
                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(
                            Color.White,
                            Neutral50
                        ),
                        startY = 0f,
                        endY = Float.POSITIVE_INFINITY
                    )
                )
        ) {
            HomeHeader(
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(10f)
            )

            Box(
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize()
                ) {



                    item {
                        TutorialRapidoSection(
                            tutorialState = uiState.tutorialState,
                            onStepClick = { step ->
                                homeViewModel.onEvent(
                                    HomeUiEvent.NavigateToTutorialStep(step.id, step.route)
                                )
                            },
                            onToggleExpansion = {
                                homeViewModel.onEvent(HomeUiEvent.ToggleTutorial)
                            }
                        )
                    }

                    item {
                        ResumenActividadReciente(
                            recentActivityState = uiState.recentActivity,
                            onActivityClick = { activity ->
                                when (activity.type) {
                                    com.example.saleshub.model.ActivityType.SALE -> {
                                        homeViewModel.onEvent(HomeUiEvent.NavigateToScreen("sales_history"))
                                    }
                                    com.example.saleshub.model.ActivityType.PRODUCT_OUT_OF_STOCK,
                                    com.example.saleshub.model.ActivityType.STOCK_UPDATED -> {
                                        val productId = activity.relatedData["productId"] as? Int
                                        if (productId != null) {
                                            homeViewModel.onEvent(HomeUiEvent.NavigateToProductUpdate(productId))
                                        }
                                    }
                                    com.example.saleshub.model.ActivityType.CLIENT_ADDED,
                                    com.example.saleshub.model.ActivityType.CLIENT_UPDATED -> {
                                        val clientId = activity.relatedData["clientId"] as? Int
                                        if (clientId != null) {
                                            homeViewModel.onEvent(HomeUiEvent.NavigateToClientPayment(clientId))
                                        }
                                    }
                                    else -> {
                                    }
                                }
                            }
                        )
                    }



                    item {
                        ClientsStatusCard(
                            clientsOverLimit = uiState.clientsOverLimit,
                            onClientClick = { client ->
                                homeViewModel.onEvent(HomeUiEvent.NavigateToClientPayment(client.id))
                            }
                        )
                    }

                    item {
                        StockStatusCard(
                            outOfStockProducts = uiState.outOfStockProducts,
                            onProductClick = { product ->
                                homeViewModel.onEvent(HomeUiEvent.NavigateToProductUpdate(product.id))
                            }
                        )
                    }
                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

            }
        }
    }
}
