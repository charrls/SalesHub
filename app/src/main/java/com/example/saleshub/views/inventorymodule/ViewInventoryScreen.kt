package com.example.saleshub.views.inventorymodule

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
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
import com.example.saleshub.model.Product
import com.example.saleshub.viewmodel.ProductViewModel
import com.example.saleshub.viewmodel.InventoryUiEvent
import com.example.saleshub.model.Screen
import com.example.saleshub.views.home.AppNavigationBar
import com.example.saleshub.ui.theme.*

@Composable
fun ViewInventoryScreenContent(
    navController: NavController,
    productViewModel: ProductViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by productViewModel.inventoryUiState.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var showSearchBar by remember { mutableStateOf(false) }
    var sortOrder by remember { mutableStateOf(SortOrder.NAME_ASC) }

    val searchedProducts = remember(uiState.filteredProducts, searchQuery) {
        if (searchQuery.isBlank()) {
            uiState.filteredProducts
        } else {
            uiState.filteredProducts.filter { product ->
                product.name.contains(searchQuery, ignoreCase = true) ||
                        product.description.contains(searchQuery, ignoreCase = true)
            }
        }
    }


    val sortedProducts = remember(searchedProducts, sortOrder) {
        when (sortOrder) {
            SortOrder.NAME_ASC -> searchedProducts.sortedBy { it.name }
            SortOrder.NAME_DESC -> searchedProducts.sortedByDescending { it.name }
            SortOrder.STOCK_LOW -> searchedProducts.filter { it.type == "Adicional" }.sortedBy { it.stock ?: 0 }
            SortOrder.STOCK_HIGH -> searchedProducts.filter { it.type == "Adicional" }.sortedByDescending { it.stock ?: 0 }
            SortOrder.PRICE_LOW -> searchedProducts.sortedBy { it.price }
            SortOrder.PRICE_HIGH -> searchedProducts.sortedByDescending { it.price }
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
        topBar = {
            ModernInventoryHeader(
                navController = navController,
                showSearchBar = showSearchBar,
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                onToggleSearch = { showSearchBar = !showSearchBar },
                onClearSearch = {
                    searchQuery = ""
                    showSearchBar = false
                }
            )
        },
        bottomBar = {
            AppNavigationBar(navController = navController)
        },
        floatingActionButton = {
            ModernFloatingActionButton(
                onClick = {
                    navController.navigate(Screen.RegisterProduct.route)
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
            InventoryStatsSection(
                products = uiState.products,
                modifier = Modifier.fillMaxWidth()
            )

            ModernFiltersSection(
                selectedFilter = uiState.selectedFilter,
                onFilterSelected = { filter ->
                    productViewModel.onEvent(InventoryUiEvent.FilterChanged(filter))
                },
                sortOrder = sortOrder,
                onSortOrderChange = { sortOrder = it },
                modifier = Modifier.fillMaxWidth()
            )

            if (uiState.noProductsMessage != null) {
                EmptyInventorySection(
                    message = uiState.noProductsMessage!!,
                    onAddProductClick = {
                        navController.navigate(Screen.RegisterProduct.route)
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                )
            } else if (sortedProducts.isEmpty() && searchQuery.isNotBlank()) {
                EmptySearchSection(
                    query = searchQuery,
                    onClearSearch = { searchQuery = "" },
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                )
            } else {
                ModernProductsList(
                    products = sortedProducts,
                    onDelete = { product ->
                        productViewModel.onEvent(InventoryUiEvent.DeleteProduct(product.id))
                    },
                    onEdit = { product ->
                        navController.navigate("edit_product/${product.id}")
                    },
                    onAddStock = { product ->
                        navController.navigate("update_stock/${product.id}")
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
private fun ModernInventoryHeader(
    navController: NavController,
    showSearchBar: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onToggleSearch: () -> Unit,
    onClearSearch: () -> Unit,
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
                        text = "Inventario",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Neutral800
                    )
                    Text(
                        text = "Gestión de productos",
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
                text = "Buscar productos...",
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
private fun InventoryStatsSection(
    products: List<Product>,
    modifier: Modifier = Modifier
) {
    val totalProducts = products.size
    val additionalProducts = products.filter { it.type == "Adicional" }
    val lowStockProducts = additionalProducts.filter { (it.stock ?: 0) < it.stockmin }
    val outOfStockProducts = additionalProducts.filter { (it.stock ?: 0) == 0 }
    val totalValue = products.sumOf { it.price * (it.stock ?: 0) }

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
                            imageVector = Icons.Default.Analytics,
                            contentDescription = null,
                            tint = Primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "Resumen del Inventario",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Neutral800
                    )
                    Text(
                        text = "Estado actual de productos",
                        style = MaterialTheme.typography.bodySmall,
                        color = Neutral600
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    title = "Total",
                    value = totalProducts.toString(),
                    subtitle = "productos",
                    icon = Icons.Default.Inventory,
                    iconColor = Primary,
                    modifier = Modifier.weight(1f)
                )

                StatCard(
                    title = "Stock bajo",
                    value = lowStockProducts.size.toString(),
                    subtitle = "productos",
                    icon = Icons.Default.Warning,
                    iconColor = Warning,
                    modifier = Modifier.weight(1f)
                )

                StatCard(
                    title = "Agotados",
                    value = outOfStockProducts.size.toString(),
                    subtitle = "productos",
                    icon = Icons.Default.Error,
                    iconColor = Error,
                    modifier = Modifier.weight(1f)
                )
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
        modifier = modifier.height(80.dp),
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
                    modifier = Modifier.size(16.dp)
                )
            }

            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Neutral800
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
    sortOrder: SortOrder,
    onSortOrderChange: (SortOrder) -> Unit,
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
                    text = "Categorías",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Neutral700
                )

            }

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(listOf("Todo", "Adicional", "Alimento")) { filter ->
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
                    SortOrderSelector(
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
        "Adicional" -> Accent
        "Alimento" -> Secondary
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
                        "Todo" -> Icons.Default.Apps
                        "Adicional" -> Icons.Default.Extension
                        "Alimento" -> Icons.Default.Restaurant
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
private fun SortOrderSelector(
    sortOrder: SortOrder,
    onSortOrderChange: (SortOrder) -> Unit,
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
            SortOrder.values().forEach { order ->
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
private fun ModernProductsList(
    products: List<Product>,
    onDelete: (Product) -> Unit,
    onEdit: (Product) -> Unit,
    onAddStock: (Product) -> Unit,
    modifier: Modifier = Modifier
) {
    var productToDelete by remember { mutableStateOf<Product?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(products, key = { it.id }) { product ->
            ModernProductCard(
                product = product,
                onEdit = { onEdit(product) },
                onDelete = {
                    productToDelete = product
                    showDeleteDialog = true
                },
                onAddStock = { onAddStock(product) },
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Spacer(modifier = Modifier.height(80.dp))
        }
    }

    if (showDeleteDialog && productToDelete != null) {
        ModernDeleteConfirmDialog(
            productName = productToDelete!!.name,
            onConfirm = {
                onDelete(productToDelete!!)
                productToDelete = null
                showDeleteDialog = false
            },
            onDismiss = {
                showDeleteDialog = false
                productToDelete = null
            }
        )
    }
}

@Composable
private fun ModernProductCard(
    product: Product,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAddStock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val stockStatus = when {
        product.type == "Alimento" -> StockStatus.NO_STOCK_TRACKING
        (product.stock ?: 0) == 0 -> StockStatus.OUT_OF_STOCK
        (product.stock ?: 0) < product.stockmin -> StockStatus.LOW_STOCK
        else -> StockStatus.GOOD_STOCK
    }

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
                        color = when (product.type) {
                            "Adicional" -> Accent.copy(alpha = 0.08f)
                            else -> Secondary.copy(alpha = 0.08f)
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
                                text = product.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Neutral800,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (product.description.isNotEmpty()) {
                                Text(
                                    text = product.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Neutral600,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = when (product.type) {
                                "Adicional" -> Accent.copy(alpha = 0.15f)
                                else -> Secondary.copy(alpha = 0.15f)
                            }
                        ) {
                            Text(
                                text = product.type,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = when (product.type) {
                                    "Adicional" -> Accent
                                    else -> Secondary
                                },
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (stockStatus != StockStatus.NO_STOCK_TRACKING) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = when (stockStatus) {
                                StockStatus.OUT_OF_STOCK -> Error.copy(alpha = 0.15f)
                                StockStatus.LOW_STOCK -> Warning.copy(alpha = 0.15f)
                                else -> Secondary.copy(alpha = 0.15f)
                            }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = when (stockStatus) {
                                        StockStatus.OUT_OF_STOCK -> Icons.Default.ErrorOutline
                                        StockStatus.LOW_STOCK -> Icons.Default.Warning
                                        else -> Icons.Default.CheckCircle
                                    },
                                    contentDescription = null,
                                    tint = when (stockStatus) {
                                        StockStatus.OUT_OF_STOCK -> Error
                                        StockStatus.LOW_STOCK -> Warning
                                        else -> Secondary
                                    },
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = when (stockStatus) {
                                        StockStatus.OUT_OF_STOCK -> "Agotado"
                                        StockStatus.LOW_STOCK -> "Bajo"
                                        else -> "OK"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = when (stockStatus) {
                                        StockStatus.OUT_OF_STOCK -> Error
                                        StockStatus.LOW_STOCK -> Warning
                                        else -> Secondary
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Precio:",
                        style = MaterialTheme.typography.labelSmall,
                        color = Neutral600
                    )
                    Text(
                        text = "$${String.format("%.2f", product.price)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Primary
                    )
                }

                if (product.type == "Adicional") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Stock:",
                            style = MaterialTheme.typography.labelSmall,
                            color = Neutral600
                        )
                        Text(
                            text = "${product.stock ?: 0}/${product.stockmin}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = when (stockStatus) {
                                StockStatus.OUT_OF_STOCK -> Error
                                StockStatus.LOW_STOCK -> Warning
                                else -> Secondary
                            }
                        )

                        if (product.stockmin > 0) {
                            val stockProgress = ((product.stock ?: 0).toFloat() / product.stockmin.toFloat()).coerceAtMost(1f)
                            LinearProgressIndicator(
                                progress = { stockProgress },
                                modifier = Modifier
                                    .width(40.dp)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                                color = when (stockStatus) {
                                    StockStatus.OUT_OF_STOCK -> Error
                                    StockStatus.LOW_STOCK -> Warning
                                    else -> Secondary
                                },
                                trackColor = Neutral200
                            )
                        }
                    }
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

                    if (product.type == "Adicional") {
                        Surface(
                            onClick = onAddStock,
                            shape = RoundedCornerShape(8.dp),
                            color = Secondary,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Agregar stock",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StockStatusBadge(
    status: StockStatus,
    modifier: Modifier = Modifier
) {
    val (text, color, icon) = when (status) {
        StockStatus.OUT_OF_STOCK -> Triple("Agotado", Error, Icons.Default.ErrorOutline)
        StockStatus.LOW_STOCK -> Triple("Stock bajo", Warning, Icons.Default.Warning)
        StockStatus.GOOD_STOCK -> Triple("En stock", Secondary, Icons.Default.CheckCircle)
        StockStatus.NO_STOCK_TRACKING -> Triple("", Color.Transparent, Icons.Default.Circle)
    }

    if (status != StockStatus.NO_STOCK_TRACKING) {
        AssistChip(
            onClick = { },
            label = {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
            },
            colors = AssistChipDefaults.assistChipColors(
                containerColor = color.copy(alpha = 0.12f),
                labelColor = color,
                leadingIconContentColor = color
            ),
            border = BorderStroke(1.dp, color.copy(alpha = 0.3f)),
            modifier = modifier
        )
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
        containerColor = Secondary,
        contentColor = SurfaceWhite,
        elevation = FloatingActionButtonDefaults.elevation(
            defaultElevation = 6.dp,
            pressedElevation = 12.dp
        )
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = "Agregar producto",
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
private fun EmptyInventorySection(
    message: String,
    onAddProductClick: () -> Unit,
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
                        imageVector = Icons.Default.Inventory2,
                        contentDescription = null,
                        tint = Neutral400,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Inventario vacío",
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
                onClick = onAddProductClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Secondary,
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
                    text = "Agregar primer producto",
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
                text = "No se encontraron productos que coincidan con \"$query\"",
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
    productName: String,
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
                text = "Eliminar producto",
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
                    text = "¿Estás seguro de que deseas eliminar el producto?",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Neutral700,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = productName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = Neutral800,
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

enum class SortOrder(
    val displayName: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    NAME_ASC("Nombre A-Z", Icons.Default.SortByAlpha),
    NAME_DESC("Nombre Z-A", Icons.Default.SortByAlpha),
    STOCK_LOW("Stock bajo primero", Icons.Default.TrendingDown),
    STOCK_HIGH("Stock alto primero", Icons.Default.TrendingUp),
    PRICE_LOW("Precio menor", Icons.Default.AttachMoney),
    PRICE_HIGH("Precio mayor", Icons.Default.MonetizationOn)
}

enum class StockStatus {
    OUT_OF_STOCK,
    LOW_STOCK,
    GOOD_STOCK,
    NO_STOCK_TRACKING
}
