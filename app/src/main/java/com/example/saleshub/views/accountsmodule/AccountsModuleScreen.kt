package com.example.saleshub.views.accountsmodule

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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.saleshub.model.Client
import com.example.saleshub.model.Screen
import com.example.saleshub.viewmodel.AccountsUiEvent
import com.example.saleshub.viewmodel.ClientViewModel
import com.example.saleshub.views.home.AppNavigationBar
import com.example.saleshub.ui.theme.*

@Composable
fun ViewAccountsScreenContent(
    navController: NavController,
    clientViewModel: ClientViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by clientViewModel.accountsUiState.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var showSearchBar by remember { mutableStateOf(false) }
    var sortOrder by remember { mutableStateOf(ClientSortOrder.NAME_ASC) }

    val searchedClients = remember(uiState.filteredClients, searchQuery) {
        if (searchQuery.isBlank()) {
            uiState.filteredClients
        } else {
            uiState.filteredClients.filter { client ->
                client.name.contains(searchQuery, ignoreCase = true) ||
                        client.phone.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    val sortedClients = remember(searchedClients, sortOrder) {
        when (sortOrder) {
            ClientSortOrder.NAME_ASC -> searchedClients.sortedBy { it.name }
            ClientSortOrder.NAME_DESC -> searchedClients.sortedByDescending { it.name }
            ClientSortOrder.DEBT_HIGH -> searchedClients.sortedByDescending { it.balance ?: 0.0 }
            ClientSortOrder.DEBT_LOW -> searchedClients.sortedBy { it.balance ?: 0.0 }
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
        topBar = {
            ModernClientsHeader(
                navController = navController,
                showSearchBar = showSearchBar,
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                onToggleSearch = { showSearchBar = !showSearchBar },
                onClearSearch = {
                    searchQuery = ""
                    showSearchBar = false
                },
                onSettingsClick = { navController.navigate(Screen.Deadlines.route) }
            )
        },
        bottomBar = {
            AppNavigationBar(navController = navController)
        },
        floatingActionButton = {
            ModernFloatingActionButton(
                onClick = {
                    navController.navigate(Screen.RegisterClient.route)
                }
            )
        },
        containerColor = Neutral50
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            ClientsStatsSection(
                clients = uiState.clients,
                modifier = Modifier.fillMaxWidth()
            )

            ModernFiltersSection(
                selectedFilter = uiState.selectedFilter,
                onFilterSelected = { filter ->
                    clientViewModel.onEvent(AccountsUiEvent.FilterChanged(filter))
                },
                sortOrder = sortOrder,
                onSortOrderChange = { sortOrder = it },
                modifier = Modifier.fillMaxWidth()
            )

            if (uiState.noClientsMessage != null) {
                EmptyClientsSection(
                    message = uiState.noClientsMessage!!,
                    onAddClientClick = {
                        navController.navigate(Screen.RegisterClient.route)
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                )
            } else if (sortedClients.isEmpty() && searchQuery.isNotBlank()) {
                EmptySearchSection(
                    query = searchQuery,
                    onClearSearch = { searchQuery = "" },
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                )
            } else {
                ModernClientsList(
                    clients = sortedClients,
                    onDelete = { client ->
                        clientViewModel.onEvent(AccountsUiEvent.DeleteClient(client.id))
                    },
                    onEdit = { client ->
                        navController.navigate("edit_client/${client.id}")
                    },
                    onAddPayment = { client ->
                        navController.navigate("add_payment/${client.id}")
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ModernClientsHeader(
    navController: NavController,
    showSearchBar: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onToggleSearch: () -> Unit,
    onClearSearch: () -> Unit,
    onSettingsClick: () -> Unit,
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
                        text = "Clientes",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Neutral800
                    )
                    Text(
                        text = "Gestión de cuentas",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Neutral600
                    )
                }

                Row {
                    IconButton(onClick = onToggleSearch) {
                        Icon(
                            imageVector = if (showSearchBar) Icons.Default.SearchOff else Icons.Default.Search,
                            contentDescription = if (showSearchBar) "Ocultar búsqueda" else "Buscar",
                            tint = Primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    IconButton(onClick = onSettingsClick) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Configuración",
                            tint = Primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = showSearchBar,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                SearchBarSection(
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    onClearSearch = onClearSearch,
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
                text = "Buscar clientes por nombre o teléfono...",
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
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
    )
}

@Composable
private fun ClientsStatsSection(
    clients: List<Client>,
    modifier: Modifier = Modifier
) {
    val totalClients = clients.size
    val withDebt = clients.filter { (it.balance ?: 0.0) > 0 }
    val withoutDebt = clients.filter { (it.balance ?: 0.0) <= 0 }
    val overLimit = clients.filter { client ->
        val balance = client.balance ?: 0.0
        val maxAmount = client.maxAmount ?: 0.0
        balance > maxAmount && maxAmount > 0
    }
    val totalDebt = withDebt.sumOf { it.balance ?: 0.0 }

    Surface(
        modifier = modifier,
        color = SurfaceWhite,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = Primary.copy(alpha = 0.12f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.People,
                            contentDescription = null,
                            tint = Primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "Resumen de Clientes",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Neutral800
                    )
                    Text(
                        text = "Estado actual de cuentas",
                        style = MaterialTheme.typography.bodySmall,
                        color = Neutral600
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard(
                        title = "Total",
                        value = totalClients.toString(),
                        subtitle = "clientes",
                        icon = Icons.Default.People,
                        iconColor = Primary,
                        modifier = Modifier.weight(1f)
                    )

                    StatCard(
                        title = "Con deuda",
                        value = withDebt.size.toString(),
                        subtitle = "clientes",
                        icon = Icons.Default.MonetizationOn,
                        iconColor = Error,
                        modifier = Modifier.weight(1f)
                    )

                    StatCard(
                        title = "Sin deuda",
                        value = withoutDebt.size.toString(),
                        subtitle = "clientes",
                        icon = Icons.Default.CheckCircle,
                        iconColor = Success,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard(
                        title = "Límite excedido",
                        value = overLimit.size.toString(),
                        subtitle = "clientes",
                        icon = Icons.Default.Warning,
                        iconColor = Warning,
                        modifier = Modifier.weight(1f)
                    )

                    StatCard(
                        title = "Deuda total",
                        value = "$${String.format("%.0f", totalDebt)}",
                        subtitle = "pesos",
                        icon = Icons.Default.AccountBalance,
                        iconColor = Accent,
                        modifier = Modifier.weight(2f)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier.height(70.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = SurfaceWhite
        ),
        elevation = CardDefaults.elevatedCardElevation(
            defaultElevation = 2.dp
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = Neutral600,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(14.dp)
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
                    color = Neutral600
                )
            }
        }
    }
}

@Composable
private fun ModernFiltersSection(
    selectedFilter: String,
    onFilterSelected: (String) -> Unit,
    sortOrder: ClientSortOrder,
    onSortOrderChange: (ClientSortOrder) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = SurfaceWhite,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Filtros",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Neutral700
                )
            }

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(listOf("Todo", "Con deuda", "Sin deuda")) { filter ->
                    ModernFilterChip(
                        label = filter,
                        isSelected = selectedFilter == filter,
                        onClick = { onFilterSelected(filter) }
                    )
                }
                item {
                    Spacer(modifier = Modifier.width(1.dp))
                }
                item {
                    ClientSortOrderSelector(
                        sortOrder = sortOrder,
                        onSortOrderChange = onSortOrderChange
                    )
                }
            }
        }
    }
}

@Composable
private fun ModernFilterChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chipColor = when (label) {
        "Con deuda" -> Error
        "Sin deuda" -> Success
        else -> Primary
    }

    FilterChip(
        selected = isSelected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
            )
        },
        leadingIcon = if (isSelected) {
            {
                Icon(
                    imageVector = when (label) {
                        "Todo" -> Icons.Default.People
                        "Con deuda" -> Icons.Default.MonetizationOn
                        "Sin deuda" -> Icons.Default.CheckCircle
                        else -> Icons.Default.Circle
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
private fun ClientSortOrderSelector(
    sortOrder: ClientSortOrder,
    onSortOrderChange: (ClientSortOrder) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        AssistChip(
            onClick = { expanded = true },
            label = {
                Text(
                    text = sortOrder.displayName,
                    style = MaterialTheme.typography.labelMedium
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Sort,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            },
            trailingIcon = {
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            },
            colors = AssistChipDefaults.assistChipColors(
                containerColor = Neutral100,
                labelColor = Neutral700,
                leadingIconContentColor = Neutral700,
                trailingIconContentColor = Neutral700
            ),
            border = BorderStroke(1.dp, Neutral300)
        )

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(SurfaceWhite)
        ) {
            ClientSortOrder.values().forEach { order ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = order.displayName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Neutral700
                        )
                    },
                    onClick = {
                        onSortOrderChange(order)
                        expanded = false
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = order.icon,
                            contentDescription = null,
                            tint = Neutral600,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun ModernClientsList(
    clients: List<Client>,
    onDelete: (Client) -> Unit,
    onEdit: (Client) -> Unit,
    onAddPayment: (Client) -> Unit,
    modifier: Modifier = Modifier
) {
    var clientToDelete by remember { mutableStateOf<Client?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(clients, key = { it.id }) { client ->
            ModernClientCard(
                client = client,
                onEdit = { onEdit(client) },
                onDelete = {
                    clientToDelete = client
                    showDeleteDialog = true
                },
                onAddPayment = { onAddPayment(client) },
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Spacer(modifier = Modifier.height(80.dp))
        }
    }

    if (showDeleteDialog && clientToDelete != null) {
        ModernDeleteConfirmDialog(
            clientName = clientToDelete!!.name,
            onConfirm = {
                onDelete(clientToDelete!!)
                clientToDelete = null
                showDeleteDialog = false
            },
            onDismiss = {
                showDeleteDialog = false
                clientToDelete = null
            }
        )
    }
}

@Composable
private fun ModernClientCard(
    client: Client,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAddPayment: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasDebt = (client.balance ?: 0.0) > 0
    val isOverLimit = hasDebt && (client.balance ?: 0.0) > (client.maxAmount ?: 0.0) && (client.maxAmount ?: 0.0) > 0

    ElevatedCard(
        modifier = modifier,
        colors = CardDefaults.elevatedCardColors(
            containerColor = SurfaceWhite
        ),
        elevation = CardDefaults.elevatedCardElevation(
            defaultElevation = 2.dp,
            pressedElevation = 4.dp
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = when {
                            isOverLimit -> Error.copy(alpha = 0.08f)
                            hasDebt -> Warning.copy(alpha = 0.08f)
                            else -> Success.copy(alpha = 0.08f)
                        },
                        shape = RoundedCornerShape(
                            topStart = 12.dp,
                            topEnd = 12.dp
                        )
                    )
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = client.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Neutral800,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Text(
                                text = client.phone,
                                style = MaterialTheme.typography.bodySmall,
                                color = Neutral600,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = when {
                                isOverLimit -> Error.copy(alpha = 0.15f)
                                hasDebt -> Warning.copy(alpha = 0.15f)
                                else -> Success.copy(alpha = 0.15f)
                            }
                        ) {
                            Text(
                                text = when {
                                    isOverLimit -> "Límite excedido"
                                    hasDebt -> "Con deuda"
                                    else -> "Sin deuda"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    isOverLimit -> Error
                                    hasDebt -> Warning
                                    else -> Success
                                },
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (isOverLimit) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Error.copy(alpha = 0.15f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = Error,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "¡Riesgo!",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Error
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Saldo actual",
                            style = MaterialTheme.typography.labelSmall,
                            color = Neutral600
                        )
                        Text(
                            text = "$${String.format("%.2f", client.balance ?: 0.0)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (hasDebt) {
                                if (isOverLimit) Error else Warning
                            } else Success
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "Límite máximo",
                            style = MaterialTheme.typography.labelSmall,
                            color = Neutral600
                        )
                        Text(
                            text = "$${String.format("%.2f", client.maxAmount ?: 0.0)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Neutral700
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Editar",
                                tint = Primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Eliminar",
                                tint = Error,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        if (hasDebt) {
                            Surface(
                                onClick = onAddPayment,
                                shape = RoundedCornerShape(8.dp),
                                color = Success,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AddCircle,
                                        contentDescription = "Registrar pago",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (hasDebt && (client.maxAmount ?: 0.0) > 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    val limitProgress = ((client.balance ?: 0.0) / (client.maxAmount ?: 1.0)).coerceAtMost(1.0).toFloat()

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Uso de límite:",
                                style = MaterialTheme.typography.labelSmall,
                                color = Neutral600
                            )
                            Text(
                                text = "${(limitProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (limitProgress > 1f) Error
                                      else if (limitProgress > 0.8f) Warning
                                      else Success
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        LinearProgressIndicator(
                            progress = { limitProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = when {
                                limitProgress > 1f -> Error
                                limitProgress > 0.8f -> Warning
                                else -> Success
                            },
                            trackColor = Neutral200
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModernFloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FloatingActionButton(
        onClick = onClick,
        modifier = modifier,
        containerColor = Primary,
        contentColor = SurfaceWhite,
        elevation = FloatingActionButtonDefaults.elevation(
            defaultElevation = 6.dp,
            pressedElevation = 12.dp
        )
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = "Agregar cliente",
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
private fun EmptyClientsSection(
    message: String,
    onAddClientClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                modifier = Modifier.size(80.dp),
                shape = RoundedCornerShape(20.dp),
                color = Neutral200.copy(alpha = 0.5f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.PersonAdd,
                        contentDescription = null,
                        tint = Neutral400,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Sin clientes",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Neutral800,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = Neutral600,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = onAddClientClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Primary,
                    contentColor = SurfaceWhite
                ),
                shape = RoundedCornerShape(12.dp),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 4.dp,
                    pressedElevation = 8.dp
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Agregar primer cliente",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun EmptySearchSection(
    query: String,
    onClearSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                modifier = Modifier.size(64.dp),
                shape = RoundedCornerShape(16.dp),
                color = Neutral200.copy(alpha = 0.5f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.SearchOff,
                        contentDescription = null,
                        tint = Neutral400,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Sin resultados",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Neutral800,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "No se encontraron clientes que coincidan con \"$query\"",
                style = MaterialTheme.typography.bodyMedium,
                color = Neutral600,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            OutlinedButton(
                onClick = onClearSearch,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = Primary
                ),
                border = BorderStroke(1.dp, Primary.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Clear,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Limpiar búsqueda",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun ModernDeleteConfirmDialog(
    clientName: String,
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
                text = "Eliminar cliente",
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
                    text = "¿Estás seguro de que deseas eliminar al cliente?",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Neutral700,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = clientName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = Neutral800,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Esta acción eliminará todo el historial del cliente.",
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

enum class ClientSortOrder(
    val displayName: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    NAME_ASC("Nombre A-Z", Icons.Default.SortByAlpha),
    NAME_DESC("Nombre Z-A", Icons.Default.SortByAlpha),
    DEBT_HIGH("Mayor deuda", Icons.Default.TrendingUp),
    DEBT_LOW("Menor deuda", Icons.Default.TrendingDown)
}
