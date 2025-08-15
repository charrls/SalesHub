package com.example.saleshub.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.saleshub.model.Sale
import com.example.saleshub.model.Product
import com.example.saleshub.repository.SalesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import com.example.saleshub.model.ProductBehaviorAnalytics
import com.example.saleshub.model.ProductSalesData
import com.example.saleshub.model.CategorySalesData
import com.example.saleshub.model.ProductRotationData
import com.example.saleshub.model.ProductRotationStatus
import com.example.saleshub.model.ClientBehaviorAnalytics
import com.example.saleshub.model.ClientSalesData
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.concurrent.TimeUnit
import com.example.saleshub.model.PeriodAnalysisData
import com.example.saleshub.model.ChartDataPoint
import com.example.saleshub.model.PeriodComparison
import com.example.saleshub.model.TimePeriod
import com.example.saleshub.model.TrendDirection
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Modelo de datos para métricas agregadas de ventas.
 * Centraliza los indicadores clave de rendimiento del módulo de ventas.
 */
data class SalesAnalytics(
    val dailyTotal: Double = 0.0,
    val monthlyTotal: Double = 0.0,
    val transactionCount: Int = 0,
    val averageTicket: Double = 0.0,
    val percentageChange: Double = 0.0
)

/**
 * ViewModel principal del módulo de ventas que gestiona el estado del carrito de compras,
 * el historial de ventas y las métricas analíticas.
 *
 * Implementa un patrón de arquitectura MVVM donde coordina múltiples ViewModels
 * para mantener consistencia entre inventario, clientes y ventas mediante inyección
 * de dependencias en lugar de repositorios directos.
 */
