package com.example.saleshub

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.rememberNavController
import com.example.saleshub.data.AppDatabase
import com.example.saleshub.repository.ProductRepository
import com.example.saleshub.repository.ClientRepository
import com.example.saleshub.ui.theme.SalesHubTheme
import com.example.saleshub.viewmodel.ProductViewModel
import com.example.saleshub.viewmodel.ClientViewModel
import com.example.saleshub.viewmodel.ProductViewModelFactory
import com.example.saleshub.viewmodel.ClientViewModelFactory
import com.example.saleshub.model.MainNavGraph
import com.example.saleshub.repository.SalesRepository
import com.example.saleshub.viewmodel.SalesViewModel
import com.example.saleshub.viewmodel.SalesViewModelFactory
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * Activity principal de la aplicación SaleHub.
 */
class MainActivity : ComponentActivity() {
    /**
     * Inicializa la aplicación configurando la cadena de dependencias desde el nivel
     * de datos hasta la presentación.
     *
     * La configuración sigue el patrón de inversión de dependencias:
     * Database -> Repository -> ViewModel -> UI.
     * Los ViewModels se crean con alcance de Activity para
     * compartir estado entre navegación de pantallas.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        configureSystemBars()

        setContent {
            SalesHubTheme {
                val navController = rememberNavController()

                // Configuración de la cadena de dependencias para el módulo de productos
                val productDao = AppDatabase.getDatabase(applicationContext).productDao()
                val productRepository = ProductRepository(productDao)
                val productViewModel: ProductViewModel = ViewModelProvider(
                    this,
                    ProductViewModelFactory(productRepository)
                )[ProductViewModel::class.java]

                Log.d("MainActivity", "ProductViewModel initialized: $productViewModel")

                // Configuración de la cadena de dependencias para el módulo de clientes
                val clientDao = AppDatabase.getDatabase(applicationContext).clientDao()
                val clientRepository = ClientRepository(clientDao)
                val clientViewModel: ClientViewModel = ViewModelProvider(
                    this,
                    ClientViewModelFactory(clientRepository, applicationContext)
                )[ClientViewModel::class.java]

                Log.d("MainActivity", "ClientViewModel initialized: $clientViewModel")

                // Configuración del módulo de ventas con dependencias cruzadas
                // SalesViewModel requiere acceso a clientViewModel y productViewModel para
                // operaciones transaccionales que afectan inventario y balance de clientes
                val salesDao = AppDatabase.getDatabase(applicationContext).salesDao()
                val salesRepository = SalesRepository(salesDao)
                val salesViewModel: SalesViewModel = ViewModelProvider(
                    this,
                    SalesViewModelFactory(salesRepository, clientViewModel, productViewModel)
                )[SalesViewModel::class.java]

                Log.d("MainActivity", "SalesViewModel initialized: $salesViewModel")

                // Inyección de ViewModels en el grafo de navegación para compartir estado
                MainNavGraph(
                    navController = navController,
                    productViewModel = productViewModel,
                    clientViewModel = clientViewModel,
                    salesViewModel = salesViewModel
                )
            }
        }
    }


    private fun configureSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val insetsController = WindowInsetsControllerCompat(window, window.decorView)

        window.statusBarColor = android.graphics.Color.WHITE
        insetsController.isAppearanceLightStatusBars = true

        window.navigationBarColor = android.graphics.Color.WHITE
        insetsController.isAppearanceLightNavigationBars = true
    }
}
