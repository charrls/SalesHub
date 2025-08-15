package com.example.saleshub.views.inventorymodule

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.saleshub.model.Product
import com.example.saleshub.viewmodel.ProductViewModel
import com.example.saleshub.viewmodel.InventoryUiEvent
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.saleshub.ui.theme.*


@Composable
fun UpdateStockScreen(
    navController: NavController,
    productViewModel: ProductViewModel,
    productId: Int
) {
    val productList by productViewModel.productListState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val productToUpdate = remember(productList) {
        productList.find { it.id == productId }
    }

    var stockToAdd by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var showErrors by remember { mutableStateOf(false) }
    var showConfirmDialog by remember { mutableStateOf(false) }

    val validationResult = validateStockInput(stockToAdd)
    val newTotalStock = remember(stockToAdd, productToUpdate) {
        val currentStock = productToUpdate?.stock ?: 0
        val addStock = stockToAdd.toIntOrNull() ?: 0
        currentStock + addStock
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Neutral50,
                        SurfaceWhite.copy(alpha = 0.9f),
                        SurfaceWhite
                    )
                )
            )
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
            topBar = {
                ModernStockHeader(
                    title = "Actualizar Stock",
                    subtitle = "Agregar inventario al producto",
                    productName = productToUpdate?.name ?: "",
                    navController = navController,
                    showProgress = isSubmitting
                )
            },
            snackbarHost = {
                ModernSnackbarHost(snackbarHostState)
            },
            containerColor = Color.Transparent
        ) { paddingValues ->
            if (productToUpdate == null) {
                ProductNotFoundSection(
                    onNavigateBack = { navController.popBackStack() },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .verticalScroll(scrollState)
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 20.dp),
                ) {
                    Spacer(modifier = Modifier.height(16.dp))

                    CurrentStockInfoCard(
                        product = productToUpdate,
                        newTotal = newTotalStock,
                        modifier = Modifier.fillMaxWidth()
                    )

                    FormSectionDivider()

                    QuickStockValuesSection(
                        onValueSelected = { value ->
                            stockToAdd = value.toString()
                        },
                        currentValue = stockToAdd.toIntOrNull() ?: 0
                    )

                    FormSectionDivider()

                    ManualStockInputSection(
                        stockToAdd = stockToAdd,
                        onStockChange = {
                            stockToAdd = it
                            showErrors = false
                        },
                        onIncrement = {
                            val current = stockToAdd.toIntOrNull() ?: 0
                            stockToAdd = (current + 1).toString()
                        },
                        onDecrement = {
                            val current = stockToAdd.toIntOrNull() ?: 0
                            if (current > 0) {
                                stockToAdd = (current - 1).toString()
                            }
                        },
                        stockError = if (showErrors) validationResult.error else null
                    )

                    Spacer(modifier = Modifier.weight(1f))
                    Spacer(modifier = Modifier.height(24.dp))

                    StockActionButtonsSection(
                        hasValidInput = validationResult.isValid && stockToAdd.isNotBlank(),
                        isSubmitting = isSubmitting,
                        onCancel = { navController.popBackStack() },
                        onUpdate = {
                            showErrors = true
                            if (validationResult.isValid && stockToAdd.isNotBlank() && !isSubmitting) {
                                showConfirmDialog = true
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    if (showConfirmDialog && productToUpdate != null) {
        ModernConfirmDialog(
            title = "Actualizar Stock",
            message = "¿Deseas agregar ${stockToAdd} unidades al stock de \"${productToUpdate.name}\"?",
            currentStock = productToUpdate.stock ?: 0,
            newStock = newTotalStock,
            confirmText = "Actualizar",
            dismissText = "Cancelar",
            onConfirm = {
                isSubmitting = true
                coroutineScope.launch {
                    try {
                        val addStock = stockToAdd.toIntOrNull() ?: 0
                        productViewModel.onEvent(
                            InventoryUiEvent.UpdateStock(productId, newTotalStock)
                        )

                        snackbarHostState.showSnackbar(
                            message = "✓ Stock actualizado exitosamente",
                            duration = SnackbarDuration.Short
                        )

                        delay(500)
                        navController.popBackStack()
                    } catch (e: Exception) {
                        snackbarHostState.showSnackbar(
                            message = "Error al actualizar el stock",
                            duration = SnackbarDuration.Short
                        )
                    } finally {
                        isSubmitting = false
                    }
                }
                showConfirmDialog = false
            },
            onDismiss = { showConfirmDialog = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModernStockHeader(
    title: String,
    subtitle: String,
    productName: String,
    navController: NavController,
    showProgress: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = SurfaceWhite,
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            SurfaceWhite,
                            Neutral50.copy(alpha = 0.3f),
                            SurfaceWhite
                        )
                    )
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { navController.popBackStack() },
                    colors = IconButtonDefaults.iconButtonColors(
                        contentColor = Neutral800
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Volver",
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Neutral800,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (productName.isNotEmpty()) "Stock: $productName" else subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Neutral400,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = { },
                    colors = IconButtonDefaults.iconButtonColors(
                        contentColor = Accent.copy(alpha = 0.6f)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Inventory,
                        contentDescription = "Inventario",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (showProgress) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = Accent,
                    trackColor = Accent.copy(alpha = 0.2f)
                )
            } else {
                HorizontalDivider(
                    modifier = Modifier.fillMaxWidth(),
                    thickness = 1.dp,
                    color = Neutral200.copy(alpha = 0.5f)
                )
            }
        }
    }
}

@Composable
private fun CurrentStockInfoCard(
    product: Product,
    newTotal: Int,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier,
        colors = CardDefaults.elevatedCardColors(
            containerColor = SurfaceWhite
        ),
        elevation = CardDefaults.elevatedCardElevation(
            defaultElevation = 4.dp
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = Accent.copy(alpha = 0.12f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Inventory,
                            contentDescription = null,
                            tint = Accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "Estado Actual del Stock",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Neutral800
                    )
                    Text(
                        text = "Información del producto seleccionado",
                        style = MaterialTheme.typography.bodySmall,
                        color = Neutral600
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    InfoItem(
                        label = "Producto",
                        value = product.name,
                        icon = Icons.Default.DriveFileRenameOutline
                    )

                    if (product.description.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        InfoItem(
                            label = "Descripción",
                            value = product.description,
                            icon = Icons.Default.Description
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    InfoItem(
                        label = "Stock mínimo",
                        value = "${product.stockmin} unidades",
                        icon = Icons.Default.Warning
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StockDisplayCard(
                        title = "Stock Actual",
                        value = product.stock ?: 0,
                        color = when {
                            (product.stock ?: 0) == 0 -> Error
                            (product.stock ?: 0) < product.stockmin -> Accent
                            else -> Secondary
                        }
                    )

                    if (newTotal != (product.stock ?: 0)) {
                        Icon(
                            imageVector = Icons.Default.ArrowDownward,
                            contentDescription = "Cambio",
                            tint = Neutral400,
                            modifier = Modifier.size(20.dp)
                        )

                        StockDisplayCard(
                            title = "Stock Resultante",
                            value = newTotal,
                            color = when {
                                newTotal == 0 -> Error
                                newTotal < product.stockmin -> Accent
                                else -> Secondary
                            },
                            isPreview = true
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StockDisplayCard(
    title: String,
    value: Int,
    color: Color,
    isPreview: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = if (isPreview) 0.15f else 0.1f),
        border = if (isPreview) androidx.compose.foundation.BorderStroke(2.dp, color.copy(alpha = 0.3f)) else null
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = Neutral600,
                textAlign = TextAlign.Center
            )
            Text(
                text = "$value",
                style = if (isPreview) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = "unidades",
                style = MaterialTheme.typography.bodySmall,
                color = Neutral600
            )
        }
    }
}

@Composable
private fun QuickStockValuesSection(
    onValueSelected: (Int) -> Unit,
    currentValue: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        FormSectionHeader(
            title = "Valores Rápidos",
            subtitle = "Selecciona una cantidad predefinida",
            icon = Icons.Default.TouchApp,
            iconColor = PrimaryInv
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val quickValues = listOf(5, 10, 20, 50)

            quickValues.forEach { value ->
                QuickValueButton(
                    value = value,
                    isSelected = currentValue == value,
                    onClick = { onValueSelected(value) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = Neutral100
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = Neutral400,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Toca cualquier valor para agregar esa cantidad al stock actual",
                    style = MaterialTheme.typography.bodySmall,
                    color = Neutral600
                )
            }
        }
    }
}

@Composable
private fun QuickValueButton(
    value: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedElevation by animateFloatAsState(
        targetValue = if (isSelected) 8f else 2f,
        animationSpec = tween(300),
        label = "elevation"
    )

    ElevatedCard(
        modifier = modifier
            .height(60.dp)
            .clickable { onClick() },
        colors = CardDefaults.elevatedCardColors(
            containerColor = SurfaceWhite
        ),
        elevation = CardDefaults.elevatedCardElevation(
            defaultElevation = animatedElevation.dp
        ),
        shape = RoundedCornerShape(12.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "+$value",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) PrimaryInv else Neutral800
                )
                Text(
                    text = "unidades",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) PrimaryInv.copy(alpha = 0.8f) else Neutral600
                )
            }
        }
    }
}

@Composable
private fun ManualStockInputSection(
    stockToAdd: String,
    onStockChange: (String) -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    stockError: String?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        FormSectionHeader(
            title = "Cantidad Personalizada",
            subtitle = "Ingresa manualmente la cantidad a agregar",
            icon = Icons.Default.Edit,
            iconColor = Primary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onDecrement,
                shape = RoundedCornerShape(12.dp),
                color = Neutral100,
                border = androidx.compose.foundation.BorderStroke(1.dp, Neutral300),
                modifier = Modifier.size(56.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "Decrementar",
                        tint = Neutral600,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            ModernTextField(
                value = stockToAdd,
                onValueChange = { newValue ->
                    val filtered = newValue.filter { it.isDigit() }
                    onStockChange(filtered)
                },
                label = "Cantidad a agregar",
                placeholder = "0",
                leadingIcon = Icons.Default.Add,
                isError = stockError != null,
                errorMessage = stockError,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                modifier = Modifier.weight(1f)
            )

            Surface(
                onClick = onIncrement,
                shape = RoundedCornerShape(12.dp),
                color = PrimaryInv.copy(alpha = 0.1f),
                border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryInv.copy(alpha = 0.3f)),
                modifier = Modifier.size(56.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Incrementar",
                        tint = PrimaryInv,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StockActionButtonsSection(
    hasValidInput: Boolean,
    isSubmitting: Boolean,
    onCancel: () -> Unit,
    onUpdate: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        OutlinedButton(
            onClick = onCancel,
            modifier = Modifier
                .weight(0.4f)
                .height(56.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = Neutral600
            ),
            border = androidx.compose.foundation.BorderStroke(1.dp, Neutral300),
            shape = RoundedCornerShape(16.dp),
            enabled = !isSubmitting
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Cancelar",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
        }

        Button(
            onClick = onUpdate,
            modifier = Modifier
                .weight(0.6f)
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (hasValidInput) Accent else Neutral300,
                contentColor = Color.White,
                disabledContainerColor = Neutral200,
                disabledContentColor = Neutral400
            ),
            shape = RoundedCornerShape(16.dp),
            enabled = !isSubmitting && hasValidInput,
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = if (hasValidInput) 4.dp else 0.dp,
                pressedElevation = 2.dp
            )
        ) {
            if (isSubmitting) {
                CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Actualizando...",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Icon(
                    imageVector = if (hasValidInput) Icons.Default.Add else Icons.Default.Error,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (hasValidInput) "Actualizar Stock" else "Ingresa cantidad",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModernTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String = "",
    leadingIcon: ImageVector? = null,
    isError: Boolean = false,
    errorMessage: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            placeholder = {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Neutral400
                )
            },
            leadingIcon = leadingIcon?.let { icon ->
                {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isError) Error else Neutral400,
                        modifier = Modifier.size(20.dp)
                    )
                }
            },
            isError = isError,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Accent,
                unfocusedBorderColor = Neutral200,
                errorBorderColor = Error,
                focusedLabelColor = Accent,
                unfocusedLabelColor = Neutral400,
                cursorColor = Accent
            ),
            modifier = Modifier.fillMaxWidth()
        )

        AnimatedVisibility(
            visible = isError && errorMessage != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Error,
                    contentDescription = null,
                    tint = Error,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = errorMessage ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = Error
                )
            }
        }
    }
}

