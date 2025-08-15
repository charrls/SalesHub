package com.example.saleshub.views.salesmodule

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.saleshub.R
import com.example.saleshub.model.CategorySalesData
import com.example.saleshub.model.ClientBehaviorAnalytics
import com.example.saleshub.model.Product
import com.example.saleshub.model.ProductBehaviorAnalytics
import com.example.saleshub.model.ProductRotationData
import com.example.saleshub.model.ProductRotationStatus
import com.example.saleshub.model.ProductSalesData
import com.example.saleshub.model.ClientSalesData
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.draw.clip
import com.example.saleshub.ui.theme.*


@Composable
fun SalesHeader(
    title: String,
    navController: NavController,
    showInfo: Boolean = false,
    onInfoClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 4.dp,
                spotColor = Color.Black.copy(alpha = 0.1f)
            )
            .background(Color.White)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Volver",
                    tint = Color.DarkGray,
                    modifier = Modifier.size(24.dp)
                )
            }

            Text(
                text = title,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.DarkGray,
                letterSpacing = 0.5.sp
            )

            if (showInfo) {
                IconButton(onClick = { onInfoClick?.invoke() }) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Info",
                        tint = Color.DarkGray,
                        modifier = Modifier.size(24.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(48.dp))
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(
                    brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                        colors = listOf(
                            Neutral200.copy(alpha = 0.3f),
                            Neutral200,
                            Neutral200.copy(alpha = 0.3f)
                        )
                    )
                )
        )
    }
}



@Composable
fun SalesFilterButton(
    label: String,
    selectedFilter: String,
    onFilterSelected: (String) -> Unit
) {
    val isSelected = selectedFilter == label

    Button(
        onClick = { onFilterSelected(label) },
        modifier = Modifier
            .border(0.5.dp, Color.LightGray, RoundedCornerShape(10.dp))
            .height(26.dp),
        contentPadding = PaddingValues(0.dp),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isSelected) Color.Gray else colorResource(id = R.color.light_buttons)
        )
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Normal,
            color = if (isSelected) Color.White else Color.DarkGray,
            modifier = Modifier.padding(horizontal = 10.dp)
        )
    }
}

@Composable
fun ProductCard(
    product: Product,
    isAvailable: Boolean = true,
    stockCount: Int = 0,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .padding(4.dp)
            .shadow(2.dp, RoundedCornerShape(12.dp))
            .clickable(enabled = isAvailable) { onClick() },
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isAvailable) {
                colorResource(id = R.color.light_buttons)
            } else {
                colorResource(id = R.color.topProduct)
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = product.name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = Color.DarkGray,
                textAlign = TextAlign.Center,
                fontSize = 14.sp
            )

            if (isAvailable) {
                Text(
                    text = "$${product.price}",
                    color = Color.DarkGray,
                    textAlign = TextAlign.Center,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )

                if (product.type == "Adicional" && stockCount > 0) {
                    Text(
                        text = "Stock: $stockCount",
                        color = Color.Gray,
                        fontSize = 10.sp
                    )
                }
            } else {
                Text(
                    text = "Agotado",
                    color = Color.Red,
                    textAlign = TextAlign.Center,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun CartItem(
    productName: String,
    quantity: Int,
    unitPrice: Double,
    totalPrice: Double,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(18.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Eliminar producto",
                    tint = colorResource(id = R.color.redButton),
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = "${quantity}x $productName",
                fontSize = 14.sp,
                color = Color.Black,
                fontWeight = FontWeight.Bold
            )
        }

        Column(
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = "$${String.format("%.2f", unitPrice)}",
                fontSize = 10.sp,
                color = Color.Gray
            )
            Text(
                text = "$${String.format("%.2f", totalPrice)}",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
        }
    }
}

