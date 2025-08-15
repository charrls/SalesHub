package com.example.saleshub.viewmodel

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.saleshub.model.Client
import com.example.saleshub.model.Product
import com.example.saleshub.model.RecentActivity
import com.example.saleshub.model.RecentActivityUiState
import com.example.saleshub.model.ActivityType
import com.example.saleshub.model.TutorialModule
import com.example.saleshub.model.TutorialStep
import com.example.saleshub.model.TutorialUiState
import com.example.saleshub.model.ModuleType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Eventos de UI para la pantalla principal siguiendo patrón de flujo unidireccional.
 * Incluye eventos específicos para funcionalidad de tutorial integrado y navegación contextual.
 */
sealed class HomeUiEvent {
    object LoadData : HomeUiEvent()
    data class NavigateToProductUpdate(val productId: Int) : HomeUiEvent()
    data class NavigateToClientPayment(val clientId: Int) : HomeUiEvent()
    object NavigateToRegisterSale : HomeUiEvent()
    data class NavigateToScreen(val route: String) : HomeUiEvent()
    // Eventos del sistema de tutorial integrado
    object ToggleTutorial : HomeUiEvent()
    data class MarkStepCompleted(val stepId: String) : HomeUiEvent()
    data class NavigateToTutorialStep(val stepId: String, val route: String?) : HomeUiEvent()
}

/**
 * Estado de UI consolidado para el dashboard principal.
 * Centraliza métricas de negocio, alertas críticas y estado del tutorial para proporcionar
 * una vista panorámica completa del estado operacional de la aplicación.
 */
