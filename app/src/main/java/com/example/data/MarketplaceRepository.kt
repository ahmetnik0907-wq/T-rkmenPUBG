package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MarketplaceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Amal üçin Google hasabyňyz bilen girmeli.")

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Ulanyjy şahsyýeti gabat gelmeýär." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(defaultDisplayName: String): Result<Unit> {
        val currentUid = auth.currentUser?.uid
        val path = "users/${currentUid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = defaultDisplayName.trim().ifBlank { "Oýunçy" }.take(50)
                    .let { if (it.length < 2) "Oýunçy" else it }
                val rawTag = "@" + safeName.lowercase()
                    .replace(Regex("[^a-z0-9_]"), "")
                    .take(20)
                    .ifBlank { "oyuncy_${uid.take(4)}" }
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "sellerTag" to rawTag.take(32),
                    "pubgPlayerId" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        displayName: String,
        sellerTag: String,
        pubgPlayerId: String,
    ): Result<Unit> {
        val currentUid = auth.currentUser?.uid
        val path = "users/${currentUid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim()
            val cleanTag = sellerTag.trim()
            val cleanPlayerId = pubgPlayerId.trim()
            require(cleanName.length in 2..50) { "Görünýän ady 2 bilen 50 harp aralygynda bolmaly." }
            require(cleanTag.length in 2..32) { "Satyjy belligi 2 bilen 32 harp aralygynda bolmaly." }
            require(cleanPlayerId.length <= 30) { "PUBG ID iň köp 30 nyşan bolup biler." }

            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "sellerTag" to cleanTag,
                    "pubgPlayerId" to cleanPlayerId,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeActiveListings(): Flow<List<Listing>> = flow {
        val uid = requireUserId()
        val path = "listings"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", ListingStatus.ACTIVE.name)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Listing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeMyListings(sellerId: String): Flow<List<Listing>> = flow {
        val uid = requireUserId()
        require(uid == sellerId) { "Ulanyjy şahsyýeti gabat gelmeýär." }
        val path = "listings"
        emitAll(
            db.collection(path)
                .whereEqualTo("sellerId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Listing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun createListing(listing: Listing): Result<String> {
        var docPath = "listings"
        return try {
            val uid = requireUserId()
            val title = listing.title.trim()
            val description = listing.description.trim()
            val sellerName = listing.sellerName.trim().ifBlank { "Satyjy" }.take(50)
                .let { if (it.length < 2) "Satyjy" else it }
            val rankTier = listing.rankTier.trim().take(40)
            val tags = listing.highlightSkins.map { it.trim().take(40) }.filter { it.isNotEmpty() }.take(6)
            val customImages = listing.customImages.filter { it.isNotBlank() && it.length <= 180000 }.take(3)

            require(title.length in 3..80) { "Sözbaşy 3 bilen 80 harp aralygynda bolmaly." }
            require(description.length <= 500) { "Düşündiriş iň köp 500 harp bolup biler." }
            require(listing.priceTry > 0.0 && listing.priceTry <= 100000.0) { "Dogry baha giriziň." }
            require(listing.ucAmount in 0L..1000000L) { "UC mukdary nädogry." }
            require(listing.accountLevel in 0L..150L) { "Hasap derejesi 0-150 aralygynda bolmaly." }
            require(listing.mythicCount in 0L..1000L) { "Mifik sany nädogry." }
            require(listing.stockCount in 1L..9999L) { "Ätiýaç azyndan 1 bolmaly." }

            val docRef = db.collection("listings").document()
            docPath = docRef.path
            val payload = mapOf(
                "sellerId" to uid,
                "sellerName" to sellerName,
                "listingType" to listing.resolvedType().name,
                "title" to title,
                "description" to description,
                "priceTry" to listing.priceTry,
                "ucAmount" to listing.ucAmount,
                "serverRegion" to listing.resolvedRegion().name,
                "deliverySpeed" to listing.resolvedDelivery().name,
                "accountLevel" to listing.accountLevel,
                "mythicCount" to listing.mythicCount,
                "rankTier" to rankTier,
                "highlightSkins" to tags,
                "customImages" to customImages,
                "showcaseImageKey" to listing.resolvedArtwork().key,
                "status" to ListingStatus.ACTIVE.name,
                "stockCount" to listing.stockCount,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateListing(listing: Listing): Result<Unit> {
        val docPath = "listings/${listing.id}"
        return try {
            val uid = requireUserId()
            require(listing.id.isNotBlank()) { "Bildiriş belgisi nädogry." }
            require(listing.sellerId == uid) { "Diňe öz bildirişiňizi üýtgedip bilersiňiz." }
            val title = listing.title.trim()
            val description = listing.description.trim()
            val rankTier = listing.rankTier.trim().take(40)
            val tags = listing.highlightSkins.map { it.trim().take(40) }.filter { it.isNotEmpty() }.take(6)
            val customImages = listing.customImages.filter { it.isNotBlank() && it.length <= 180000 }.take(3)

            require(title.length in 3..80) { "Sözbaşy 3 bilen 80 harp aralygynda bolmaly." }
            require(description.length <= 500) { "Düşündiriş iň köp 500 harp bolup biler." }
            require(listing.priceTry > 0.0 && listing.priceTry <= 100000.0) { "Dogry baha giriziň." }
            require(listing.stockCount in 0L..9999L) { "Ätiýaç sany nädogry." }

            db.collection("listings").document(listing.id).update(
                mapOf(
                    "title" to title,
                    "description" to description,
                    "priceTry" to listing.priceTry,
                    "ucAmount" to listing.ucAmount,
                    "serverRegion" to listing.resolvedRegion().name,
                    "deliverySpeed" to listing.resolvedDelivery().name,
                    "accountLevel" to listing.accountLevel,
                    "mythicCount" to listing.mythicCount,
                    "rankTier" to rankTier,
                    "highlightSkins" to tags,
                    "customImages" to customImages,
                    "showcaseImageKey" to listing.resolvedArtwork().key,
                    "status" to listing.resolvedStatus().name,
                    "stockCount" to listing.stockCount,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateListingStatus(listingId: String, status: ListingStatus): Result<Unit> {
        val docPath = "listings/$listingId"
        return try {
            requireUserId()
            require(listingId.isNotBlank()) { "Bildiriş belgisi nädogry." }
            db.collection("listings").document(listingId).update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteListing(listingId: String): Result<Unit> {
        val docPath = "listings/$listingId"
        return try {
            requireUserId()
            require(listingId.isNotBlank()) { "Bildiriş belgisi nädogry." }
            db.collection("listings").document(listingId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeMyPurchases(buyerId: String): Flow<List<Order>> = flow {
        val uid = requireUserId()
        require(uid == buyerId) { "Ulanyjy şahsyýeti gabat gelmeýär." }
        val path = "orders"
        emitAll(
            db.collection(path)
                .whereEqualTo("buyerId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeSellerOrders(sellerId: String): Flow<List<Order>> = flow {
        val uid = requireUserId()
        require(uid == sellerId) { "Ulanyjy şahsyýeti gabat gelmeýär." }
        val path = "orders"
        emitAll(
            db.collection(path)
                .whereEqualTo("sellerId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun placeOrder(
        listing: Listing,
        buyerName: String,
        quantity: Long,
        pubgPlayerId: String,
        buyerNote: String,
    ): Result<String> {
        var docPath = "orders"
        return try {
            val uid = requireUserId()
            require(listing.id.isNotBlank()) { "Bildiriş tapylmady." }
            require(listing.sellerId != uid) { "Öz bildirişiňizi satyn alyp bilmersiňiz." }
            require(listing.resolvedStatus() == ListingStatus.ACTIVE) { "Bu bildiriş häzirki wagtda işjeň däl." }
            val cleanPlayerId = pubgPlayerId.trim()
            require(cleanPlayerId.length in 3..40) { "PUBG Oýunçy ID / Aragatnaşyk maglumaty azyndan 3 nyşan bolmaly." }
            require(quantity in 1L..20L) { "Sany 1 bilen 20 aralygynda bolmaly." }
            val cleanNote = buyerNote.trim().take(300)
            val safeBuyerName = buyerName.trim().ifBlank { "Alyjy" }.take(50)
                .let { if (it.length < 2) "Alyjy" else it }
            val safeSellerName = listing.sellerName.trim().ifBlank { "Satyjy" }.take(50)
                .let { if (it.length < 2) "Satyjy" else it }
            val totalPrice = listing.priceTry * quantity

            val docRef = db.collection("orders").document()
            docPath = docRef.path
            val payload = mapOf(
                "buyerId" to uid,
                "buyerName" to safeBuyerName,
                "sellerId" to listing.sellerId,
                "sellerName" to safeSellerName,
                "listingId" to listing.id,
                "listingTitle" to listing.title.trim().take(80),
                "listingType" to listing.resolvedType().name,
                "ucAmount" to listing.ucAmount,
                "quantity" to quantity,
                "totalPriceTry" to totalPrice,
                "pubgPlayerId" to cleanPlayerId,
                "buyerNote" to cleanNote,
                "deliveryInfo" to "",
                "status" to OrderStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun sellerUpdateOrder(
        orderId: String,
        newStatus: OrderStatus,
        deliveryInfo: String,
    ): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Sargyt belgisi nädogry." }
            require(newStatus in listOf(OrderStatus.PROCESSING, OrderStatus.DELIVERED, OrderStatus.CANCELLED)) {
                "Nädogry satyjy ýagdaý üýtgeşmesi."
            }
            val cleanDelivery = deliveryInfo.trim().take(300)
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to newStatus.name,
                    "deliveryInfo" to cleanDelivery,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun buyerUpdateOrderStatus(
        orderId: String,
        newStatus: OrderStatus,
    ): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Sargyt belgisi nädogry." }
            require(newStatus in listOf(OrderStatus.COMPLETED, OrderStatus.CANCELLED)) {
                "Nädogry alyjy ýagdaý üýtgeşmesi."
            }
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeFavorites(userId: String): Flow<Set<String>> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Ulanyjy şahsyýeti gabat gelmeýär." }
        val path = "users/$uid/favorites"
        emitAll(
            db.collection("users").document(uid).collection("favorites")
                .snapshots()
                .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun toggleFavorite(listingId: String, currentlyFavorite: Boolean): Result<Unit> {
        val currentUid = auth.currentUser?.uid
        val path = "users/${currentUid ?: "unauthenticated"}/favorites/$listingId"
        return try {
            val uid = requireUserId()
            require(listingId.isNotBlank()) { "Bildiriş belgisi nädogry." }
            val docRef = db.collection("users").document(uid).collection("favorites").document(listingId)
            if (currentlyFavorite) {
                docRef.delete().await()
            } else {
                docRef.set(
                    mapOf(
                        "listingId" to listingId,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (currentlyFavorite) OperationType.DELETE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeOrderMessages(orderId: String): Flow<List<OrderMessage>> = flow {
        val uid = requireUserId()
        require(orderId.isNotBlank()) { "Sargyt belgisi nädogry." }
        val path = "orders/$orderId/messages"
        emitAll(
            db.collection("orders").document(orderId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(OrderMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun sendOrderMessage(
        order: Order,
        senderName: String,
        text: String,
    ): Result<Unit> {
        var path = "orders/${order.id}/messages"
        return try {
            val uid = requireUserId()
            require(order.id.isNotBlank()) { "Sargyt tapylmady." }
            require(uid == order.buyerId || uid == order.sellerId) { "Bu söhbete ygtyýaryňyz ýok." }
            val cleanText = text.trim()
            require(cleanText.length in 1..500) { "Habar 1 bilen 500 harp aralygynda bolmaly." }
            val safeName = senderName.trim().ifBlank { "Oýunçy" }.take(50)
                .let { if (it.length < 2) "Oýunçy" else it }

            val docRef = db.collection("orders").document(order.id).collection("messages").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "orderId" to order.id,
                    "senderId" to uid,
                    "senderName" to safeName,
                    "memberUids" to listOf(order.buyerId, order.sellerId),
                    "text" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeAllReviews(): Flow<List<SellerReview>> = flow {
        val uid = requireUserId()
        val path = "reviews"
        emitAll(
            db.collection(path)
                .whereGreaterThanOrEqualTo("rating", 1)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SellerReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun submitSellerReview(
        order: Order,
        buyerName: String,
        rating: Int,
        comment: String,
    ): Result<Unit> {
        val docPath = "reviews/${order.id}"
        return try {
            val uid = requireUserId()
            require(order.id.isNotBlank()) { "Sargyt belgisi nädogry." }
            require(order.buyerId == uid) { "Diňe öz sargydyňyzy bahalandyryp bilersiňiz." }
            require(order.sellerId != uid) { "Özüňize baha berip bilmersiňiz." }
            require(order.resolvedStatus() == OrderStatus.COMPLETED) { "Diňe tamamlanan sargytlar bahalandyrylýar." }
            require(rating in 1..5) { "Ýyldyz sany 1 bilen 5 aralygynda bolmaly." }
            val cleanComment = comment.trim().take(300)
            val safeBuyerName = buyerName.trim().ifBlank { "Alyjy" }.take(50)
                .let { if (it.length < 2) "Alyjy" else it }

            db.collection("reviews").document(order.id).set(
                mapOf(
                    "orderId" to order.id,
                    "listingId" to order.listingId,
                    "listingTitle" to order.listingTitle.trim().take(80),
                    "buyerId" to uid,
                    "buyerName" to safeBuyerName,
                    "sellerId" to order.sellerId,
                    "rating" to rating.toLong(),
                    "comment" to cleanComment,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    private fun handleFlowError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
