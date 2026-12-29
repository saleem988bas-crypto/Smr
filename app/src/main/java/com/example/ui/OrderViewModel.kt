package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CoconutOrder
import com.example.data.OrderRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class OrderViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = OrderRepository(application)

    val orders: StateFlow<List<CoconutOrder>> = repository.observeOrders()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val marketPrices: StateFlow<Map<String, Any>> = repository.observeMarketPrices()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = mapOf("pricePerBag" to 1450.0, "retailPrice" to 29.0)
        )

    fun updateMarketPrice(pricePerBag: Double) {
        viewModelScope.launch {
            repository.updateMarketPrice(pricePerBag)
        }
    }

    fun addOrder(
        shopName: String,
        villageName: String,
        ownerName: String,
        contactNumber: String,
        bagCount: Int,
        pricePerBag: Double,
        deliveryAddress: String,
        userId: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.addOrder(
                shopName = shopName,
                villageName = villageName,
                ownerName = ownerName,
                contactNumber = contactNumber,
                bagCount = bagCount,
                pricePerBag = pricePerBag,
                deliveryAddress = deliveryAddress,
                userId = userId
            )
            if (result.isSuccess) {
                onResult(true, null)
            } else {
                onResult(false, result.exceptionOrNull()?.localizedMessage ?: "Failed to place order")
            }
        }
    }

    fun updateStatus(orderId: String, newStatus: String) {
        viewModelScope.launch {
            repository.updateOrderStatus(orderId, newStatus)
        }
    }

    fun deleteOrder(orderId: String) {
        viewModelScope.launch {
            repository.deleteOrder(orderId)
        }
    }
}
