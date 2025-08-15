package com.example.saleshub.views.accountsmodule

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.saleshub.model.Client
import com.example.saleshub.viewmodel.ClientViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import com.example.saleshub.ui.theme.*



@Composable
fun EditClientScreen(
    navController: NavController,
    AccountsViewModel: ClientViewModel,
    modifier: Modifier = Modifier,
    isFromSwipe: Boolean = false,
    clientId: String? = null
) {
    val clientList by AccountsViewModel.clientListState.collectAsState()
    var selectedClient by remember { mutableStateOf<Client?>(null) }

    var clientFormState by remember { mutableStateOf(ClientFormState()) }
    var showValidationErrors by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var isActive by remember { mutableStateOf(true) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    LaunchedEffect(clientId, clientList) {
        if (clientId != null) {
            val foundClient = clientList.find { it.id == clientId.toInt() }
            if (foundClient != null) {
                selectedClient = foundClient
                clientFormState = ClientFormState(
                    name = foundClient.name,
                    phoneNumber = foundClient.phone
                )
                isActive = foundClient.balance?.let { it >= 0 } ?: true
            }
        }
    }

    val nameValidation = validateClientName(clientFormState.name)
    val phoneValidation = validatePhoneNumber(clientFormState.phoneNumber)
    val isFormValid = nameValidation.isValid && phoneValidation.isValid
    val hasChanges = selectedClient?.let { client ->
        client.name != clientFormState.name.trim() ||
        client.phone != clientFormState.phoneNumber.trim()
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
                ModernEditClientHeader(
                    title = "Editar Cliente",
                    subtitle = "Actualizar información del cliente",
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

                selectedClient?.let { client ->
                    ClientInfoSection(
                        client = client,
                        isActive = isActive
                    )
                }

                FormSectionDivider()

                ModernEditClientForm(
                    clientName = clientFormState.name,
                    onClientNameChange = { clientFormState = clientFormState.copy(name = it) },
                    phoneNumber = clientFormState.phoneNumber,
                    onPhoneNumberChange = { clientFormState = clientFormState.copy(phoneNumber = it) },
                    nameValidation = nameValidation,
                    phoneValidation = phoneValidation,
                    showValidationErrors = showValidationErrors,
                    isActive = isActive,
                    onActiveChange = { isActive = it }
                )

                Spacer(modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.height(24.dp))

                ActionButtonsSection(
                    isFormValid = isFormValid,
                    hasChanges = hasChanges,
                    isSubmitting = isSubmitting,
                    onCancel = { navController.popBackStack() },
                    onUpdate = {
                        if (isFormValid && hasChanges) {
                            isSubmitting = true
                            coroutineScope.launch {
                                try {
                                    selectedClient?.let { client ->
                                        AccountsViewModel.updateClient(
                                            Client(
                                                id = client.id,
                                                name = clientFormState.name.trim(),
                                                phone = clientFormState.phoneNumber.trim(),
                                                balance = client.balance,
                                                maxAmount = client.maxAmount,
                                                maxTerm = client.maxTerm
                                            )
                                        )
                                    }

                                    delay(1000)

                                    snackbarHostState.showSnackbar(
                                        message = "¡Cliente actualizado exitosamente!",
                                        duration = SnackbarDuration.Short
                                    )

                                    navController.popBackStack()
                                } catch (e: Exception) {
                                    snackbarHostState.showSnackbar(
                                        message = "Error al actualizar cliente",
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
            }
        }
    }
}

@Composable
private fun ModernEditClientHeader(
    title: String,
    subtitle: String,
    navController: NavController,
    showProgress: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = SurfaceWhite,
        shadowElevation = if (showProgress) 2.dp else 4.dp,
        tonalElevation = 2.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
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
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Neutral800
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Neutral600
                    )
                }

                Box(modifier = Modifier.size(48.dp))
            }

            AnimatedVisibility(
                visible = showProgress,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = Primary,
                    trackColor = Neutral200
                )
            }

            HorizontalDivider(color = Neutral200, thickness = 1.dp)
        }
    }
}

