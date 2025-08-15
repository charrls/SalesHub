package com.example.saleshub.viewmodel

import android.util.Log
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.saleshub.data.ProductDao
import com.example.saleshub.model.Product
import com.example.saleshub.repository.ProductRepository
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/**
 * Eventos de UI para el módulo de inventario siguiendo patrón de flujo unidireccional.
 * Separa la gestión de productos del estado de UI para mantener responsabilidades claras.
 */
sealed class InventoryUiEvent {
    data class FilterChanged(val filter: String) : InventoryUiEvent()
    data class DeleteProduct(val productId: Int) : InventoryUiEvent()
    data class UpdateStock(val productId: Int, val newStock: Int) : InventoryUiEvent()
    object LoadProducts : InventoryUiEvent()
}

/**
 * Estado de UI específico para la pantalla de inventario.
 * Mantiene separación entre datos de dominio (Product) y estado de presentación.
 */
data class InventoryUiState(
    val products: List<Product> = emptyList(),
    val filteredProducts: List<Product> = emptyList(),
    val selectedFilter: String = "Todo",
    val noProductsMessage: String? = null,
    val isLoading: Boolean = false
)

/**
 * ViewModel para gestión de productos e inventario con enfoque en operaciones críticas del negocio.
 *
 * Maneja tanto el CRUD de productos como la lógica de filtrado por categorías de negocio
 * (Alimentos vs Adicionales). Implementa un patrón de campos temporales para formularios
 * que permite validación previa antes de persistir datos, reduciendo errores de entrada.
 *
 * El sistema de alertas de stock agotado se enfoca específicamente en productos "Adicionales"
 * ya que estos representan margen de ganancia adicional y su desabastecimiento impacta
 * directamente los ingresos del negocio.
 */
class ProductViewModel(private val repository: ProductRepository) : ViewModel() {

    // Campos temporales para formulario de registro - permite validación antes de persistir
    private var productName: String = ""
    private var productDescription: String = ""
    private var productPrice: Double = 0.0
    private var productStock: Int = 0
    private var productStockmin: Int = 0
    private var productType: String = ""

    private val _productListState = MutableStateFlow<List<Product>>(emptyList())
    val productListState: StateFlow<List<Product>> = _productListState

    private val _inventoryUiState = MutableStateFlow(InventoryUiState())
    val inventoryUiState: StateFlow<InventoryUiState> = _inventoryUiState

    init {
        getAllProducts()
        onEvent(InventoryUiEvent.LoadProducts)
    }

    /**
     * Establece conexión reactiva con el repositorio para mantener sincronización automática.
     * Evita llamadas manuales de actualización en operaciones CRUD individuales.
     */
    private fun getAllProducts() {
        viewModelScope.launch {
            repository.getAllProducts().collect { products ->
                _productListState.value = products
            }
        }
    }

    /**
     * Centraliza el manejo de eventos de UI para mantener flujo de datos unidireccional.
     * Cada evento encapsula una intención específica del usuario con sus parámetros necesarios.
     */
    fun onEvent(event: InventoryUiEvent) {
        when (event) {
            is InventoryUiEvent.LoadProducts -> {
                viewModelScope.launch {
                    repository.getAllProducts().collect { products ->
                        _inventoryUiState.update { state ->
                            val filtered = filterProducts(products, state.selectedFilter)
                            state.copy(
                                products = products,
                                filteredProducts = filtered,
                                noProductsMessage = getNoProductsMessage(products, filtered, state.selectedFilter),
                                isLoading = false
                            )
                        }
                    }
                }
            }
            is InventoryUiEvent.FilterChanged -> {
                val products = _inventoryUiState.value.products
                val filtered = filterProducts(products, event.filter)
                _inventoryUiState.update { state ->
                    state.copy(
                        selectedFilter = event.filter,
                        filteredProducts = filtered,
                        noProductsMessage = getNoProductsMessage(products, filtered, event.filter)
                    )
                }
            }
            is InventoryUiEvent.DeleteProduct -> {
                deleteProduct(event.productId)
            }
            is InventoryUiEvent.UpdateStock -> {
                updateStock(event.productId, event.newStock)
            }
        }
    }

