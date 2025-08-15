package com.example.saleshub.views.salesmodule

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.navigation.NavController
import com.example.saleshub.model.Screen
import com.example.saleshub.viewmodel.SalesViewModel
import com.example.saleshub.views.home.AppNavigationBar
import com.example.saleshub.ui.theme.*


@Composable
fun SalesModuleScreen(
    navController: NavController,
    salesViewModel: SalesViewModel
) {
    val salesSummary by salesViewModel.todaySalesSummary.collectAsState()
    val salesAnalytics by salesViewModel.getSalesAnalytics().collectAsState()
    val behaviorAnalytics by salesViewModel.getProductBehaviorAnalytics().collectAsState()
    val clientAnalytics by salesViewModel.getClientBehaviorAnalytics().collectAsState()
    val periodAnalysis by salesViewModel.getPeriodAnalysis().collectAsState()

    val listState = rememberLazyListState()

    val isScrolled by remember {
        derivedStateOf {
            val offset = listState.firstVisibleItemScrollOffset
            val itemIndex = listState.firstVisibleItemIndex
            itemIndex > 0 || offset > 150
        }
    }

    val animatedHeight by animateDpAsState(
        targetValue = if (isScrolled) 56.dp else 280.dp,
        animationSpec = tween(
            durationMillis = 300,
            easing = androidx.compose.animation.core.FastOutLinearInEasing
        ),
        label = "header_height"
    )

    val contentAlpha by animateFloatAsState(
        targetValue = if (isScrolled) 0f else 1f,
        animationSpec = tween(
            durationMillis = 300,
            easing = androidx.compose.animation.core.LinearEasing
        ),
        label = "content_alpha"
    )

    val dividerAlpha by animateFloatAsState(
        targetValue = if (isScrolled) 1f else 0f,
        animationSpec = tween(
            durationMillis = 200,
            delayMillis = if (isScrolled) 200 else 0
        ),
        label = "divider_alpha"
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            AppNavigationBar(navController = navController)
        },
        containerColor = Color.White
    ) { paddingValues ->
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
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(animatedHeight)
                    .zIndex(20f),
                color = Color.White,
                shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
                shadowElevation = 12.dp,
                tonalElevation = 4.dp
            ) {
                Box(
                    modifier = Modifier.fillMaxSize()
                ) {
                    SalesTodaySection(
                        totalAmount = salesSummary.first,
                        totalOrders = salesSummary.second,
                        onRegisterSaleClick = {
                            navController.navigate(Screen.RegisterSale.route)
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(contentAlpha)
                    )

                    if (isScrolled) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(dividerAlpha),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.8f)
                                    .height(1.dp)
                                    .background(
                                        brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                                            colors = listOf(
                                                Neutral200.copy(alpha = 0.3f),
                                                Neutral200,
                                                Neutral200.copy(alpha = 0.3f)
                                            )
                                        )
                                    )
                            )
                        }
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(1f),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 24.dp,
                    bottom = 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                item {
                    ResumenGeneralSection(
                        dailyTotal = salesAnalytics.dailyTotal,
                        monthlyTotal = salesAnalytics.monthlyTotal,
                        transactionCount = salesAnalytics.transactionCount,
                        averageTicket = salesAnalytics.averageTicket,
                        percentageChange = salesAnalytics.percentageChange
                    )
                }

                item {
                    SectionDivider()
                }

                item {
                    ComportamientoProductosSection(
                        behaviorAnalytics = behaviorAnalytics
                    )
                }

                item {
                    SectionDivider()
                }

                item {
                    ClientesSection(
                        clientAnalytics = clientAnalytics
                    )
                }

                item {
                    SectionDivider()
                }

                item {
                    AnalisisPorPeriodoSection(
                        periodAnalysis = periodAnalysis,
                        onPeriodChange = { period ->
                            salesViewModel.updateSelectedPeriod(period)
                        },
                        onCustomDateRangeSelected = { dateRange ->
                        }
                    )
                }

                item {
                    SectionDivider()
                }

                item {
                    SalesHistoryCard(
                        onHistoryClick = {
                            navController.navigate(Screen.SalesHistory.route)
                        }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }
}

@Composable
private fun SalesHistoryCard(
    onHistoryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(16.dp),
        onClick = onHistoryClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(48.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF6366F1).copy(alpha = 0.12f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = Color(0xFF6366F1),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column {
                    Text(
                        text = "Historial de ventas",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1F2937)
                    )
                    Text(
                        text = "Consulta todas las ventas realizadas",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF4B5563)
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                contentDescription = null,
                tint = Color(0xFF9CA3AF),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SectionDivider(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth(0.6f)
                .height(1.dp)
                .background(
                    brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFFE5E7EB).copy(alpha = 0.6f),
                            Color(0xFFE5E7EB),
                            Color(0xFFE5E7EB).copy(alpha = 0.6f),
                            Color.Transparent
                        )
                    )
                )
        )

        Spacer(modifier = Modifier.height(24.dp))
    }
}