@Composable
private fun ClientInfoSection(
    client: Client,
    isActive: Boolean,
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
                    color = Primary.copy(alpha = 0.12f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = Primary,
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
                        text = "Información actual del cliente",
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
                InfoItem(
                    icon = Icons.Default.Phone,
                    label = "Teléfono",
                    value = client.phone,
                    modifier = Modifier.weight(1f)
                )

                InfoItem(
                    icon = Icons.Default.AccountBalance,
                    label = "Saldo actual",
                    value = "$${String.format("%.2f", client.balance ?: 0.0)}",
                    valueColor = if ((client.balance ?: 0.0) > 0) Error else Success,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                InfoItem(
                    icon = Icons.Default.CreditCard,
                    label = "Límite máximo",
                    value = "$${String.format("%.2f", client.maxAmount ?: 0.0)}",
                    modifier = Modifier.weight(1f)
                )

                InfoItem(
                    icon = if ((client.balance ?: 0.0) > 0) Icons.Default.Warning else Icons.Default.CheckCircle,
                    label = "Estado",
                    value = if ((client.balance ?: 0.0) > 0) "Con deuda" else "Sin deuda",
                    valueColor = if ((client.balance ?: 0.0) > 0) Warning else Success,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun InfoItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    valueColor: Color = Neutral800,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Neutral600,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = Neutral600
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = valueColor
        )
    }
}

@Composable
private fun ModernEditClientForm(
    clientName: String,
    onClientNameChange: (String) -> Unit,
    phoneNumber: String,
    onPhoneNumberChange: (String) -> Unit,
    nameValidation: AmountsValidationResult,
    phoneValidation: AmountsValidationResult,
    showValidationErrors: Boolean,
    isActive: Boolean,
    onActiveChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = RoundedCornerShape(10.dp),
                color = Accent.copy(alpha = 0.12f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = Accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column {
                Text(
                    text = "Editar Información",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Neutral800
                )
                Text(
                    text = "Actualiza los datos del cliente",
                    style = MaterialTheme.typography.bodySmall,
                    color = Neutral600
                )
            }
        }

        ModernTextField(
            value = clientName,
            onValueChange = onClientNameChange,
            label = "Nombre del cliente",
            placeholder = "Ej: Juan Pérez",
            leadingIcon = Icons.Default.Person,
            validation = nameValidation,
            showError = showValidationErrors,
            keyboardType = KeyboardType.Text
        )

        ModernTextField(
            value = phoneNumber,
            onValueChange = { value ->
                val filtered = value.filter { it.isDigit() }.take(10)
                onPhoneNumberChange(filtered)
            },
            label = "Número de teléfono",
            placeholder = "1234567890",
            leadingIcon = Icons.Default.Phone,
            validation = phoneValidation,
            showError = showValidationErrors,
            keyboardType = KeyboardType.Number
        )

        ClientStatusSection(
            isActive = isActive,
            onActiveChange = onActiveChange
        )
    }
}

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
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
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
                    Icons.Default.Person -> "Nombre completo del cliente"
                    Icons.Default.Phone -> "10 dígitos sin espacios ni guiones"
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
private fun ClientStatusSection(
    isActive: Boolean,
    onActiveChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = SurfaceWhite
        ),
        elevation = CardDefaults.elevatedCardElevation(
            defaultElevation = 1.dp
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.size(32.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = if (isActive) Success.copy(alpha = 0.12f)
                           else Neutral300.copy(alpha = 0.12f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = if (isActive) Icons.Default.CheckCircle else Icons.Default.Block,
                            contentDescription = null,
                            tint = if (isActive) Success else Neutral400,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Column {
                    Text(
                        text = "Estado del cliente",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Neutral800
                    )
                    Text(
                        text = if (isActive) "Cliente activo" else "Cliente inactivo",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isActive) Success else Neutral600
                    )
                }
            }

            Switch(
                checked = isActive,
                onCheckedChange = onActiveChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Success,
                    checkedTrackColor = Success.copy(alpha = 0.5f),
                    uncheckedThumbColor = Neutral400,
                    uncheckedTrackColor = Neutral300
                )
            )
        }
    }
}

@Composable
private fun FormSectionDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        HorizontalDivider(
            modifier = Modifier.fillMaxWidth(),
            thickness = 1.dp,
            color = Neutral200
        )
    }
}

@Composable
private fun ActionButtonsSection(
    isFormValid: Boolean,
    hasChanges: Boolean,
    isSubmitting: Boolean,
    onCancel: () -> Unit,
    onUpdate: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                .height(54.dp)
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
            onClick = onUpdate,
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
                .height(54.dp)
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
                        imageVector = Icons.Default.Save,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Text(
                    text = if (isSubmitting) "Guardando..." else "Guardar Cambios",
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

data class ClientFormState(
    val name: String = "",
    val phoneNumber: String = ""
)

data class ValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null
)

private fun validateClientName(name: String): AmountsValidationResult {
    return when {
        name.isBlank() -> AmountsValidationResult(false, "El nombre es obligatorio")
        name.length < 2 -> AmountsValidationResult(false, "El nombre debe tener al menos 2 caracteres")
        name.length > 50 -> AmountsValidationResult(false, "El nombre no puede exceder 50 caracteres")
        !name.matches(Regex("^[a-zA-ZáéíóúÁÉÍÓÚñÑ\\s]+$")) ->
            AmountsValidationResult(false, "El nombre solo puede contener letras y espacios")
        else -> AmountsValidationResult(true)
    }
}

private fun validatePhoneNumber(phone: String): AmountsValidationResult {
    return when {
        phone.isBlank() -> AmountsValidationResult(false, "El teléfono es obligatorio")
        phone.length != 10 -> AmountsValidationResult(false, "El teléfono debe tener exactamente 10 dígitos")
        !phone.matches(Regex("^[0-9]+$")) -> AmountsValidationResult(false, "El teléfono solo puede contener números")
        else -> AmountsValidationResult(true)
    }
}
