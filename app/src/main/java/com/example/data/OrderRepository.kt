package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class OrderRepository(context: Context) {
    private val TAG = "OrderRepository"
    private val dbId = context.getString(R.string.firestore_database_id)
    private val firestore = FirebaseFirestore.getInstance(dbId)
    private val ordersCollection = firestore.collection("orders")
    private val marketDocRef = firestore.collection("settings").document("market_prices")

    fun observeOrders(): Flow<List<CoconutOrder>> = callbackFlow {
        val listener = ordersCollection
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "Listen failed", error)
                    return@addSnapshotListener
                }
                val orders = snapshot?.documents?.mapNotNull { doc ->
                    try {
                        doc.toObject(CoconutOrder::class.java)?.copy(orderId = doc.id)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error mapping order doc", e)
                        null
                    }
                } ?: emptyList()
                trySend(orders)
            }
        awaitClose { listener.remove() }
    }

    fun observeMarketPrices(): Flow<Map<String, Any>> = callbackFlow {
        val listener = marketDocRef.addSnapshotListener { snapshot, error ->
            if (error != null || snapshot == null || !snapshot.exists()) {
                trySend(mapOf("pricePerBag" to 1450.0, "retailPrice" to 30.0))
                return@addSnapshotListener
            }
            val data = snapshot.data ?: mapOf("pricePerBag" to 1450.0, "retailPrice" to 30.0)
            trySend(data)
        }
        awaitClose { listener.remove() }
    }

    suspend fun updateMarketPrice(pricePerBag: Double): Result<Unit> {
        return try {
            val retailPrice = pricePerBag / 50.0
            val data = mapOf(
                "pricePerBag" to pricePerBag,
                "retailPrice" to retailPrice,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            marketDocRef.set(data).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update market price", e)
            Result.failure(e)
        }
    }

    suspend fun addOrder(
        shopName: String,
        villageName: String,
        ownerName: String,
        contactNumber: String,
        bagCount: Int,
        pricePerBag: Double,
        deliveryAddress: String,
        userId: String
    ): Result<Unit> {
        return try {
            val coconutCount = bagCount * 50
            val totalPrice = bagCount * pricePerBag
            val orderMap = mapOf(
                "shopName" to shopName,
                "villageName" to villageName,
                "ownerName" to ownerName,
                "contactNumber" to contactNumber,
                "bagCount" to bagCount,
                "coconutCount" to coconutCount,
                "pricePerBag" to pricePerBag,
                "totalPrice" to totalPrice,
                "deliveryAddress" to deliveryAddress,
                "status" to "Pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "userId" to userId
            )
            ordersCollection.add(orderMap).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to add order", e)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(orderId: String, newStatus: String): Result<Unit> {
        return try {
            ordersCollection.document(orderId).update("status", newStatus).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update order status", e)
            Result.failure(e)
        }
    }

    suspend fun deleteOrder(orderId: String): Result<Unit> {
        return try {
            ordersCollection.document(orderId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to delete order", e)
            Result.failure(e)
        }
    }
}
