package com.example.saleshub.views.salesmodule

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.saleshub.model.Sale
import com.example.saleshub.viewmodel.*
import com.example.saleshub.views.home.AppNavigationBar
import java.text.SimpleDateFormat
import java.util.*
import com.example.saleshub.ui.theme.*


@Composable
fun SalesHistoryScreen(
    navController: NavController,
    salesViewModel: SalesViewModel,
    clientViewModel: ClientViewModel,
    productViewModel: ProductViewModel
) {
    val uiState by salesViewModel.salesHistoryUiState.collectAsState()
    val clientList by clientViewModel.clientListState.collectAsState()

    LaunchedEffect(Unit) {
        salesViewModel.onSalesHistoryEvent(SalesHistoryUiEvent.LoadSales)
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
        topBar = {
            ModernSalesHistoryHeader(
                navController = navController,
                uiState = uiState,
                onEvent = salesViewModel::onSalesHistoryEvent
            )
        },
        bottomBar = {
            AppNavigationBar(navController = navController)
        },
        containerColor = Neutral50
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                ModernFilterSection(
                    uiState = uiState,
                    onEvent = salesViewModel::onSalesHistoryEvent,
                    modifier = Modifier.fillMaxWidth()
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 16.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        PeriodSummaryCard(
                            summary = uiState.periodSummary,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (uiState.isLoading) {
                        item {
                            LoadingSection(modifier = Modifier.fillMaxWidth())
                        }
                    } else if (uiState.filteredSales.isEmpty()) {
                        item {
                            EmptySalesSection(
                                period = uiState.selectedPeriod,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        items(
                            items = uiState.filteredSales,
                            key = { it.id }
                        ) { sale ->
                            ModernSaleCard(
                                sale = sale,
                                client = clientList.find { it.id == sale.idCliente },
                                onDelete = {
                                    salesViewModel.onSalesHistoryEvent(
                                        SalesHistoryUiEvent.DeleteSale(sale.id)
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }

            if (uiState.isRefreshing) {
                RefreshingOverlay(
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }

            uiState.errorMessage?.let { error ->
                ErrorSnackbar(
                    message = error,
                    onDismiss = {
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}

@Composable
private fun ModernSalesHistoryHeader(
    navController: NavController,
    uiState: SalesHistoryUiState,
    onEvent: (SalesHistoryUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = SurfaceWhite,
        shadowElevation = 4.dp,
        tonalElevation = 2.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Volver",
                        tint = Neutral700,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Historial de Ventas",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Neutral800
                    )
                    if (uiState.filteredSales.isNotEmpty()) {
                        Text(
                            text = "${uiState.filteredSales.size} ${if (uiState.filteredSales.size == 1) "venta" else "ventas"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Neutral600
                        )
                    }
                }

                Row {
                    IconButton(
                        onClick = { onEvent(SalesHistoryUiEvent.ToggleSearchBar) }
                    ) {
                        Icon(
                            imageVector = if (uiState.showSearchBar) Icons.Default.SearchOff else Icons.Default.Search,
                            contentDescription = if (uiState.showSearchBar) "Ocultar búsqueda" else "Buscar",
                            tint = Primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = uiState.showSearchBar,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                SearchBarSection(
                    query = uiState.searchQuery,
                    onQueryChange = { query ->
                        onEvent(SalesHistoryUiEvent.SearchQueryChanged(query))
                    },
                    onClearSearch = {
                        onEvent(SalesHistoryUiEvent.SearchQueryChanged(""))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 12.dp)
                )
            }

            HorizontalDivider(color = Neutral200, thickness = 1.dp)
        }
    }
}

@Composable
private fun SearchBarSection(
    query: String,
    onQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier,
        placeholder = {
            Text(
                text = "Buscar por cliente o producto...",
                color = Neutral400
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Buscar",
                tint = Neutral400
            )
        },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = onClearSearch) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = "Limpiar búsqueda",
                        tint = Neutral400
                    )
                }
            }
        } else null,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Primary,
            unfocusedBorderColor = Neutral300,
            focusedTextColor = Neutral800,
            unfocusedTextColor = Neutral800
        ),
        shape = RoundedCornerShape(12.dp),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text))
}



@Composable
private fun ModernFilterSection(
    uiState: SalesHistoryUiState,
    onEvent: (SalesHistoryUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = SurfaceWhite,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Período",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = Neutral700,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(HistoryTimePeriod.values()) { period ->
                    PeriodFilterChip(
                        period = period,
                        isSelected = uiState.selectedPeriod == period,
                        onClick = {
                            if (period == HistoryTimePeriod.CUSTOM) {
                                onEvent(SalesHistoryUiEvent.ToggleDatePicker)
                            } else {
                                onEvent(SalesHistoryUiEvent.PeriodChanged(period))
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Tipo de pago",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = Neutral700,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(PaymentTypeFilter.values()) { filter ->
                    PaymentFilterChip(
                        filter = filter,
                        isSelected = uiState.selectedPaymentType == filter,
                        onClick = {
                            onEvent(SalesHistoryUiEvent.PaymentTypeFilterChanged(filter))
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PeriodFilterChip(
    period: HistoryTimePeriod,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = isSelected,
        onClick = onClick,
        enabled = true,
        label = {
            Text(
                text = period.displayName,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
            )
        },
        leadingIcon = if (isSelected) {
            {
                Icon(
                    imageVector = when (period) {
                        HistoryTimePeriod.TODAY -> Icons.Default.Today
                        HistoryTimePeriod.WEEK -> Icons.Default.DateRange
                        HistoryTimePeriod.FORTNIGHT -> Icons.Default.CalendarMonth
                        HistoryTimePeriod.MONTH -> Icons.Default.CalendarViewMonth
                        HistoryTimePeriod.CUSTOM -> Icons.Default.EditCalendar
                    },
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        } else null,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = Primary.copy(alpha = 0.12f),
            selectedLabelColor = Primary,
            selectedLeadingIconColor = Primary,
            containerColor = Neutral100,
            labelColor = Neutral600
        ),
        border = if (isSelected) {
            FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = true,
                borderColor = Primary,
                selectedBorderColor = Primary,
                borderWidth = 1.dp,
                selectedBorderWidth = 2.dp
            )
        } else {
            FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = false,
                borderColor = Neutral300,
                selectedBorderColor = Neutral300,
                borderWidth = 1.dp,
                selectedBorderWidth = 1.dp
            )
        },
        modifier = modifier
    )
}

@Composable
private fun PaymentFilterChip(
    filter: PaymentTypeFilter,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chipColor = when (filter) {
        PaymentTypeFilter.ALL -> Neutral600
        PaymentTypeFilter.CASH -> Secondary
        PaymentTypeFilter.CREDIT -> Accent
    }

    FilterChip(
        selected = isSelected,
        onClick = onClick,
        enabled = true,
        label = {
            Text(
                text = filter.displayName,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
            )
        },
        leadingIcon = if (isSelected) {
            {
                Icon(
                    imageVector = when (filter) {
                        PaymentTypeFilter.ALL -> Icons.Default.Payments
                        PaymentTypeFilter.CASH -> Icons.Default.AttachMoney
                        PaymentTypeFilter.CREDIT -> Icons.Default.CreditCard
                    },
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        } else null,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = chipColor.copy(alpha = 0.12f),
            selectedLabelColor = chipColor,
            selectedLeadingIconColor = chipColor,
            containerColor = Neutral100,
            labelColor = Neutral600
        ),
        border = if (isSelected) {
            FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = true,
                borderColor = chipColor,
                selectedBorderColor = chipColor,
                borderWidth = 1.dp,
                selectedBorderWidth = 2.dp
            )
        } else {
            FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = false,
                borderColor = Neutral300,
                borderWidth = 1.dp
            )
        },
        modifier = modifier
    )
}

@Composable
private fun PeriodSummaryCard(
    summary: PeriodSummary,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier,
        colors = CardDefaults.elevatedCardColors(
            containerColor = SurfaceWhite
        ),
        elevation = CardDefaults.elevatedCardElevation(
            defaultElevation = 6.dp
        ),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Resumen del período",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Neutral800
                    )
                    Text(
                        text = summary.periodLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Neutral600
                    )
                }

                if (summary.comparisonPercentage != 0.0) {
                    TrendIndicatorChip(
                        percentage = summary.comparisonPercentage,
                        trend = summary.comparisonTrend
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                MetricCard(
                    title = "Total de ventas",
                    value = "$${String.format("%.2f", summary.totalSales)}",
                    subtitle = "${summary.salesCount} ${if (summary.salesCount == 1) "venta" else "ventas"}",
                    icon = Icons.Default.TrendingUp,
                    iconColor = Secondary,
                    modifier = Modifier.weight(1f)
                )

                MetricCard(
                    title = "Ticket promedio",
                    value = "$${String.format("%.2f", summary.averageTicket)}",
                    subtitle = "Por venta",
                    icon = Icons.Default.AttachMoney,
                    iconColor = Primary,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (summary.cashSales > 0 || summary.creditSales > 0) {
                PaymentBreakdownSection(
                    cashSales = summary.cashSales,
                    creditSales = summary.creditSales,
                    totalSales = summary.totalSales,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            summary.topClient?.let { topClient ->
                Spacer(modifier = Modifier.height(16.dp))
                TopClientSection(
                    clientName = topClient,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun TrendIndicatorChip(
    percentage: Double,
    trend: TrendType,
    modifier: Modifier = Modifier
) {
    val trendColor = when (trend) {
        TrendType.UP -> Secondary
        TrendType.DOWN -> Error
        TrendType.NEUTRAL -> Neutral400
    }

    val trendIcon = when (trend) {
        TrendType.UP -> Icons.Default.TrendingUp
        TrendType.DOWN -> Icons.Default.TrendingDown
        TrendType.NEUTRAL -> Icons.Default.TrendingFlat
    }

    AssistChip(
        onClick = { },
        label = {
            Text(
                text = "${if (percentage >= 0) "+" else ""}${String.format("%.1f", percentage)}%",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
        },
        leadingIcon = {
            Icon(
                imageVector = trendIcon,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
        },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = trendColor.copy(alpha = 0.12f),
            labelColor = trendColor,
            leadingIconContentColor = trendColor
        ),
        border = null,
        modifier = modifier
    )
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(100.dp),
        colors = CardDefaults.cardColors(
            containerColor = Neutral50
        ),
        border = BorderStroke(1.dp, Neutral200),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = Neutral600,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Neutral800,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Neutral600,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PaymentBreakdownSection(
    cashSales: Double,
    creditSales: Double,
    totalSales: Double,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = "Desglose por método de pago",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = Neutral700,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (cashSales > 0) {
                PaymentTypeCard(
                    type = "Efectivo",
                    amount = cashSales,
                    percentage = if (totalSales > 0) (cashSales / totalSales) * 100 else 0.0,
                    icon = Icons.Default.AttachMoney,
                    color = Secondary,
                    modifier = Modifier.weight(1f)
                )
            }

            if (creditSales > 0) {
                PaymentTypeCard(
                    type = "Crédito",
                    amount = creditSales,
                    percentage = if (totalSales > 0) (creditSales / totalSales) * 100 else 0.0,
                    icon = Icons.Default.CreditCard,
                    color = Accent,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PaymentTypeCard(
    type: String,
    amount: Double,
    percentage: Double,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = color.copy(alpha = 0.08f)
        ),
        border = BorderStroke(1.dp, color.copy(alpha = 0.2f)),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(18.dp)
            )

            Column {
                Text(
                    text = type,
                    style = MaterialTheme.typography.labelMedium,
                    color = Neutral700,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "$${String.format("%.2f", amount)} (${String.format("%.1f", percentage)}%)",
                    style = MaterialTheme.typography.bodySmall,
                    color = color,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun TopClientSection(
    clientName: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = Icons.Default.StarRate,
            contentDescription = null,
            tint = Accent,
            modifier = Modifier.size(20.dp)
        )

        Column {
            Text(
                text = "Cliente destacado",
                style = MaterialTheme.typography.labelMedium,
                color = Neutral600
            )
            Text(
                text = clientName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = Neutral800
            )
        }
    }
}

@Composable
private fun ModernSaleCard(
    sale: Sale,
    client: com.example.saleshub.model.Client?,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    var isExpanded by remember { mutableStateOf(false) }

    ElevatedCard(
        modifier = modifier,
        colors = CardDefaults.elevatedCardColors(
            containerColor = SurfaceWhite
        ),
        elevation = CardDefaults.elevatedCardElevation(
            defaultElevation = 2.dp,
            pressedElevation = 6.dp
        ),
        shape = RoundedCornerShape(16.dp),
        onClick = { isExpanded = !isExpanded }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(40.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = if (sale.esFiada == true) {
                            Accent.copy(alpha = 0.12f)
                        } else {
                            Secondary.copy(alpha = 0.12f)
                        }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = if (sale.esFiada == true) Icons.Default.CreditCard else Icons.Default.AttachMoney,
                                contentDescription = null,
                                tint = if (sale.esFiada == true) Accent else Secondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Column {
                        Text(
                            text = "Venta #${sale.id}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Neutral800
                        )
                        Text(
                            text = formatDate(sale.fecha),
                            style = MaterialTheme.typography.bodySmall,
                            color = Neutral600
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "$${String.format("%.2f", sale.precioTotal)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Primary
                    )

                    IconButton(
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Eliminar venta",
                            tint = Error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = Neutral400,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = client?.name ?: "Cliente general",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Neutral700
                    )
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "Contraer" else "Expandir",
                    tint = Neutral400,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    HorizontalDivider(
                        color = Neutral200,
                        thickness = 1.dp,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    Text(
                        text = "Productos vendidos:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Neutral700,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    sale.productos.forEachIndexed { index, productName ->
                        val quantity = sale.cantidades.getOrNull(index) ?: 1
                        ProductItemRow(
                            productName = productName,
                            quantity = quantity,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        ModernDeleteConfirmDialog(
            saleId = sale.id,
            saleDate = formatDate(sale.fecha),
            onConfirm = {
                onDelete()
                showDeleteDialog = false
            },
            onDismiss = { showDeleteDialog = false }
        )
    }
}

@Composable
private fun ProductItemRow(
    productName: String,
    quantity: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .background(Neutral400, RoundedCornerShape(3.dp))
        )

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = "${quantity}x $productName",
            style = MaterialTheme.typography.bodySmall,
            color = Neutral600
        )
    }
}

@Composable
private fun ModernDeleteConfirmDialog(
    saleId: Int,
    saleDate: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Surface(
                modifier = Modifier.size(56.dp),
                shape = RoundedCornerShape(16.dp),
                color = Error.copy(alpha = 0.12f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteForever,
                        contentDescription = null,
                        tint = Error,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        },
        title = {
            Text(
                text = "Eliminar venta",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Neutral800,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "¿Estás seguro de que deseas eliminar la venta #$saleId?",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Neutral700,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = saleDate,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = Neutral600,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Esta acción no se puede deshacer.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Error.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Error,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(0.5f)
            ) {
                Text(
                    text = "Eliminar",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = Neutral700
                ),
                border = BorderStroke(1.dp, Neutral300),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(0.5f)
            ) {
                Text(
                    text = "Cancelar",
                    fontWeight = FontWeight.Medium
                )
            }
        },
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(20.dp)
    )
}

@Composable
private fun LoadingSection(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(200.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator(
                color = Primary,
                modifier = Modifier.size(40.dp),
                strokeWidth = 4.dp
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Cargando historial de ventas...",
                style = MaterialTheme.typography.bodyMedium,
                color = Neutral600
            )
        }
    }
}

@Composable
private fun EmptySalesSection(
    period: HistoryTimePeriod,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = Neutral50
        ),
        border = BorderStroke(1.dp, Neutral200),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier.size(64.dp),
                shape = RoundedCornerShape(20.dp),
                color = Neutral200.copy(alpha = 0.5f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.Receipt,
                        contentDescription = null,
                        tint = Neutral400,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "No hay ventas registradas",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Neutral700,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = when (period) {
                    HistoryTimePeriod.TODAY -> "No se han realizado ventas hoy"
                    HistoryTimePeriod.WEEK -> "No hay ventas en esta semana"
                    HistoryTimePeriod.FORTNIGHT -> "No hay ventas en los últimos 15 días"
                    HistoryTimePeriod.MONTH -> "No hay ventas este mes"
                    HistoryTimePeriod.CUSTOM -> "No hay ventas en el período seleccionado"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = Neutral600,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun RefreshingOverlay(
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        color = Primary,
        shape = RoundedCornerShape(12.dp),
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator(
                color = Color.White,
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp
            )
            Text(
                text = "Actualizando datos...",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun ErrorSnackbar(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Snackbar(
        modifier = modifier.padding(16.dp),
        action = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Cerrar",
                    color = Color.White
                )
            }
        },
        containerColor = Error,
        contentColor = Color.White,
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

private fun formatDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
}
