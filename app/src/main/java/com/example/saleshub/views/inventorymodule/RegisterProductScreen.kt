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
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.saleshub.viewmodel.ProductViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.text.style.TextOverflow
import com.example.saleshub.ui.theme.*


@Composable
fun RegisterProductScreen(
    navController: NavController,
    productViewModel: ProductViewModel,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var formState by remember {
        mutableStateOf(
            ProductFormState(
                name = "",
                description = "",
                price = "",
                stock = "",
                stockMin = "",
                type = "Alimento"
            )
        )
    }

    var isSubmitting by remember { mutableStateOf(false) }
    var showErrors by remember { mutableStateOf(false) }

    val validationResult = validateProductForm(formState)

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
                ModernInventoryHeader(
                    title = "Registrar Producto",
                    subtitle = "Agregar nuevo producto al inventario",
                    navController = navController,
                    showProgress = isSubmitting
                )
            },
            snackbarHost = {
                ModernSnackbarHost(snackbarHostState)
            },
            containerColor = Color.Transparent
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 20.dp),
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                ProductTypeSelector(
                    selectedType = formState.type,
                    onTypeSelected = { newType ->
                        formState = formState.copy(
                            type = newType,
                            stock = if (newType == "Alimento") "" else formState.stock,
                            stockMin = if (newType == "Alimento") "" else formState.stockMin
                        )
                    }
                )

                FormSectionDivider()

                ProductBasicInfoSection(
                    name = formState.name,
                    description = formState.description,
                    onNameChange = { formState = formState.copy(name = it) },
                    onDescriptionChange = { formState = formState.copy(description = it) },
                    nameError = if (showErrors) validationResult.nameError else null,
                    descriptionError = if (showErrors) validationResult.descriptionError else null
                )

                FormSectionDivider()

                ProductPriceSection(
                    price = formState.price,
                    onPriceChange = { formState = formState.copy(price = it) },
                    priceError = if (showErrors) validationResult.priceError else null
                )

                AnimatedVisibility(
                    visible = formState.type == "Adicional",
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        FormSectionDivider()
                        ProductInventorySection(
                            stock = formState.stock,
                            stockMin = formState.stockMin,
                            onStockChange = { formState = formState.copy(stock = it) },
                            onStockMinChange = { formState = formState.copy(stockMin = it) },
                            stockError = if (showErrors) validationResult.stockError else null,
                            stockMinError = if (showErrors) validationResult.stockMinError else null
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.height(24.dp))

                ActionButtonsSection(
                    isFormValid = validationResult.isValid,
                    isSubmitting = isSubmitting,
                    onCancel = { navController.popBackStack() },
                    onSubmit = {
                        showErrors = true
                        if (validationResult.isValid && !isSubmitting) {
                            isSubmitting = true
                            coroutineScope.launch {
                                try {
                                    productViewModel.updateProductFields(
                                        name = formState.name,
                                        description = formState.description,
                                        price = formState.price.toDoubleOrNull() ?: 0.0,
                                        stock = if (formState.type == "Adicional") formState.stock.toIntOrNull() ?: 0 else 0,
                                        stockmin = if (formState.type == "Adicional") formState.stockMin.toIntOrNull() ?: 0 else 0,
                                        type = formState.type
                                    )
                                    productViewModel.registerProduct()

                                    launch {
                                        snackbarHostState.showSnackbar(
                                            message = "Producto registrado exitosamente",
                                            duration = SnackbarDuration.Indefinite
                                        )
                                    }

                                    delay(1500)
                                    snackbarHostState.currentSnackbarData?.dismiss()

                                    navController.popBackStack()

                                } catch (e: Exception) {
                                    launch {
                                        snackbarHostState.showSnackbar(
                                            message = "Error al registrar el producto",
                                            duration = SnackbarDuration.Short
                                        )
                                    }
                                } finally {
                                    isSubmitting = false
                                }
                            }

                        }
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModernInventoryHeader(
    title: String,
    subtitle: String,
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
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Neutral400,
                        textAlign = TextAlign.Center
                    )
                }

                IconButton(
                    onClick = { },
                    colors = IconButtonDefaults.iconButtonColors(
                        contentColor = PrimaryInv.copy(alpha = 0.6f)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "Información",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (showProgress) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = PrimaryInv,
                    trackColor = PrimaryInv.copy(alpha = 0.2f)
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
private fun ProductTypeSelector(
    selectedType: String,
    onTypeSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        FormSectionHeader(
            title = "Tipo de Producto",
            subtitle = "Selecciona la categoría del producto",
            icon = Icons.Default.Category,
            iconColor = PrimaryInv
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ProductTypeOption(
                type = "Alimento",
                description = "Productos comestibles principales",
                icon = Icons.Default.Restaurant,
                isSelected = selectedType == "Alimento",
                onClick = { onTypeSelected("Alimento") },
                modifier = Modifier.weight(1f)
            )

            ProductTypeOption(
                type = "Adicional",
                description = "Complementos y bebidas",
                icon = Icons.Default.LocalCafe,
                isSelected = selectedType == "Adicional",
                onClick = { onTypeSelected("Adicional") },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ProductTypeOption(
    type: String,
    description: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedElevation by animateFloatAsState(
        targetValue = if (isSelected) 8f else 2f,
        animationSpec = tween(300),
        label = "elevation"
    )

    Card(
        modifier = modifier
            .height(60.dp)
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = Neutral50
        ),
        border = androidx.compose.foundation.BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) PrimaryInv else Neutral200
        ),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(
            defaultElevation = animatedElevation.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(28.dp),
                shape = RoundedCornerShape(8.dp),
                color = if (isSelected) PrimaryInv.copy(alpha = 0.15f) else Neutral200
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isSelected) PrimaryInv else Neutral400,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = type,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) PrimaryInv else Neutral800,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) PrimaryInv.copy(alpha = 0.8f) else Neutral400,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ProductBasicInfoSection(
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
            subtitle = "Detalles básicos del producto",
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
private fun ProductPriceSection(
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
            subtitle = "Establece el precio de venta",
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
private fun ProductInventorySection(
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
            subtitle = "Gestión de stock para productos adicionales",
            icon = Icons.Default.Inventory,
            iconColor = Accent
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ModernTextField(
                value = stock,
                onValueChange = { newValue ->
                    val filtered = newValue.filter { it.isDigit() }
                    onStockChange(filtered)
                },
                label = "Stock inicial",
                placeholder = "0",
                leadingIcon = Icons.Default.Add,
                isError = stockError != null,
                errorMessage = stockError,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Right) }
                ),
                modifier = Modifier.weight(1f)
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
                ),
                modifier = Modifier.weight(1f)
            )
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
                    text = "El stock mínimo activará alertas cuando el inventario esté bajo",
                    style = MaterialTheme.typography.bodySmall,
                    color = Neutral600
                )
            }
        }
    }
}

