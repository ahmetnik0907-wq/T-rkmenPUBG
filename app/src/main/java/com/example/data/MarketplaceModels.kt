package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ListingType(val label: String) {
    UC_PACK("UC Paketi"),
    OBZOR("Hasap Obzor");

    companion object {
        fun fromRaw(raw: String): ListingType =
            entries.firstOrNull { it.name == raw } ?: UC_PACK
    }
}

enum class ServerRegion(val label: String) {
    GLOBAL("Global"),
    TR("Türkiýe"),
    EU("Ýewropa"),
    KRJP("KR/JP");

    companion object {
        fun fromRaw(raw: String): ServerRegion =
            entries.firstOrNull { it.name == raw } ?: GLOBAL
    }
}

enum class DeliverySpeed(val label: String) {
    INSTANT("Derrew ID Ýükleme"),
    FAST_15M("15 Min Gowşuryş"),
    MANUAL("Ygtybarly Geçiriş");

    companion object {
        fun fromRaw(raw: String): DeliverySpeed =
            entries.firstOrNull { it.name == raw } ?: INSTANT
    }
}

enum class ShowcaseArtwork(val key: String, val label: String) {
    UC_CRATE("uc_crate", "UC Sandygy"),
    OBZOR_MYTHIC("obzor_mythic", "Mifik Set"),
    OBZOR_GLACIER("obzor_glacier", "Buz Diýary");

    companion object {
        fun fromKey(raw: String): ShowcaseArtwork =
            entries.firstOrNull { it.key == raw } ?: UC_CRATE
    }
}

enum class ListingStatus(val label: String) {
    ACTIVE("Ýaýlymda"),
    PAUSED("Saklandy"),
    SOLD("Satyldy");

    companion object {
        fun fromRaw(raw: String): ListingStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class OrderStatus(val label: String) {
    PENDING("Garaşylýar"),
    PROCESSING("Taýýarlanýar"),
    DELIVERED("Gowşuryldy"),
    COMPLETED("Tamamlandy"),
    CANCELLED("Ýatyryldy");

    companion object {
        fun fromRaw(raw: String): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val sellerTag: String = "",
    val pubgPlayerId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Listing(
    @DocumentId val id: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val listingType: String = ListingType.UC_PACK.name,
    val title: String = "",
    val description: String = "",
    val priceTry: Double = 0.0,
    val ucAmount: Long = 0L,
    val serverRegion: String = ServerRegion.GLOBAL.name,
    val deliverySpeed: String = DeliverySpeed.INSTANT.name,
    val accountLevel: Long = 0L,
    val mythicCount: Long = 0L,
    val rankTier: String = "",
    val highlightSkins: List<String> = emptyList(),
    val customImages: List<String> = emptyList(),
    val showcaseImageKey: String = ShowcaseArtwork.UC_CRATE.key,
    val status: String = ListingStatus.ACTIVE.name,
    val stockCount: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun resolvedType(): ListingType = ListingType.fromRaw(listingType)
    fun resolvedRegion(): ServerRegion = ServerRegion.fromRaw(serverRegion)
    fun resolvedDelivery(): DeliverySpeed = DeliverySpeed.fromRaw(deliverySpeed)
    fun resolvedArtwork(): ShowcaseArtwork = ShowcaseArtwork.fromKey(showcaseImageKey)
    fun resolvedStatus(): ListingStatus = ListingStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val buyerId: String = "",
    val buyerName: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val listingId: String = "",
    val listingTitle: String = "",
    val listingType: String = ListingType.UC_PACK.name,
    val ucAmount: Long = 0L,
    val quantity: Long = 1L,
    val totalPriceTry: Double = 0.0,
    val pubgPlayerId: String = "",
    val buyerNote: String = "",
    val deliveryInfo: String = "",
    val status: String = OrderStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun resolvedType(): ListingType = ListingType.fromRaw(listingType)
    fun resolvedStatus(): OrderStatus = OrderStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class OrderMessage(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val memberUids: List<String> = emptyList(),
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SellerReview(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val listingId: String = "",
    val listingTitle: String = "",
    val buyerId: String = "",
    val buyerName: String = "",
    val sellerId: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

data class SellerRatingSummary(
    val averageRating: Double = 0.0,
    val reviewCount: Int = 0,
) {
    val isTrusted: Boolean
        get() = reviewCount >= 1 && averageRating >= 4.0
}

data class UcPackPreset(
    val ucAmount: Long,
    val title: String,
    val suggestedPriceTry: Double,
    val description: String,
)

val StandardUcPresets = listOf(
    UcPackPreset(
        ucAmount = 60L,
        title = "60 UC Çalt ID Ýükleme",
        suggestedPriceTry = 19.0,
        description = "Oýunçy ID arkaly göni hasaba derrew 60 UC ýüklenýär."
    ),
    UcPackPreset(
        ucAmount = 325L,
        title = "325 UC (300+25) Paket",
        suggestedPriceTry = 95.0,
        description = "Royale Pass başlangyjy üçin 325 UC ID üsti bilen çalt gowşuryş."
    ),
    UcPackPreset(
        ucAmount = 660L,
        title = "660 UC (600+60) Royale Pass",
        suggestedPriceTry = 185.0,
        description = "Doly Royale Pass paketi. Parol gerek däl, diňe PUBG ID ýeterlik."
    ),
    UcPackPreset(
        ucAmount = 1800L,
        title = "1800 UC (1500+300) Sandyk Paketi",
        suggestedPriceTry = 475.0,
        description = "Sandyk açylyşlary we ýokarlandyrylýan ýaraglar üçin 1800 UC."
    ),
    UcPackPreset(
        ucAmount = 3850L,
        title = "3850 UC (3000+850) Amatly",
        suggestedPriceTry = 950.0,
        description = "Ýokary bonusly 3850 UC paketi. Ygtybarly ID gowşuryşy."
    ),
    UcPackPreset(
        ucAmount = 8100L,
        title = "8100 UC (6000+2100) Mega Paket",
        suggestedPriceTry = 1850.0,
        description = "Iň ýokary bonusly 8100 UC paketi. Ilkinji nobatda gowşuryş goldawy."
    ),
)
