package com.camiguinmarket.app.data

import android.content.Context
import android.net.Uri
import com.camiguinmarket.app.BuildConfig
import io.appwrite.Client
import io.appwrite.ID
import io.appwrite.Query
import io.appwrite.models.Row
import io.appwrite.services.Account
import io.appwrite.services.Functions
import io.appwrite.services.Storage
import io.appwrite.services.TablesDB
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class AppwriteService(context: Context) {

    private val appContext = context.applicationContext

    val client: Client = Client(appContext)
        .setEndpoint(BuildConfig.APPWRITE_ENDPOINT)
        .setProject(BuildConfig.APPWRITE_PROJECT_ID)

    private val account = Account(client)
    private val tables = TablesDB(client)
    @Suppress("unused")
    private val storage = Storage(client)
    private val functions = Functions(client)

    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .build()

    private val db = BuildConfig.APPWRITE_DATABASE_ID
    private val profiles = "profiles"
    private val sellers = "seller_profiles"
    private val categories = "categories"
    private val products = "products"
    private val carts = "cart_items"
    private val orders = "orders"
    private val orderItems = "order_items"
    private val payments = "payments"
    private val conversations = "conversations"
    private val messages = "messages"
    private val notifications = "notifications"
    private val reports = "reports"
    private val announcements = "announcements"

    // ---------------------------------------------------------------- auth

    suspend fun restoreSession(): SessionUser? = runCatching {
        val user = account.get()
        val profile = runCatching { tables.getRow(db, profiles, user.id) }.getOrNull()
        SessionUser(
            id = user.id,
            name = user.name.ifBlank { profile?.text("displayName").orEmpty() },
            email = user.email,
            emailVerified = user.emailVerification,
            role = profile?.text("role").orEmpty().ifBlank { "buyer" }
        )
    }.getOrNull()

    suspend fun register(name: String, email: String, password: String): SessionUser {
        val user = account.create(
            userId = ID.unique(),
            email = email.trim(),
            password = password,
            name = name.trim()
        )
        account.createEmailPasswordSession(email = email.trim(), password = password)
        runCatching {
            tables.createRow(
                databaseId = db,
                tableId = profiles,
                rowId = user.id,
                data = mapOf(
                    "userId" to user.id,
                    "displayName" to name.trim(),
                    "email" to email.trim(),
                    "role" to "buyer",
                    "phone" to "",
                    "address" to ""
                )
            )
        }
        return SessionUser(user.id, name.trim(), email.trim(), false, "buyer")
    }

    suspend fun login(email: String, password: String): SessionUser {
        account.createEmailPasswordSession(email = email.trim(), password = password)
        return restoreSession() ?: error("Login succeeded but the session could not be read.")
    }

    suspend fun logout() {
        runCatching { account.deleteSession("current") }
    }

    suspend fun sendVerificationEmail() {
        account.createVerification("https://camiguinmarket.app/verify")
    }

    suspend fun sendPasswordRecovery(email: String) {
        account.createRecovery(email.trim(), "https://camiguinmarket.app/reset")
    }

    suspend fun updateProfile(name: String, phone: String? = null, address: String? = null) {
        val user = account.get()
        account.updateName(name.trim())
        val data = mutableMapOf<String, Any>("displayName" to name.trim())
        if (phone != null) data["phone"] = phone.trim()
        if (address != null) data["address"] = address.trim()
        tables.updateRow(
            databaseId = db,
            tableId = profiles,
            rowId = user.id,
            data = data
        )
    }

    suspend fun updatePassword(current: String, next: String) {
        account.updatePassword(next, current)
    }

    // ------------------------------------------------------------ catalogue

    suspend fun listCategories(): List<Category> = withContext(Dispatchers.IO) {
        tables.listRows(db, categories, queries = listOf(Query.orderAsc("sortOrder"), Query.limit(100)))
            .rows.map { Category(it.id, it.text("name"), it.text("icon"), it.integer("sortOrder")) }
    }

    suspend fun listProducts(
        categoryId: String? = null,
        search: String? = null,
        sort: String = "newest"
    ): List<Product> = withContext(Dispatchers.IO) {
        val queries = mutableListOf(Query.equal("status", "active"), Query.limit(60))
        if (!categoryId.isNullOrBlank()) queries += Query.equal("categoryId", categoryId)
        if (!search.isNullOrBlank()) queries += Query.search("title", search.trim())
        when (sort) {
            "price_asc" -> queries += Query.orderAsc("price")
            "price_desc" -> queries += Query.orderDesc("price")
            else -> queries += Query.orderDesc("\$createdAt")
        }
        tables.listRows(db, products, queries = queries).rows.map { it.toProduct() }
    }

    suspend fun listSellerProducts(sellerId: String): List<Product> = withContext(Dispatchers.IO) {
        tables.listRows(
            db, products,
            queries = listOf(Query.equal("sellerId", sellerId), Query.orderDesc("\$createdAt"), Query.limit(100))
        ).rows.map { it.toProduct() }
    }

    suspend fun getProduct(id: String): Product = withContext(Dispatchers.IO) {
        tables.getRow(db, products, id).toProduct()
    }

    suspend fun saveProduct(product: Product, editing: Boolean): Product = withContext(Dispatchers.IO) {
        val data = mapOf(
            "sellerId" to product.sellerId,
            "sellerName" to product.sellerName,
            "title" to product.title,
            "description" to product.description,
            "price" to product.price,
            "categoryId" to product.categoryId,
            "categoryName" to product.categoryName,
            "stock" to product.stock,
            "images" to product.images.take(5),
            "expiryAt" to (product.expiryAt ?: ""),
            "status" to product.status,
            "pickupLabel" to product.pickupLabel
        )
        val row = if (editing) {
            tables.updateRow(db, products, product.id, data)
        } else {
            tables.createRow(db, products, ID.unique(), data)
        }
        row.toProduct()
    }

    suspend fun deleteProduct(id: String) {
        tables.deleteRow(db, products, id)
    }

    suspend fun uploadProductImage(uri: Uri): String = withContext(Dispatchers.IO) {
        if (BuildConfig.CLOUDINARY_UPLOAD_PRESET.isBlank()) {
            error("Cloudinary upload preset is missing. Add CLOUDINARY_UPLOAD_PRESET to .env (unsigned preset).")
        }
        val bytes = appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Could not read the selected image.")
        require(bytes.size <= 8 * 1024 * 1024) { "Image must be 8 MB or smaller." }
        val mime = appContext.contentResolver.getType(uri) ?: "image/jpeg"
        require(mime.startsWith("image/")) { "Only image uploads are allowed." }

        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("upload_preset", BuildConfig.CLOUDINARY_UPLOAD_PRESET)
            .addFormDataPart(
                "file", "product.jpg",
                bytes.toRequestBody(mime.toMediaType())
            )
            .build()
        val request = Request.Builder()
            .url("https://api.cloudinary.com/v1_1/${BuildConfig.CLOUDINARY_CLOUD_NAME}/image/upload")
            .post(body)
            .build()
        http.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) error("Cloudinary upload failed (${response.code}): $text")
            JSONObject(text).getString("secure_url")
        }
    }

    // ----------------------------------------------------------------- cart

    suspend fun cart(userId: String): List<CartLine> = withContext(Dispatchers.IO) {
        tables.listRows(
            db, carts,
            queries = listOf(Query.equal("buyerId", userId), Query.orderDesc("\$createdAt"), Query.limit(100))
        ).rows.map {
            CartLine(
                id = it.id,
                productId = it.text("productId"),
                title = it.text("title"),
                price = it.number("price"),
                quantity = it.integer("quantity").coerceAtLeast(1),
                image = it.text("image"),
                stock = it.integer("stock"),
                sellerId = it.text("sellerId")
            )
        }
    }

    suspend fun addToCart(userId: String, product: Product): List<CartLine> = withContext(Dispatchers.IO) {
        val existing = tables.listRows(
            db, carts,
            queries = listOf(Query.equal("buyerId", userId), Query.equal("productId", product.id), Query.limit(1))
        ).rows.firstOrNull()
        if (existing != null) {
            val next = (existing.integer("quantity") + 1).coerceAtMost(product.stock)
            tables.updateRow(db, carts, existing.id, mapOf("quantity" to next))
        } else {
            tables.createRow(
                db, carts, ID.unique(),
                mapOf(
                    "buyerId" to userId,
                    "productId" to product.id,
                    "title" to product.title,
                    "price" to product.price,
                    "quantity" to 1,
                    "image" to product.cover,
                    "stock" to product.stock,
                    "sellerId" to product.sellerId
                )
            )
        }
        cart(userId)
    }

    suspend fun setCartQuantity(userId: String, line: CartLine, quantity: Int): List<CartLine> =
        withContext(Dispatchers.IO) {
            if (quantity <= 0) tables.deleteRow(db, carts, line.id)
            else tables.updateRow(db, carts, line.id, mapOf("quantity" to quantity.coerceAtMost(line.stock)))
            cart(userId)
        }

    suspend fun removeCartLine(lineId: String) {
        tables.deleteRow(db, carts, lineId)
    }

    // --------------------------------------------------------------- orders

    suspend fun placeOrder(
        userId: String,
        lines: List<CartLine>,
        paymentMethod: String,
        gcashReference: String,
        proofUrl: String,
        pickupLabel: String
    ): String = withContext(Dispatchers.IO) {
        require(lines.isNotEmpty()) { "Your cart is empty." }
        val total = lines.sumOf { it.subtotal }
        val sellerId = lines.first().sellerId
        val orderId = ID.unique()
        tables.createRow(
            db, orders, orderId,
            mapOf(
                "buyerId" to userId,
                "sellerId" to sellerId,
                "total" to total,
                "status" to "pending",
                "paymentMethod" to paymentMethod,
                "paymentStatus" to if (paymentMethod == "gcash") "awaiting_verification" else "unpaid",
                "pickupLabel" to pickupLabel,
                "itemCount" to lines.sumOf { it.quantity },
                "dispute" to false
            )
        )
        lines.forEach { line ->
            tables.createRow(
                db, orderItems, ID.unique(),
                mapOf(
                    "orderId" to orderId,
                    "productId" to line.productId,
                    "title" to line.title,
                    "price" to line.price,
                    "quantity" to line.quantity,
                    "image" to line.image,
                    "sellerId" to line.sellerId
                )
            )
            runCatching {
                val product = tables.getRow(db, products, line.productId)
                tables.updateRow(
                    db, products, line.productId,
                    mapOf("stock" to (product.integer("stock") - line.quantity).coerceAtLeast(0))
                )
            }
        }
        if (paymentMethod == "gcash") {
            tables.createRow(
                db, payments, ID.unique(),
                mapOf(
                    "orderId" to orderId,
                    "buyerId" to userId,
                    "method" to "gcash",
                    "reference" to gcashReference.trim(),
                    "proofUrl" to proofUrl,
                    "status" to "awaiting_verification",
                    "amount" to total
                )
            )
        }
        lines.forEach { runCatching { tables.deleteRow(db, carts, it.id) } }
        runCatching {
            executeFunction(
                "send-notification",
                JSONObject().put("userId", sellerId).put("title", "New order")
                    .put("body", "You received a new order worth ₱%.2f".format(total)).put("type", "order").toString()
            )
        }
        orderId
    }

    suspend fun buyerOrders(userId: String): List<OrderSummary> = withContext(Dispatchers.IO) {
        tables.listRows(
            db, orders,
            queries = listOf(Query.equal("buyerId", userId), Query.orderDesc("\$createdAt"), Query.limit(100))
        ).rows.map { it.toOrder() }
    }

    suspend fun sellerOrders(sellerId: String): List<OrderSummary> = withContext(Dispatchers.IO) {
        tables.listRows(
            db, orders,
            queries = listOf(Query.equal("sellerId", sellerId), Query.orderDesc("\$createdAt"), Query.limit(100))
        ).rows.map { it.toOrder() }
    }

    suspend fun updateOrderStatus(orderId: String, status: String) {
        executeFunction(
            "order-actions",
            JSONObject().put("action", "update_status")
                .put("orderId", orderId)
                .put("status", status)
                .toString()
        )
    }

    suspend fun verifyPayment(orderId: String, approve: Boolean, note: String) {
        executeFunction(
            "order-actions",
            JSONObject().put("action", "verify_payment")
                .put("orderId", orderId)
                .put("approve", approve)
                .put("note", note)
                .toString()
        )
    }

    // ----------------------------------------------------------------- chat

    suspend fun conversations(userId: String): List<ChatThread> = withContext(Dispatchers.IO) {
        tables.listRows(
            db, conversations,
            queries = listOf(Query.equal("buyerId", userId), Query.orderDesc("updatedAt"), Query.limit(100))
        ).rows.map { it.toThread() }
    }

    suspend fun sellerConversations(sellerId: String): List<ChatThread> = withContext(Dispatchers.IO) {
        tables.listRows(
            db, conversations,
            queries = listOf(Query.equal("sellerId", sellerId), Query.orderDesc("updatedAt"), Query.limit(100))
        ).rows.map { it.toThread() }
    }

    suspend fun openConversation(
        buyerId: String,
        sellerId: String,
        productId: String,
        productTitle: String,
        buyerName: String
    ): String = withContext(Dispatchers.IO) {
        val existing = tables.listRows(
            db, conversations,
            queries = listOf(
                Query.equal("buyerId", buyerId),
                Query.equal("sellerId", sellerId),
                Query.equal("productId", productId),
                Query.limit(1)
            )
        ).rows.firstOrNull()
        if (existing != null) return@withContext existing.id
        val id = ID.unique()
        tables.createRow(
            db, conversations, id,
            mapOf(
                "productId" to productId,
                "productTitle" to productTitle,
                "buyerId" to buyerId,
                "sellerId" to sellerId,
                "buyerName" to buyerName,
                "lastMessage" to "",
                "unreadBuyer" to 0,
                "unreadSeller" to 0,
                "updatedAt" to java.time.Instant.now().toString()
            )
        )
        id
    }

    suspend fun messages(conversationId: String): List<ChatMessage> = withContext(Dispatchers.IO) {
        tables.listRows(
            db, messages,
            queries = listOf(Query.equal("conversationId", conversationId), Query.orderAsc("\$createdAt"), Query.limit(200))
        ).rows.map {
            ChatMessage(it.id, it.text("senderId"), it.text("text"), it.text("imageUrl"), it.flag("seen"), it.text("\$createdAt"))
        }
    }

    suspend fun sendMessage(conversationId: String, userId: String, text: String, imageUrl: String = "") {
        require(text.isNotBlank() || imageUrl.isNotBlank()) { "Message is empty." }
        tables.createRow(
            db, messages, ID.unique(),
            mapOf(
                "conversationId" to conversationId,
                "senderId" to userId,
                "text" to text.trim(),
                "imageUrl" to imageUrl,
                "seen" to false
            )
        )
        tables.updateRow(
            db, conversations, conversationId,
            mapOf("lastMessage" to text.trim().ifBlank { "Photo" }, "updatedAt" to java.time.Instant.now().toString())
        )
    }

    suspend fun markMessagesSeen(conversationId: String, userId: String) {
        tables.listRows(
            db, messages,
            queries = listOf(Query.equal("conversationId", conversationId), Query.equal("seen", false), Query.limit(100))
        ).rows.filter { it.text("senderId") != userId }.forEach {
            runCatching { tables.updateRow(db, messages, it.id, mapOf("seen" to true)) }
        }
    }

    suspend fun deleteMessage(messageId: String) {
        tables.deleteRow(db, messages, messageId)
    }

    // -------------------------------------------------------- notifications

    suspend fun notifications(userId: String): List<AppNotification> = withContext(Dispatchers.IO) {
        tables.listRows(
            db, notifications,
            queries = listOf(Query.equal("userId", userId), Query.orderDesc("\$createdAt"), Query.limit(100))
        ).rows.map {
            AppNotification(it.id, it.text("title"), it.text("body"), it.text("type"), it.flag("read"), it.text("\$createdAt"))
        }
    }

    suspend fun markNotificationRead(id: String) {
        tables.updateRow(db, notifications, id, mapOf("read" to true))
    }

    // ------------------------------------------------------------- pickup

    suspend fun sellerPickup(sellerId: String): PickupPin? = runCatching {
        val row = tables.getRow(db, sellers, sellerId)
        PickupPin(row.text("pickupLabel"), row.number("latitude"), row.number("longitude"), row.text("pickupNotes"))
    }.getOrNull()

    suspend fun saveSellerPickup(
        sellerId: String,
        storeName: String,
        label: String,
        latitude: Double,
        longitude: Double,
        notes: String
    ) {
        val data = mapOf(
            "userId" to sellerId,
            "storeName" to storeName.trim(),
            "pickupLabel" to label.trim(),
            "latitude" to latitude,
            "longitude" to longitude,
            "pickupNotes" to notes.trim(),
            "status" to "active"
        )
        runCatching { tables.updateRow(db, sellers, sellerId, data) }
            .onFailure { tables.createRow(db, sellers, sellerId, data) }
    }

    // --------------------------------------------------------------- admin

    suspend fun runAdminAction(action: String, payload: JSONObject = JSONObject()): JSONObject =
        withContext(Dispatchers.IO) {
            val body = JSONObject().put("action", action).put("data", payload)
            JSONObject(executeFunction("admin-action", body.toString()))
        }

    suspend fun reports(): List<Pair<String, String>> = withContext(Dispatchers.IO) {
        tables.listRows(db, reports, queries = listOf(Query.orderDesc("\$createdAt"), Query.limit(100)))
            .rows.map { it.id to "${it.text("reason")} — ${it.text("details")}" }
    }

    suspend fun announcements(): List<Pair<String, String>> = withContext(Dispatchers.IO) {
        tables.listRows(db, announcements, queries = listOf(Query.orderDesc("\$createdAt"), Query.limit(50)))
            .rows.map { it.id to it.text("title") }
    }

    // ------------------------------------------------------------- storage

    suspend fun storageStats(): List<StorageStat> = withContext(Dispatchers.IO) {
        val raw = executeFunction("storage-monitor", "{}")
        val array = if (raw.trim().startsWith("[")) JSONArray(raw) else JSONArray().put(JSONObject(raw))
        buildList {
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                add(
                    StorageStat(
                        provider = item.optString("provider", "unknown"),
                        usedMb = item.optDouble("usedMb", 0.0),
                        capacityMb = item.optDouble("capacityMb", 0.0),
                        creditsUsed = item.optDouble("creditsUsed", 0.0),
                        creditsCapacity = item.optDouble("creditsCapacity", 0.0),
                        refreshedAt = item.optString("refreshedAt", "")
                    )
                )
            }
        }
    }

    suspend fun cleanupPreview(): List<CleanupCandidate> = withContext(Dispatchers.IO) {
        val raw = executeFunction("data-cleanup", JSONObject().put("mode", "preview").toString())
        val array = JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                add(
                    CleanupCandidate(
                        item.optString("id"),
                        item.optString("type"),
                        item.optString("label"),
                        item.optString("eligibleAt")
                    )
                )
            }
        }
    }

    suspend fun cleanupExecute(ids: List<String>, cancel: Boolean): JSONObject = withContext(Dispatchers.IO) {
        JSONObject(
            executeFunction(
                "data-cleanup",
                JSONObject()
                    .put("mode", if (cancel) "cancel" else "execute")
                    .put("ids", JSONArray(ids))
                    .toString()
            )
        )
    }

    private suspend fun executeFunction(id: String, body: String): String = withTimeout(20000L) {
        val execution = functions.createExecution(functionId = id, body = body)
        execution.responseBody.orEmpty().ifBlank { "{}" }
    }

    suspend fun routeDirections(fromLat: Double, fromLng: Double, toLat: Double, toLng: Double, profile: String = "driving-car"): RouteResult? = withTimeout(20000L) {
        val fromObj = JSONObject().put("lat", fromLat).put("lng", fromLng)
        val toObj = JSONObject().put("lat", toLat).put("lng", toLng)
        val body = JSONObject()
        body.put("from", fromObj)
        body.put("to", toObj)
        body.put("profile", profile)
        val raw = executeFunction("route-directions", body.toString())
        try {
            val obj = JSONObject(raw)
            if (obj.getBoolean("ok")) {
                val points = obj.getJSONArray("points")
                val latlngs = mutableListOf<Pair<Double, Double>>()
                for (i in 0 until points.length()) {
                    val p = points.getJSONObject(i)
                    latlngs.add(Pair(p.getDouble("lat"), p.getDouble("lng")))
                }
                val steps = mutableListOf<String>()
                val stepsArray = obj.optJSONArray("steps")
                if (stepsArray != null) {
                    for (i in 0 until stepsArray.length()) {
                        val step = stepsArray.optString(i)
                        if (step.isNotBlank()) steps.add(step)
                    }
                }
                return@withTimeout RouteResult(
                    ok = true,
                    distanceMeters = obj.optInt("distanceMeters", 0),
                    durationSeconds = obj.optInt("durationSeconds", 0),
                    points = latlngs,
                    steps = steps
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        null
    }

    data class RouteResult(
        val ok: Boolean,
        val distanceMeters: Int,
        val durationSeconds: Int,
        val points: List<Pair<Double, Double>>,
        val steps: List<String>
    )

    // ------------------------------------------------------------- mapping

    private fun Row<Map<String, Any>>.toProduct() = Product(
        id = id,
        sellerId = text("sellerId"),
        sellerName = text("sellerName"),
        title = text("title"),
        description = text("description"),
        price = number("price"),
        categoryId = text("categoryId"),
        categoryName = text("categoryName"),
        stock = integer("stock"),
        images = stringList("images"),
        expiryAt = text("expiryAt").ifBlank { null },
        status = text("status").ifBlank { "active" },
        pickupLabel = text("pickupLabel"),
        createdAt = text("\$createdAt")
    )

    private fun Row<Map<String, Any>>.toOrder() = OrderSummary(
        id = id,
        buyerId = text("buyerId"),
        sellerId = text("sellerId"),
        sellerName = text("sellerName"),
        total = number("total"),
        status = text("status"),
        paymentMethod = text("paymentMethod"),
        paymentStatus = text("paymentStatus"),
        pickupLabel = text("pickupLabel"),
        createdAt = text("\$createdAt"),
        itemCount = integer("itemCount")
    )

    private fun Row<Map<String, Any>>.toThread() = ChatThread(
        id = id,
        productId = text("productId"),
        productTitle = text("productTitle"),
        buyerId = text("buyerId"),
        sellerId = text("sellerId"),
        peerName = text("buyerName").ifBlank { text("sellerName") },
        lastMessage = text("lastMessage"),
        unread = integer("unreadBuyer") + integer("unreadSeller"),
        updatedAt = text("updatedAt")
    )
}
