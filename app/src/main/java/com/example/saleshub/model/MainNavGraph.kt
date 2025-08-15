package com.example.saleshub.model

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.saleshub.viewmodel.ProductViewModel
import com.example.saleshub.viewmodel.ClientViewModel
import com.example.saleshub.viewmodel.SalesViewModel
import com.example.saleshub.views.accountsmodule.ViewAccountsScreenContent
import com.example.saleshub.views.accountsmodule.DeadlinesScreen
import com.example.saleshub.views.accountsmodule.RegisterClientScreen
import com.example.saleshub.views.home.HomeScreen
import com.example.saleshub.views.inventorymodule.RegisterProductScreen
import com.example.saleshub.views.inventorymodule.ViewInventoryScreenContent
import com.example.saleshub.views.salesmodule.SalesHistoryScreen
import com.example.saleshub.views.salesmodule.SalesModuleScreen
import com.example.saleshub.views.salesmodule.RegisterSaleScreen
import com.example.saleshub.views.inventorymodule.EditProductScreen
import com.example.saleshub.views.inventorymodule.UpdateStockScreen
import com.example.saleshub.views.accountsmodule.EditClientScreen
import com.example.saleshub.views.accountsmodule.DebtPaymentScreen

/**
 * Configuración principal de navegación para la aplicación SaleHub.
 *
 * Implementa una arquitectura de navegación centralizada que facilita el mantenimiento
 * y la gestión de rutas. Los ViewModels se inyectan a nivel de grafo para garantizar
 * consistencia de estado entre pantallas relacionadas y optimizar el uso de memoria
 * mediante reutilización de instancias.
 *
 * @param navController Controlador de navegación principal
 * @param productViewModel ViewModel compartido para operaciones de inventario
 * @param clientViewModel ViewModel compartido para gestión de clientes
 * @param salesViewModel ViewModel compartido para operaciones de ventas
 */
@Composable
fun MainNavGraph(navController: NavHostController, productViewModel: ProductViewModel, clientViewModel: ClientViewModel, salesViewModel: SalesViewModel
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Home.route
    ) {

        // Pantalla principal del dashboard con acceso a métricas consolidadas
        composable(Screen.Home.route) {
            HomeScreen(navController, salesViewModel, productViewModel, clientViewModel)
        }

        // Módulos principales - Pantallas de entrada a cada funcionalidad
        composable(Screen.SalesModule.route) {
            SalesModuleScreen(navController, salesViewModel)
        }
        composable(Screen.AccountsModule.route) {
            ViewAccountsScreenContent(navController, clientViewModel)
        }

        // Pantallas secundarias del módulo de ventas
        // Inyección de múltiples ViewModels para operaciones transaccionales complejas
        composable(Screen.RegisterSale.route) {
            RegisterSaleScreen(navController, salesViewModel, clientViewModel, productViewModel)
        }
        composable(Screen.SalesHistory.route) {
            SalesHistoryScreen(navController, salesViewModel, clientViewModel, productViewModel)
        }

        // Pantallas secundarias del módulo de cuentas por cobrar
        composable(Screen.Deadlines.route) {
            DeadlinesScreen(navController, clientViewModel)
        }
        composable(Screen.RegisterClient.route) {
            RegisterClientScreen(navController, clientViewModel)
        }

        // Rutas parametrizadas para operaciones específicas de cliente
        // Utilizan argumentos de navegación para mantener tipado seguro
        composable("add_payment/{clientId}") { backStackEntry ->
            val clientId = backStackEntry.arguments?.getString("clientId")
            DebtPaymentScreen(navController, clientViewModel, clientId)
        }
        composable("edit_client/{clientId}") { backStackEntry ->
            val clientId = backStackEntry.arguments?.getString("clientId")
            EditClientScreen(
                navController = navController,
                AccountsViewModel = clientViewModel,
                clientId = clientId
            )
        }

        // Pantallas secundarias del módulo de inventario
        composable(Screen.viewInventoryContent.route) {
            ViewInventoryScreenContent(navController, productViewModel)
        }
        composable(Screen.RegisterProduct.route) {
            RegisterProductScreen(navController, productViewModel)
        }

        // Rutas parametrizadas para operaciones específicas de producto
        composable("edit_product/{productId}") { backStackEntry ->
            val productId = backStackEntry.arguments?.getString("productId")
            EditProductScreen(
                navController = navController,
                productViewModel = productViewModel,
                productId = productId
            )
        }

        /**
         * Ruta especializada para actualización de stock.
         * Convierte el ID a Int con valor por defecto para evitar crashes
         * en caso de argumentos malformados o ausentes.
         */
        composable("update_stock/{productId}") { backStackEntry ->
            val productId = backStackEntry.arguments?.getString("productId")?.toIntOrNull() ?: 0
            UpdateStockScreen(
                navController = navController,
                productViewModel = productViewModel,
                productId = productId
            )
        }
    }
}
