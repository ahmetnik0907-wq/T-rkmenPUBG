package com.example.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Listing
import com.example.data.ListingStatus
import com.example.data.ListingType
import com.example.data.OrderStatus
import com.example.data.SellerRatingSummary
import com.example.data.ShowcaseArtwork
import com.example.data.decodeDataUriToImageBitmap
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlacierCyan
import com.example.ui.theme.GlacierCyanContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.RoyaleGold
import com.example.ui.theme.RoyaleGoldContainer
import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

fun formatTry(amount: Double): String {
    val formatter = NumberFormat.getNumberInstance(Locale.forLanguageTag("tr-TR")).apply {
        minimumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
        maximumFractionDigits = 2
    }
    return "${formatter.format(amount)} TMT"
}

fun formatTimestamp(ts: Timestamp?): String {
    if (ts == null) return "Häzir"
    val sdf = SimpleDateFormat("dd MMM, HH:mm", Locale.forLanguageTag("tk"))
    return sdf.format(ts.toDate())
}

@DrawableRes
fun artworkResFor(artwork: ShowcaseArtwork): Int = when (artwork) {
    ShowcaseArtwork.UC_CRATE -> R.drawable.img_uc_crate
    ShowcaseArtwork.OBZOR_MYTHIC -> R.drawable.img_obzor_mythic
    ShowcaseArtwork.OBZOR_GLACIER -> R.drawable.img_obzor_glacier
}

@Composable
fun ListingHeroImage(
    listing: Listing,
    modifier: Modifier = Modifier,
) {
    val customDataUri = listing.customImages.firstOrNull()
    val customBitmap = remember(customDataUri) {
        customDataUri?.let { decodeDataUriToImageBitmap(it) }
    }
    if (customBitmap != null) {
        Image(
            bitmap = customBitmap,
            contentDescription = listing.title,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        Image(
            painter = painterResource(id = artworkResFor(listing.resolvedArtwork())),
            contentDescription = listing.title,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(50),
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun StarRatingRow(
    rating: Int,
    onRatingChange: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier,
    starSize: Int = 18,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in 1..5) {
            val filled = i <= rating
            if (onRatingChange != null) {
                IconButton(
                    onClick = { onRatingChange(i) },
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = if (filled) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = "$i ýyldyz",
                        tint = if (filled) RoyaleGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(starSize.dp),
                    )
                }
            } else {
                Icon(
                    imageVector = if (filled) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    contentDescription = null,
                    tint = if (filled) RoyaleGold else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(starSize.dp),
                )
            }
        }
    }
}

@Composable
fun SellerRatingInlineBadge(
    ratingSummary: SellerRatingSummary?,
    modifier: Modifier = Modifier,
) {
    if (ratingSummary == null || ratingSummary.reviewCount == 0) return
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Surface(
            color = RoyaleGoldContainer,
            shape = RoundedCornerShape(50),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = RoyaleGold,
                    modifier = Modifier.size(12.dp),
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = String.format(Locale.US, "%.1f (%d)", ratingSummary.averageRating, ratingSummary.reviewCount),
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = RoyaleGold,
                )
            }
        }
        if (ratingSummary.isTrusted) {
            Surface(
                color = EmeraldContainer,
                shape = RoundedCornerShape(50),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = "Ynamly Satyjy",
                        tint = EmeraldSuccess,
                        modifier = Modifier.size(12.dp),
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "Ynamly",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldSuccess,
                    )
                }
            }
        }
    }
}

