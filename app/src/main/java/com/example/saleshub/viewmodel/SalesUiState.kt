package com.example.saleshub.viewmodel

import com.example.saleshub.model.Product
import com.example.saleshub.model.Client

/**
 * Estado UI inmutable para el módulo de ventas activas.
 *
 * Implementa el patrón de estado inmutable para garantizar consistencia
 * en operaciones del carrito de compras y prevenir modificaciones accidentales
 * durante operaciones concurrentes.
 */
data class SalesUiState(
    val availableProducts: List<Product> = emptyList(),
    // Utiliza Map<Product, Int> en lugar de lista para búsquedas O(1) y evitar duplicados
    val selectedProducts: Map<Product, Int> = emptyMap(),
    val totalAmount: Double = 0.0,
    val totalItems: Int = 0,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val canProceedSale: Boolean = false,
    // Cache de disponibilidad de stock para validaciones rápidas sin consultas repetidas
    val stockAvailability: Map<String, Int> = emptyMap()
)

/**
 * Estado UI para el historial y análisis de ventas.
 *
 * Separa el estado del historial del estado de ventas activas para mantener
 * responsabilidades claras y evitar conflictos entre funcionalidades diferentes.
 * Incluye capacidades avanzadas de filtrado y análisis temporal.
 */
data class SalesHistoryUiState(
    val sales: List<com.example.saleshub.model.Sale> = emptyList(),
    val filteredSales: List<com.example.saleshub.model.Sale> = emptyList(),
    val selectedPeriod: HistoryTimePeriod = HistoryTimePeriod.TODAY,
    // Nullable para distinguir entre períodos predefinidos y rangos personalizados
    val customDateRange: Pair<Long, Long>? = null,
    val searchQuery: String = "",
    val selectedPaymentType: PaymentTypeFilter = PaymentTypeFilter.ALL,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,

    // Métricas precalculadas para optimizar rendimiento en UI
    val periodSummary: PeriodSummary = PeriodSummary(),

    // Estados de UI específicos para controles interactivos
    val showDatePicker: Boolean = false,
    val showSearchBar: Boolean = false,
    val isRefreshing: Boolean = false
)

/**
 * Resumen agregado de métricas de ventas para un período específico.
 *
 * Centraliza cálculos complejos en el ViewModel para mantener la UI reactiva
 * y evitar recálculos innecesarios en recomposiciones. Incluye métricas
 * de comparación temporal para análisis de tendencias.
 */
data class PeriodSummary(
    val totalSales: Double = 0.0,
    val salesCount: Int = 0,
    val averageTicket: Double = 0.0,
    // Separación por tipo de pago para análisis de flujo de caja
    val cashSales: Double = 0.0,
    val creditSales: Double = 0.0,
    val topClient: String? = null,
    val periodLabel: String = "",
    // Porcentaje de cambio vs período anterior para indicadores de rendimiento
    val comparisonPercentage: Double = 0.0,
    val comparisonTrend: TrendType = TrendType.NEUTRAL
)

/**
 * Períodos de tiempo predefinidos para análisis de ventas.
 *
 * Incluye displayName para facilitar la localización y mantener
 * consistencia en la presentación de datos temporales.
 */
enum class HistoryTimePeriod(val displayName: String) {
    TODAY("Hoy"),
    WEEK("Semana"),
    FORTNIGHT("Quincena"),
    MONTH("Mes"),
    CUSTOM("Personalizado")
}

/**
 * Filtros de tipo de pago para análisis diferenciado.
 *
 * Permite segmentación de análisis entre ventas al contado y a crédito,
 * esencial para control de flujo de caja y gestión de cartera.
 */
enum class PaymentTypeFilter(val displayName: String) {
    ALL("Todos"),
    CASH("Efectivo"),
    CREDIT("Crédito")
}

/**
 * Tipos de tendencia para indicadores visuales de rendimiento.
 * Simplifica la lógica de presentación en la UI para mostrar
 * indicadores gráficos de tendencias de ventas.
 */
enum class TrendType {
    UP, DOWN, NEUTRAL
}

/**
 * Eventos de interfaz para el módulo de ventas activas.
 *
 * Implementa el patrón Command para desacoplar la UI del ViewModel,
 * facilitando testing y mantenimiento. Cada evento encapsula
 * los datos necesarios para la operación específica.
 */
sealed class SalesUiEvent {
    data class AddProduct(val product: Product) : SalesUiEvent()
    data class RemoveProduct(val product: Product) : SalesUiEvent()
    data class RemoveAllProduct(val product: Product) : SalesUiEvent()
    object ClearCart : SalesUiEvent()
    data class ConfirmSale(val clientId: Int?, val isCredit: Boolean) : SalesUiEvent()
    object LoadProducts : SalesUiEvent()
}

/**
 * Eventos de interfaz para el historial de ventas.
 *
 * Separados de SalesUiEvent para mantener cohesión funcional
 * y evitar que el ViewModel de ventas activas maneje lógica
 * de análisis histórico, siguiendo el principio de responsabilidad única.
 */
sealed class SalesHistoryUiEvent {
    data class PeriodChanged(val period: HistoryTimePeriod) : SalesHistoryUiEvent()
    data class CustomDateRangeSelected(val startDate: Long, val endDate: Long) : SalesHistoryUiEvent()
    data class SearchQueryChanged(val query: String) : SalesHistoryUiEvent()
    data class PaymentTypeFilterChanged(val filter: PaymentTypeFilter) : SalesHistoryUiEvent()
    data class DeleteSale(val saleId: Int) : SalesHistoryUiEvent()
    object LoadSales : SalesHistoryUiEvent()
    object RefreshData : SalesHistoryUiEvent()
    object ToggleDatePicker : SalesHistoryUiEvent()
    object ToggleSearchBar : SalesHistoryUiEvent()
    object ClearFilters : SalesHistoryUiEvent()
}
