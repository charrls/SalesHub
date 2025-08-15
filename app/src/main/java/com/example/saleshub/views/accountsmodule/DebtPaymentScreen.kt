package com.example.saleshub.views.accountsmodule

import androidx.compose.animation.*
import androidx.compose.animation.core.*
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
import androidx.compose.ui.draw.clip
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
import com.example.saleshub.viewmodel.ClientViewModel
import com.example.saleshub.model.Client
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.saleshub.ui.theme.*



@Composable
fun DebtPaymentScreen(
    navController: NavController,
    clientViewModel: ClientViewModel,
    clientId: String? = null
) {
    val clientIdInt = clientId?.toIntOrNull()
    val clientList by clientViewModel.clientListState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val client = clientIdInt?.let { id ->
        clientList.find { it.id == id }
    }

    var paymentAmount by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var showErrors by remember { mutableStateOf(false) }
    var showConfirmDialog by remember { mutableStateOf(false) }

    val validationResult = validatePaymentInput(paymentAmount, client?.balance ?: 0.0)
    val newBalance = remember(paymentAmount, client) {
        val currentBalance = client?.balance ?: 0.0
        val payment = paymentAmount.toDoubleOrNull() ?: 0.0
        (currentBalance - payment).coerceAtLeast(0.0)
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
                ModernPaymentHeader(
                    title = "Pago de Deuda",
                    subtitle = "Registrar pago del cliente",
                    clientName = client?.name ?: "",
                    navController = navController,
                    showProgress = isSubmitting
                )
            },
            snackbarHost = {
                ModernSnackbarHost(snackbarHostState)
            },
            containerColor = Color.Transparent
        ) { paddingValues ->
            if (client == null) {
                ClientNotFoundSection(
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

                    ClientDebtInfoCard(
                        client = client,
                        newBalance = newBalance,
                        modifier = Modifier.fillMaxWidth()
                    )

                    FormSectionDivider()

                    QuickPaymentValuesSection(
                        maxDebt = client.balance ?: 0.0,
                        onValueSelected = { value ->
                            paymentAmount = String.format("%.2f", value)
                        },
                        currentValue = paymentAmount.toDoubleOrNull() ?: 0.0
                    )

                    FormSectionDivider()

                    ManualPaymentInputSection(
                        paymentAmount = paymentAmount,
                        maxAmount = client.balance ?: 0.0,
                        onPaymentChange = {
                            paymentAmount = it
                            showErrors = false
                        },
                        onIncrement = {
                            val current = paymentAmount.toDoubleOrNull() ?: 0.0
                            val newValue = (current + 10.0).coerceAtMost(client.balance ?: 0.0)
                            paymentAmount = String.format("%.2f", newValue)
                        },
                        onDecrement = {
                            val current = paymentAmount.toDoubleOrNull() ?: 0.0
                            if (current > 10.0) {
                                paymentAmount = String.format("%.2f", current - 10.0)
                            }
                        },
                        paymentError = if (showErrors) validationResult.error else null
                    )

                    Spacer(modifier = Modifier.weight(1f))
                    Spacer(modifier = Modifier.height(24.dp))

                    PaymentActionButtonsSection(
                        hasValidInput = validationResult.isValid && paymentAmount.isNotBlank(),
                        isSubmitting = isSubmitting,
                        onCancel = { navController.popBackStack() },
                        onProcess = {
                            showErrors = true
                            if (validationResult.isValid && paymentAmount.isNotBlank() && !isSubmitting) {
                                showConfirmDialog = true
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    if (showConfirmDialog && client != null) {
        ModernPaymentConfirmDialog(
            title = "Confirmar Pago",
            message = "¿Deseas registrar el pago de $${String.format("%.2f", paymentAmount.toDoubleOrNull() ?: 0.0)} para ${client.name}?",
            currentDebt = client.balance ?: 0.0,
            paymentAmount = paymentAmount.toDoubleOrNull() ?: 0.0,
            newBalance = newBalance,
            confirmText = "Procesar Pago",
            dismissText = "Cancelar",
            onConfirm = {
                isSubmitting = true
                coroutineScope.launch {
                    try {
                        val payment = paymentAmount.toDoubleOrNull() ?: 0.0
                        clientViewModel.processPayment(client.id, payment)

                        snackbarHostState.showSnackbar(
                            message = "✓ Pago procesado exitosamente",
                            duration = SnackbarDuration.Short
                        )

                        delay(500)
                        navController.popBackStack()
                    } catch (e: Exception) {
                        snackbarHostState.showSnackbar(
                            message = "Error al procesar el pago",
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
private fun ModernPaymentHeader(
    title: String,
    subtitle: String,
    clientName: String,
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
                        text = if (clientName.isNotEmpty()) "Cliente: $clientName" else subtitle,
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
                        contentColor = Secondary.copy(alpha = 0.6f)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Payment,
                        contentDescription = "Pago",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (showProgress) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = Secondary,
                    trackColor = Secondary.copy(alpha = 0.2f)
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
private fun ClientDebtInfoCard(
    client: Client,
    newBalance: Double,
    modifier: Modifier = Modifier
) {
    val currentDebt = client.balance ?: 0.0
    val hasDebt = currentDebt > 0.0
    val isOverLimit = hasDebt && currentDebt > (client.maxAmount ?: 0.0)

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
                    modifier = Modifier.size(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = when {
                        isOverLimit -> Error.copy(alpha = 0.12f)
                        hasDebt -> Accent.copy(alpha = 0.12f)
                        else -> Success.copy(alpha = 0.12f)
                    }
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = when {
                                isOverLimit -> Icons.Default.Warning
                                hasDebt -> Icons.Default.AccountBalance
                                else -> Icons.Default.CheckCircle
                            },
                            contentDescription = null,
                            tint = when {
                                isOverLimit -> Error
                                hasDebt -> Accent
                                else -> Success
                            },
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Column {
                    Text(
                        text = client.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Neutral800
                    )
                    Text(
                        text = when {
                            isOverLimit -> "Límite de crédito excedido"
                            hasDebt -> "Cliente con deuda pendiente"
                            else -> "Cliente sin deuda"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = when {
                            isOverLimit -> Error
                            hasDebt -> Accent
                            else -> Success
                        }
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
                        label = "Teléfono",
                        value = client.phone,
                        icon = Icons.Default.Phone
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    InfoItem(
                        label = "Límite de crédito",
                        value = "$${String.format("%.2f", client.maxAmount ?: 0.0)}",
                        icon = Icons.Default.CreditCard
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DebtDisplayCard(
                        title = "Deuda Actual",
                        value = currentDebt,
                        color = when {
                            currentDebt == 0.0 -> Success
                            isOverLimit -> Error
                            else -> Accent
                        }
                    )

                    if (newBalance != currentDebt && newBalance >= 0.0) {
                        Icon(
                            imageVector = Icons.Default.ArrowDownward,
                            contentDescription = "Cambio",
                            tint = Neutral400,
                            modifier = Modifier.size(20.dp)
                        )

                        DebtDisplayCard(
                            title = "Saldo Resultante",
                            value = newBalance,
                            color = when {
                                newBalance == 0.0 -> Success
                                newBalance > (client.maxAmount ?: 0.0) -> Error
                                else -> Accent
                            },
                            isPreview = true
                        )
                    }
                }
            }

            if ((client.maxAmount ?: 0.0) > 0) {
                Spacer(modifier = Modifier.height(16.dp))

                val currentProgress = (currentDebt / (client.maxAmount ?: 1.0)).coerceAtMost(1.0)
                val newProgress = (newBalance / (client.maxAmount ?: 1.0)).coerceAtMost(1.0)

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Uso del límite de crédito:",
                            style = MaterialTheme.typography.labelMedium,
                            color = Neutral600
                        )
                        Text(
                            text = "${(currentProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                currentProgress > 1.0 -> Error
                                currentProgress > 0.8 -> Accent
                                else -> Success
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    LinearProgressIndicator(
                        progress = { currentProgress.toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = when {
                            currentProgress > 1.0 -> Error
                            currentProgress > 0.8 -> Accent
                            else -> Success
                        },
                        trackColor = Neutral200
                    )
                }
            }
        }
    }
}

@Composable
private fun DebtDisplayCard(
    title: String,
    value: Double,
    color: Color,
    isPreview: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = if (isPreview) 0.15f else 0.1f),
        border = if (isPreview) BorderStroke(2.dp, color.copy(alpha = 0.3f)) else null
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
                text = "$${String.format("%.2f", value)}",
                style = if (isPreview) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}

@Composable
private fun QuickPaymentValuesSection(
    maxDebt: Double,
    onValueSelected: (Double) -> Unit,
    currentValue: Double,
    modifier: Modifier = Modifier
) {
    if (maxDebt <= 0.0) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        FormSectionHeader(
            title = "Pagos Rápidos",
            subtitle = "Selecciona un monto predefinido",
            icon = Icons.Default.TouchApp,
            iconColor = Primary
        )

        val quickValues = listOf(
            maxDebt * 0.25,
            maxDebt * 0.5,
            maxDebt * 0.75,
            maxDebt
        ).filter { it > 0.0 }

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickValues.take(2).forEach { value ->
                    QuickPaymentButton(
                        value = value,
                        percentage = ((value / maxDebt) * 100).toInt(),
                        isSelected = Math.abs(currentValue - value) < 0.01,
                        onClick = { onValueSelected(value) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (quickValues.size > 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickValues.drop(2).forEach { value ->
                        QuickPaymentButton(
                            value = value,
                            percentage = ((value / maxDebt) * 100).toInt(),
                            isSelected = Math.abs(currentValue - value) < 0.01,
                            onClick = { onValueSelected(value) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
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
                    text = "Toca cualquier porcentaje para aplicar ese monto como pago",
                    style = MaterialTheme.typography.bodySmall,
                    color = Neutral600
                )
            }
        }
    }
}

@Composable
private fun QuickPaymentButton(
    value: Double,
    percentage: Int,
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
            .height(72.dp)
            .clickable { onClick() },
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (isSelected) Primary.copy(alpha = 0.05f) else SurfaceWhite
        ),
        elevation = CardDefaults.elevatedCardElevation(
            defaultElevation = animatedElevation.dp
        ),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "$${String.format("%.0f", value)}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) Primary else Neutral800
            )
            Text(
                text = "$percentage% de la deuda",
                style = MaterialTheme.typography.labelSmall,
                color = if (isSelected) Primary.copy(alpha = 0.8f) else Neutral600
            )
        }
    }
}

@Composable
private fun ManualPaymentInputSection(
    paymentAmount: String,
    maxAmount: Double,
    onPaymentChange: (String) -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    paymentError: String?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        FormSectionHeader(
            title = "Monto Personalizado",
            subtitle = "Ingresa manualmente el monto del pago",
            icon = Icons.Default.Edit,
            iconColor = Secondary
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
                border = BorderStroke(1.dp, Neutral300),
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
                value = paymentAmount,
                onValueChange = { newValue ->
                    val filtered = newValue.filter { it.isDigit() || it == '.' }
                        .let { filtered ->
                            val dotCount = filtered.count { it == '.' }
                            if (dotCount <= 1) filtered else paymentAmount
                        }
                    onPaymentChange(filtered)
                },
                label = "Monto del pago",
                placeholder = "0.00",
                leadingIcon = Icons.Default.AttachMoney,
                isError = paymentError != null,
                errorMessage = paymentError,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                prefix = "$",
                modifier = Modifier.weight(1f)
            )

            Surface(
                onClick = onIncrement,
                shape = RoundedCornerShape(12.dp),
                color = Secondary.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, Secondary.copy(alpha = 0.3f)),
                modifier = Modifier.size(56.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Incrementar",
                        tint = Secondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = Accent.copy(alpha = 0.1f)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = Accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Monto máximo permitido: $${String.format("%.2f", maxAmount)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Neutral700,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun PaymentActionButtonsSection(
    hasValidInput: Boolean,
    isSubmitting: Boolean,
    onCancel: () -> Unit,
    onProcess: () -> Unit,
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
            border = BorderStroke(1.dp, Neutral300),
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
            onClick = onProcess,
            modifier = Modifier
                .weight(0.6f)
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (hasValidInput) Secondary else Neutral300,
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
                    text = "Procesando...",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Icon(
                    imageVector = if (hasValidInput) Icons.Default.Payment else Icons.Default.Error,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (hasValidInput) "Procesar Pago" else "Ingresa monto",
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
            isError = isError,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Secondary,
                unfocusedBorderColor = Neutral200,
                errorBorderColor = Error,
                focusedLabelColor = Secondary,
                unfocusedLabelColor = Neutral400,
                cursorColor = Secondary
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
                containerColor = Success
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
private fun ModernPaymentConfirmDialog(
    title: String,
    message: String,
    currentDebt: Double,
    paymentAmount: Double,
    newBalance: Double,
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
                color = Secondary.copy(alpha = 0.12f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.Payment,
                        contentDescription = null,
                        tint = Secondary,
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
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Neutral700,
                    textAlign = TextAlign.Center
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Neutral50,
                    border = BorderStroke(1.dp, Neutral200)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Deuda actual:",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Neutral600
                            )
                            Text(
                                text = "$${String.format("%.2f", currentDebt)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = Accent
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Pago:",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Neutral600
                            )
                            Text(
                                text = "-$${String.format("%.2f", paymentAmount)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = Secondary
                            )
                        }

                        HorizontalDivider(color = Neutral300, thickness = 1.dp)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Nueva deuda:",
                                style = MaterialTheme.typography.titleSmall,
                                color = Neutral800,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$${String.format("%.2f", newBalance)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (newBalance == 0.0) Success else Accent
                            )
                        }
                    }
                }

                Text(
                    text = "El pago se procesará inmediatamente.",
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
                    containerColor = Secondary,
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
                border = BorderStroke(1.dp, Neutral300),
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
private fun ClientNotFoundSection(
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
                        imageVector = Icons.Default.PersonOff,
                        contentDescription = null,
                        tint = Error,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Cliente no encontrado",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Neutral800,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "No se pudo cargar la información del cliente",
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
                    text = "Volver a clientes",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

data class PaymentValidation(
    val isValid: Boolean = false,
    val error: String? = null
)

private fun validatePaymentInput(paymentInput: String, maxDebt: Double): PaymentValidation {
    val error = when {
        paymentInput.isBlank() -> "Ingresa el monto del pago"
        paymentInput.toDoubleOrNull() == null -> "Monto no válido"
        paymentInput.toDoubleOrNull()!! <= 0 -> "El monto debe ser mayor a 0"
        paymentInput.toDoubleOrNull()!! > maxDebt -> "El pago no puede ser mayor a la deuda ($${String.format("%.2f", maxDebt)})"
        else -> null
    }

    return PaymentValidation(
        isValid = error == null,
        error = error
    )
}
