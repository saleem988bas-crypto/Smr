package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class CoconutOrder(
    @DocumentId
    val orderId: String = "",
    val shopName: String = "",
    val villageName: String = "Pattikonda Town",
    val ownerName: String = "",
    val contactNumber: String = "",
    val bagCount: Int = 1,
    val coconutCount: Int = 50,
    val pricePerBag: Double = 1450.0,
    val totalPrice: Double = 1450.0,
    val deliveryAddress: String = "",
    val status: String = "Pending", // Pending, Dispatched, Delivered
    val createdAt: Timestamp? = null,
    val userId: String = ""
)