@Composable
fun SalesActionButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    color: Color = colorResource(id = R.color.greenButton),
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (enabled) color else colorResource(id = R.color.grayButton)
        ),
        modifier = modifier
            .height(55.dp)
            .border(0.dp, Color.Transparent, RoundedCornerShape(10.dp)),
        shape = RoundedCornerShape(10.dp)
    ) {
        Text(
            text = text,
            color = Color.White,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun SaleItem(
    saleId: Int,
    saleDate: String,
    products: Map<String, Int>,
    clientName: String?,
    totalAmount: Double,
    onDelete: () -> Unit,
    onToggleExpanded: () -> Unit,
    isExpanded: Boolean = false,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        border = BorderStroke(0.5.dp, Color.LightGray),
        colors = CardDefaults.cardColors(
            containerColor = colorResource(id = R.color.light_gris)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Venta #$saleId",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = saleDate,
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Eliminar venta",
                            tint = Color.Red,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            val maxVisibleProducts = 2
            val productsToShow = if (isExpanded) {
                products.keys
            } else {
                products.keys.take(maxVisibleProducts)
            }

            productsToShow.forEach { productName ->
                val quantity = products[productName] ?: 0
                Text(
                    text = "${quantity}x $productName",
                    fontSize = 12.sp,
                    color = Color.Black
                )
            }

            if (products.size > maxVisibleProducts) {
                Text(
                    text = if (isExpanded) "Ver menos" else "Ver más",
                    fontSize = 12.sp,
                    color = colorResource(id = R.color.greenButton),
                    modifier = Modifier
                        .clickable { onToggleExpanded() }
                        .padding(top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Cliente: ${clientName ?: "N/A"}",
                    fontSize = 14.sp
                )
                Text(
                    text = "Total: $${String.format("%.2f", totalAmount)}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
fun EmptyProductsMessage(
    productType: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp)
            .background(
                color = colorResource(id = R.color.light_buttons),
                shape = RoundedCornerShape(10.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "No se encontraron $productType registrados",
            color = Color.DarkGray,
            textAlign = TextAlign.Center,
            fontSize = 12.sp,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Composable
fun SalesConfirmationDialog(
    clients: List<com.example.saleshub.model.Client>,
    onConfirm: (Int?, Boolean) -> Unit,
    onDismiss: () -> Unit,
    navController: NavController,
    modifier: Modifier = Modifier
) {
    var isCreditSale by remember { mutableStateOf(false) }
    var selectedClient by remember { mutableStateOf<com.example.saleshub.model.Client?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .clickable { },
            colors = CardDefaults.cardColors(
                containerColor = SurfaceWhite
            ),
            elevation = CardDefaults.cardElevation(
                defaultElevation = 24.dp
            ),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    modifier = Modifier.size(60.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = Secondary.copy(alpha = 0.12f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Secondary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Confirmar Venta",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Neutral800,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Selecciona el tipo de pago para completar la transacción",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Neutral600,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                PaymentOptionsSection(
                    isCreditSale = isCreditSale,
                    onPaymentTypeChanged = { isCreditSale = it }
                )

                androidx.compose.animation.AnimatedVisibility(
                    visible = isCreditSale,
                    enter = androidx.compose.animation.expandVertically(
                        animationSpec = androidx.compose.animation.core.tween(400)
                    ) + androidx.compose.animation.fadeIn(
                        animationSpec = androidx.compose.animation.core.tween(400)
                    ),
                    exit = androidx.compose.animation.shrinkVertically(
                        animationSpec = androidx.compose.animation.core.tween(300)
                    ) + androidx.compose.animation.fadeOut(
                        animationSpec = androidx.compose.animation.core.tween(300)
                    )
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(20.dp))

                        ModernClientSelector(
                            clients = clients,
                            selectedClient = selectedClient,
                            onClientSelected = { selectedClient = it },
                            onRegisterNewClient = {
                                onDismiss()
                                navController.navigate("register_client")
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(0.45f)
                            .height(50.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Neutral700
                        ),
                        border = BorderStroke(1.5.dp, Neutral300)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = null,
                                tint = Neutral700,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Cancelar",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val clientId = if (isCreditSale) selectedClient?.id else null
                            onConfirm(clientId, isCreditSale)
                        },
                        enabled = !isCreditSale || selectedClient != null,
                        modifier = Modifier
                            .weight(0.55f)
                            .height(50.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Secondary,
                            disabledContainerColor = Neutral300,
                            contentColor = Color.White,
                            disabledContentColor = Neutral500
                        ),
                        elevation = ButtonDefaults.buttonElevation(
                            defaultElevation = 6.dp,
                            pressedElevation = 12.dp,
                            disabledElevation = 0.dp
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (!isCreditSale || selectedClient != null)
                                    Icons.Default.Payment
                                else
                                    Icons.Default.Person,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (!isCreditSale || selectedClient != null)
                                    "Confirmar Venta"
                                else
                                    "Seleccionar Cliente",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SalesFilterSection(
    selectedFilter: String,
    onFilterSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp)
            .padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SalesFilterButton("Hoy", selectedFilter, onFilterSelected)
        SalesFilterButton("Semana", selectedFilter, onFilterSelected)
        SalesFilterButton("Quincena", selectedFilter, onFilterSelected)
    }
}

@Composable
fun SalesSummary(
    totalSales: Double,
    salesCount: Int,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 30.dp),
        colors = CardDefaults.cardColors(
            containerColor = colorResource(id = R.color.light_gris)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = "No. de ventas: $salesCount",
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                color = Color.DarkGray
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Total: $${String.format("%.2f", totalSales)}",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.DarkGray
            )
        }
    }
}

@Composable
fun SalesTodaySection(
    totalAmount: Double,
    totalOrders: Int,
    onRegisterSaleClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = SurfaceWhite,
        shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
        shadowElevation = 8.dp

    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(
                            SurfaceWhite,
                            Neutral50.copy(alpha = 0.5f),
                            SurfaceWhite
                        ),
                        startY = 0f,
                        endY = 600f
                    )
                )
                .padding(top = 20.dp, bottom = 24.dp)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                            colors = listOf(
                                Neutral200.copy(alpha = 0.3f),
                                Neutral200,
                                Neutral200.copy(alpha = 0.3f)
                            )
                        )
                    )
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "VENTAS DE HOY",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Primary,
                letterSpacing = 1.2.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "$${String.format("%.2f", totalAmount)}",
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Neutral800
            )

            Text(
                text = "Total de ventas",
                style = MaterialTheme.typography.bodyMedium,
                color = Neutral600,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Primary.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, Primary.copy(alpha = 0.2f))
            ) {
                Text(
                    text = "$totalOrders ${if (totalOrders == 1) "venta completada" else "ventas completadas"}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Primary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = onRegisterSaleClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Secondary,
                    contentColor = Color.White
                ),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 6.dp,
                    pressedElevation = 2.dp
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Registrar venta",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun ResumenGeneralSection(
    dailyTotal: Double,
    monthlyTotal: Double,
    transactionCount: Int,
    averageTicket: Double,
    percentageChange: Double,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Analytics,
                contentDescription = null,
                tint = Primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Resumen General",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Neutral800
            )
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 4.dp)
        ) {
            item {
                KpiCard(
                    title = "Total Diario",
                    value = "$${String.format("%.2f", dailyTotal)}",
                    subtitle = "Ventas de hoy",
                    icon = Icons.Default.Today,
                    iconColor = Secondary,
                    modifier = Modifier.width(160.dp)
                )
            }
            item {
                KpiCard(
                    title = "Total Mensual",
                    value = "$${String.format("%.2f", monthlyTotal)}",
                    subtitle = "Este mes",
                    icon = Icons.Default.CalendarMonth,
                    iconColor = Primary,
                    modifier = Modifier.width(160.dp)
                )
            }
            item {
                KpiCard(
                    title = "Transacciones",
                    value = transactionCount.toString(),
                    subtitle = "Ventas realizadas",
                    icon = Icons.Default.Receipt,
                    iconColor = Color(0xFFF59E0B),
                    modifier = Modifier.width(160.dp)
                )
            }
            item {
                KpiCard(
                    title = "Ticket Promedio",
                    value = "$${String.format("%.2f", averageTicket)}",
                    subtitle = getPercentageChangeText(percentageChange),
                    icon = Icons.Default.AttachMoney,
                    iconColor = if (percentageChange >= 0) Secondary else Color(0xFFEF4444),
                    modifier = Modifier.width(160.dp),
                    showTrend = true,
                    trendValue = percentageChange
                )
            }
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    modifier: Modifier = Modifier,
    showTrend: Boolean = false,
    trendValue: Double = 0.0
) {
    ElevatedCard(
        modifier = modifier.height(140.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = SurfaceWhite
        ),
        elevation = CardDefaults.elevatedCardElevation(
            defaultElevation = 6.dp,
            pressedElevation = 8.dp
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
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
                    fontWeight = FontWeight.Medium,
                    color = Neutral600,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Surface(
                    modifier = Modifier.size(32.dp),
                    shape = RoundedCornerShape(10.dp),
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
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Neutral800,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (showTrend && trendValue != 0.0) {
                    Icon(
                        imageVector = if (trendValue >= 0) Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                        contentDescription = null,
                        tint = if (trendValue >= 0) Secondary else Color(0xFFEF4444),
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (showTrend) {
                        if (trendValue >= 0) Secondary else Color(0xFFEF4444)
                    } else Neutral600,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun getPercentageChangeText(percentage: Double): String {
    return if (percentage >= 0) {
        "+${String.format("%.1f", percentage)}% vs ayer"
    } else {
        "${String.format("%.1f", percentage)}% vs ayer"
    }
}

@Composable
fun ComportamientoProductosSection(
    behaviorAnalytics: ProductBehaviorAnalytics,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Insights,
                contentDescription = null,
                tint = Primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Comportamiento de Productos",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Neutral800
            )
        }

        TopSellingProductsSection(
            topProducts = behaviorAnalytics.topSellingProducts,
            modifier = Modifier.fillMaxWidth()
        )

        CategoryAnalyticsSection(
            categories = behaviorAnalytics.categoryAnalytics,
            modifier = Modifier.fillMaxWidth()
        )

        LowRotationProductsSection(
            lowRotationProducts = behaviorAnalytics.lowRotationProducts,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun TopSellingProductsSection(
    topProducts: List<ProductSalesData>,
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
                    color = Secondary.copy(alpha = 0.12f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.TrendingUp,
                            contentDescription = null,
                            tint = Secondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "Productos Más Vendidos",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Neutral800
                    )
                    Text(
                        text = "Top ${topProducts.size} por ingresos generados",
                        style = MaterialTheme.typography.bodySmall,
                        color = Neutral600
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (topProducts.isEmpty()) {
                EmptyStateMessage(
                    message = "No hay datos de ventas disponibles",
                    icon = Icons.Default.ShoppingCart
                )
            } else {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) {
                    items(topProducts, key = { it.productName }) { product ->
                        TopProductCard(
                            product = product,
                            rank = topProducts.indexOf(product) + 1,
                            modifier = Modifier.width(160.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TopProductCard(
    product: ProductSalesData,
    rank: Int,
    modifier: Modifier = Modifier
) {
    val rankColor = when (rank) {
        1 -> Color(0xFFFFD700)
        2 -> Color(0xFFC0C0C0)
        3 -> Color(0xFFCD7F32)
        else -> Neutral400
    }

    Card(
        modifier = modifier.height(140.dp),
        colors = CardDefaults.cardColors(
            containerColor = Neutral50
        ),
        border = BorderStroke(1.dp, Neutral200),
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
                Surface(
                    modifier = Modifier.size(24.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = rankColor.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, rankColor.copy(alpha = 0.5f))
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Text(
                            text = "#$rank",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = rankColor
                        )
                    }
                }

                Surface(
                    modifier = Modifier.size(32.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = Secondary.copy(alpha = 0.1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = if (product.category == "Alimento") Icons.Default.Restaurant else Icons.Default.LocalCafe,
                            contentDescription = null,
                            tint = Secondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Column {
                Text(
                    text = product.productName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = Neutral800,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "${product.unitsSold} unidades",
                    style = MaterialTheme.typography.bodySmall,
                    color = Neutral600
                )
            }

            Text(
                text = "$${String.format("%.2f", product.revenue)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Secondary
            )
        }
    }
}

@Composable
private fun CategoryAnalyticsSection(
    categories: List<CategorySalesData>,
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
                            imageVector = Icons.Default.PieChart,
                            contentDescription = null,
                            tint = Primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "Categorías Más Rentables",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Neutral800
                    )
                    Text(
                        text = "Análisis por tipo de producto",
                        style = MaterialTheme.typography.bodySmall,
                        color = Neutral600
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (categories.isEmpty()) {
                EmptyStateMessage(
                    message = "No hay datos de categorías disponibles",
                    icon = Icons.Default.Category
                )
            } else {
                val totalRevenue = categories.sumOf { it.totalRevenue }

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { category ->
                        CategoryProgressItem(
                            category = category,
                            totalRevenue = totalRevenue
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryProgressItem(
    category: CategorySalesData,
    totalRevenue: Double,
    modifier: Modifier = Modifier
) {
    val percentage = if (totalRevenue > 0) (category.totalRevenue / totalRevenue) * 100 else 0.0
    val categoryColor = when (category.categoryName) {
        "Alimento" -> Primary
        "Adicional" -> SecondarySls
        else -> Neutral400
    }

    Column(
        modifier = modifier.fillMaxWidth()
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
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(categoryColor, RoundedCornerShape(6.dp))
                )
                Text(
                    text = category.categoryName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = Neutral800
                )
            }

            Column(
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = "$${String.format("%.2f", category.totalRevenue)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = Neutral800
                )
                Text(
                    text = "${String.format("%.1f", percentage)}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = Neutral600
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        LinearProgressIndicator(
            progress = { (percentage / 100).toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = categoryColor,
            trackColor = categoryColor.copy(alpha = 0.2f)
        )

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${category.totalUnits} unidades vendidas",
                style = MaterialTheme.typography.bodySmall,
                color = Neutral600
            )
            Text(
                text = "${category.productCount} productos",
                style = MaterialTheme.typography.bodySmall,
                color = Neutral600
            )
        }
    }
}

@Composable
private fun LowRotationProductsSection(
    lowRotationProducts: List<ProductRotationData>,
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
                    color = Warning.copy(alpha = 0.12f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.TrendingDown,
                            contentDescription = null,
                            tint = Warning,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "Productos de Baja Rotación",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Neutral800
                    )
                    Text(
                        text = "${lowRotationProducts.size} productos requieren atención",
                        style = MaterialTheme.typography.bodySmall,
                        color = Neutral600
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (lowRotationProducts.isEmpty()) {
                EmptyStateMessage(
                    message = "¡Excelente! Todos los productos tienen buena rotación",
                    icon = Icons.Default.CheckCircle,
                    isPositive = true
                )
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    lowRotationProducts.take(5).forEach { product ->
                        LowRotationProductItem(
                            product = product,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (lowRotationProducts.size > 5) {
                        Text(
                            text = "Y ${lowRotationProducts.size - 5} productos más...",
                            style = MaterialTheme.typography.bodySmall,
                            color = Neutral600,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LowRotationProductItem(
    product: ProductRotationData,
    modifier: Modifier = Modifier
) {
    val statusColor = when (product.status) {
        ProductRotationStatus.NO_SALES -> Color(0xFFEF4444)
        ProductRotationStatus.LOW_ROTATION -> Warning
        else -> Neutral400
    }

    val statusText = when (product.status) {
        ProductRotationStatus.NO_SALES -> "Sin ventas"
        ProductRotationStatus.LOW_ROTATION -> "Baja rotación"
        else -> "Normal"
    }

    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = Neutral50
        ),
        border = BorderStroke(1.dp, Neutral200),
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
                    text = product.productName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = Neutral800,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = product.category,
                        style = MaterialTheme.typography.bodySmall,
                        color = Neutral600
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.bodySmall,
                        color = Neutral400
                    )
                    Text(
                        text = "Stock: ${product.currentStock}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Neutral600
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.End
            ) {
                AssistChip(
                    onClick = { },
                    label = {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = statusColor.copy(alpha = 0.1f),
                        labelColor = statusColor
                    ),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.3f))
                )

                if (product.salesCount > 0) {
                    Text(
                        text = "${product.salesCount} ventas",
                        style = MaterialTheme.typography.bodySmall,
                        color = Neutral600,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ClientesSection(
    clientAnalytics: ClientBehaviorAnalytics,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.People,
                contentDescription = null,
                tint = Primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Análisis de Clientes",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Neutral800
            )
        }

        TopSpendersSection(
            topSpenders = clientAnalytics.topSpenders,
            modifier = Modifier.fillMaxWidth()
        )

        MostFrequentClientsSection(
            mostFrequent = clientAnalytics.mostFrequent,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun TopSpendersSection(
    topSpenders: List<ClientSalesData>,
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
                    color = Color(0xFFF59E0B).copy(alpha = 0.12f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.MonetizationOn,
                            contentDescription = null,
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "Clientes con Mayor Gasto",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Neutral800
                    )
                    Text(
                        text = "Top ${topSpenders.size} por monto total",
                        style = MaterialTheme.typography.bodySmall,
                        color = Neutral600
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (topSpenders.isEmpty()) {
                EmptyStateMessage(
                    message = "No hay suficientes datos de clientes.",
                    icon = Icons.Default.PersonSearch
                )
            } else {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(topSpenders) { clientData ->
                        ClientAnalyticsCard(
                            clientData = clientData,
                            highlightMetric = "Total Gastado: $${String.format("%.2f", clientData.totalSpent)}",
                            secondaryMetric = "${clientData.purchaseCount} compras",
                            rank = topSpenders.indexOf(clientData) + 1,
                            modifier = Modifier.width(180.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MostFrequentClientsSection(
    mostFrequent: List<ClientSalesData>,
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
                    color = SecondarySls.copy(alpha = 0.12f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Repeat,
                            contentDescription = null,
                            tint = SecondarySls,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "Clientes Más Frecuentes",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Neutral800
                    )
                    Text(
                        text = "Top ${mostFrequent.size} por número de compras",
                        style = MaterialTheme.typography.bodySmall,
                        color = Neutral600
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (mostFrequent.isEmpty()) {
                EmptyStateMessage(
                    message = "No hay datos de frecuencia de compra.",
                    icon = Icons.Default.PersonSearch
                )
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    mostFrequent.forEach { clientData ->
                        ClientFrequencyItem(
                            clientData = clientData,
                            rank = mostFrequent.indexOf(clientData) + 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClientAnalyticsCard(
    clientData: ClientSalesData,
    highlightMetric: String,
    secondaryMetric: String,
    rank: Int,
    modifier: Modifier = Modifier
) {
    val rankColor = when (rank) {
        1 -> Color(0xFFFFD700)
        2 -> Color(0xFFC0C0C0)
        3 -> Color(0xFFCD7F32)
        else -> Neutral400
    }

    Card(
        modifier = modifier.height(150.dp),
        colors = CardDefaults.cardColors(
            containerColor = Neutral50
        ),
        border = BorderStroke(1.dp, Neutral200),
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
                Surface(
                    modifier = Modifier.size(24.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = rankColor.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, rankColor.copy(alpha = 0.5f))
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Text(
                            text = "#$rank",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = rankColor
                        )
                    }
                }

                Surface(
                    modifier = Modifier.size(32.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = Primary.copy(alpha = 0.1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = Primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Text(
                text = clientData.clientName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = Neutral800,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Column {
                Text(
                    text = highlightMetric,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Primary
                )
                Text(
                    text = secondaryMetric,
                    style = MaterialTheme.typography.bodySmall,
                    color = Neutral600
                )
            }
        }
    }
}

@Composable
private fun ClientFrequencyItem(
    clientData: ClientSalesData,
    rank: Int,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent
        ),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "$rank.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = Neutral600
                )
                Column {
                    Text(
                        text = clientData.clientName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = Neutral800
                    )
                    Text(
                        text = "Ticket prom: $${String.format("%.2f", clientData.averageTicket)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Neutral600
                    )
                }
            }

            AssistChip(
                onClick = { },
                label = {
                    Text(
                        text = "${clientData.purchaseCount} compras",
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.ShoppingCart,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = SecondarySls.copy(alpha = 0.1f),
                    labelColor = SecondarySls,
                    leadingIconContentColor = SecondarySls
                ),
                border = BorderStroke(1.dp, SecondarySls.copy(alpha = 0.3f))
            )
        }
    }
}

@Composable
private fun EmptyStateMessage(
    message: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isPositive: Boolean = false,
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
                imageVector = icon,
                contentDescription = null,
                tint = if (isPositive) Secondary else Neutral300,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isPositive) Secondary else Neutral400,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun AnalisisPorPeriodoSection(
    periodAnalysis: com.example.saleshub.model.PeriodAnalysisData,
    onPeriodChange: (com.example.saleshub.model.TimePeriod) -> Unit,
    onCustomDateRangeSelected: (Pair<Long, Long>) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Timeline,
                contentDescription = null,
                tint = Primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Análisis por Período",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Neutral800
            )
        }

        PeriodSelectorSection(
            selectedPeriod = periodAnalysis.selectedPeriod,
            onPeriodChange = onPeriodChange,
            modifier = Modifier.fillMaxWidth()
        )

        SalesEvolutionChart(
            chartData = periodAnalysis.chartData,
            isLoading = periodAnalysis.isLoading,
            modifier = Modifier.fillMaxWidth()
        )

        PeriodComparisonSection(
            comparison = periodAnalysis.comparison,
            selectedPeriod = periodAnalysis.selectedPeriod,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun PeriodSelectorSection(
    selectedPeriod: com.example.saleshub.model.TimePeriod,
    onPeriodChange: (com.example.saleshub.model.TimePeriod) -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier,
        colors = CardDefaults.elevatedCardColors(
            containerColor = SurfaceWhite
        ),
        elevation = CardDefaults.elevatedCardElevation(
            defaultElevation = 2.dp
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Período de análisis",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Neutral800,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                com.example.saleshub.model.TimePeriod.values()
                    .filter { it != com.example.saleshub.model.TimePeriod.CUSTOM }
                    .forEach { period ->
                        PeriodToggleButton(
                            text = period.displayName,
                            isSelected = selectedPeriod == period,
                            onClick = { onPeriodChange(period) },
                            modifier = Modifier.weight(1f)
                        )
                    }
            }
        }
    }
}

@Composable
private fun PeriodToggleButton(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundColor = if (isSelected) Primary else Neutral100
    val contentColor = if (isSelected) Color.White else Neutral600
    val borderColor = if (isSelected) Primary else Neutral200

    Surface(
        modifier = modifier
            .height(40.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = contentColor
            )
        }
    }
}

@Composable
private fun SalesEvolutionChart(
    chartData: List<com.example.saleshub.model.ChartDataPoint>,
    isLoading: Boolean,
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
                            imageVector = Icons.Default.TrendingUp,
                            contentDescription = null,
                            tint = Primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "Evolución de Ventas",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Neutral800
                    )
                    Text(
                        text = "Tendencia de ingresos por período",
                        style = MaterialTheme.typography.bodySmall,
                        color = Neutral600
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = Primary,
                        modifier = Modifier.size(32.dp)
                    )
                }
            } else if (chartData.isEmpty()) {
                EmptyStateMessage(
                    message = "No hay datos suficientes para mostrar el gráfico",
                    icon = Icons.Default.BarChart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                )
            } else {
                SimpleBarChart(
                    data = chartData,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                )
            }
        }
    }
}

@Composable
private fun SimpleBarChart(
    data: List<com.example.saleshub.model.ChartDataPoint>,
    modifier: Modifier = Modifier
) {
    val maxValue = data.maxOfOrNull { it.value } ?: 1.0
    val minValue = data.minOfOrNull { it.value } ?: 0.0
    val range = maxValue - minValue

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            data.forEach { dataPoint ->
                val normalizedHeight = if (range > 0) {
                    ((dataPoint.value - minValue) / range).coerceIn(0.1, 1.0)
                } else {
                    0.1
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "$${String.format("%.0f", dataPoint.value)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Neutral600,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(normalizedHeight.toFloat())
                            .background(
                                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                                    colors = listOf(
                                        Primary,
                                        Primary.copy(alpha = 0.7f)
                                    )
                                ),
                                shape = RoundedCornerShape(
                                    topStart = 4.dp,
                                    topEnd = 4.dp
                                )
                            )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            data.forEach { dataPoint ->
                Text(
                    text = dataPoint.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Neutral600,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PeriodComparisonSection(
    comparison: com.example.saleshub.model.PeriodComparison,
    selectedPeriod: com.example.saleshub.model.TimePeriod,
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
                    color = SecondarySls.copy(alpha = 0.12f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.CompareArrows,
                            contentDescription = null,
                            tint = SecondarySls,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "Comparativa de Períodos",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Neutral800
                    )
                    Text(
                        text = getComparisonSubtitle(selectedPeriod),
                        style = MaterialTheme.typography.bodySmall,
                        color = Neutral600
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ComparisonCard(
                    title = "Período Actual",
                    amount = comparison.currentPeriodTotal,
                    count = comparison.currentPeriodCount,
                    modifier = Modifier.weight(1f)
                )

                ComparisonCard(
                    title = "Período Anterior",
                    amount = comparison.previousPeriodTotal,
                    count = comparison.previousPeriodCount,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            TrendIndicator(
                percentageChange = comparison.percentageChange,
                absoluteChange = comparison.absoluteChange,
                trend = comparison.trend,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ComparisonCard(
    title: String,
    amount: Double,
    count: Int,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = Neutral50
        ),
        border = BorderStroke(1.dp, Neutral200),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = Neutral600,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "$${String.format("%.2f", amount)}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Neutral800,
                textAlign = TextAlign.Center
            )
            Text(
                text = "$count ${if (count == 1) "venta" else "ventas"}",
                style = MaterialTheme.typography.bodySmall,
                color = Neutral600,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun TrendIndicator(
    percentageChange: Double,
    absoluteChange: Double,
    trend: com.example.saleshub.model.TrendDirection,
    modifier: Modifier = Modifier
) {
    val trendColor = when (trend) {
        com.example.saleshub.model.TrendDirection.UP -> Secondary
        com.example.saleshub.model.TrendDirection.DOWN -> Color(0xFFEF4444)
        com.example.saleshub.model.TrendDirection.NEUTRAL -> Neutral400
    }

    val trendIcon = when (trend) {
        com.example.saleshub.model.TrendDirection.UP -> Icons.Default.TrendingUp
        com.example.saleshub.model.TrendDirection.DOWN -> Icons.Default.TrendingDown
        com.example.saleshub.model.TrendDirection.NEUTRAL -> Icons.Default.TrendingFlat
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = trendColor.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, trendColor.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = trendIcon,
                contentDescription = null,
                tint = trendColor,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "${if (percentageChange >= 0) "+" else ""}${String.format("%.1f", percentageChange)}%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = trendColor
                )
                Text(
                    text = "${if (absoluteChange >= 0) "+" else ""}$${String.format("%.2f", absoluteChange)} vs período anterior",
                    style = MaterialTheme.typography.bodySmall,
                    color = trendColor
                )
            }
        }
    }
}

private fun getComparisonSubtitle(period: com.example.saleshub.model.TimePeriod): String {
    return when (period) {
        com.example.saleshub.model.TimePeriod.DAY -> "Hoy vs ayer"
        com.example.saleshub.model.TimePeriod.WEEK -> "Esta semana vs semana anterior"
        com.example.saleshub.model.TimePeriod.MONTH -> "Este mes vs mes anterior"
        com.example.saleshub.model.TimePeriod.CUSTOM -> "Período personalizado vs anterior"
    }
}

@Composable
private fun PaymentOptionsSection(
    isCreditSale: Boolean,
    onPaymentTypeChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Método de pago",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = Neutral700,
            modifier = Modifier.padding(bottom = 4.dp)
        )

        PaymentOptionCard(
            title = "Pago en efectivo",
            subtitle = "Transacción inmediata",
            icon = Icons.Default.Payments,
            iconColor = Secondary,
            isSelected = !isCreditSale,
            onClick = { onPaymentTypeChanged(false) }
        )

        PaymentOptionCard(
            title = "Venta a crédito",
            subtitle = "Asignar a cliente",
            icon = Icons.Default.CreditCard,
            iconColor = Primary,
            isSelected = isCreditSale,
            onClick = { onPaymentTypeChanged(true) }
        )
    }
}

@Composable
private fun PaymentOptionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundColor = if (isSelected) iconColor.copy(alpha = 0.08f) else Neutral50
    val borderColor = if (isSelected) iconColor else Neutral200
    val contentColor = if (isSelected) iconColor else Neutral600

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = backgroundColor
        ),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = borderColor
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                modifier = Modifier.size(48.dp),
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) iconColor.copy(alpha = 0.15f) else Neutral100
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) Neutral800 else Neutral700
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentColor
                )
            }

            if (isSelected) {
                Surface(
                    modifier = Modifier.size(24.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = iconColor
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModernClientSelector(
    clients: List<com.example.saleshub.model.Client>,
    selectedClient: com.example.saleshub.model.Client?,
    onClientSelected: (com.example.saleshub.model.Client) -> Unit,
    onRegisterNewClient: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Seleccionar cliente",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Neutral700
            )

            TextButton(
                onClick = onRegisterNewClient,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = Primary
                )
            ) {
                Icon(
                    imageVector = Icons.Default.PersonAdd,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Nuevo cliente",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (clients.isEmpty()) {
            EmptyClientMessage(
                onRegisterClick = onRegisterNewClient,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 200.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(clients, key = { it.id }) { client ->
                    ClientSelectorItem(
                        client = client,
                        isSelected = selectedClient?.id == client.id,
                        onClick = { onClientSelected(client) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ClientSelectorItem(
    client: com.example.saleshub.model.Client,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundColor = if (isSelected) Primary.copy(alpha = 0.08f) else Color.Transparent
    val borderColor = if (isSelected) Primary else Neutral200
    val hasDebt = (client.balance ?: 0.0) > 0

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = backgroundColor
        ),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = borderColor
        ),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) Primary.copy(alpha = 0.15f) else Neutral100
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = if (isSelected) Primary else Neutral600,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column {
                    Text(
                        text = client.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) Neutral800 else Neutral700
                    )
                    Text(
                        text = client.phone,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isSelected) Primary else Neutral600
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (hasDebt) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFF59E0B).copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.3f))
                    ) {
                        Text(
                            text = "$${String.format("%.0f", client.balance ?: 0.0)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF59E0B),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                if (isSelected) {
                    Surface(
                        modifier = Modifier.size(20.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = Primary
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyClientMessage(
    onRegisterClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = Neutral50
        ),
        border = BorderStroke(1.dp, Neutral200),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                modifier = Modifier.size(48.dp),
                shape = RoundedCornerShape(16.dp),
                color = Neutral200.copy(alpha = 0.5f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.PersonSearch,
                        contentDescription = null,
                        tint = Neutral400,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "No hay clientes registrados",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = Neutral600,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = onRegisterClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Primary,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PersonAdd,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Registrar cliente",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
