package com.camiguinmarket.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.camiguinmarket.app.data.AppNotification
import com.camiguinmarket.app.data.AppwriteService
import com.camiguinmarket.app.data.CartLine
import com.camiguinmarket.app.data.Category
import com.camiguinmarket.app.data.ChatMessage
import com.camiguinmarket.app.data.ChatThread
import com.camiguinmarket.app.data.CleanupCandidate
import com.camiguinmarket.app.data.OrderSummary
import com.camiguinmarket.app.data.PickupPin
import com.camiguinmarket.app.data.Product
import com.camiguinmarket.app.data.SessionUser
import com.camiguinmarket.app.data.StorageStat
import com.onesignal.OneSignal
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject

data class HomeState(
    val loading: Boolean = false,
    val products: List<Product> = emptyList(),
    val categories: List<Category> = emptyList(),
    val error: String? = null,
    val categoryId: String? = null,
    val sort: String = "newest"
)

data class SearchState(
    val query: String = "",
    val loading: Boolean = false,
    val results: List<Product> = emptyList(),
    val error: String? = null
)

data class CartState(
    val loading: Boolean = false,
    val lines: List<CartLine> = emptyList(),
    val error: String? = null
)

data class OrdersState(
    val loading: Boolean = false,
    val orders: List<OrderSummary> = emptyList(),
    val error: String? = null,
    val sellerMode: Boolean = false
)

data class ChatListState(
    val loading: Boolean = false,
    val threads: List<ChatThread> = emptyList(),
    val error: String? = null
)

data class ChatRoomState(
    val loading: Boolean = false,
    val messages: List<ChatMessage> = emptyList(),
    val conversationId: String = "",
    val title: String = "",
    val error: String? = null
)

data class StorefrontState(
    val loading: Boolean = false,
    val products: List<Product> = emptyList(),
    val sellerName: String = "",
    val error: String? = null
)

data class SellerState(
    val loading: Boolean = false,
    val products: List<Product> = emptyList(),
    val orders: List<OrderSummary> = emptyList(),
    val pickup: PickupPin? = null,
    val error: String? = null,
    val saving: Boolean = false
)

data class StorageState(
    val loading: Boolean = false,
    val stats: List<StorageStat> = emptyList(),
    val candidates: List<CleanupCandidate> = emptyList(),
    val error: String? = null,
    val message: String? = null
)

data class AdminState(
    val loading: Boolean = false,
    val reports: List<Pair<String, String>> = emptyList(),
    val announcements: List<Pair<String, String>> = emptyList(),
    val error: String? = null,
    val message: String? = null
)

class MarketViewModel(application: Application) : AndroidViewModel(application) {

    private val service = AppwriteService(application)

    private val _booting = MutableStateFlow(true)
    val booting = _booting.asStateFlow()

    private val _session = MutableStateFlow<SessionUser?>(null)
    val session = _session.asStateFlow()

    private val _authLoading = MutableStateFlow(false)
    val authLoading = _authLoading.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError = _authError.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    private val _home = MutableStateFlow(HomeState())
    val home = _home.asStateFlow()

    private val _search = MutableStateFlow(SearchState())
    val search = _search.asStateFlow()

    private val _cart = MutableStateFlow(CartState())
    val cart = _cart.asStateFlow()

    private val _orders = MutableStateFlow(OrdersState())
    val orders = _orders.asStateFlow()

    private val _chats = MutableStateFlow(ChatListState())
    val chats = _chats.asStateFlow()

    private val _room = MutableStateFlow(ChatRoomState())
    val room = _room.asStateFlow()

    private val _seller = MutableStateFlow(SellerState())
    val seller = _seller.asStateFlow()

    private val _storefront = MutableStateFlow(StorefrontState())
    val storefront = _storefront.asStateFlow()

    private val _storage = MutableStateFlow(StorageState())
    val storage = _storage.asStateFlow()

    private val _admin = MutableStateFlow(AdminState())
    val admin = _admin.asStateFlow()

    private val _notifications = MutableStateFlow<List<AppNotification>>(emptyList())
    val notifications = _notifications.asStateFlow()

    private var messagePoll: Job? = null

    init {
        viewModelScope.launch {
            _session.value = service.restoreSession()
            _booting.value = false
            if (_session.value != null) {
                OneSignal.login(_session.value!!.id)
                refreshAll()
            }
        }
    }

    fun clearMessage() {
        _message.value = null
    }

    fun clearAuthError() {
        _authError.value = null
    }