data class HomeUiState(
    val todayTotalAmount: Double = 0.0,
    val todayTotalOrders: Int = 0,
    val outOfStockProducts: List<Product> = emptyList(),
    val clientsOverLimit: List<Client> = emptyList(),
    val recentActivity: RecentActivityUiState = RecentActivityUiState(),
    val tutorialState: TutorialUiState = TutorialUiState(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

/**
 * ViewModel coordinador del dashboard principal que agrega datos de múltiples dominios.
 *
 * Actúa como un facade pattern combinando información de ventas, inventario y cuentas
 * para presentar una vista unificada del estado del negocio. Implementa un sistema
 * de tutorial integrado para guiar a usuarios nuevos a través de las funcionalidades clave.
 *
 * La navegación contextual permite acciones rápidas desde alertas y elementos del dashboard
 * directamente a las pantallas específicas donde se pueden resolver los problemas detectados.
 */
class HomeViewModel(
    private val salesViewModel: SalesViewModel,
    private val productViewModel: ProductViewModel,
    private val clientViewModel: ClientViewModel
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState

    // Canal separado para eventos de navegación - evita recomposiciones innecesarias del estado principal
    private val _navigationEvent = MutableStateFlow<String?>(null)
    val navigationEvent: StateFlow<String?> = _navigationEvent

    init {
        loadHomeData()
        initializeTutorial()
    }

    /**
     * Maneja eventos de UI utilizando patrón command para mantener separación de responsabilidades.
     * Los eventos de navegación del tutorial incluyen lógica de progreso automático para mejorar UX.
     */
    fun onEvent(event: HomeUiEvent) {
        when (event) {
            is HomeUiEvent.LoadData -> {
                loadHomeData()
            }
            is HomeUiEvent.NavigateToProductUpdate -> {
                _navigationEvent.value = "update_stock/${event.productId}"
            }
            is HomeUiEvent.NavigateToClientPayment -> {
                _navigationEvent.value = "add_payment/${event.clientId}"
            }
            is HomeUiEvent.NavigateToRegisterSale -> {
                _navigationEvent.value = "register_sale"
            }
            is HomeUiEvent.NavigateToScreen -> {
                _navigationEvent.value = event.route
            }
            is HomeUiEvent.ToggleTutorial -> {
                _uiState.update { currentState ->
                    currentState.copy(
                        tutorialState = currentState.tutorialState.copy(
                            isExpanded = !currentState.tutorialState.isExpanded
                        )
                    )
                }
            }
            is HomeUiEvent.MarkStepCompleted -> {
                _uiState.update { currentState ->
                    currentState.copy(
                        tutorialState = currentState.tutorialState.copy(
                            completedSteps = currentState.tutorialState.completedSteps + event.stepId
                        )
                    )
                }
            }
            is HomeUiEvent.NavigateToTutorialStep -> {
                event.route?.let { route ->
                    _navigationEvent.value = route
                }
                // Marcar paso como completado automáticamente para progreso fluido del tutorial
                onEvent(HomeUiEvent.MarkStepCompleted(event.stepId))
            }
        }
    }

    /**
     * Carga y combina datos de múltiples ViewModels utilizando el operador combine.
     *
     * Esta función implementa un patrón de agregación reactiva que mantiene sincronizada
     * la vista del dashboard con cambios en cualquiera de los dominios de negocio.
     * El manejo de errores centralizado evita fallos silenciosos que podrían ocultar
     * problemas críticos del sistema.
     */
    private fun loadHomeData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            try {
                combine(
                    salesViewModel.todaySalesSummary,
                    productViewModel.getOutOfStockProducts(),
                    clientViewModel.getClientsOverLimit(),
                    getRecentActivities()
                ) { salesSummary, outOfStockProducts, clientsOverLimit, recentActivity ->
                    HomeUiState(
                        todayTotalAmount = salesSummary.first,
                        todayTotalOrders = salesSummary.second,
                        outOfStockProducts = outOfStockProducts,
                        clientsOverLimit = clientsOverLimit,
                        recentActivity = recentActivity,
                        isLoading = false,
                        errorMessage = null
                    )
                }.collect { newState ->
                    _uiState.value = newState
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Error al cargar los datos: ${e.message}"
                    )
                }
            }
        }
    }

    /**
     * Genera un feed de actividad reciente combinando eventos de diferentes dominios.
     *
     * Utiliza timestamps sintéticos para productos sin fecha real de actualización,
     * priorizando información crítica como stock agotado sobre avisos de stock bajo.
     * El límite de elementos por categoría previene sobrecarga de información en el dashboard.
     */
    private fun getRecentActivities(): kotlinx.coroutines.flow.Flow<RecentActivityUiState> {
        return combine(
            salesViewModel.salesListState,
            productViewModel.productListState,
            clientViewModel.clientListState
        ) { sales, products, clients ->
            val activities = mutableListOf<RecentActivity>()

            // Ventas recientes - información más relevante por impacto directo en ingresos
            val recentSales = sales.sortedByDescending { it.fecha }.take(3)
            recentSales.forEach { sale ->
                val client = clients.find { it.id == sale.idCliente }
                val clientName = client?.name ?: "Cliente general"

                activities.add(
                    RecentActivity(
                        id = "sale_${sale.id}",
                        type = ActivityType.SALE,
                        title = "Venta registrada",
                        description = "$clientName - $${String.format("%.2f", sale.precioTotal)}",
                        timestamp = sale.fecha,
                        relatedData = mapOf(
                            "saleId" to sale.id,
                            "amount" to sale.precioTotal,
                            "clientName" to clientName
                        )
                    )
                )
            }

            // Productos agotados - alerta crítica que puede afectar ventas inmediatamente
            val outOfStockProducts = products.filter { it.stock == 0 && it.type == "Adicional" }.take(2)
            outOfStockProducts.forEach { product ->
                activities.add(
                    RecentActivity(
                        id = "product_out_${product.id}",
                        type = ActivityType.PRODUCT_OUT_OF_STOCK,
                        title = "Producto agotado",
                        description = "${product.name} - Stock: 0",
                        // Timestamp sintético basado en ID para ordenamiento consistente
                        timestamp = System.currentTimeMillis() - (product.id * 1000000L),
                        relatedData = mapOf(
                            "productId" to product.id,
                            "productName" to product.name
                        )
                    )
                )
            }

            // Stock bajo - alerta preventiva para evitar desabastecimiento
            val lowStockProducts = products.filter {
                (it.stock ?: 0) in 1..5 && it.type == "Adicional"
            }.take(2)
            lowStockProducts.forEach { product ->
                activities.add(
                    RecentActivity(
                        id = "stock_low_${product.id}",
                        type = ActivityType.STOCK_UPDATED,
                        title = "Stock bajo",
                        description = "${product.name} - Quedan ${product.stock} unidades",
                        timestamp = System.currentTimeMillis() - (product.id * 500000L),
                        relatedData = mapOf(
                            "productId" to product.id,
                            "productName" to product.name,
                            "stock" to (product.stock ?: 0)
                        )
                    )
                )
            }

            val recentClients = clients.sortedByDescending { it.id }.take(2)
            recentClients.forEach { client ->
                activities.add(
                    RecentActivity(
                        id = "client_${client.id}",
                        type = if ((client.balance ?: 0.0) > 0) ActivityType.CLIENT_UPDATED else ActivityType.CLIENT_ADDED,
                        title = if ((client.balance ?: 0.0) > 0) "Cliente con deuda" else "Cliente registrado",
                        description = if ((client.balance ?: 0.0) > 0)
                            "${client.name} - Deuda: $${String.format("%.2f", client.balance ?: 0.0)}"
                        else
                            client.name,
                        timestamp = System.currentTimeMillis() - (client.id * 800000L),
                        relatedData = mapOf(
                            "clientId" to client.id,
                            "clientName" to client.name,
                            "balance" to (client.balance ?: 0.0)
                        )
                    )
                )
            }

            val sortedActivities = activities.sortedByDescending { it.timestamp }.take(6)

            RecentActivityUiState(
                activities = sortedActivities,
                isLoading = false,
                hasActivities = sortedActivities.isNotEmpty()
            )
        }
    }

    /**
     * Inicializa el sistema de tutorial específico para el módulo Home.
     * Proporciona onboarding contextual para usuarios nuevos con navegación directa
     * a las funcionalidades más importantes de cada módulo.
     */
    private fun initializeTutorial() {
        val homeModule = createHomeTutorialModule()

        _uiState.update { currentState ->
            currentState.copy(
                tutorialState = TutorialUiState(
                    currentModule = homeModule,
                    isVisible = true,
                    isExpanded = false
                )
            )
        }
    }

    /**
     * Crea el módulo tutorial específico para Home con pasos que cubren flujos de trabajo críticos.
     *
     * Utiliza colores diferenciados por tipo de acción para facilitar reconocimiento visual
     * y prioriza acciones por frecuencia de uso e impacto en el negocio:
     * - Violeta: Gestión de inventario (crítico para operaciones)
     * - Verde: Ventas (genera ingresos directos)
     * - Azul-verde: Gestión de clientes (sustenta relaciones comerciales)
     * - Ámbar: Análisis y reportes (decisiones estratégicas)
     * - Rojo: Alertas de inventario (prevención de problemas)
     */
    private fun createHomeTutorialModule(): TutorialModule {
        val PrimaryPurple = Color(0xFF6366F1)
        val SecondaryTeal = Color(0xFF14B8A6)
        val AccentAmber = Color(0xFFF59E0B)
        val SuccessEmerald = Color(0xFF10B981)
        val DangerRose = Color(0xFFEF4444)

        return TutorialModule(
            moduleId = "home_tutorial",
            title = "Tutorial rápido",
            subtitle = "Aprende a usar las funciones principales de tu negocio",
            steps = listOf(
                TutorialStep(
                    id = "step_add_product",
                    title = "Agregar productos",
                    description = "Añade nuevos productos a tu inventario",
                    icon = Icons.Default.Inventory2,
                    color = PrimaryPurple,
                    route = "register_product"
                ),
                TutorialStep(
                    id = "step_new_sale",
                    title = "Registrar nueva venta",
                    description = "Crea una venta y gestiona el inventario automáticamente",
                    icon = Icons.Default.AddShoppingCart,
                    color = SuccessEmerald,
                    route = "register_Sale"
                ),
                TutorialStep(
                    id = "step_manage_clients",
                    title = "Gestionar clientes",
                    description = "Registra clientes y controla sus cuentas",
                    icon = Icons.Default.PersonAdd,
                    color = SecondaryTeal,
                    route = "register_client"
                ),
                TutorialStep(
                    id = "step_view_reports",
                    title = "Ver reportes",
                    description = "Analiza las ventas y el rendimiento del negocio",
                    icon = Icons.Default.BarChart,
                    color = AccentAmber,
                    route = "modulo_ventas"
                ),
                TutorialStep(
                    id = "step_check_inventory",
                    title = "Revisar inventario",
                    description = "Controla el stock y actualiza productos",
                    icon = Icons.Default.Inventory,
                    color = DangerRose,
                    route = "inventory_content"
                )
            ),
            completeTutorialRoute = "complete_tutorial"
        )
    }

    // Métodos utilitarios para limpiar estado de navegación y acceso a métricas específicas
    fun clearNavigationEvent() {
        _navigationEvent.value = null
    }

    fun refreshData() {
        onEvent(HomeUiEvent.LoadData)
    }

    // Métodos de acceso directo para métricas específicas - utilizados por widgets del dashboard
    fun getTodaySalesSummary(): Pair<Double, Int> {
        return Pair(_uiState.value.todayTotalAmount, _uiState.value.todayTotalOrders)
    }

    fun getOutOfStockProductsCount(): Int {
        return _uiState.value.outOfStockProducts.size
    }

    fun getClientsOverLimitCount(): Int {
        return _uiState.value.clientsOverLimit.size
    }

    /**
     * Determina si existen alertas críticas que requieren atención inmediata.
     * Utilizado para mostrar indicadores visuales en la UI y priorizar acciones del usuario.
     */
    fun hasAlerts(): Boolean {
        return _uiState.value.outOfStockProducts.isNotEmpty() ||
               _uiState.value.clientsOverLimit.isNotEmpty()
    }
}