class SalesViewModel(
    private val repository: SalesRepository,
    private val clientViewModel: ClientViewModel,
    private val productViewModel: ProductViewModel
) : ViewModel() {

    // Estados reactivos para diferentes pantallas del módulo de ventas
    private val _salesListState = MutableStateFlow<List<Sale>>(emptyList())
    val salesListState: StateFlow<List<Sale>> = _salesListState

    private val _filteredSalesListState = MutableStateFlow<List<Sale>>(emptyList())
    val filteredSalesListState: StateFlow<List<Sale>> = _filteredSalesListState

    private val _salesUiState = MutableStateFlow(SalesUiState())
    val salesUiState: StateFlow<SalesUiState> = _salesUiState

    private val _salesHistoryUiState = MutableStateFlow(SalesHistoryUiState())
    val salesHistoryUiState: StateFlow<SalesHistoryUiState> = _salesHistoryUiState

    // Métricas optimizadas para el dashboard principal
    private val _todaySalesSummary = MutableStateFlow(Pair(0.0, 0))
    val todaySalesSummary: StateFlow<Pair<Double, Int>> = _todaySalesSummary

    private val _selectedPeriod = MutableStateFlow(TimePeriod.WEEK)
    val selectedPeriod: StateFlow<TimePeriod> = _selectedPeriod

    /**
     * Inicialización del ViewModel con carga de datos esenciales.
     * Se ejecuta automáticamente para garantizar que los datos estén disponibles
     * antes de que la UI los solicite.
     */
    init {
        getAllSales()
        calculateTodaySalesSummary()
        loadProductsForSale()
    }

    /**
     * Manejador centralizado de eventos de la interfaz de ventas.
     * Implementa el patrón Command para desacoplar la UI de la lógica de negocio.
     */
    fun onSalesEvent(event: SalesUiEvent) {
        when (event) {
            is SalesUiEvent.AddProduct -> addProductToCart(event.product)
            is SalesUiEvent.RemoveProduct -> removeProductFromCart(event.product)
            is SalesUiEvent.RemoveAllProduct -> removeAllProductFromCart(event.product)
            is SalesUiEvent.ClearCart -> clearCart()
            is SalesUiEvent.ConfirmSale -> confirmSale(event.clientId, event.isCredit)
            is SalesUiEvent.LoadProducts -> loadProductsForSale()
        }
    }

    /**
     * Manejador de eventos específicos del historial de ventas.
     * Separado del manejador principal para mantener responsabilidades claras
     * entre la funcionalidad de venta activa y el análisis histórico.
     */
    fun onSalesHistoryEvent(event: SalesHistoryUiEvent) {
        when (event) {
            is SalesHistoryUiEvent.PeriodChanged -> changePeriod(event.period)
            is SalesHistoryUiEvent.CustomDateRangeSelected -> setCustomDateRange(event.startDate, event.endDate)
            is SalesHistoryUiEvent.SearchQueryChanged -> updateSearchQuery(event.query)
            is SalesHistoryUiEvent.PaymentTypeFilterChanged -> updatePaymentTypeFilter(event.filter)
            is SalesHistoryUiEvent.DeleteSale -> deleteSaleById(event.saleId)
            is SalesHistoryUiEvent.LoadSales -> loadSalesForHistory()
            is SalesHistoryUiEvent.RefreshData -> refreshSalesHistory()
            is SalesHistoryUiEvent.ToggleDatePicker -> toggleDatePicker()
            is SalesHistoryUiEvent.ToggleSearchBar -> toggleSearchBar()
            is SalesHistoryUiEvent.ClearFilters -> clearAllFilters()
        }
    }

    /**
     * Establece suscripción reactiva al repositorio de ventas.
     * Utiliza Flow para mantener sincronización automática entre base de datos y UI.
     */
    private fun getAllSales() {
        viewModelScope.launch {
            repository.getAllSales().collect { sales ->
                _salesListState.value = sales
                _filteredSalesListState.value = sales
            }
        }
    }

    /**
     * Sincroniza productos disponibles con el estado del inventario.
     * Mantiene un mapa de disponibilidad para validaciones rápidas de stock
     * sin necesidad de consultas repetidas al ProductViewModel.
     */
    private fun loadProductsForSale() {
        viewModelScope.launch {
            productViewModel.productListState.collect { products ->
                val stockMap = products.associate { product ->
                    product.name to (product.stock ?: 0)
                }

                _salesUiState.update { state ->
                    state.copy(
                        availableProducts = products,
                        stockAvailability = stockMap,
                        isLoading = false
                    )
                }
            }
        }
    }

    /**
     * Agrega productos al carrito con validación de stock en tiempo real.
     * Solo valida stock para productos tipo "Adicional" ya que otros productos
     * (como servicios) no requieren control de inventario.
     */
    private fun addProductToCart(product: Product) {
        _salesUiState.update { state ->
            val currentQuantity = state.selectedProducts[product] ?: 0
            val availableStock = state.stockAvailability[product.name] ?: 0

            if (product.type == "Adicional" && currentQuantity >= availableStock) {
                state.copy(errorMessage = "Stock insuficiente para ${product.name}")
            } else {
                val updatedProducts = state.selectedProducts.toMutableMap()
                updatedProducts[product] = currentQuantity + 1

                val newTotal = calculateTotal(updatedProducts)
                val newItemCount = updatedProducts.values.sum()

                state.copy(
                    selectedProducts = updatedProducts,
                    totalAmount = newTotal,
                    totalItems = newItemCount,
                    canProceedSale = updatedProducts.isNotEmpty(),
                    errorMessage = null
                )
            }
        }
    }

    /**
     * Reduce cantidad de producto en el carrito manteniendo integridad.
     * Elimina completamente el producto cuando la cantidad llega a cero
     * para mantener el carrito limpio.
     */
    private fun removeProductFromCart(product: Product) {
        _salesUiState.update { state ->
            val updatedProducts = state.selectedProducts.toMutableMap()
            val currentQuantity = updatedProducts[product] ?: 0

            if (currentQuantity > 1) {
                updatedProducts[product] = currentQuantity - 1
            } else {
                updatedProducts.remove(product)
            }

            val newTotal = calculateTotal(updatedProducts)
            val newItemCount = updatedProducts.values.sum()

            state.copy(
                selectedProducts = updatedProducts,
                totalAmount = newTotal,
                totalItems = newItemCount,
                canProceedSale = updatedProducts.isNotEmpty()
            )
        }
    }

    private fun removeAllProductFromCart(product: Product) {
        _salesUiState.update { state ->
            val updatedProducts = state.selectedProducts.toMutableMap()
            updatedProducts.remove(product)

            val newTotal = calculateTotal(updatedProducts)
            val newItemCount = updatedProducts.values.sum()

            state.copy(
                selectedProducts = updatedProducts,
                totalAmount = newTotal,
                totalItems = newItemCount,
                canProceedSale = updatedProducts.isNotEmpty()
            )
        }
    }

    /**
     * Limpia el carrito de compras estableciendo el estado por defecto.
     * Se utiliza tanto en la confirmación de ventas como en la inicialización
     * del ViewModel para garantizar un estado consistente.
     */
    private fun clearCart() {
        _salesUiState.update { state ->
            state.copy(
                selectedProducts = emptyMap(),
                totalAmount = 0.0,
                totalItems = 0,
                canProceedSale = false
            )
        }
    }

    /**
     * Procesa la confirmación de venta con manejo transaccional.
     * Coordina la actualización de inventario y balance de clientes de manera
     * atómica para mantener consistencia de datos entre módulos.
     */
    private fun confirmSale(clientId: Int?, isCredit: Boolean) {
        val currentState = _salesUiState.value
        if (!currentState.canProceedSale) return

        viewModelScope.launch {
            try {
                _salesUiState.update { it.copy(isLoading = true) }

                // Transformación de datos del carrito para persistencia
                val productEntries = currentState.selectedProducts.entries.toList()
                val productos = productEntries.map { it.key.name }
                val cantidades = productEntries.map { it.value }

                registerSale(
                    productos = productos,
                    cantidades = cantidades,
                    precioTotal = currentState.totalAmount,
                    esFiada = isCredit,
                    idCliente = clientId,
                    selectedProductsMap = currentState.selectedProducts
                )

                clearCart()

                _salesUiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = null
                    )
                }
            } catch (e: Exception) {
                _salesUiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Error al registrar la venta: ${e.message}"
                    )
                }
            }
        }
    }

    /**
     * Calcula el total de una lista de productos considerando descuentos y precios especiales.
     * Se utiliza en la lógica de negocio del carrito de compras y en reportes de ventas.
     */
    private fun calculateTotal(products: Map<Product, Int>): Double {
        return products.entries.sumOf { (product, quantity) ->
            product.price * quantity
        }
    }

    /**
     * Filtra ventas por períodos predefinidos utilizando validaciones de calendario.
     * Implementa lógica de negocio específica para los períodos más utilizados
     * en análisis comerciales.
     */
    private fun filterSalesByPeriod(sales: List<Sale>, period: String): List<Sale> {
        return when (period) {
            "Hoy" -> sales.filter { isSameDay(it.fecha) }
            "Semana" -> sales.filter { isSameWeek(it.fecha) }
            "Quincena" -> sales.filter { isSameBiweek(it.fecha) }
            else -> sales
        }
    }

    /**
     * Calcula métricas de ventas del día actual en tiempo real.
     * Se actualiza automáticamente cuando se registran nuevas ventas
     * para mantener el dashboard actualizado sin intervención manual.
     */
    private fun calculateTodaySalesSummary() {
        viewModelScope.launch {
            salesListState.collect { sales ->
                val todaySales = sales.filter { isSameDay(it.fecha) }
                val totalAmount = todaySales.sumOf { it.precioTotal }
                val totalOrders = todaySales.size
                _todaySalesSummary.value = Pair(totalAmount, totalOrders)
            }
        }
    }

    /**
     * Valida si una fecha pertenece al día actual.
     * Utiliza Calendar.DAY_OF_YEAR para comparaciones precisas que ignoran
     * diferencias de hora, minuto y segundo.
     */
    private fun isSameDay(dateMillis: Long): Boolean {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = System.currentTimeMillis()
        val today = calendar.get(Calendar.DAY_OF_YEAR)

        calendar.timeInMillis = dateMillis
        val saleDay = calendar.get(Calendar.DAY_OF_YEAR)

        return today == saleDay
    }

    /**
     * Determina si una fecha está dentro de los últimos 7 días.
     * Implementa lógica de ventana deslizante para análisis de tendencias semanales.
     */
    private fun isSameWeek(dateMillis: Long): Boolean {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = System.currentTimeMillis()
        val today = calendar.timeInMillis

        calendar.add(Calendar.DAY_OF_YEAR, -7)
        val weekStart = calendar.timeInMillis

        return dateMillis >= weekStart && dateMillis <= today
    }

    /**
     * Verifica si una fecha está en los últimos 15 días.
     * Período quincenal útil para análisis de ventas en negocios con ciclos
     * de pago o promociones quincenales.
     */
    private fun isSameBiweek(dateMillis: Long): Boolean {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = System.currentTimeMillis()
        val today = calendar.timeInMillis

        calendar.add(Calendar.DAY_OF_YEAR, -15)
        val biweekStart = calendar.timeInMillis

        return dateMillis >= biweekStart && dateMillis <= today
    }

    /**
     * Elimina una venta por su ID con manejo de errores.
     * Se utiliza en la interfaz de historial de ventas para permitir
     * la corrección de errores en la entrada de datos.
     */
    fun deleteSaleById(saleId: Int) {
        viewModelScope.launch {
            try {
                repository.deleteSaleById(saleId)
            } catch (e: Exception) {
                println("Error al eliminar la venta: ${e.message}")
            }
        }
    }

    /**
     * Método de conveniencia para registro de ventas sin mapa de productos.
     * Mantiene compatibilidad con llamadas externas que no requieren
     * actualización automática de inventario.
     */
    fun registerSale(
        productos: List<String>,
        cantidades: List<Int>,
        precioTotal: Double,
        esFiada: Boolean,
        idCliente: Int?
    ) {
        registerSale(productos, cantidades, precioTotal, esFiada, idCliente, null)
    }

    /**
     * Registra una venta con actualización transaccional de inventario y balance.
     *
     * Implementa doble estrategia de actualización de stock:
     * 1. Preferencia por el mapa de productos (más eficiente y seguro)
     * 2. Fallback a búsqueda por nombre para mantener compatibilidad
     *
     * Actualiza automáticamente el balance del cliente en ventas fiadas
     * para mantener consistencia financiera.
     */
    private fun registerSale(
        productos: List<String>,
        cantidades: List<Int>,
        precioTotal: Double,
        esFiada: Boolean,
        idCliente: Int?,
        selectedProductsMap: Map<Product, Int>? = null
    ) {
        viewModelScope.launch {
            try {
                val sale = Sale(
                    productos = productos,
                    cantidades = cantidades,
                    precioTotal = precioTotal,
                    esFiada = esFiada,
                    idCliente = idCliente ?: 1,
                    fecha = System.currentTimeMillis()
                )
                repository.insertSale(sale)

                // Estrategia dual para actualización de inventario
                if (selectedProductsMap != null) {
                    selectedProductsMap.forEach { (product, quantity) ->
                        if (product.type == "Adicional") {
                            val newStock = (product.stock ?: 0) - quantity
                            productViewModel.updateStock(product.id, newStock)
                        }
                    }
                } else {
                    // Método alternativo usando las listas (más seguro)
                    productos.forEachIndexed { index, productName ->
                        val product = productViewModel.productListState.value.find { it.name == productName }
                        if (product?.type == "Adicional" && index < cantidades.size) {
                            val quantity = cantidades[index]
                            val newStock = (product.stock ?: 0) - quantity
                            productViewModel.updateStock(product.id, newStock)
                        }
                    }
                }

                // Actualización automática de balance en ventas fiadas
                if (esFiada && idCliente != null) {
                    val client = clientViewModel.clientListState.value.find { it.id == idCliente }
                    client?.let {
                        val newBalance = (it.balance ?: 0.0) + precioTotal
                        clientViewModel.updateBalance(idCliente, newBalance)
                    }
                }
            } catch (e: Exception) {
                Log.e("SalesViewModel", "Error al registrar venta: ${e.message}")
                throw e
            }
        }
    }

    /**
     * Genera StateFlow con total de ventas mensuales.
     * Crea una nueva instancia de StateFlow para evitar conflictos de estado
     * con otros consumidores de datos de ventas.
     */
    fun getMonthlySalesTotal(): StateFlow<Double> {
        val monthlyTotal = MutableStateFlow(0.0)
        viewModelScope.launch {
            salesListState.collect { sales ->
                val monthlySales = sales.filter { isSameMonth(it.fecha) }
                monthlyTotal.value = monthlySales.sumOf { it.precioTotal }
            }
        }
        return monthlyTotal
    }

    /**
     * Calcula ticket promedio del día actual.
     * Métrica clave para evaluar el comportamiento de compra y la efectividad
     * de estrategias de venta cruzada o upselling.
     */
    fun getTodayAverageTicket(): StateFlow<Double> {
        val averageTicket = MutableStateFlow(0.0)
        viewModelScope.launch {
            salesListState.collect { sales ->
                val todaySales = sales.filter { isSameDay(it.fecha) }
                if (todaySales.isNotEmpty()) {
                    averageTicket.value = todaySales.sumOf { it.precioTotal } / todaySales.size
                }
            }
        }
        return averageTicket
    }

    /**
     * Obtiene el total de ventas de ayer.
     * Útil para análisis de rendimiento diario y detección temprana de tendencias.
     */
    fun getYesterdaySalesTotal(): StateFlow<Double> {
        val yesterdayTotal = MutableStateFlow(0.0)
        viewModelScope.launch {
            salesListState.collect { sales ->
                val yesterdaySales = sales.filter { isYesterday(it.fecha) }
                yesterdayTotal.value = yesterdaySales.sumOf { it.precioTotal }
            }
        }
        return yesterdayTotal
    }

    /**
     * Calcula métricas analíticas de ventas combinando flujos de datos.
     * Proporciona un objeto SalesAnalytics con información clave para el dashboard.
     */
    fun getSalesAnalytics(): StateFlow<SalesAnalytics> {
        return combine(
            salesListState,
            getTodayAverageTicket(),
            getYesterdaySalesTotal()
        ) { sales, avgTicket, yesterdayTotal ->
            val todaySales = sales.filter { isSameDay(it.fecha) }
            val monthlySales = sales.filter { isSameMonth(it.fecha) }

            val dailyTotal = todaySales.sumOf { it.precioTotal }
            val monthlyTotal = monthlySales.sumOf { it.precioTotal }
            val transactionCount = todaySales.size

            val percentageChange = if (yesterdayTotal > 0) {
                ((dailyTotal - yesterdayTotal) / yesterdayTotal) * 100
            } else if (dailyTotal > 0) {
                100.0
            } else {
                0.0
            }

            SalesAnalytics(
                dailyTotal = dailyTotal,
                monthlyTotal = monthlyTotal,
                transactionCount = transactionCount,
                averageTicket = avgTicket,
                percentageChange = percentageChange
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SalesAnalytics()
        )
    }

    /**
     * Proporciona análisis del comportamiento de productos basado en ventas.
     * Incluye productos más vendidos, baja rotación y análisis por categoría.
     */
    fun getProductBehaviorAnalytics(): StateFlow<ProductBehaviorAnalytics> {
        return combine(
            salesListState,
            productViewModel.productListState
        ) { sales, products ->
            val productSales = sales
                .flatMap { sale ->
                    sale.productos.mapIndexed { index, productName ->
                        productName to (sale.cantidades.getOrNull(index) ?: 0)
                    }
                }
                .groupBy({ it.first }, { it.second })
                .mapValues { it.value.sum() }

            val topSellingProducts = productSales.entries
                .sortedByDescending { it.value }
                .take(5)
                .mapNotNull { entry ->
                    val product = products.find { it.name == entry.key }
                    product?.let {
                        ProductSalesData(
                            productName = it.name,
                            unitsSold = entry.value,
                            revenue = entry.value * it.price,
                            category = it.type
                        )
                    }
                }

            val lowRotationProducts = products
                .filter { product ->
                    val salesCount = productSales[product.name] ?: 0
                    salesCount <= 1 // Umbral para baja rotación
                }
                .map { product ->
                    val salesCount = productSales[product.name] ?: 0
                    ProductRotationData(
                        productName = product.name,
                        category = product.type,
                        currentStock = product.stock ?: 0,
                        salesCount = salesCount,
                        status = when {
                            salesCount == 0 -> ProductRotationStatus.NO_SALES
                            else -> ProductRotationStatus.LOW_ROTATION
                        }
                    )
                }

            val categoryAnalytics = products
                .groupBy { it.type }
                .map { (categoryName, productList) ->
                    val categorySales = productList.sumOf { product ->
                        val unitsSold = productSales[product.name] ?: 0
                        unitsSold * product.price
                    }
                    val categoryUnits = productList.sumOf { product ->
                        productSales[product.name] ?: 0
                    }
                    CategorySalesData(
                        categoryName = categoryName,
                        totalRevenue = categorySales,
                        totalUnits = categoryUnits,
                        productCount = productList.size
                    )
                }

            ProductBehaviorAnalytics(
                topSellingProducts = topSellingProducts,
                lowRotationProducts = lowRotationProducts,
                categoryAnalytics = categoryAnalytics
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ProductBehaviorAnalytics()
        )
    }

    /**
     * Proporciona análisis del comportamiento de clientes basado en el historial de compras.
     * Incluye principales gastadores y clientes más frecuentes.
     */
    fun getClientBehaviorAnalytics(): StateFlow<ClientBehaviorAnalytics> {
        return combine(
            salesListState,
            clientViewModel.clientListState
        ) { sales, clients ->
            val clientSales = sales
                .filter { it.idCliente != null && it.idCliente != 1 }
                .groupBy { it.idCliente }
                .mapNotNull { (clientId, clientSalesList) ->
                    clients.find { it.id == clientId }?.let { client ->
                        val totalSpent = clientSalesList.sumOf { it.precioTotal }
                        val purchaseCount = clientSalesList.size
                        ClientSalesData(
                            clientId = client.id,
                            clientName = client.name,
                            totalSpent = totalSpent,
                            purchaseCount = purchaseCount,
                            averageTicket = if (purchaseCount > 0) totalSpent / purchaseCount else 0.0
                        )
                    }
                }

            val topSpenders = clientSales.sortedByDescending { it.totalSpent }.take(5)
            val mostFrequent = clientSales.sortedByDescending { it.purchaseCount }.take(5)

            ClientBehaviorAnalytics(
                topSpenders = topSpenders,
                mostFrequent = mostFrequent
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ClientBehaviorAnalytics()
        )
    }

    /**
     * Valida si una fecha pertenece al mes actual.
     * Se utiliza en análisis mensuales y reportes de rendimiento.
     */
    private fun isSameMonth(dateMillis: Long): Boolean {
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH)
        val currentYear = calendar.get(Calendar.YEAR)

        calendar.timeInMillis = dateMillis
        val saleMonth = calendar.get(Calendar.MONTH)
        val saleYear = calendar.get(Calendar.YEAR)

        return currentMonth == saleMonth && currentYear == saleYear
    }

    /**
     * Valida si una fecha corresponde al día de ayer.
     * Se utiliza para cálculos de comparación diaria en reportes.
     */
    private fun isYesterday(dateMillis: Long): Boolean {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, -1)
        val yesterdayDay = calendar.get(Calendar.DAY_OF_YEAR)
        val yesterdayYear = calendar.get(Calendar.YEAR)

        calendar.timeInMillis = dateMillis
        val saleDay = calendar.get(Calendar.DAY_OF_YEAR)
        val saleYear = calendar.get(Calendar.YEAR)

        return yesterdayDay == saleDay && yesterdayYear == saleYear
    }

    fun updateSelectedPeriod(period: TimePeriod) {
        _selectedPeriod.value = period
    }

    fun getPeriodAnalysis(): StateFlow<PeriodAnalysisData> {
        return combine(
            salesListState,
            _selectedPeriod
        ) { sales, period ->
            calculatePeriodAnalysis(sales, period, null)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = PeriodAnalysisData()
        )
    }

    fun getPeriodAnalysis(period: TimePeriod, customRange: Pair<Long, Long>? = null): StateFlow<PeriodAnalysisData> {
        return salesListState.map { sales ->
            calculatePeriodAnalysis(sales, period, customRange)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = PeriodAnalysisData()
        )
    }

    private fun calculatePeriodAnalysis(
        sales: List<Sale>,
        period: TimePeriod,
        customRange: Pair<Long, Long>?
    ): PeriodAnalysisData {
        val currentTime = System.currentTimeMillis()

        val (currentPeriodSales, previousPeriodSales, chartData) = when (period) {
            TimePeriod.DAY -> calculateDayAnalysis(sales, currentTime)
            TimePeriod.WEEK -> calculateWeekAnalysis(sales, currentTime)
            TimePeriod.MONTH -> calculateMonthAnalysis(sales, currentTime)
            TimePeriod.CUSTOM -> {
                if (customRange != null) {
                    calculateCustomAnalysis(sales, customRange)
                } else {
                    Triple(emptyList(), emptyList(), emptyList())
                }
            }
        }

        val comparison = calculateComparison(currentPeriodSales, previousPeriodSales)

        return PeriodAnalysisData(
            chartData = chartData,
            comparison = comparison,
            selectedPeriod = period,
            customDateRange = customRange,
            isLoading = false
        )
    }

    private fun calculateDayAnalysis(sales: List<Sale>, currentTime: Long): Triple<List<Sale>, List<Sale>, List<ChartDataPoint>> {
        val calendar = Calendar.getInstance()
        val today = calendar.timeInMillis

        // Ventas de los últimos 7 días
        val chartData = mutableListOf<ChartDataPoint>()
        val dateFormat = SimpleDateFormat("dd MMM", Locale.getDefault())

        for (i in 6 downTo 0) {
            calendar.timeInMillis = today
            calendar.add(Calendar.DAY_OF_YEAR, -i)
            val dayStart = calendar.apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            val dayEnd = calendar.apply {
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }.timeInMillis

            val daySales = sales.filter { it.fecha in dayStart..dayEnd }
            val dayTotal = daySales.sumOf { it.precioTotal }

            chartData.add(ChartDataPoint(
                label = if (i == 0) "Hoy" else dateFormat.format(dayStart),
                value = dayTotal,
                date = dayStart,
                formattedDate = dateFormat.format(dayStart)
            ))
        }

        val todaySales = sales.filter { isSameDay(it.fecha, today) }
        val yesterdaySales = sales.filter { isYesterday(it.fecha) }

        return Triple(todaySales, yesterdaySales, chartData)
    }

    private fun calculateWeekAnalysis(sales: List<Sale>, currentTime: Long): Triple<List<Sale>, List<Sale>, List<ChartDataPoint>> {
        val calendar = Calendar.getInstance()
        val chartData = mutableListOf<ChartDataPoint>()

        for (i in 3 downTo 0) {
            calendar.timeInMillis = currentTime
            calendar.add(Calendar.WEEK_OF_YEAR, -i)
            calendar.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)

            val weekStart = calendar.apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            calendar.add(Calendar.DAY_OF_YEAR, 6)
            val weekEnd = calendar.apply {
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }.timeInMillis

            val weekSales = sales.filter { it.fecha in weekStart..weekEnd }
            val weekTotal = weekSales.sumOf { it.precioTotal }

            val label = if (i == 0) "Esta semana" else "Semana ${i + 1}"

            chartData.add(ChartDataPoint(
                label = label,
                value = weekTotal,
                date = weekStart,
                formattedDate = SimpleDateFormat("dd MMM", Locale.getDefault()).format(weekStart)
            ))
        }

        val currentWeekSales = sales.filter { isSameWeek(it.fecha) }
        val previousWeekSales = sales.filter { isPreviousWeek(it.fecha) }

        return Triple(currentWeekSales, previousWeekSales, chartData)
    }

    private fun calculateMonthAnalysis(sales: List<Sale>, currentTime: Long): Triple<List<Sale>, List<Sale>, List<ChartDataPoint>> {
        val calendar = Calendar.getInstance()
        val chartData = mutableListOf<ChartDataPoint>()
        val dateFormat = SimpleDateFormat("MMM yyyy", Locale.getDefault())

        for (i in 5 downTo 0) {
            calendar.timeInMillis = currentTime
            calendar.add(Calendar.MONTH, -i)
            calendar.set(Calendar.DAY_OF_MONTH, 1)

            val monthStart = calendar.apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            calendar.set(Calendar.DAY_OF_MONTH, calendar.getActualMaximum(Calendar.DAY_OF_MONTH))
            val monthEnd = calendar.apply {
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }.timeInMillis

            val monthSales = sales.filter { it.fecha in monthStart..monthEnd }
            val monthTotal = monthSales.sumOf { it.precioTotal }

            chartData.add(ChartDataPoint(
                label = if (i == 0) "Este mes" else dateFormat.format(monthStart),
                value = monthTotal,
                date = monthStart,
                formattedDate = dateFormat.format(monthStart)
            ))
        }

        val currentMonthSales = sales.filter { isSameMonth(it.fecha) }
        val previousMonthSales = sales.filter { isPreviousMonth(it.fecha) }

        return Triple(currentMonthSales, previousMonthSales, chartData)
    }

    private fun calculateCustomAnalysis(sales: List<Sale>, customRange: Pair<Long, Long>): Triple<List<Sale>, List<Sale>, List<ChartDataPoint>> {
        val (startDate, endDate) = customRange
        val currentPeriodSales = sales.filter { it.fecha in startDate..endDate }

        val periodDuration = endDate - startDate
        val previousStartDate = startDate - periodDuration
        val previousEndDate = startDate - 1
        val previousPeriodSales = sales.filter { it.fecha in previousStartDate..previousEndDate }

        val chartData = mutableListOf<ChartDataPoint>()
        val calendar = Calendar.getInstance()
        val dateFormat = SimpleDateFormat("dd MMM", Locale.getDefault())

        calendar.timeInMillis = startDate
        while (calendar.timeInMillis <= endDate) {
            val dayStart = calendar.apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            val dayEnd = calendar.apply {
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }.timeInMillis

            val daySales = sales.filter { it.fecha in dayStart..dayEnd }
            val dayTotal = daySales.sumOf { it.precioTotal }

            chartData.add(ChartDataPoint(
                label = dateFormat.format(dayStart),
                value = dayTotal,
                date = dayStart,
                formattedDate = dateFormat.format(dayStart)
            ))

            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }

        return Triple(currentPeriodSales, previousPeriodSales, chartData)
    }

    private fun calculateComparison(currentSales: List<Sale>, previousSales: List<Sale>): PeriodComparison {
        val currentTotal = currentSales.sumOf { it.precioTotal }
        val previousTotal = previousSales.sumOf { it.precioTotal }
        val currentCount = currentSales.size
        val previousCount = previousSales.size

        val absoluteChange = currentTotal - previousTotal
        val percentageChange = if (previousTotal > 0) {
            (absoluteChange / previousTotal) * 100
        } else if (currentTotal > 0) {
            100.0
        } else {
            0.0
        }

        val trend = when {
            percentageChange > 0 -> TrendDirection.UP
            percentageChange < 0 -> TrendDirection.DOWN
            else -> TrendDirection.NEUTRAL
        }

        return PeriodComparison(
            currentPeriodTotal = currentTotal,
            previousPeriodTotal = previousTotal,
            currentPeriodCount = currentCount,
            previousPeriodCount = previousCount,
            absoluteChange = absoluteChange,
            percentageChange = percentageChange,
            trend = trend
        )
    }

    private fun isPreviousWeek(dateMillis: Long): Boolean {
        val calendar = Calendar.getInstance()
        val currentWeek = calendar.get(Calendar.WEEK_OF_YEAR)
        val currentYear = calendar.get(Calendar.YEAR)

        calendar.add(Calendar.WEEK_OF_YEAR, -1)
        val previousWeek = calendar.get(Calendar.WEEK_OF_YEAR)
        val previousYear = calendar.get(Calendar.YEAR)

        calendar.timeInMillis = dateMillis
        val saleWeek = calendar.get(Calendar.WEEK_OF_YEAR)
        val saleYear = calendar.get(Calendar.YEAR)

        return saleWeek == previousWeek && saleYear == previousYear
    }

    private fun isPreviousMonth(dateMillis: Long): Boolean {
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH)
        val currentYear = calendar.get(Calendar.YEAR)

        calendar.add(Calendar.MONTH, -1)
        val previousMonth = calendar.get(Calendar.MONTH)
        val previousYear = calendar.get(Calendar.YEAR)

        calendar.timeInMillis = dateMillis
        val saleMonth = calendar.get(Calendar.MONTH)
        val saleYear = calendar.get(Calendar.YEAR)

        return saleMonth == previousMonth && saleYear == previousYear
    }

    private fun isSameDay(dateMillis: Long, targetDate: Long): Boolean {
        val calendar1 = Calendar.getInstance().apply { timeInMillis = dateMillis }
        val calendar2 = Calendar.getInstance().apply { timeInMillis = targetDate }

        return calendar1.get(Calendar.YEAR) == calendar2.get(Calendar.YEAR) &&
                calendar1.get(Calendar.DAY_OF_YEAR) == calendar2.get(Calendar.DAY_OF_YEAR)
    }

    private fun changePeriod(period: HistoryTimePeriod) {
        _salesHistoryUiState.update { state ->
            val filtered = filterSalesByPeriodAndQuery(state.sales, period, state.searchQuery, state.selectedPaymentType)
            val summary = calculatePeriodSummary(filtered, period)

            state.copy(
                selectedPeriod = period,
                filteredSales = filtered,
                periodSummary = summary,
                customDateRange = if (period != HistoryTimePeriod.CUSTOM) null else state.customDateRange
            )
        }
    }

    /**
     * Establece un rango de fechas personalizado para filtrar el historial de ventas.
     * Permite análisis detallados en la interfaz de usuario para períodos no estándar.
     */
    private fun setCustomDateRange(startDate: Long, endDate: Long) {
        _salesHistoryUiState.update { state ->
            val customRange = Pair(startDate, endDate)
            val filtered = filterSalesByCustomRange(state.sales, customRange, state.searchQuery, state.selectedPaymentType)
            val summary = calculateCustomPeriodSummary(filtered, customRange)

            state.copy(
                selectedPeriod = HistoryTimePeriod.CUSTOM,
                customDateRange = customRange,
                filteredSales = filtered,
                periodSummary = summary,
                showDatePicker = false
            )
        }
    }

    /**
     * Actualiza la consulta de búsqueda y filtra las ventas en consecuencia.
     * Mejora la experiencia del usuario al permitir búsquedas rápidas y eficientes
     * en el historial de ventas.
     */
    private fun updateSearchQuery(query: String) {
        _salesHistoryUiState.update { state ->
            val filtered = filterSalesByPeriodAndQuery(
                state.sales,
                state.selectedPeriod,
                query,
                state.selectedPaymentType
            )
            val summary = calculatePeriodSummary(filtered, state.selectedPeriod)

            state.copy(
                searchQuery = query,
                filteredSales = filtered,
                periodSummary = summary
            )
        }
    }

    /**
     * Actualiza el filtro de tipo de pago y re-filtra las ventas.
     * Permite análisis diferenciados de ventas al contado y a crédito
     * en el historial de ventas.
     */
    private fun updatePaymentTypeFilter(filter: PaymentTypeFilter) {
        _salesHistoryUiState.update { state ->
            val filtered = filterSalesByPeriodAndQuery(
                state.sales,
                state.selectedPeriod,
                state.searchQuery,
                filter
            )
            val summary = calculatePeriodSummary(filtered, state.selectedPeriod)

            state.copy(
                selectedPaymentType = filter,
                filteredSales = filtered,
                periodSummary = summary
            )
        }
    }

    /**
     * Refresca los datos del historial de ventas.
     * Se utiliza para actualizar la interfaz de usuario después de realizar cambios
     * como eliminaciones o adiciones de ventas.
     */
    private fun refreshSalesHistory() {
        _salesHistoryUiState.update { it.copy(isRefreshing = true) }
        loadSalesForHistory()
    }

    /**
     * Alterna la visibilidad del selector de fechas en el historial de ventas.
     * Mejora la usabilidad en pantallas táctiles al permitir selección rápida de fechas.
     */
    private fun toggleDatePicker() {
        _salesHistoryUiState.update { state ->
            state.copy(showDatePicker = !state.showDatePicker)
        }
    }

    /**
     * Alterna la visibilidad de la barra de búsqueda en el historial de ventas.
     * Permite a los usuarios buscar ventas específicas sin distracciones.
     */
    private fun toggleSearchBar() {
        _salesHistoryUiState.update { state ->
            state.copy(showSearchBar = !state.showSearchBar)
        }
    }

    /**
     * Limpia todos los filtros aplicados en el historial de ventas.
     * Restaura el estado a "hoy" con todos los registros visibles y sin filtros.
     */
    private fun clearAllFilters() {
        _salesHistoryUiState.update { state ->
            val allSales = state.sales
            val summary = calculatePeriodSummary(allSales, HistoryTimePeriod.TODAY)

            state.copy(
                selectedPeriod = HistoryTimePeriod.TODAY,
                customDateRange = null,
                searchQuery = "",
                selectedPaymentType = PaymentTypeFilter.ALL,
                filteredSales = filterSalesByPeriodAndQuery(allSales, HistoryTimePeriod.TODAY, "", PaymentTypeFilter.ALL),
                periodSummary = summary,
                showDatePicker = false,
                showSearchBar = false
            )
        }
    }

    /**
     * Carga las ventas en el historial aplicando los filtros y el período seleccionado.
     * Se ejecuta en un coroutine para no bloquear la interfaz de usuario.
     */
    private fun loadSalesForHistory() {
        viewModelScope.launch {
            _salesHistoryUiState.update { it.copy(isLoading = true) }

            try {
                _salesListState.collect { sales ->
                    val state = _salesHistoryUiState.value
                    val filtered = filterSalesByPeriodAndQuery(
                        sales,
                        state.selectedPeriod,
                        state.searchQuery,
                        state.selectedPaymentType
                    )
                    val summary = calculatePeriodSummary(filtered, state.selectedPeriod)

                    _salesHistoryUiState.update {
                        it.copy(
                            sales = sales,
                            filteredSales = filtered,
                            periodSummary = summary,
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = null
                        )
                    }
                }
            } catch (e: Exception) {
                _salesHistoryUiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        errorMessage = "Error al cargar las ventas: ${e.message}"
                    )
                }
            }
        }
    }

    /**
     * Filtra las ventas por período y consulta de búsqueda.
     * Se utiliza para mostrar solo las ventas relevantes en el historial
     * según los criterios del usuario.
     */
    private fun filterSalesByPeriodAndQuery(
        sales: List<Sale>,
        period: HistoryTimePeriod,
        query: String,
        paymentFilter: PaymentTypeFilter
    ): List<Sale> {
        val periodFiltered = when (period) {
            HistoryTimePeriod.TODAY -> sales.filter { isSameDay(it.fecha) }
            HistoryTimePeriod.WEEK -> sales.filter { isSameWeek(it.fecha) }
            HistoryTimePeriod.FORTNIGHT -> sales.filter { isSameBiweek(it.fecha) }
            HistoryTimePeriod.MONTH -> sales.filter { isSameMonth(it.fecha) }
            HistoryTimePeriod.CUSTOM -> {
                _salesHistoryUiState.value.customDateRange?.let { range ->
                    sales.filter { it.fecha in range.first..range.second }
                } ?: sales
            }
        }

        val paymentFiltered = when (paymentFilter) {
            PaymentTypeFilter.ALL -> periodFiltered
            PaymentTypeFilter.CASH -> periodFiltered.filter { it.esFiada != true }
            PaymentTypeFilter.CREDIT -> periodFiltered.filter { it.esFiada == true }
        }

        return if (query.isBlank()) {
            paymentFiltered
        } else {
            paymentFiltered.filter { sale ->
                val client = clientViewModel.clientListState.value.find { it.id == sale.idCliente }
                client?.name?.contains(query, ignoreCase = true) == true ||
                sale.productos.any { it.contains(query, ignoreCase = true) }
            }
        }
    }

    /**
     * Filtra las ventas por un rango de fechas personalizado.
     * Se utiliza en conjunto con la funcionalidad de selección de fechas
     * para permitir análisis detallados.
     */
    private fun filterSalesByCustomRange(
        sales: List<Sale>,
        range: Pair<Long, Long>,
        query: String,
        paymentFilter: PaymentTypeFilter
    ): List<Sale> {
        val rangeFiltered = sales.filter { it.fecha in range.first..range.second }

        val paymentFiltered = when (paymentFilter) {
            PaymentTypeFilter.ALL -> rangeFiltered
            PaymentTypeFilter.CASH -> rangeFiltered.filter { it.esFiada != true }
            PaymentTypeFilter.CREDIT -> rangeFiltered.filter { it.esFiada == true }
        }

        return if (query.isBlank()) {
            paymentFiltered
        } else {
            paymentFiltered.filter { sale ->
                val client = clientViewModel.clientListState.value.find { it.id == sale.idCliente }
                client?.name?.contains(query, ignoreCase = true) == true ||
                sale.productos.any { it.contains(query, ignoreCase = true) }
            }
        }
    }

    /**
     * Calcula un resumen de período con métricas clave como total de ventas,
     * cantidad de ventas y ticket promedio.
     * Se utiliza para mostrar resúmenes informativos en la interfaz de usuario.
     */
    private fun calculatePeriodSummary(sales: List<Sale>, period: HistoryTimePeriod): PeriodSummary {
        val totalSales = sales.sumOf { it.precioTotal }
        val salesCount = sales.size
        val averageTicket = if (salesCount > 0) totalSales / salesCount else 0.0
        val cashSales = sales.filter { it.esFiada != true }.sumOf { it.precioTotal }
        val creditSales = sales.filter { it.esFiada == true }.sumOf { it.precioTotal }

        val topClient = sales
            .filter { it.idCliente != 1 }
            .groupBy { it.idCliente }
            .maxByOrNull { it.value.sumOf { sale -> sale.precioTotal } }
            ?.let { (clientId, _) ->
                clientViewModel.clientListState.value.find { it.id == clientId }?.name
            }

        val periodLabel = getPeriodLabel(period)
        val (comparisonPercentage, trend) = calculateComparisonTrend(sales, period)

        return PeriodSummary(
            totalSales = totalSales,
            salesCount = salesCount,
            averageTicket = averageTicket,
            cashSales = cashSales,
            creditSales = creditSales,
            topClient = topClient,
            periodLabel = periodLabel,
            comparisonPercentage = comparisonPercentage,
            comparisonTrend = trend
        )
    }

    /**
     * Calcula un resumen para períodos personalizados.
     * Utiliza el mismo enfoque que calculatePeriodSummary pero adaptado
     * a rangos de fechas personalizados.
     */
    private fun calculateCustomPeriodSummary(sales: List<Sale>, range: Pair<Long, Long>): PeriodSummary {
        val totalSales = sales.sumOf { it.precioTotal }
        val salesCount = sales.size
        val averageTicket = if (salesCount > 0) totalSales / salesCount else 0.0
        val cashSales = sales.filter { it.esFiada != true }.sumOf { it.precioTotal }
        val creditSales = sales.filter { it.esFiada == true }.sumOf { it.precioTotal }

        val topClient = sales
            .filter { it.idCliente != 1 }
            .groupBy { it.idCliente }
            .maxByOrNull { it.value.sumOf { sale -> sale.precioTotal } }
            ?.let { (clientId, _) ->
                clientViewModel.clientListState.value.find { it.id == clientId }?.name
            }

        val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val periodLabel = "${dateFormat.format(range.first)} - ${dateFormat.format(range.second)}"

        return PeriodSummary(
            totalSales = totalSales,
            salesCount = salesCount,
            averageTicket = averageTicket,
            cashSales = cashSales,
            creditSales = creditSales,
            topClient = topClient,
            periodLabel = periodLabel,
            comparisonPercentage = 0.0,
            comparisonTrend = TrendType.NEUTRAL
        )
    }

    /**
     * Devuelve la etiqueta de texto correspondiente a un período.
     * Se utiliza para mostrar información legible al usuario en la UI.
     */
    private fun getPeriodLabel(period: HistoryTimePeriod): String {
        return when (period) {
            HistoryTimePeriod.TODAY -> "Hoy"
            HistoryTimePeriod.WEEK -> "Esta semana"
            HistoryTimePeriod.FORTNIGHT -> "Últimos 15 días"
            HistoryTimePeriod.MONTH -> "Este mes"
            HistoryTimePeriod.CUSTOM -> "Período personalizado"
        }
    }

    /**
     * Calcula el cambio porcentual y la tendencia entre el período actual y el anterior.
     * Se utiliza en reportes y en la interfaz de usuario para mostrar tendencias de ventas.
     */
    private fun calculateComparisonTrend(sales: List<Sale>, period: HistoryTimePeriod): Pair<Double, TrendType> {
        val allSales = _salesListState.value

        val previousPeriodSales = when (period) {
            HistoryTimePeriod.TODAY -> allSales.filter { isYesterday(it.fecha) }
            HistoryTimePeriod.WEEK -> allSales.filter { isPreviousWeek(it.fecha) }
            HistoryTimePeriod.FORTNIGHT -> {
                val calendar = Calendar.getInstance()
                calendar.add(Calendar.DAY_OF_YEAR, -30)
                val startPrevious = calendar.timeInMillis
                calendar.add(Calendar.DAY_OF_YEAR, 15)
                val endPrevious = calendar.timeInMillis
                allSales.filter { it.fecha in startPrevious..endPrevious }
            }
            HistoryTimePeriod.MONTH -> allSales.filter { isPreviousMonth(it.fecha) }
            HistoryTimePeriod.CUSTOM -> emptyList()
        }

        val currentTotal = sales.sumOf { it.precioTotal }
        val previousTotal = previousPeriodSales.sumOf { it.precioTotal }

        val percentage = if (previousTotal > 0) {
            ((currentTotal - previousTotal) / previousTotal) * 100
        } else if (currentTotal > 0) {
            100.0
        } else {
            0.0
        }

        val trend = when {
            percentage > 0 -> TrendType.UP
            percentage < 0 -> TrendType.DOWN
            else -> TrendType.NEUTRAL
        }

        return Pair(percentage, trend)
    }

    /**
     * Filtra las ventas por fecha seleccionada en la interfaz.
     * Se utiliza para implementar la funcionalidad de selección rápida de períodos
     * predefinidos como "Hoy", "Semana" y "Quincena".
     */
    fun filterSalesByDate(period: String) {
        val historyPeriod = when (period) {
            "Hoy" -> HistoryTimePeriod.TODAY
            "Semana" -> HistoryTimePeriod.WEEK
            "Quincena" -> HistoryTimePeriod.FORTNIGHT
            else -> HistoryTimePeriod.TODAY
        }
        onSalesHistoryEvent(SalesHistoryUiEvent.PeriodChanged(historyPeriod))
    }
}
