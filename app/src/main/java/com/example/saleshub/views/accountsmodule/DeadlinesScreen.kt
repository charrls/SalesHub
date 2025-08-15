package com.example.saleshub.views.accountsmodule

import androidx.compose.animation.*
import androidx.compose.foundation.*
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.saleshub.viewmodel.ClientViewModel
import kotlinx.coroutines.launch
import com.example.saleshub.ui.theme.*


@Composable
fun DeadlinesScreen(
    navController: NavController,
    clientViewModel: ClientViewModel,
    modifier: Modifier = Modifier
) {
    val globalMaxAmount by clientViewModel.globalMaxAmount.collectAsState()
    val globalMaxTerm by clientViewModel.globalMaxTerm.collectAsState()

    var maxTerm by remember { mutableStateOf("") }
    var maxAmount by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var showValidationErrors by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    LaunchedEffect(globalMaxAmount, globalMaxTerm) {
        globalMaxTerm?.let { maxTerm = it.toString() }
        globalMaxAmount?.let { maxAmount = it.toString() }
    }

    val termValidation = validateTerm(maxTerm)
    val amountValidation = validateAmount(maxAmount)
    val isFormValid = termValidation.isValid && amountValidation.isValid

    val hasChanges = remember(maxTerm, maxAmount, globalMaxTerm, globalMaxAmount) {
        maxTerm != (globalMaxTerm?.toString() ?: "") ||
        maxAmount != (globalMaxAmount?.toString() ?: "")
    }

    if (globalMaxAmount == null || globalMaxTerm == null) {
        ModernLoadingSection()
        return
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
                ModernLimitsHeader(
                    title = "Configurar Límites",
                    subtitle = "Establecer plazos y montos máximos",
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
                    .padding(bottom = 20.dp)
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                LimitsConfigurationInfoCard(
                    currentMaxAmount = globalMaxAmount ?: 0.0,
                    currentMaxTerm = globalMaxTerm ?: 0
                )

                FormSectionDivider()

                ModernLimitsForm(
                    maxTerm = maxTerm,
                    onMaxTermChange = { maxTerm = it },
                    maxAmount = maxAmount,
                    onMaxAmountChange = { maxAmount = it },
                    termValidation = termValidation,
                    amountValidation = amountValidation,
                    showValidationErrors = showValidationErrors
                )

                Spacer(modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.height(24.dp))

                ActionButtonsSection(
                    isFormValid = isFormValid,
                    hasChanges = hasChanges,
                    isSubmitting = isSubmitting,
                    onCancel = { navController.popBackStack() },
                    onSave = {
                        if (isFormValid && hasChanges) {
                            isSubmitting = true
                            coroutineScope.launch {
                                try {
                                    val maxTermValue = maxTerm.toIntOrNull() ?: 0
                                    val maxAmountValue = maxAmount.toDoubleOrNull() ?: 0.0

                                    clientViewModel.updateAllMaxAmountAndTerm(maxAmountValue, maxTermValue)

                                    snackbarHostState.showSnackbar(
                                        message = "¡Configuración actualizada exitosamente!",
                                        duration = SnackbarDuration.Short
                                    )

                                    navController.popBackStack()
                                } catch (e: Exception) {
                                    snackbarHostState.showSnackbar(
                                        message = "Error al actualizar la configuración",
                                        duration = SnackbarDuration.Short
                                    )
                                } finally {
                                    isSubmitting = false
                                }
                            }
                        } else {
                            showValidationErrors = true
                            coroutineScope.launch {
                                val message = when {
                                    !isFormValid -> "Por favor corrige los errores del formulario"
                                    !hasChanges -> "No hay cambios que guardar"
                                    else -> "Error de validación"
                                }
                                snackbarHostState.showSnackbar(
                                    message = message,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModernLimitsHeader(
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
                        contentColor = Primary.copy(alpha = 0.6f)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Configuración",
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
private fun ModernLoadingSection(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Neutral50,
                        SurfaceWhite
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                modifier = Modifier.size(80.dp),
                shape = RoundedCornerShape(20.dp),
                color = Primary.copy(alpha = 0.12f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    CircularProgressIndicator(
                        color = Primary,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Cargando configuración",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = Neutral800
            )

            Text(
                text = "Obteniendo valores actuales...",
                style = MaterialTheme.typography.bodyMedium,
                color = Neutral600
            )
        }
    }
}

@Composable
private fun LimitsConfigurationInfoCard(
    currentMaxAmount: Double,
    currentMaxTerm: Int,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = SurfaceWhite
        ),
        elevation = CardDefaults.elevatedCardElevation(
            defaultElevation = 2.dp
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.size(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = Accent.copy(alpha = 0.12f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = Accent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Column {
                    Text(
                        text = "Configuración Actual",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Neutral800
                    )
                    Text(
                        text = "Límites globales para nuevos clientes",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Neutral600
                    )
                }
            }

            HorizontalDivider(
                color = Neutral200,
                thickness = 1.dp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CurrentValueCard(
                    icon = Icons.Default.AttachMoney,
                    label = "Monto máximo actual",
                    value = "$${String.format("%.2f", currentMaxAmount)}",
                    valueColor = Success,
                    modifier = Modifier.weight(1f)
                )

                CurrentValueCard(
                    icon = Icons.Default.Schedule,
                    label = "Plazo máximo actual",
                    value = "$currentMaxTerm días",
                    valueColor = Primary,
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
                        tint = Neutral600,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Estos límites se aplicarán automáticamente a todos los nuevos clientes que registres",
                        style = MaterialTheme.typography.bodySmall,
                        color = Neutral700
                    )
                }
            }
        }
    }
}

@Composable
private fun CurrentValueCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier.height(70.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = SurfaceWhite
        ),
        elevation = CardDefaults.elevatedCardElevation(
            defaultElevation = 1.dp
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
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Neutral600,
                    maxLines = 2,
                    modifier = Modifier.weight(1f)
                )

                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = valueColor,
                    modifier = Modifier.size(16.dp)
                )
            }

            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = valueColor
            )
        }
    }
}

