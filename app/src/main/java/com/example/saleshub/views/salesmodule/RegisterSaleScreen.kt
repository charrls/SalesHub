package com.example.saleshub.views.salesmodule

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.saleshub.model.Product
import com.example.saleshub.viewmodel.*
import com.example.saleshub.views.home.AppNavigationBar
import com.example.saleshub.ui.theme.*



@Composable
fun RegisterSaleScreen(
    navController: NavController,
    salesViewModel: SalesViewModel,
    clientViewModel: ClientViewModel,
    productViewModel: ProductViewModel
) {
    val uiState by salesViewModel.salesUiState.collectAsState()
    val clientList by clientViewModel.clientListState.collectAsState()

    var showConfirmDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        salesViewModel.onSalesEvent(SalesUiEvent.LoadProducts)
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { message ->
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
        }
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
            topBar = {
                SalesHeader(
                    title = "Registrar venta",
                    navController = navController,
                    showInfo = true,
                    onInfoClick = {
                    }
                )
            },
            bottomBar = {
                AppNavigationBar(navController = navController)
            },
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = 120.dp)
                )
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Neutral50,
                                Color.White
                            )
                        )
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ProductCategoriesSection(
                        availableProducts = uiState.availableProducts,
                        onProductSelected = { product ->
                            salesViewModel.onSalesEvent(SalesUiEvent.AddProduct(product))
                        },
                        modifier = Modifier.height(300.dp)
                    )

                    ResponsiveShoppingCartSection(
                        selectedProducts = uiState.selectedProducts,
                        onRemoveProduct = { product ->
                            salesViewModel.onSalesEvent(SalesUiEvent.RemoveProduct(product))
                        },
                        onClearCart = {
                            salesViewModel.onSalesEvent(SalesUiEvent.ClearCart)
                        },
                        totalAmount = uiState.totalAmount,
                        totalItems = uiState.totalItems,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 250.dp)
                    )

                    SalesConfirmButton(
                        totalAmount = uiState.totalAmount,
                        hasProducts = uiState.selectedProducts.isNotEmpty(),
                        isLoading = uiState.isLoading,
                        onClick = { showConfirmDialog = true }
                    )
                }

                if (uiState.isLoading) {
                    LoadingOverlay()
                }
            }
        }

        if (showConfirmDialog) {
            SalesConfirmationDialog(
                clients = clientList,
                onConfirm = { clientId: Int?, isCredit: Boolean ->
                    salesViewModel.onSalesEvent(
                        SalesUiEvent.ConfirmSale(clientId, isCredit)
                    )
                    showConfirmDialog = false
                },
                onDismiss = { showConfirmDialog = false },
                navController = navController
            )
        }
    }
}

@Composable
private fun ProductCategoriesSection(
    availableProducts: List<Product>,
    onProductSelected: (Product) -> Unit,
    modifier: Modifier = Modifier
) {
    val principalProducts = availableProducts.filter { it.type == "Alimento" }
    val additionalProducts = availableProducts.filter { it.type == "Adicional" }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ProductCategoryCard(
            title = "Alimentos",
            subtitle = "Platos principales",
            icon = Icons.Outlined.Restaurant,
            iconColor = Primary,
            products = principalProducts,
            onProductSelected = onProductSelected
        )

        ProductCategoryCard(
            title = "Complementos",
            subtitle = "Bebidas y adicionales",
            icon = Icons.Outlined.LocalCafe,
            iconColor = Secondary,
            products = additionalProducts,
            onProductSelected = onProductSelected
        )
    }
}