@Composable
private fun ActionButtonsSection(
    isFormValid: Boolean,
    isSubmitting: Boolean,
    onCancel: () -> Unit,
    onSubmit: () -> Unit,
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
            onClick = onSubmit,
            modifier = Modifier
                .weight(0.6f)
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Secondary,
                contentColor = Color.White,
                disabledContainerColor = Neutral200,
                disabledContentColor = Neutral400
            ),
            shape = RoundedCornerShape(16.dp),
            enabled = !isSubmitting,
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 4.dp,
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
                    text = "Registrando...",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Registrar",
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
                focusedBorderColor = PrimaryInv,
                unfocusedBorderColor = Neutral200,
                errorBorderColor = Error,
                focusedLabelColor = PrimaryInv,
                unfocusedLabelColor = Neutral400,
                cursorColor = PrimaryInv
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

data class ProductFormState(
    val name: String = "",
    val description: String = "",
    val price: String = "",
    val stock: String = "",
    val stockMin: String = "",
    val type: String = "Alimento"
)

data class ProductFormValidation(
    val isValid: Boolean = false,
    val nameError: String? = null,
    val descriptionError: String? = null,
    val priceError: String? = null,
    val stockError: String? = null,
    val stockMinError: String? = null
)

private fun validateProductForm(formState: ProductFormState): ProductFormValidation {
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
            formState.stock.trim().isEmpty() -> "El stock es obligatorio"
            formState.stock.toIntOrNull() == null -> "Stock no válido"
            formState.stock.toIntOrNull()!! < 0 -> "El stock no puede ser negativo"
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

    return ProductFormValidation(
        isValid = isValid,
        nameError = nameError,
        descriptionError = descriptionError,
        priceError = priceError,
        stockError = stockError,
        stockMinError = stockMinError
    )
}