@Composable
private fun ModernLimitsForm(
    maxTerm: String,
    onMaxTermChange: (String) -> Unit,
    maxAmount: String,
    onMaxAmountChange: (String) -> Unit,
    termValidation: AmountsValidationResult,
    amountValidation: AmountsValidationResult,
    showValidationErrors: Boolean,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        FormSectionHeader(
            title = "Nuevos Límites",
            subtitle = "Configura los límites máximos globales",
            icon = Icons.Default.Edit,
            iconColor = Primary
        )

        ModernTextField(
            value = maxAmount,
            onValueChange = { newValue ->
                val filtered = newValue.filter { it.isDigit() || it == '.' }
                    .let { filtered ->
                        val dotCount = filtered.count { it == '.' }
                        if (dotCount <= 1) filtered else maxAmount
                    }
                onMaxAmountChange(filtered)
            },
            label = "Monto máximo de crédito",
            placeholder = "0.00",
            leadingIcon = Icons.Default.AttachMoney,
            validation = amountValidation,
            showError = showValidationErrors,
            keyboardType = KeyboardType.Decimal,
            keyboardActions = KeyboardActions(
                onNext = { focusManager.moveFocus(FocusDirection.Down) }
            ),
            imeAction = ImeAction.Next,
            prefix = "$"
        )

        ModernTextField(
            value = maxTerm,
            onValueChange = { newValue ->
                val filtered = newValue.filter { it.isDigit() }
                onMaxTermChange(filtered)
            },
            label = "Plazo máximo en días",
            placeholder = "30",
            leadingIcon = Icons.Default.Schedule,
            validation = termValidation,
            showError = showValidationErrors,
            keyboardType = KeyboardType.Number,
            keyboardActions = KeyboardActions(
                onDone = { focusManager.clearFocus() }
            ),
            imeAction = ImeAction.Done,
            suffix = "días"
        )

        LimitsExplanationSection()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModernTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector,
    validation: AmountsValidationResult,
    showError: Boolean,
    keyboardType: KeyboardType,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    imeAction: ImeAction = ImeAction.Default,
    prefix: String = "",
    suffix: String = "",
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = {
                Text(
                    text = placeholder,
                    color = Neutral400
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (showError && !validation.isValid) Error
                          else Neutral600
                )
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
            suffix = if (suffix.isNotEmpty()) {
                {
                    Text(
                        text = suffix,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Neutral600
                    )
                }
            } else null,
            trailingIcon = if (validation.isValid && value.isNotEmpty()) {
                {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Válido",
                        tint = Success
                    )
                }
            } else null,
            isError = showError && !validation.isValid,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = if (showError && !validation.isValid) Error
                                   else Primary,
                unfocusedBorderColor = if (showError && !validation.isValid) Error
                                      else Neutral300,
                focusedLabelColor = if (showError && !validation.isValid) Error
                                   else Primary,
                unfocusedLabelColor = Neutral600,
                focusedTextColor = Neutral800,
                unfocusedTextColor = Neutral800,
                errorBorderColor = Error,
                errorLabelColor = Error,
                errorLeadingIconColor = Error
            ),
            shape = RoundedCornerShape(12.dp),
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                imeAction = imeAction
            ),
            keyboardActions = keyboardActions,
            modifier = Modifier.fillMaxWidth()
        )

        AnimatedVisibility(
            visible = showError && !validation.isValid,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(start = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Error,
                    contentDescription = null,
                    tint = Error,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = validation.errorMessage ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = Error
                )
            }
        }

        if (!showError || validation.isValid) {
            Text(
                text = when (leadingIcon) {
                    Icons.Default.AttachMoney -> "Monto máximo que un cliente puede deber"
                    Icons.Default.Schedule -> "Tiempo máximo para pagar la deuda"
                    else -> ""
                },
                style = MaterialTheme.typography.bodySmall,
                color = Neutral400,
                modifier = Modifier.padding(start = 12.dp)
            )
        }
    }
}