@Composable
private fun ProductCategoryCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    products: List<Product>,
    onProductSelected: (Product) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(24.dp)
                )
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Neutral800
                        )
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Neutral400
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (products.isEmpty()) {
                EmptyCategoryMessage(
                    categoryName = title.lowercase(),
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) {
                    items(products, key = { it.id }) { product ->
                        val stockCount = product.stock ?: 0
                        val isAvailable = if (product.type == "Adicional") stockCount > 0 else true

                        CompactProductCard(
                            product = product,
                            isAvailable = isAvailable,
                            stockCount = stockCount,
                            onClick = { onProductSelected(product) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactProductCard(
    product: Product,
    isAvailable: Boolean = true,
    stockCount: Int = 0,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .width(90.dp)
            .height(60.dp)
            .shadow(3.dp, RoundedCornerShape(10.dp))
            .clickable(enabled = isAvailable) { onClick() },
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isAvailable) Color.White else Neutral100
        ),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = if (isAvailable) Neutral200 else Neutral300
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = product.name,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = if (isAvailable) Neutral800 else Neutral400
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (isAvailable) {
                    Text(
                        text = "$${String.format("%.2f", product.price)}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Primary
                        )
                    )

                    if (product.type == "Adicional" && stockCount > 0) {
                        Text(
                            text = "Stock: $stockCount",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Neutral400
                            )
                        )
                    }
                } else {
                    Text(
                        text = "Agotado",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = Error
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun ResponsiveShoppingCartSection(
    selectedProducts: Map<Product, Int>,
    onRemoveProduct: (Product) -> Unit,
    onClearCart: () -> Unit,
    totalAmount: Double,
    totalItems: Int,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Neutral50),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ShoppingCart,
                        contentDescription = null,
                        tint = Secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Carrito de compras",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Neutral800
                        )
                    )
                    if (totalItems > 0) {
                        Badge(
                            containerColor = Secondary
                        ) {
                            Text(
                                text = totalItems.toString(),
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                if (selectedProducts.isNotEmpty()) {
                    TextButton(
                        onClick = onClearCart,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = Error
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Clear,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Limpiar",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (selectedProducts.isEmpty()) {
                EmptyCartMessage(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(selectedProducts.entries.toList(), key = { it.key.id }) { entry ->
                        ResponsiveCartItem(
                            product = entry.key,
                            quantity = entry.value,
                            onRemove = { onRemoveProduct(entry.key) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                HorizontalDivider(color = Neutral200)

                Spacer(modifier = Modifier.height(12.dp))

                CartTotalSection(
                    totalAmount = totalAmount,
                    totalItems = totalItems
                )
            }
        }
    }
}

@Composable
private fun EmptyCartMessage(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.ShoppingCartCheckout,
                contentDescription = null,
                tint = Neutral300,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Carrito vacío",
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Medium,
                    color = Neutral400
                )
            )
            Text(
                text = "Agrega productos para comenzar",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = Neutral400
                ),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ResponsiveCartItem(
    product: Product,
    quantity: Int,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = androidx.compose.foundation.BorderStroke(1.dp, Neutral200),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = Neutral800
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$quantity × $${String.format("%.2f", product.price)}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = Neutral600
                    )
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "$${String.format("%.2f", product.price * quantity)}",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = Primary
                    )
                )

                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.RemoveCircleOutline,
                        contentDescription = "Eliminar producto",
                        tint = Error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CartTotalSection(
    totalAmount: Double,
    totalItems: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "Total:",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = Neutral800
                )
            )
            Text(
                text = "$totalItems ${if (totalItems == 1) "producto" else "productos"}",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = Neutral600
                )
            )
        }

        Text(
            text = "$${String.format("%.2f", totalAmount)}",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                color = Primary
            )
        )
    }
}

@Composable
private fun SalesConfirmButton(
    totalAmount: Double,
    hasProducts: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val buttonText = if (hasProducts) {
        "Confirmar venta - $${String.format("%.2f", totalAmount)}"
    } else {
        "Agregar productos al carrito"
    }

    Button(
        onClick = onClick,
        enabled = hasProducts && !isLoading,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (hasProducts) Success else Neutral300,
            disabledContainerColor = Neutral200
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = if (hasProducts) 4.dp else 0.dp,
            pressedElevation = 2.dp
        )
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = Color.White,
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp
            )
        } else {
            Icon(
                imageVector = if (hasProducts) Icons.Outlined.Payment else Icons.Outlined.AddShoppingCart,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = buttonText,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            )
        }
    }
}

@Composable
private fun LoadingOverlay(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.padding(32.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(
                    color = Primary,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Procesando venta...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Neutral600
                )
            }
        }
    }
}

@Composable
private fun EmptyCategoryMessage(
    categoryName: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Outlined.Inventory2,
                contentDescription = null,
                tint = Neutral300,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "No hay $categoryName disponibles",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = Neutral400
                ),
                textAlign = TextAlign.Center
            )
        }
    }
}