@Composable
fun listingStatusColors(status: ListingStatus): Pair<Color, Color> = when (status) {
    ListingStatus.ACTIVE -> EmeraldContainer to EmeraldSuccess
    ListingStatus.PAUSED -> RoyaleGoldContainer to RoyaleGold
    ListingStatus.SOLD -> ObsidianSurfaceHigh to MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
fun orderStatusColors(status: OrderStatus): Pair<Color, Color> = when (status) {
    OrderStatus.PENDING -> RoyaleGoldContainer to RoyaleGold
    OrderStatus.PROCESSING -> GlacierCyanContainer to GlacierCyan
    OrderStatus.DELIVERED -> Color(0xFF1E293B) to Color(0xFF93C5FD)
    OrderStatus.COMPLETED -> EmeraldContainer to EmeraldSuccess
    OrderStatus.CANCELLED -> CrimsonContainer to CrimsonError
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MarketplaceListingCard(
    listing: Listing,
    isOwnListing: Boolean,
    isFavorite: Boolean,
    sellerRating: SellerRatingSummary?,
    onToggleFavorite: (() -> Unit)?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val type = listing.resolvedType()
    val accent = if (type == ListingType.UC_PACK) RoyaleGold else GlacierCyan
    val badgeContainer = if (type == ListingType.UC_PACK) RoyaleGoldContainer else GlacierCyanContainer

    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(22.dp),
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(accent.copy(alpha = 0.42f), ObsidianOutline.copy(alpha = 0.7f))
                ),
                shape = RoundedCornerShape(22.dp),
            )
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("listing_card_${listing.id}"),
    ) {
        Column {
            // Top Artwork Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(164.dp),
            ) {
                ListingHeroImage(
                    listing = listing,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.25f),
                                    ObsidianSurface,
                                )
                            )
                        )
                )

                // Top Badges Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 6.dp, top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusPill(
                            text = type.label.uppercase(),
                            containerColor = badgeContainer.copy(alpha = 0.94f),
                            contentColor = accent,
                        )
                        if (listing.customImages.isNotEmpty()) {
                            Surface(
                                color = ObsidianBackground.copy(alpha = 0.84f),
                                shape = RoundedCornerShape(50),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PhotoLibrary,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "${listing.customImages.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                    )
                                }
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isOwnListing) {
                            StatusPill(
                                text = "SENIŇKI",
                                containerColor = ObsidianBackground.copy(alpha = 0.88f),
                                contentColor = RoyaleGold,
                                modifier = Modifier.padding(end = 4.dp),
                            )
                        }
                        StatusPill(
                            text = listing.resolvedRegion().label,
                            containerColor = ObsidianBackground.copy(alpha = 0.84f),
                            contentColor = Color.White,
                        )
                        if (onToggleFavorite != null) {
                            IconButton(
                                onClick = onToggleFavorite,
                                modifier = Modifier
                                    .size(42.dp)
                                    .testTag("fav_toggle_${listing.id}"),
                            ) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = if (isFavorite) "Halananlardan aýyr" else "Halananlara goş",
                                    tint = if (isFavorite) CrimsonError else Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }

                // Bottom Overlay Highlight (UC Amount or Obzor Level/Mythic)
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    if (type == ListingType.UC_PACK && listing.ucAmount > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(RoyaleGold, AmberAccent)
                                    )
                                )
                                .padding(horizontal = 11.dp, vertical = 5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = null,
                                tint = ObsidianBackground,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${listing.ucAmount} UC",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall,
                                color = ObsidianBackground,
                            )
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (listing.accountLevel > 0) {
                                StatusPill(
                                    text = "Lv.${listing.accountLevel}",
                                    containerColor = ObsidianSurfaceHigh.copy(alpha = 0.94f),
                                    contentColor = Color.White,
                                )
                            }
                            if (listing.mythicCount > 0) {
                                StatusPill(
                                    text = "${listing.mythicCount} Mifik",
                                    containerColor = ObsidianSurfaceHigh.copy(alpha = 0.94f),
                                    contentColor = AmberAccent,
                                )
                            }
                            if (listing.rankTier.isNotBlank()) {
                                StatusPill(
                                    text = listing.rankTier,
                                    containerColor = GlacierCyanContainer.copy(alpha = 0.94f),
                                    contentColor = GlacierCyan,
                                )
                            }
                        }
                    }

                    // Price Tag
                    Surface(
                        color = ObsidianBackground.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
                    ) {
                        Text(
                            text = formatTry(listing.priceTry),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                }
            }

            // Card Body
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                Text(
                    text = listing.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (listing.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = listing.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (listing.highlightSkins.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listing.highlightSkins.take(4).forEach { skin ->
                            Surface(
                                color = ObsidianSurfaceVariant,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = skin,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Footer Metadata Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = listing.sellerName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        SellerRatingInlineBadge(ratingSummary = sellerRating)
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (type == ListingType.UC_PACK) Icons.Filled.Bolt else Icons.Filled.Shield,
                            contentDescription = null,
                            tint = EmeraldSuccess,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = listing.resolvedDelivery().label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyMarketplaceCard(
    onCreateUcClick: () -> Unit,
    onCreateObzorClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(24.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(RoyaleGold.copy(alpha = 0.45f), ObsidianOutline)
                ),
                shape = RoundedCornerShape(24.dp),
            ),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_uc_crate),
                contentDescription = "TürkmenPUBG Bazary",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(156.dp)
                    .clip(RoundedCornerShape(18.dp)),
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Bazarda entek bildiriş ýok",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Ilkinji PUBG UC paketini ýa-da hasap obzoryny häzir paýlaşyň; beýleki oýunçylar aňsatlyk bilen satyn alyp biler.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onCreateUcClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyaleGold,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("empty_create_uc_button"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("UC Bildiriş", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onCreateObzorClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("empty_create_obzor_button"),
                ) {
                    Icon(Icons.Filled.MilitaryTech, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Obzor Goş", maxLines = 1)
                }
            }
        }
    }
}