@Composable
private fun LimitsExplanationSection(
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = Neutral100
        ),
        elevation = CardDefaults.elevatedCardElevation(
            defaultElevation = 1.dp
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier.size(24.dp),
                    shape = RoundedCornerShape(6.dp),
                    color = Secondary.copy(alpha = 0.12f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = null,
                            tint = Secondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Text(
                    text = "¿Cómo funcionan estos límites?",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Neutral800
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ExplanationItem(
                    text = "Se aplicarán automáticamente a todos los nuevos clientes"
                )
                ExplanationItem(
                    text = "Los clientes existentes mantendrán sus límites actuales"
                )
                ExplanationItem(
                    text = "Puedes modificar límites individuales desde la pantalla de edición"
                )
            }
        }
    }
}

@Composable
private fun ExplanationItem(
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            modifier = Modifier.size(6.dp),
            shape = RoundedCornerShape(3.dp),
            color = Secondary
        ) {}

        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = Neutral700,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun FormSectionHeader(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
private fun ActionButtonsSection(
    isFormValid: Boolean,
    hasChanges: Boolean,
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
            enabled = !isSubmitting,
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = Neutral700,
                disabledContentColor = Neutral400
            ),
            border = BorderStroke(
                width = 1.5.dp,
                color = if (isSubmitting) Neutral300
                       else Neutral400
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .weight(1f)
                .height(56.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Cancel,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Cancelar",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Button(
            onClick = onSave,
            enabled = isFormValid && hasChanges && !isSubmitting,
            colors = ButtonDefaults.buttonColors(
                containerColor = Primary,
                contentColor = SurfaceWhite,
                disabledContainerColor = Neutral300,
                disabledContentColor = Neutral400
            ),
            shape = RoundedCornerShape(12.dp),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = if (isSubmitting) 0.dp else 4.dp,
                pressedElevation = 8.dp,
                disabledElevation = 0.dp
            ),
            modifier = Modifier
                .weight(2f)
                .height(56.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        color = SurfaceWhite,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Icon(
                        imageVector = if (hasChanges) Icons.Default.Save else Icons.Default.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Text(
                    text = if (isSubmitting) "Guardando..."
                          else if (hasChanges) "Guardar Cambios"
                          else "Sin Cambios",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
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

data class AmountsValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null
)

private fun validateTerm(term: String): AmountsValidationResult {
    return when {
        term.isBlank() -> AmountsValidationResult(false, "El plazo es obligatorio")
        term.toIntOrNull() == null -> AmountsValidationResult(false, "El plazo debe ser un número válido")
        term.toInt() <= 0 -> AmountsValidationResult(false, "El plazo debe ser mayor a 0")
        term.toInt() > 365 -> AmountsValidationResult(false, "El plazo no puede ser mayor a 365 días")
        else -> AmountsValidationResult(true)
    }
}

private fun validateAmount(amount: String): AmountsValidationResult {
    return when {
        amount.isBlank() -> AmountsValidationResult(false, "El monto es obligatorio")
        amount.toDoubleOrNull() == null -> AmountsValidationResult(false, "El monto debe ser un número válido")
        amount.toDouble() <= 0 -> AmountsValidationResult(false, "El monto debe ser mayor a 0")
        amount.toDouble() > 1000000 -> AmountsValidationResult(false, "El monto no puede exceder $1,000,000")
        else -> AmountsValidationResult(true)
    }
}
