package com.example.saleshub.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.saleshub.model.Client
import com.example.saleshub.repository.ClientRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * Eventos de UI para el módulo de cuentas siguiendo el patrón de flujo de datos unidireccional.
 * Representa las interacciones del usuario que desencadenan cambios de estado en el ViewModel.
 */
sealed class AccountsUiEvent {
    data class FilterChanged(val filter: String) : AccountsUiEvent()
    data class DeleteClient(val clientId: Int) : AccountsUiEvent()
    object LoadClients : AccountsUiEvent()
}

/**
 * Estado de UI para la pantalla de cuentas conteniendo todos los datos necesarios para renderizado.
 * Utiliza patrón de clase de datos inmutable para garantizar actualizaciones de estado predecibles.
 */
data class AccountsUiState(
    val clients: List<Client> = emptyList(),
    val filteredClients: List<Client> = emptyList(),
    val selectedFilter: String = "Todo",
    val noClientsMessage: String? = null,
    val isLoading: Boolean = false
)

/**
 * ViewModel responsable de gestionar cuentas de clientes y límites de crédito.
 *
 * Maneja tanto operaciones individuales de clientes como reglas de negocio globales
 * como montos máximos de crédito y plazos de pago. Los límites globales se persisten
 * en SharedPreferences para mantener consistencia entre sesiones de la app y servir
 * como valores predeterminados para nuevos clientes.
 */