    // ------------------------------------------------------------- auth

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _authError.value = "Enter your email and password."
            return
        }
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            runCatching { service.login(email, password) }
                .onSuccess {
                    _session.value = it
                    OneSignal.login(it.id)
                    refreshAll()
                }
                .onFailure { _authError.value = it.readable() }
            _authLoading.value = false
        }
    }

    fun register(name: String, email: String, password: String) {
        if (name.isBlank() || email.isBlank() || password.length < 8) {
            _authError.value = "Enter a name, a valid email, and at least 8 characters for the password."
            return
        }
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            runCatching { service.register(name, email, password) }
                .onSuccess {
                    _session.value = it
                    OneSignal.login(it.id)
                    _message.value = "Account created. Check your inbox to verify your email."
                    refreshAll()
                }
                .onFailure { _authError.value = it.readable() }
            _authLoading.value = false
        }
    }

    fun logout() {
        viewModelScope.launch {
            service.logout()
            OneSignal.logout()
            _session.value = null
            _cart.value = CartState()
            _orders.value = OrdersState()
            _chats.value = ChatListState()
            _seller.value = SellerState()
        }
    }

    fun sendVerification() {
        viewModelScope.launch {
            runCatching { service.sendVerificationEmail() }
                .onSuccess { _message.value = "Verification email sent." }
                .onFailure { _message.value = it.readable() }
        }
    }

    fun recoverPassword(email: String) {
        if (email.isBlank()) {
            _authError.value = "Enter the email on your account."
            return
        }
        viewModelScope.launch {
            _authLoading.value = true
            runCatching { service.sendPasswordRecovery(email) }
                .onSuccess { _message.value = "Password reset link sent to ${email.trim()}." }
                .onFailure { _authError.value = it.readable() }
            _authLoading.value = false
        }
    }

    fun updateProfile(name: String, phone: String? = null, address: String? = null) {
        val user = _session.value ?: return
        viewModelScope.launch {
            runCatching { service.updateProfile(name, phone, address) }
                .onSuccess {
                    _session.value = user.copy(name = name.trim())
                    _message.value = "Profile updated."
                }
                .onFailure { _message.value = it.readable() }
        }
    }

    // ---------------------------------------------------------- catalogue

    fun refreshAll() {
        loadHome()
        loadCart()
        loadOrders()
        loadChats()
        loadNotifications()
        loadSellerDashboard()
    }

    fun loadHome(categoryId: String? = _home.value.categoryId, sort: String = _home.value.sort) {
        viewModelScope.launch {
            _home.update { it.copy(loading = true, error = null, categoryId = categoryId, sort = sort) }
            runCatching {
                val categories = service.listCategories()
                val products = service.listProducts(categoryId, null, sort)
                categories to products
            }.onSuccess { (categories, products) ->
                _home.update {
                    it.copy(loading = false, categories = categories, products = products, error = null)
                }
            }.onFailure {
                _home.update { state -> state.copy(loading = false, error = it.readable()) }
            }
        }
    }

    fun selectCategory(categoryId: String?) = loadHome(categoryId = categoryId)

    fun setSort(sort: String) = loadHome(sort = sort)

    fun search(query: String) {
        _search.update { it.copy(query = query) }
        if (query.length < 2) {
            _search.update { it.copy(results = emptyList(), loading = false, error = null) }
            return
        }
        viewModelScope.launch {
            _search.update { it.copy(loading = true, error = null) }
            runCatching { service.listProducts(search = query) }
                .onSuccess { results -> _search.update { it.copy(loading = false, results = results) } }
                .onFailure { _search.update { s -> s.copy(loading = false, error = it.readable()) } }
        }
    }

    fun product(id: String, onLoaded: (Product) -> Unit, onError: (String) -> Unit = {}) {
        viewModelScope.launch {
            runCatching { service.getProduct(id) }
                .onSuccess(onLoaded)
                .onFailure {
                    onError(it.readable())
                    _message.value = it.readable()
                }
        }
    }

    // --------------------------------------------------------------- cart

    fun loadCart() {
        val userId = _session.value?.id ?: return
        viewModelScope.launch {
            _cart.update { it.copy(loading = true, error = null) }
            runCatching { service.cart(userId) }
                .onSuccess { lines -> _cart.value = CartState(lines = lines) }
                .onFailure { _cart.update { s -> s.copy(loading = false, error = it.readable()) } }
        }
    }

    fun addToCart(product: Product) {
        val userId = _session.value?.id
        if (userId == null) {
            _message.value = "Sign in to add items to your cart."
            return
        }
        viewModelScope.launch {
            runCatching { service.addToCart(userId, product) }
                .onSuccess { lines ->
                    _cart.value = CartState(lines = lines)
                    _message.value = "${product.title} added to cart."
                }
                .onFailure { _message.value = it.readable() }
        }
    }

    fun setQuantity(line: CartLine, quantity: Int) {
        val userId = _session.value?.id ?: return
        viewModelScope.launch {
            runCatching { service.setCartQuantity(userId, line, quantity) }
                .onSuccess { _cart.value = CartState(lines = it) }
                .onFailure { _message.value = it.readable() }
        }
    }

    fun removeLine(line: CartLine) {
        viewModelScope.launch {
            runCatching {
                service.removeCartLine(line.id)
                service.cart(_session.value?.id ?: "")
            }.onSuccess { _cart.value = CartState(lines = it) }
                .onFailure { _message.value = it.readable() }
        }
    }

    fun checkout(
        method: String,
        reference: String,
        proofUri: Uri?,
        pickupLabel: String,
        onDone: (String) -> Unit
    ) {
        val userId = _session.value?.id ?: return
        val lines = _cart.value.lines
        if (lines.isEmpty()) {
            _message.value = "Your cart is empty."
            return
        }
        if (method == "gcash" && reference.isBlank()) {
            _message.value = "Enter the GCash reference number."
            return
        }
        viewModelScope.launch {
            _cart.update { it.copy(loading = true, error = null) }
            runCatching {
                val proof = proofUri?.let { service.uploadProductImage(it) }.orEmpty()
                service.placeOrder(userId, lines, method, reference, proof, pickupLabel)
            }.onSuccess { orderId ->
                _cart.value = CartState()
                _orders.value = OrdersState()
                loadOrders()
                _message.value = if (method == "gcash") {
                    "Order placed. Your GCash payment is awaiting seller verification."
                } else {
                    "Order placed. Pay in cash at pickup."
                }
                onDone(orderId)
            }.onFailure {
                _cart.update { s -> s.copy(loading = false, error = it.readable()) }
                _message.value = it.readable()
            }
        }
    }

    // ------------------------------------------------------------- orders

    fun loadOrders(sellerMode: Boolean = _orders.value.sellerMode) {
        val user = _session.value ?: return
        viewModelScope.launch {
            _orders.update { it.copy(loading = true, error = null, sellerMode = sellerMode) }
            runCatching {
                if (sellerMode) service.sellerOrders(user.id) else service.buyerOrders(user.id)
            }.onSuccess { list ->
                _orders.value = OrdersState(orders = list, sellerMode = sellerMode)
            }.onFailure {
                _orders.update { s -> s.copy(loading = false, error = it.readable()) }
            }
        }
    }

    fun updateOrderStatus(id: String, status: String) {
        viewModelScope.launch {
            runCatching { service.updateOrderStatus(id, status) }
                .onSuccess {
                    _message.value = "Order marked $status."
                    loadOrders()
                }
                .onFailure { _message.value = it.readable() }
        }
    }

    fun verifyPayment(id: String, approve: Boolean, note: String) {
        viewModelScope.launch {
            runCatching { service.verifyPayment(id, approve, note) }
                .onSuccess {
                    _message.value = if (approve) "Payment approved." else "Payment rejected."
                    loadOrders()
                }
                .onFailure { _message.value = it.readable() }
        }
    }

    // --------------------------------------------------------------- chat

    fun loadChats() {
        val user = _session.value ?: return
        viewModelScope.launch {
            _chats.update { it.copy(loading = true, error = null) }
            runCatching {
                val buyer = service.conversations(user.id)
                val seller = service.sellerConversations(user.id)
                (buyer + seller).distinctBy { it.id }.sortedByDescending { it.updatedAt }
            }.onSuccess { threads ->
                _chats.value = ChatListState(threads = threads)
            }.onFailure {
                _chats.update { s -> s.copy(loading = false, error = it.readable()) }
            }
        }
    }

    fun openChat(product: Product) {
        val user = _session.value ?: return
        viewModelScope.launch {
            runCatching {
                service.openConversation(
                    buyerId = user.id,
                    sellerId = product.sellerId,
                    productId = product.id,
                    productTitle = product.title,
                    buyerName = user.name
                )
            }.onSuccess { id ->
                _room.value = ChatRoomState(conversationId = id, title = product.sellerName.ifBlank { product.title })
                loadMessages(id)
                startMessagePolling(id)
            }.onFailure { _message.value = it.readable() }
        }
    }

    fun routeToSellerPickup(product: Product) {
        val user = _session.value ?: return
        viewModelScope.launch {
            val pickup = service.sellerPickup(product.sellerId)
            if (pickup != null && pickup.latitude != 0.0 && pickup.longitude != 0.0) {
                // Use a central Camiguin reference point as origin
                val raw = service.routeDirections(
                    9.2,      // reference lat (Camiguin central)
                    124.8,    // reference lng (Camiguin central)
                    pickup.latitude,
                    pickup.longitude
                )
                if (raw != null && raw.ok && raw.points.isNotEmpty()) {
                    val dist = raw.distanceMeters
                    val dur = raw.durationSeconds
                    val ptCount = raw.points.size
                    _message.value = "Route: ₱${dist}m, ${dur}s travel, ${ptCount} via points."
                } else {
                    _message.value = "Could not calculate route to seller pickup."
                }
            } else {
                _message.value = "Seller pickup location not set."
            }
        }
    }

    fun openThread(thread: ChatThread) {
        _room.value = ChatRoomState(conversationId = thread.id, title = thread.peerName.ifBlank { thread.productTitle })
        loadMessages(thread.id)
        startMessagePolling(thread.id)
    }

    fun loadMessages(conversationId: String) {
        val user = _session.value ?: return
        viewModelScope.launch {
            _room.update { it.copy(loading = it.messages.isEmpty(), error = null) }
            runCatching { service.messages(conversationId) }
                .onSuccess { list ->
                    _room.update { it.copy(loading = false, messages = list) }
                    runCatching { service.markMessagesSeen(conversationId, user.id) }
                }
                .onFailure { _room.update { s -> s.copy(loading = false, error = it.readable()) } }
        }
    }

    fun sendMessage(text: String) {
        val user = _session.value ?: return
        val conversationId = _room.value.conversationId
        if (conversationId.isBlank() || text.isBlank()) return
        viewModelScope.launch {
            runCatching { service.sendMessage(conversationId, user.id, text) }
                .onSuccess { loadMessages(conversationId) }
                .onFailure { _message.value = it.readable() }
        }
    }

    fun sendImage(uri: Uri) {
        val user = _session.value ?: return
        val conversationId = _room.value.conversationId
        if (conversationId.isBlank()) return
        viewModelScope.launch {
            runCatching {
                val url = service.uploadProductImage(uri)
                service.sendMessage(conversationId, user.id, "", url)
                service.messages(conversationId)
            }.onSuccess { list ->
                _room.update { it.copy(messages = list) }
            }.onFailure { _message.value = it.readable() }
        }
    }

    fun deleteMessage(id: String) {
        viewModelScope.launch {
            runCatching {
                service.deleteMessage(id)
                service.messages(_room.value.conversationId)
            }.onSuccess { _room.update { it.copy(messages = it.messages) } }
                .onFailure { _message.value = it.readable() }
            loadMessages(_room.value.conversationId)
        }
    }

    fun stopMessagePolling() {
        messagePoll?.cancel()
        messagePoll = null
    }

    private fun startMessagePolling(conversationId: String) {
        messagePoll?.cancel()
        messagePoll = viewModelScope.launch {
            while (isActive) {
                delay(3_000)
                if (_room.value.conversationId == conversationId) {
                    runCatching { service.messages(conversationId) }
                        .onSuccess { list -> _room.update { it.copy(messages = list) } }
                }
            }
        }
    }

    // -------------------------------------------------------- notifications

    fun loadNotifications() {
        val user = _session.value ?: return
        viewModelScope.launch {
            runCatching { service.notifications(user.id) }
                .onSuccess { _notifications.value = it }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            runCatching {
                service.markNotificationRead(id)
                service.notifications(_session.value?.id ?: "")
            }.onSuccess { _notifications.value = it }
        }
    }

    // ------------------------------------------------------------- seller

    fun loadStorefront(sellerId: String) {
        viewModelScope.launch {
            _storefront.value = StorefrontState(loading = true)
            runCatching { service.listSellerProducts(sellerId).filter { it.status == "active" } }
                .onSuccess { products ->
                    _storefront.value = StorefrontState(
                        products = products,
                        sellerName = products.firstOrNull()?.sellerName.orEmpty()
                    )
                }
                .onFailure { _storefront.value = StorefrontState(error = it.readable()) }
        }
    }

    fun loadSellerDashboard() {
        val user = _session.value ?: return
        viewModelScope.launch {
            _seller.update { it.copy(loading = true, error = null) }
            runCatching {
                Triple(
                    service.listSellerProducts(user.id),
                    service.sellerOrders(user.id),
                    service.sellerPickup(user.id)
                )
            }.onSuccess { (products, orders, pickup) ->
                _seller.value = SellerState(products = products, orders = orders, pickup = pickup)
            }.onFailure {
                _seller.update { s -> s.copy(loading = false, error = it.readable()) }
            }
        }
    }

    fun saveProduct(product: Product, editing: Boolean, onDone: () -> Unit) {
        val user = _session.value ?: return
        viewModelScope.launch {
            _seller.update { it.copy(saving = true, error = null) }
            runCatching {
                service.saveProduct(
                    product.copy(
                        sellerId = user.id,
                        sellerName = user.name,
                        status = "active"
                    ),
                    editing
                )
            }.onSuccess {
                _seller.update { s -> s.copy(saving = false) }
                _message.value = if (editing) "Product updated." else "Product published."
                loadSellerDashboard()
                onDone()
            }.onFailure {
                _seller.update { s -> s.copy(saving = false, error = it.readable()) }
            }
        }
    }

    fun deleteProduct(id: String) {
        viewModelScope.launch {
            runCatching { service.deleteProduct(id) }
                .onSuccess {
                    _message.value = "Product deleted."
                    loadSellerDashboard()
                }
                .onFailure { _message.value = it.readable() }
        }
    }

    fun uploadImage(uri: Uri, onUrl: (String) -> Unit) {
        viewModelScope.launch {
            _seller.update { it.copy(saving = true, error = null) }
            runCatching { service.uploadProductImage(uri) }
                .onSuccess {
                    _seller.update { s -> s.copy(saving = false) }
                    onUrl(it)
                }
                .onFailure {
                    _seller.update { s -> s.copy(saving = false, error = it.readable()) }
                    _message.value = it.readable()
                }
        }
    }

    fun savePickup(storeName: String, label: String, lat: Double, lng: Double, notes: String) {
        val user = _session.value ?: return
        viewModelScope.launch {
            runCatching { service.saveSellerPickup(user.id, storeName, label, lat, lng, notes) }
                .onSuccess {
                    _message.value = "Pickup location saved."
                    loadSellerDashboard()
                }
                .onFailure { _message.value = it.readable() }
        }
    }

    // ------------------------------------------------------------- storage

    fun loadStorage() {
        viewModelScope.launch {
            _storage.update { it.copy(loading = true, error = null, message = null) }
            runCatching {
                service.storageStats() to service.cleanupPreview()
            }.onSuccess { (stats, candidates) ->
                _storage.value = StorageState(stats = stats, candidates = candidates)
            }.onFailure {
                _storage.update { s -> s.copy(loading = false, error = it.readable()) }
            }
        }
    }

    fun runCleanup(ids: List<String>, cancel: Boolean) {
        viewModelScope.launch {
            runCatching { service.cleanupExecute(ids, cancel) }
                .onSuccess { result ->
                    _storage.update {
                        it.copy(message = result.optString("message", "Cleanup request completed."))
                    }
                    loadStorage()
                }
                .onFailure { _storage.update { s -> s.copy(error = it.readable()) } }
        }
    }

    // --------------------------------------------------------------- admin

    fun loadAdmin() {
        viewModelScope.launch {
            _admin.update { it.copy(loading = true, error = null) }
            runCatching { service.reports() to service.announcements() }
                .onSuccess { (reports, announcements) ->
                    _admin.value = AdminState(reports = reports, announcements = announcements)
                }
                .onFailure { _admin.update { s -> s.copy(loading = false, error = it.readable()) } }
        }
    }

    fun adminAction(action: String, payload: JSONObject = JSONObject()) {
        viewModelScope.launch {
            _admin.update { it.copy(loading = true, error = null) }
            runCatching { service.runAdminAction(action, payload) }
                .onSuccess { result ->
                    _admin.update {
                        it.copy(
                            loading = false,
                            message = result.optString("message", "$action completed.")
                        )
                    }
                }
                .onFailure { _admin.update { s -> s.copy(loading = false, error = it.readable()) } }
        }
    }

    private fun Throwable.readable(): String {
        val text = message.orEmpty()
        return when {
            text.isBlank() -> "Something went wrong. Please try again."
            text.contains("401") || text.contains("unauthorized", true) -> "Please sign in again."
            text.contains("Network", true) || text.contains("connect", true) ->
                "Network error. Check your connection and try again."
            else -> text.take(220)
        }
    }
}
