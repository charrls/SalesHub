package com.example.saleshub.views.inventorymodule

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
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
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.saleshub.model.Product
import com.example.saleshub.viewmodel.ProductViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.saleshub.ui.theme.*



@Composable
fun EditProductScreen(
    navController: NavController,
    productViewModel: ProductViewModel,
    modifier: Modifier = Modifier,
    productId: String? = null
) {
    val productList by productViewModel.productListState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val selectedProduct = remember(productList, productId) {
        if (productId != null) {
            productList.find { it.id == productId.toInt() }
        } else {
            productList.firstOrNull()
        }
    }

    var formState by remember(selectedProduct) {
        mutableStateOf(
            selectedProduct?.let {
                EditProductFormState(
                    name = it.name,
                    description = it.description,
                    price = it.price.toString(),
                    stock = it.stock?.toString() ?: "",
                    stockMin = it.stockmin.toString(),
                    type = it.type
                )
            } ?: EditProductFormState()
        )
    }

    var isSubmitting by remember { mutableStateOf(false) }
    var showErrors by remember { mutableStateOf(false) }
    var showConfirmDialog by remember { mutableStateOf(false) }

    val validationResult = validateEditProductForm(formState)
    val hasChanges = selectedProduct?.let {
        isFormChanged(formState, it)
    } ?: false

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
                ModernEditHeader(
                    title = "Editar Producto",
                    subtitle = "Modificar información del producto",
                    productName = selectedProduct?.name ?: "",
                    navController = navController,
                    showProgress = isSubmitting
                )
            },
            snackbarHost = {
                ModernSnackbarHost(snackbarHostState)
            },
            containerColor = Color.Transparent
        ) { paddingValues ->
            if (selectedProduct == null) {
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

                    CurrentProductInfoCard(
                        product = selectedProduct,
                        modifier = Modifier.fillMaxWidth()
                    )

                    FormSectionDivider()

                    EditProductBasicInfoSection(
                        name = formState.name,
                        description = formState.description,
                        onNameChange = { formState = formState.copy(name = it) },
                        onDescriptionChange = { formState = formState.copy(description = it) },
                        nameError = if (showErrors) validationResult.nameError else null,
                        descriptionError = if (showErrors) validationResult.descriptionError else null
                    )

                    FormSectionDivider()

                    EditProductPriceSection(
                        price = formState.price,
                        onPriceChange = { formState = formState.copy(price = it) },
                        priceError = if (showErrors) validationResult.priceError else null
                    )

                    if (selectedProduct.type == "Adicional") {
                        FormSectionDivider()
                        EditProductInventorySection(
                            stock = formState.stock,
                            stockMin = formState.stockMin,
                            onStockChange = { formState = formState.copy(stock = it) },
                            onStockMinChange = { formState = formState.copy(stockMin = it) },
                            stockError = if (showErrors) validationResult.stockError else null,
                            stockMinError = if (showErrors) validationResult.stockMinError else null
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))
                    Spacer(modifier = Modifier.height(24.dp))

                    EditActionButtonsSection(
                        hasChanges = hasChanges,
                        isFormValid = validationResult.isValid,
                        isSubmitting = isSubmitting,
                        onCancel = { navController.popBackStack() },
                        onSave = {
                            showErrors = true
                            if (validationResult.isValid && hasChanges && !isSubmitting) {
                                showConfirmDialog = true
                            } else if (!hasChanges) {
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(
                                        message = "No hay cambios para guardar",
                                        duration = SnackbarDuration.Short
                                    )
                                }
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    if (showConfirmDialog && selectedProduct != null) {
        ModernConfirmDialog(
            title = "Guardar cambios",
            message = "¿Deseas guardar los cambios realizados en \"${formState.name}\"?",
            confirmText = "Guardar",
            dismissText = "Cancelar",
            onConfirm = {
                isSubmitting = true
                coroutineScope.launch {
                    try {
                        val updatedProduct = selectedProduct.copy(
                            name = formState.name,
                            description = formState.description,
                            price = formState.price.toDoubleOrNull() ?: selectedProduct.price,
                            stock = if (selectedProduct.type == "Adicional")
                                formState.stock.toIntOrNull() ?: selectedProduct.stock
                            else selectedProduct.stock,
                            stockmin = if (selectedProduct.type == "Adicional")
                                formState.stockMin.toIntOrNull() ?: selectedProduct.stockmin
                            else selectedProduct.stockmin
                        )

                        productViewModel.updateProduct(updatedProduct)

                        snackbarHostState.showSnackbar(
                            message = "✓ Producto actualizado exitosamente",
                            duration = SnackbarDuration.Short
                        )

                        delay(500)
                        navController.popBackStack()
                    } catch (e: Exception) {
                        snackbarHostState.showSnackbar(
                            message = "Error al actualizar el producto",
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
private fun ModernEditHeader(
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
                        text = if (productName.isNotEmpty()) "Editando: $productName" else subtitle,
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
                        contentColor = Primary.copy(alpha = 0.6f)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Editar",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (showProgress) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = Primary,
                    trackColor = Primary.copy(alpha = 0.2f)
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
private fun CurrentProductInfoCard(
    product: Product,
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
                    color = Primary.copy(alpha = 0.12f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Inventory,
                            contentDescription = null,
                            tint = Primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "Producto Actual",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Neutral800
                    )
                    Text(
                        text = "Información que se va a modificar",
                        style = MaterialTheme.typography.bodySmall,
                        color = Neutral600
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    InfoItem(
                        label = "Nombre",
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
                        label = "Precio",
                        value = "$${String.format("%.2f", product.price)}",
                        icon = Icons.Default.AttachMoney
                    )
                }

                if (product.type == "Adicional") {
                    Column(
                        horizontalAlignment = Alignment.End
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = when {
                                (product.stock ?: 0) == 0 -> Error.copy(alpha = 0.1f)
                                (product.stock ?: 0) < product.stockmin -> Accent.copy(alpha = 0.1f)
                                else -> Secondary.copy(alpha = 0.1f)
                            }
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Stock Actual",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Neutral600
                                )
                                Text(
                                    text = "${product.stock ?: 0}",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        (product.stock ?: 0) == 0 -> Error
                                        (product.stock ?: 0) < product.stockmin -> Accent
                                        else -> Secondary
                                    }
                                )
                                Text(
                                    text = "Mín: ${product.stockmin}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Neutral600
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
private fun EditProductBasicInfoSection(
    name: String,
    description: String,
    onNameChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    nameError: String?,
    descriptionError: String?,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FormSectionHeader(
            title = "Información General",
            subtitle = "Editar detalles básicos del producto",
            icon = Icons.Default.Edit,
            iconColor = Primary
        )

        ModernTextField(
            value = name,
            onValueChange = onNameChange,
            label = "Nombre del producto",
            placeholder = "Ej: Hamburguesa clásica",
            leadingIcon = Icons.Default.DriveFileRenameOutline,
            isError = nameError != null,
            errorMessage = nameError,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(
                onNext = { focusManager.moveFocus(FocusDirection.Down) }
            ),
            maxLength = 25
        )

        ModernTextField(
            value = description,
            onValueChange = onDescriptionChange,
            label = "Descripción (opcional)",
            placeholder = "Descripción breve del producto",
            leadingIcon = Icons.Default.Description,
            isError = descriptionError != null,
            errorMessage = descriptionError,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(
                onNext = { focusManager.moveFocus(FocusDirection.Down) }
            ),
            maxLength = 40
        )
    }
}

@Composable
private fun EditProductPriceSection(
    price: String,
    onPriceChange: (String) -> Unit,
    priceError: String?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FormSectionHeader(
            title = "Precio del Producto",
            subtitle = "Modificar el precio de venta",
            icon = Icons.Default.AttachMoney,
            iconColor = Secondary
        )

        ModernTextField(
            value = price,
            onValueChange = { newValue ->
                val filtered = newValue.filter { it.isDigit() || it == '.' }
                    .let { filtered ->
                        val dotCount = filtered.count { it == '.' }
                        if (dotCount <= 1) filtered else price
                    }
                onPriceChange(filtered)
            },
            label = "Precio de venta",
            placeholder = "0.00",
            leadingIcon = Icons.Default.Paid,
            isError = priceError != null,
            errorMessage = priceError,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Done
            ),
            prefix = "$"
        )
    }
}

@Composable
private fun EditProductInventorySection(
    stock: String,
    stockMin: String,
    onStockChange: (String) -> Unit,
    onStockMinChange: (String) -> Unit,
    stockError: String?,
    stockMinError: String?,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FormSectionHeader(
            title = "Control de Inventario",
            subtitle = "Ajustar configuración de stock",
            icon = Icons.Default.Inventory,
            iconColor = Accent
        )

        ModernTextField(
            value = stockMin,
            onValueChange = { newValue ->
                val filtered = newValue.filter { it.isDigit() }
                onStockMinChange(filtered)
            },
            label = "Stock mínimo",
            placeholder = "0",
            leadingIcon = Icons.Default.Warning,
            isError = stockMinError != null,
            errorMessage = stockMinError,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            )
        )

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
                    text = "El stock actual se modifica desde la opción \"Agregar Stock\" en la lista de productos",
                    style = MaterialTheme.typography.bodySmall,
                    color = Neutral600
                )
            }
        }
    }
}

@Composable
private fun EditActionButtonsSection(
    hasChanges: Boolean,
    isFormValid: Boolean,
    isSubmitting: Boolean,
    onCancel: () -> Unit,
    onSave: () -> Unit,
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
            onClick = onSave,
            modifier = Modifier
                .weight(0.6f)
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (hasChanges && isFormValid) Primary else Neutral300,
                contentColor = Color.White,
                disabledContainerColor = Neutral200,
                disabledContentColor = Neutral400
            ),
            shape = RoundedCornerShape(16.dp),
            enabled = !isSubmitting && isFormValid,
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = if (hasChanges) 4.dp else 0.dp,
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
                    text = "Guardando...",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Icon(
                    imageVector = if (hasChanges) Icons.Default.Save else Icons.Default.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (hasChanges) "Guardar cambios" else "Sin cambios",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModernTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String = "",
    leadingIcon: ImageVector? = null,
    prefix: String = "",
    isError: Boolean = false,
    errorMessage: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    maxLength: Int? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = { newValue ->
                if (maxLength == null || newValue.length <= maxLength) {
                    onValueChange(newValue)
                }
            },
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
            prefix = if (prefix.isNotEmpty()) {
                {
                    Text(
                        text = prefix,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Neutral600,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else null,
            suffix = if (maxLength != null) {
                {
                    Text(
                        text = "${value.length}/$maxLength",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (value.length >= maxLength) Error else Neutral400
                    )
                }
            } else null,
            isError = isError,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Primary,
                unfocusedBorderColor = Neutral200,
                errorBorderColor = Error,
                focusedLabelColor = Primary,
                unfocusedLabelColor = Neutral400,
                cursorColor = Primary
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
                color = Primary.copy(alpha = 0.12f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.Save,
                        contentDescription = null,
                        tint = Primary,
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
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Neutral700,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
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
                    containerColor = Primary,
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

data class EditProductFormState(
    val name: String = "",
    val description: String = "",
    val price: String = "",
    val stock: String = "",
    val stockMin: String = "",
    val type: String = ""
)

data class EditProductFormValidation(
    val isValid: Boolean = false,
    val nameError: String? = null,
    val descriptionError: String? = null,
    val priceError: String? = null,
    val stockError: String? = null,
    val stockMinError: String? = null
)

private fun validateEditProductForm(formState: EditProductFormState): EditProductFormValidation {
    val nameError = when {
        formState.name.trim().isEmpty() -> "El nombre es obligatorio"
        formState.name.trim().length > 25 -> "Máximo 25 caracteres"
        else -> null
    }

    val descriptionError = when {
        formState.description.length > 40 -> "Máximo 40 caracteres"
        else -> null
    }

    val priceError = when {
        formState.price.trim().isEmpty() -> "El precio es obligatorio"
        formState.price.toDoubleOrNull() == null -> "Precio no válido"
        formState.price.toDoubleOrNull()!! <= 0 -> "El precio debe ser mayor a 0"
        else -> null
    }

    val stockError = if (formState.type == "Adicional") {
        when {
            formState.stock.isNotEmpty() && formState.stock.toIntOrNull() == null -> "Stock no válido"
            formState.stock.isNotEmpty() && formState.stock.toIntOrNull()!! < 0 -> "El stock no puede ser negativo"
            else -> null
        }
    } else null

    val stockMinError = if (formState.type == "Adicional") {
        when {
            formState.stockMin.trim().isEmpty() -> "El stock mínimo es obligatorio"
            formState.stockMin.toIntOrNull() == null -> "Stock mínimo no válido"
            formState.stockMin.toIntOrNull()!! < 0 -> "El stock mínimo no puede ser negativo"
            else -> null
        }
    } else null

    val isValid = nameError == null && descriptionError == null &&
                 priceError == null && stockError == null && stockMinError == null

    return EditProductFormValidation(
        isValid = isValid,
        nameError = nameError,
        descriptionError = descriptionError,
        priceError = priceError,
        stockError = stockError,
        stockMinError = stockMinError
    )
}

private fun isFormChanged(formState: EditProductFormState, product: Product): Boolean {
    return product.name != formState.name ||
           product.description != formState.description ||
           product.price.toString() != formState.price ||
           (product.type == "Adicional" && (
               (product.stock?.toString() ?: "") != formState.stock ||
               product.stockmin.toString() != formState.stockMin
           ))
}