class ClientViewModel(
    private val repository: ClientRepository,
    context: Context
) : ViewModel() {

    // SharedPreferences para persistencia de límites globales - evita sobrecarga de BD para pares clave-valor simples
    private val sharedPreferences = context.getSharedPreferences("client_preferences", Context.MODE_PRIVATE)

    // Reglas de negocio globales aplicables a todos los nuevos clientes - expuestas públicamente para acceso desde configuración
    var globalMaxAmount = MutableStateFlow<Double?>(null)
    var globalMaxTerm = MutableStateFlow<Int?>(null)

    private val _clientListState = MutableStateFlow<List<Client>>(emptyList())
    val clientListState: StateFlow<List<Client>> = _clientListState

    private val _selectedClientState = MutableStateFlow<Client?>(null)
    val selectedClientState: StateFlow<Client?> = _selectedClientState

    private val _accountsUiState = MutableStateFlow(AccountsUiState())
    val accountsUiState: StateFlow<AccountsUiState> = _accountsUiState

    init {
        // Inicializar límites globales primero para garantizar que nuevos clientes hereden valores correctos
        loadStoredMaxValues()
        getAllClients()
        onEvent(AccountsUiEvent.LoadClients)
    }

    /**
     * Recupera y observa un cliente específico por ID.
     * Utiliza collect para mantener reactividad cuando los datos del cliente cambian.
     */
    fun getClientById(clientId: Int) {
        viewModelScope.launch {
            repository.getClientById(clientId).collect { client ->
                _selectedClientState.value = client
            }
        }
    }

    /**
     * Carga límites globales previamente almacenados desde SharedPreferences.
     * Estos valores sirven como reglas de negocio predeterminadas para gestión de crédito.
     */
    private fun loadStoredMaxValues() {
        globalMaxAmount.value = sharedPreferences.getFloat("maxAmount", 0.0f).toDouble()
        globalMaxTerm.value = sharedPreferences.getInt("maxTerm", 0)
    }

    /**
     * Establece conexión reactiva al repositorio de clientes.
     * Actualiza automáticamente la UI cuando ocurren cambios en la base de datos.
     */
    private fun getAllClients() {
        viewModelScope.launch {
            repository.getAllClients().collect { clients ->
                _clientListState.value = clients
            }
        }
    }

    /**
     * Procesa pago de cliente reduciendo su saldo pendiente.
     * Previene saldos negativos para mantener integridad de la lógica de negocio.
     */
    fun processPayment(clientId: Int, paymentAmount: Double) {
        viewModelScope.launch {
            val client = repository.getClientById(clientId).first()
            if (client != null) {
                val newBalance = client.balance!! - paymentAmount
                // Prevenir saldos negativos - los pagos no pueden exceder la deuda pendiente
                if (newBalance >= 0) {
                    updateBalance(clientId, newBalance)
                }
            }
        }
    }

    /**
     * Crea nuevo cliente con límites de crédito globales actuales como predeterminados.
     * Garantiza consistencia en la política de crédito para todas las cuentas nuevas.
     */
    fun registerClient(name: String, num: String, balance: Double) {
        val newClient = Client(
            name = name,
            phone = num,
            balance = balance,
            maxAmount = globalMaxAmount.value ?: 0.0,
            maxTerm = globalMaxTerm.value ?: 0
        )
        viewModelScope.launch { repository.insertClient(newClient) }
    }

    fun updateClient(client: Client) {
        viewModelScope.launch { repository.updateClient(client) }
    }

    fun updateBalance(clientId: Int, newBalance: Double) {
        viewModelScope.launch { repository.updateBalance(clientId, newBalance) }
    }

    fun updateTermMax(clientId: Int, newTermMax: Int) {
        viewModelScope.launch { repository.updateTermMax(clientId, newTermMax) }
    }

    fun deleteClient(clientId: Int) {
        viewModelScope.launch { repository.deleteClient(clientId) }
    }

    // Getters simples para reglas de negocio globales - utilizados por configuración y formularios de cliente
    fun getMaxTerm(): Int? = globalMaxTerm.value
    fun getMaxAmount(): Double? = globalMaxAmount.value

    /**
     * Actualiza políticas de crédito globales para todos los clientes existentes y futuros.
     * Persiste cambios en SharedPreferences para mantener consistencia entre reinicios de app.
     * Esta operación afecta políticas de gestión de crédito a nivel empresarial.
     */
    fun updateAllMaxAmountAndTerm(maxAmount: Double, maxTerm: Int) {
        viewModelScope.launch {
            repository.updateAllMaxAmountAndTerm(maxAmount, maxTerm)
            sharedPreferences.edit().apply {
                putFloat("maxAmount", maxAmount.toFloat())
                putInt("maxTerm", maxTerm)
                apply()
            }
            globalMaxAmount.value = maxAmount
            globalMaxTerm.value = maxTerm
        }
    }

    /**
     * Retorna clientes que han excedido sus límites de crédito individuales.
     * Utilizado para gestión de riesgo y supervisión de cobranza.
     */
    fun getClientsOverLimit(): Flow<List<Client>> {
        return clientListState.map { clients ->
            clients.filter { client ->
                client.balance!! > (client.maxAmount ?: Double.MAX_VALUE)
            }
        }
    }

    /**
     * Maneja eventos de UI utilizando patrón de flujo de datos unidireccional.
     * Centraliza lógica de gestión de estado para mantener actualizaciones predecibles de UI.
     */
    fun onEvent(event: AccountsUiEvent) {
        when (event) {
            is AccountsUiEvent.LoadClients -> {
                viewModelScope.launch {
                    repository.getAllClients().collect { clients ->
                        _accountsUiState.update { state ->
                            val filtered = filterClients(clients, state.selectedFilter)
                            state.copy(
                                clients = clients,
                                filteredClients = filtered,
                                noClientsMessage = getNoClientsMessage(clients, filtered, state.selectedFilter),
                                isLoading = false
                            )
                        }
                    }
                }
            }
            is AccountsUiEvent.FilterChanged -> {
                val clients = _accountsUiState.value.clients
                val filtered = filterClients(clients, event.filter)
                _accountsUiState.update { state ->
                    state.copy(
                        selectedFilter = event.filter,
                        filteredClients = filtered,
                        noClientsMessage = getNoClientsMessage(clients, filtered, event.filter)
                    )
                }
            }
            is AccountsUiEvent.DeleteClient -> {
                deleteClient(event.clientId)
            }
        }
    }

    /**
     * Aplica filtros de lógica de negocio basados en estado de deuda.
     * Soporta flujos de trabajo de gestión de deuda categorizando clientes.
     */
    private fun filterClients(clients: List<Client>, filter: String): List<Client> {
        return when (filter) {
            "Con deuda" -> clients.filter { it.balance!! > 0 }
            "Sin deuda" -> clients.filter { it.balance!! <= 0 }
            else -> clients
        }
    }

    /**
     * Genera mensajes contextuales para estados vacíos basados en filtro actual.
     * Mejora UX proporcionando retroalimentación clara cuando ningún dato coincide con la vista actual.
     */
    private fun getNoClientsMessage(clients: List<Client>, filtered: List<Client>, filter: String): String? {
        return when {
            clients.isEmpty() -> "No hay clientes registrados"
            filter == "Con deuda" && filtered.isEmpty() -> "No hay clientes con deuda"
            filter == "Sin deuda" && filtered.isEmpty() -> "No hay clientes sin deuda"
            else -> null
        }
    }
}