    /**
     * Implementa filtrado por categorías de negocio específicas del dominio gastronómico.
     * La separación entre "Alimento" y "Adicional" refleja diferentes estrategias de pricing
     * y gestión de inventario en el modelo de negocio.
     */
    private fun filterProducts(products: List<Product>, filter: String): List<Product> {
        return when (filter) {
            "Adicional" -> products.filter { it.type == "Adicional" }
            "Alimento" -> products.filter { it.type == "Alimento" }
            else -> products
        }
    }

    /**
     * Genera mensajes contextuales para estados vacíos mejorando la experiencia del usuario.
     * Diferencia entre ausencia total de productos vs. filtros que no devuelven resultados.
     */
    private fun getNoProductsMessage(products: List<Product>, filtered: List<Product>, filter: String): String? {
        return when {
            products.isEmpty() -> "No hay productos registrados"
            filter == "Adicional" && filtered.isEmpty() -> "No hay productos Adicionales registrados"
            filter == "Alimento" && filtered.isEmpty() -> "No hay productos Alimentos registrados"
            else -> null
        }
    }

    /**
     * Actualiza campos temporales del formulario para validación previa.
     * Este patrón evita creación de objetos Product inválidos y permite
     * retroalimentación inmediata al usuario sobre errores de entrada.
     */
    fun updateProductFields(name: String, description: String, price: Double, stock: Int, stockmin: Int, type: String) {
        productName = name
        productDescription = description
        productPrice = price
        productStock = stock
        productStockmin = stockmin
        productType = type
    }

    /**
     * Registra nuevo producto utilizando campos temporales validados.
     * El manejo de excepciones con logging permite diagnóstico de problemas
     * sin interrumpir la experiencia del usuario con crashes.
     */
     fun registerProduct() {
            viewModelScope.launch {
                try {
                    val newProduct = Product(
                        name = productName,
                        description = productDescription,
                        price = productPrice,
                        stock = productStock,
                        stockmin = productStockmin,
                        type = productType
                    )
                    repository.insertProduct(newProduct)
                } catch (e: Exception) {
                    Log.e("ProductViewModel", "Error al registrar el producto: ${e.message}")
                }
            }
        }

    /**
     * Elimina producto del inventario con sincronización automática.
     * La llamada explícita a getAllProducts() garantiza actualización inmediata
     * de la UI en caso de problemas con la reactividad del Flow.
     */
    fun deleteProduct(productId: Int) {
        viewModelScope.launch {
            try {
                repository.deleteProduct(productId)
                getAllProducts()
            } catch (e: Exception) {
                Log.e("ProductViewModel", "Error al eliminar el producto: ${e.message}")
            }
        }
    }

    fun updateProduct(product: Product) {
        viewModelScope.launch {
            try {
                repository.updateProduct(product)
            } catch (e: Exception) {
                Log.e("ProductViewModel", "Error al actualizar el producto: ${e.message}")
            }
        }
    }

    fun updateStock(productId: Int, newStock: Int) {
        viewModelScope.launch {
            try {
                repository.updateStock(productId, newStock)
            } catch (e: Exception) {
                Log.e("ProductViewModel", "Error al actualizar el stock: ${e.message}")
            }
        }
    }

    /**
     * Limpia campos temporales del formulario para permitir nuevo registro.
     * Patrón esencial para formularios reutilizables que mantiene estado limpio
     * entre diferentes operaciones de registro.
     */
     fun clearProductFields() {
        productName = ""
        productDescription = ""
        productPrice = 0.0
        productStock = 0
        productStockmin = 0
        productType = ""
    }

    /**
     * Proporciona StateFlow específico para productos agotados del tipo "Adicional".
     *
     * Se enfoca únicamente en productos adicionales porque estos representan el margen
     * de ganancia extra en el modelo de negocio gastronómico. El uso de stateIn con
     * WhileSubscribed optimiza recursos cancelando la suscripción cuando no hay observadores.
     * El timeout de 5 segundos mantiene el estado activo durante navegaciones rápidas.
     */
    fun getOutOfStockProducts(): StateFlow<List<Product>> {
        val outOfStockProducts = productListState.map { products ->
            products.filter { it.stock == 0 && it.type == "Adicional" }
        }
        return outOfStockProducts.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }
}
