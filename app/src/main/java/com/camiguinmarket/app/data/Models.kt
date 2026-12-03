package com.camiguinmarket.app.data

import io.appwrite.models.Row

data class SessionUser(
    val id: String,
    val name: String,
    val email: String,
    val emailVerified: Boolean,
    val role: String = "buyer"
)

data class Category(
    val id: String,
    val name: String,
    val icon: String = "",
    val sortOrder: Int = 0
)

data class Product(
    val id: String,
    val sellerId: String,
    val sellerName: String,
    val title: String,
    val description: String,
    val price: Double,
    val categoryId: String,
    val categoryName: String,
    val stock: Int,
    val images: List<String>,
    val expiryAt: String?,
    val status: String,
    val pickupLabel: String,
    val createdAt: String
) {
    val cover: String get() = images.firstOrNull().orEmpty()
    val inStock: Boolean get() = stock > 0 && status == "active"
}

data class CartLine(
    val id: String,
    val productId: String,
    val title: String,
    val price: Double,
    val quantity: Int,
    val image: String,
    val stock: Int,
    val sellerId: String
) {
    val subtotal: Double get() = price * quantity
}

data class OrderSummary(
    val id: String,
    val buyerId: String,
    val sellerId: String,
    val sellerName: String,
    val total: Double,
    val status: String,
    val paymentMethod: String,
    val paymentStatus: String,
    val pickupLabel: String,
    val createdAt: String,
    val itemCount: Int
)

data class ChatThread(
    val id: String,
    val productId: String,
    val productTitle: String,
    val buyerId: String,
    val sellerId: String,
    val peerName: String,
    val lastMessage: String,
    val unread: Int,
    val updatedAt: String
)

data class ChatMessage(
    val id: String,
    val senderId: String,
    val text: String,
    val imageUrl: String,
    val seen: Boolean,
    val createdAt: String
)

data class AppNotification(
    val id: String,
    val title: String,
    val body: String,
    val type: String,
    val read: Boolean,
    val createdAt: String
)

data class PickupPin(
    val label: String,
    val latitude: Double,
    val longitude: Double,
    val notes: String
)

data class StorageStat(
    val provider: String,
    val usedMb: Double,
    val capacityMb: Double,
    val creditsUsed: Double,
    val creditsCapacity: Double,
    val refreshedAt: String
) {
    val percent: Float
        get() = if (capacityMb <= 0.0) 0f else ((usedMb / capacityMb) * 100.0).toFloat().coerceIn(0f, 100f)
}

data class CleanupCandidate(
    val id: String,
    val type: String,
    val label: String,
    val eligibleAt: String
)

// Appwrite Rows expose their payload through `data`.
fun Row<Map<String, Any>>.text(key: String): String = (data[key] as? String).orEmpty()
fun Row<Map<String, Any>>.number(key: String): Double = (data[key] as? Number)?.toDouble() ?: 0.0
fun Row<Map<String, Any>>.integer(key: String): Int = (data[key] as? Number)?.toInt() ?: 0
fun Row<Map<String, Any>>.flag(key: String): Boolean = data[key] as? Boolean ?: false
fun Row<Map<String, Any>>.stringList(key: String): List<String> =
    (data[key] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
