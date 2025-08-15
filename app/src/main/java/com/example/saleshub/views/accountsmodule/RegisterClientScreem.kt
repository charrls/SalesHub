package com.example.saleshub.views.accountsmodule

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.saleshub.viewmodel.ClientViewModel
import kotlinx.coroutines.launch
import com.example.saleshub.ui.theme.*


@Composable
fun RegisterClientScreen(
    navController: NavController,
    accountViewModel: ClientViewModel,
    modifier: Modifier = Modifier
) {
    val globalMaxAmount by accountViewModel.globalMaxAmount.collectAsState()
    val globalMaxTerm by accountViewModel.globalMaxTerm.collectAsState()

    var clientName by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }
    var balance by remember { mutableStateOf("0.0") }
    var creditMax by remember { mutableStateOf(globalMaxAmount?.toString() ?: "0.0") }
    var termMax by remember { mutableStateOf(globalMaxTerm?.toString() ?: "0") }

    var showValidationErrors by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(globalMaxAmount, globalMaxTerm) {
        creditMax = globalMaxAmount?.toString() ?: "0.0"
        termMax = globalMaxTerm?.toString() ?: "0"
    }

    val nameValidation = validateClientName(clientName)
    val phoneValidation = validatePhoneNumber(phoneNumber)
    val isFormValid = nameValidation.isValid && phoneValidation.isValid

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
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
                ModernRegisterClientHeader(
                    title = "Registrar Cliente",
                    subtitle = "Agregar nuevo cliente al sistema",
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
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 20.dp),
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                ClientRegistrationInfoCard()

                FormSectionDivider()

                ModernClientForm(
                    clientName = clientName,
                    onClientNameChange = { clientName = it },
                    phoneNumber = phoneNumber,
                    onPhoneNumberChange = { phoneNumber = it },
                    nameValidation = nameValidation,
                    phoneValidation = phoneValidation,
                    showValidationErrors = showValidationErrors
                )

                Spacer(modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.height(24.dp))

                ActionButtonsSection(
                    isFormValid = isFormValid,
                    isSubmitting = isSubmitting,
                    onCancel = { navController.popBackStack() },
                    onSubmit = {
                        if (isFormValid) {
                            isSubmitting = true
                            coroutineScope.launch {
                                try {
                                    accountViewModel.registerClient(
                                        name = clientName.trim(),
                                        num = phoneNumber.trim(),
                                        balance = balance.toDoubleOrNull() ?: 0.0
                                    )

                                    snackbarHostState.showSnackbar(
                                        message = "¡Cliente registrado exitosamente!",
                                        duration = SnackbarDuration.Short
                                    )

                                    navController.popBackStack()
                                } catch (e: Exception) {
                                    snackbarHostState.showSnackbar(
                                        message = "Error al registrar cliente",
                                        duration = SnackbarDuration.Short
                                    )
                                } finally {
                                    isSubmitting = false
                                }
                            }
                        } else {
                            showValidationErrors = true
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(
                                    message = "Por favor corrige los errores del formulario",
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
private fun ModernRegisterClientHeader(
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
                    brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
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
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "Información",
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
private fun ClientRegistrationInfoCard(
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = Secondary.copy(alpha = 0.12f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = Secondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column {
                    Text(
                        text = "Información Importante",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Neutral800
                    )
                    Text(
                        text = "Datos necesarios para el registro",
                        style = MaterialTheme.typography.bodySmall,
                        color = Neutral600
                    )
                }
            }

            HorizontalDivider(
                color = Neutral200,
                thickness = 1.dp
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InfoItem(
                    icon = Icons.Default.Person,
                    text = "El nombre del cliente debe ser único y descriptivo"
                )
                InfoItem(
                    icon = Icons.Default.Phone,
                    text = "El número de teléfono debe tener exactamente 10 dígitos"
                )
                InfoItem(
                    icon = Icons.Default.AccountBalance,
                    text = "Los límites de crédito se configuran automáticamente"
                )
            }
        }
    }
}

@Composable
private fun InfoItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            modifier = Modifier.size(24.dp),
            shape = RoundedCornerShape(6.dp),
            color = Primary.copy(alpha = 0.08f)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Primary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = Neutral700,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ModernClientForm(
    clientName: String,
    onClientNameChange: (String) -> Unit,
    phoneNumber: String,
    onPhoneNumberChange: (String) -> Unit,
    nameValidation: ClientRegistrationValidationResult,
    phoneValidation: ClientRegistrationValidationResult,
    showValidationErrors: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FormSectionHeader(
            title = "Información del Cliente",
            subtitle = "Completa todos los campos requeridos",
            icon = Icons.Default.Edit,
            iconColor = Primary
        )

        ModernTextField(
            value = clientName,
            onValueChange = onClientNameChange,
            label = "Nombre del cliente",
            placeholder = "Ej: Juan Pérez",
            leadingIcon = Icons.Default.Person,
            validation = nameValidation,
            showError = showValidationErrors,
            keyboardType = KeyboardType.Text,
            maxLength = 50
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
    validation: ClientRegistrationValidationResult,
    showError: Boolean,
    keyboardType: KeyboardType,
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
            leadingIcon = {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (showError && !validation.isValid) Error
                          else Neutral400,
                    modifier = Modifier.size(20.dp)
                )
            },
            suffix = if (maxLength != null) {
                {
                    Text(
                        text = "${value.length}/$maxLength",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (value.length >= maxLength) Error else Neutral400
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
                focusedBorderColor = Primary,
                unfocusedBorderColor = Neutral200,
                errorBorderColor = Error,
                focusedLabelColor = Primary,
                unfocusedLabelColor = Neutral400,
                cursorColor = Primary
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
                    text = validation.errorMessage ?: "",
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

data class ClientRegistrationValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null
)

private fun validateClientName(name: String): ClientRegistrationValidationResult {
    return when {
        name.isBlank() -> ClientRegistrationValidationResult(false, "El nombre es obligatorio")
        name.length < 2 -> ClientRegistrationValidationResult(false, "El nombre debe tener al menos 2 caracteres")
        name.length > 50 -> ClientRegistrationValidationResult(false, "El nombre no puede exceder 50 caracteres")
        !name.matches(Regex("^[a-zA-ZáéíóúÁÉÍÓÚñÑ\\s]+$")) ->
            ClientRegistrationValidationResult(false, "El nombre solo puede contener letras y espacios")
        else -> ClientRegistrationValidationResult(true)
    }
}

private fun validatePhoneNumber(phone: String): ClientRegistrationValidationResult {
    return when {
        phone.isBlank() -> ClientRegistrationValidationResult(false, "El teléfono es obligatorio")
        phone.length != 10 -> ClientRegistrationValidationResult(false, "El teléfono debe tener exactamente 10 dígitos")
        !phone.matches(Regex("^[0-9]+$")) -> ClientRegistrationValidationResult(false, "El teléfono solo puede contener números")
        else -> ClientRegistrationValidationResult(true)
    }
}