@Composable
private fun InfoItem(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Neutral400,
            modifier = Modifier.size(16.dp)
        )
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Neutral400
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = Neutral800,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FormSectionHeader(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            modifier = Modifier.size(40.dp),
            shape = RoundedCornerShape(12.dp),
            color = iconColor.copy(alpha = 0.1f)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Neutral800
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Neutral400
            )
        }
    }
}

@Composable
private fun FormSectionDivider() {
    Spacer(modifier = Modifier.height(16.dp))
    HorizontalDivider(
        color = Neutral200.copy(alpha = 0.8f),
        thickness = 1.dp
    )
    Spacer(modifier = Modifier.height(16.dp))
}

@Composable
private fun ModernSnackbarHost(
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    SnackbarHost(
        hostState = snackbarHostState,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 120.dp)
    ) { snackbarData ->
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = Secondary
            ),
            shape = RoundedCornerShape(12.dp),
            elevation = CardDefaults.cardElevation(
                defaultElevation = 8.dp
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = snackbarData.visuals.message,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ModernConfirmDialog(
    title: String,
    message: String,
    currentStock: Int,
    newStock: Int,
    confirmText: String,
    dismissText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Surface(
                modifier = Modifier.size(56.dp),
                shape = RoundedCornerShape(16.dp),
                color = Accent.copy(alpha = 0.12f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = Accent,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Neutral800,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Neutral700,
                    textAlign = TextAlign.Center
                )

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Neutral50,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Neutral200)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "$currentStock",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Neutral600
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowForward,
                            contentDescription = "a",
                            tint = Accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "$newStock",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Accent
                        )
                        Text(
                            text = "unidades",
                            style = MaterialTheme.typography.bodySmall,
                            color = Neutral600
                        )
                    }
                }

                Text(
                    text = "Los cambios se aplicarán inmediatamente.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Neutral600,
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Accent,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(0.5f)
            ) {
                Text(
                    text = confirmText,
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
                border = androidx.compose.foundation.BorderStroke(1.dp, Neutral300),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(0.5f)
            ) {
                Text(
                    text = dismissText,
                    fontWeight = FontWeight.Medium
                )
            }
        },
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(20.dp)
    )
}

@Composable
private fun ProductNotFoundSection(
    onNavigateBack: () -> Unit,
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
            Surface(
                modifier = Modifier.size(80.dp),
                shape = RoundedCornerShape(20.dp),
                color = Error.copy(alpha = 0.1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = Error,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Producto no encontrado",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Neutral800,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "No se pudo cargar la información del producto",
                style = MaterialTheme.typography.bodyLarge,
                color = Neutral600,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = onNavigateBack,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Primary,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Volver al inventario",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

data class StockValidation(
    val isValid: Boolean = false,
    val error: String? = null
)

private fun validateStockInput(stockInput: String): StockValidation {
    val error = when {
        stockInput.isBlank() -> "Ingresa la cantidad a agregar"
        stockInput.toIntOrNull() == null -> "Cantidad no válida"
        stockInput.toIntOrNull()!! < 0 -> "La cantidad no puede ser negativa"
        stockInput.toIntOrNull()!! == 0 -> "La cantidad debe ser mayor a 0"
        stockInput.toIntOrNull()!! > 1000 -> "La cantidad no puede ser mayor a 1000"
        else -> null
    }

    return StockValidation(
        isValid = error == null,
        error = error
    )
}
