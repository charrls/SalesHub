package com.example.saleshub.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class HomeViewModelFactory(
    private val salesViewModel: SalesViewModel,
    private val productViewModel: ProductViewModel,
    private val clientViewModel: ClientViewModel
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return HomeViewModel(salesViewModel, productViewModel, clientViewModel) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
