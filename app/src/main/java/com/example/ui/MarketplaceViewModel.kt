package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Listing
import com.example.data.ListingStatus
import com.example.data.ListingType
import com.example.data.MarketplaceRepository
import com.example.data.Order
import com.example.data.OrderMessage
import com.example.data.OrderStatus
import com.example.data.SellerRatingSummary
import com.example.data.SellerReview
import com.example.data.ServerRegion
import com.example.data.UiState
import com.example.data.UserProfile
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class MarketFilterCategory(val label: String) {
    ALL("Hemmesi"),
    UC_PACK("UC Paketleri"),
    OBZOR("Obzor Hasaplar"),
    FAVORITES("Halananlar"),
}

enum class MarketSortOption(val label: String) {
    NEWEST("Iň Täze"),
    PRICE_ASC("Arzan Ilki"),
    PRICE_DESC("Gymmat Ilki"),
    UC_DESC("Köp UC"),
}

data class MarketFilterState(
    val category: MarketFilterCategory = MarketFilterCategory.ALL,
    val region: ServerRegion? = null,
    val query: String = "",
    val sortBy: MarketSortOption = MarketSortOption.NEWEST,
)

@OptIn(ExperimentalCoroutinesApi::class)
class MarketplaceViewModel(
    private val repository: MarketplaceRepository,
    val currentUserId: String,
    initialDisplayName: String,
) : ViewModel() {

    private val _filterState = MutableStateFlow(MarketFilterState())
    val filterState: StateFlow<MarketFilterState> = _filterState.asStateFlow()

    private val _activeChatOrderId = MutableStateFlow<String?>(null)

    private val _isActionBusy = MutableStateFlow(false)
    val isActionBusy: StateFlow<Boolean> = _isActionBusy.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(initialDisplayName)
        }
    }

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .toUiState("Profil ýüklenmedi")

    val favoriteIdsState: StateFlow<Set<String>> =
        repository.observeFavorites(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Halananlar ýüklenmedi", firestoreError ?: error)
                emit(emptySet())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptySet(),
            )

    val allReviewsState: StateFlow<List<SellerReview>> =
        repository.observeAllReviews()
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Teswirler ýüklenmedi", firestoreError ?: error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList(),
            )

    val sellerRatingsState: StateFlow<Map<String, SellerRatingSummary>> =
        allReviewsState
            .map { reviews ->
                reviews.groupBy { it.sellerId }
                    .mapValues { (_, items) ->
                        SellerRatingSummary(
                            averageRating = items.map { it.rating.toDouble() }.average(),
                            reviewCount = items.size,
                        )
                    }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyMap(),
            )

    val reviewsByOrderIdState: StateFlow<Map<String, SellerReview>> =
        allReviewsState
            .map { reviews -> reviews.associateBy { it.orderId } }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyMap(),
            )

    private val activeListingsRaw: StateFlow<UiState<List<Listing>>> =
        repository.observeActiveListings()
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
            .toUiState("Bildirişler ýüklenmedi")

    val filteredListingsState: StateFlow<UiState<List<Listing>>> =
        combine(activeListingsRaw, _filterState, favoriteIdsState) { state, filter, favorites ->
            when (state) {
                is UiState.Loading -> UiState.Loading
                is UiState.Error -> state
                is UiState.Success -> {
                    val q = filter.query.trim().lowercase()
                    val filtered = state.data.filter { item ->
                        val catMatch = when (filter.category) {
                            MarketFilterCategory.ALL -> true
                            MarketFilterCategory.UC_PACK -> item.resolvedType() == ListingType.UC_PACK
                            MarketFilterCategory.OBZOR -> item.resolvedType() == ListingType.OBZOR
                            MarketFilterCategory.FAVORITES -> favorites.contains(item.id)
                        }
                        val regionMatch = filter.region == null || item.resolvedRegion() == filter.region
                        val queryMatch = q.isEmpty() ||
                            item.title.lowercase().contains(q) ||
                            item.description.lowercase().contains(q) ||
                            item.sellerName.lowercase().contains(q) ||
                            item.rankTier.lowercase().contains(q) ||
                            item.highlightSkins.any { it.lowercase().contains(q) }
                        catMatch && regionMatch && queryMatch
                    }
                    val sorted = when (filter.sortBy) {
                        MarketSortOption.NEWEST -> filtered.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                        MarketSortOption.PRICE_ASC -> filtered.sortedBy { it.priceTry }
                        MarketSortOption.PRICE_DESC -> filtered.sortedByDescending { it.priceTry }
                        MarketSortOption.UC_DESC -> filtered.sortedByDescending { it.ucAmount }
                    }
                    UiState.Success(sorted)
                }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val myListingsState: StateFlow<UiState<List<Listing>>> =
        repository.observeMyListings(currentUserId)
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
            .toUiState("Satyjy bildirişleri ýüklenmedi")

    val myPurchasesState: StateFlow<UiState<List<Order>>> =
        repository.observeMyPurchases(currentUserId)
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
            .toUiState("Sargytlaryňyz ýüklenmedi")

    val sellerOrdersState: StateFlow<UiState<List<Order>>> =
        repository.observeSellerOrders(currentUserId)
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
            .toUiState("Gelen sargytlar ýüklenmedi")

    val activeChatMessagesState: StateFlow<UiState<List<OrderMessage>>> =
        _activeChatOrderId
            .flatMapLatest { orderId ->
                if (orderId.isNullOrBlank()) {
                    flowOf<UiState<List<OrderMessage>>>(UiState.Success(emptyList()))
                } else {
                    repository.observeOrderMessages(orderId)
                        .map<List<OrderMessage>, UiState<List<OrderMessage>>> { UiState.Success(it) }
                        .catch { error ->
                            val firestoreError = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (firestoreError == null && error is CancellationException) throw error
                            val rootError = firestoreError ?: error
                            Log.w(TAG, "Söhbet ýüklenmedi", rootError)
                            emit(UiState.Error(rootError.localizedMessage ?: "Söhbet ýüklenmedi"))
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    fun openOrderChat(orderId: String?) {
        _activeChatOrderId.value = orderId
    }

    fun setCategory(category: MarketFilterCategory) {
        _filterState.value = _filterState.value.copy(category = category)
    }

    fun setRegionFilter(region: ServerRegion?) {
        _filterState.value = _filterState.value.copy(region = region)
    }

    fun setSearchQuery(query: String) {
        _filterState.value = _filterState.value.copy(query = query)
    }

    fun setSortOption(sortBy: MarketSortOption) {
        _filterState.value = _filterState.value.copy(sortBy = sortBy)
    }

    fun toggleFavorite(listingId: String) {
        viewModelScope.launch {
            val currentlyFav = favoriteIdsState.value.contains(listingId)
            val result = repository.toggleFavorite(listingId, currentlyFav)
            result.onSuccess {
                _messages.tryEmit(
                    if (currentlyFav) "Halananlardan aýryldy." else "Halananlara goşuldy!"
                )
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Halanan üýtgedilmedi.")
            }
        }
    }

    fun sendOrderMessage(
        order: Order,
        text: String,
        onSent: () -> Unit,
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val senderName = (userProfileState.value as? UiState.Success)?.data?.displayName
                ?.takeIf { it.isNotBlank() } ?: "Oýunçy"
            val result = repository.sendOrderMessage(order, senderName, text)
            _isActionBusy.value = false
            result.onSuccess {
                onSent()
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Habar ugradylmady.")
            }
        }
    }

    fun submitReview(
        order: Order,
        rating: Int,
        comment: String,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val buyerName = (userProfileState.value as? UiState.Success)?.data?.displayName
                ?.takeIf { it.isNotBlank() } ?: order.buyerName
            val result = repository.submitSellerReview(order, buyerName, rating, comment)
            _isActionBusy.value = false
            result.onSuccess {
                _messages.tryEmit("Bahaňyz we teswiriňiz paýlaşyldy. Sag boluň!")
                onSuccess()
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Baha ugradylmady.")
            }
        }
    }

    fun createListing(
        listing: Listing,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val sellerName = (userProfileState.value as? UiState.Success)?.data?.displayName
                ?.takeIf { it.isNotBlank() } ?: listing.sellerName
            val result = repository.createListing(listing.copy(sellerName = sellerName))
            _isActionBusy.value = false
            result.onSuccess {
                _messages.tryEmit("Bildirişiňiz bazarda paýlaşyldy!")
                onSuccess()
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Bildiriş paýlaşylmady.")
            }
        }
    }

    fun updateListing(
        listing: Listing,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = repository.updateListing(listing)
            _isActionBusy.value = false
            result.onSuccess {
                _messages.tryEmit("Bildiriş täzelendi.")
                onSuccess()
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Bildiriş täzelenmedi.")
            }
        }
    }

    fun updateListingStatus(listingId: String, status: ListingStatus) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = repository.updateListingStatus(listingId, status)
            _isActionBusy.value = false
            result.onSuccess {
                _messages.tryEmit("Bildiriş ýagdaýy: ${status.label}")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Ýagdaý üýtgedilmedi.")
            }
        }
    }

    fun deleteListing(listingId: String) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = repository.deleteListing(listingId)
            _isActionBusy.value = false
            result.onSuccess {
                _messages.tryEmit("Bildiriş pozuldy.")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Bildiriş pozulmady.")
            }
        }
    }

    fun placeOrder(
        listing: Listing,
        quantity: Long,
        pubgPlayerId: String,
        buyerNote: String,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val buyerName = (userProfileState.value as? UiState.Success)?.data?.displayName
                ?.takeIf { it.isNotBlank() } ?: "Alyjy"
            val result = repository.placeOrder(
                listing = listing,
                buyerName = buyerName,
                quantity = quantity,
                pubgPlayerId = pubgPlayerId,
                buyerNote = buyerNote,
            )
            _isActionBusy.value = false
            result.onSuccess {
                _messages.tryEmit("Sargydyňyz satyja ugradyldy!")
                onSuccess()
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Sargyt döredilmedi.")
            }
        }
    }

    fun sellerUpdateOrder(
        orderId: String,
        newStatus: OrderStatus,
        deliveryInfo: String,
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = repository.sellerUpdateOrder(orderId, newStatus, deliveryInfo)
            _isActionBusy.value = false
            result.onSuccess {
                _messages.tryEmit("Sargyt ýagdaýy täzelendi: ${newStatus.label}")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Sargyt täzelenmedi.")
            }
        }
    }

    fun buyerUpdateOrderStatus(orderId: String, newStatus: OrderStatus) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = repository.buyerUpdateOrderStatus(orderId, newStatus)
            _isActionBusy.value = false
            result.onSuccess {
                val msg = if (newStatus == OrderStatus.COMPLETED) {
                    "Gowşuryş tassyklandy, şowly oýunlar!"
                } else {
                    "Sargyt ýatyryldy."
                }
                _messages.tryEmit(msg)
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Amal tamamlanmady.")
            }
        }
    }

    fun updateProfile(
        displayName: String,
        sellerTag: String,
        pubgPlayerId: String,
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = repository.updateUserProfile(displayName, sellerTag, pubgPlayerId)
            _isActionBusy.value = false
            result.onSuccess {
                _messages.tryEmit("Profil maglumatlaryňyz ýatda saklandy.")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Profil ýatda saklanmady.")
            }
        }
    }

    private fun <T> Flow<T>.toUiState(fallbackError: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, fallbackError, rootError)
                emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    private companion object {
        const val TAG = "MarketplaceVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
