package com.example.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.Listing
import com.example.data.ListingType
import com.example.data.SellerRatingSummary
import com.example.data.SellerReview
import com.example.data.decodeDataUriToImageBitmap
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlacierCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.RoyaleGold

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ListingDetailScreen(
    listing: Listing,
    currentUserId: String,
    savedPubgPlayerId: String,
    isFavorite: Boolean,
    sellerRating: SellerRatingSummary?,
    sellerReviews: List<SellerReview>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEditOwnListing: (Listing) -> Unit,
    onConfirmOrder: (quantity: Long, pubgPlayerId: String, buyerNote: String) -> Unit,
) {
    BackHandler(onBack = onBack)

    val type = listing.resolvedType()
    val isOwnListing = listing.sellerId == currentUserId
    val accent = if (type == ListingType.UC_PACK) RoyaleGold else GlacierCyan

    var quantity by remember(listing.id) { mutableLongStateOf(1L) }
    var pubgPlayerId by remember(listing.id, savedPubgPlayerId) { mutableStateOf(savedPubgPlayerId) }
    var buyerNote by remember(listing.id) { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }
    var fullscreenImageUri by remember { mutableStateOf<String?>(null) }

    val maxQty = if (type == ListingType.UC_PACK) listing.stockCount.coerceIn(1L, 20L) else 1L
    val totalPrice = listing.priceTry * quantity

    Scaffold(
        containerColor = ObsidianBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (type == ListingType.UC_PACK) "UC Paketi Maglumaty" else "Hasap Obzor Maglumaty",
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Yza gaýt",
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.testTag("detail_favorite_button"),
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (isFavorite) "Halananlardan aýyr" else "Halananlara goş",
                            tint = if (isFavorite) CrimsonError else Color.White,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ObsidianBackground,
                    titleContentColor = Color.White,
                ),
            )
        },
        bottomBar = {
            Surface(
                color = ObsidianSurface,
                tonalElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ObsidianOutline),
            ) {
                Row(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = "Jemi Baha",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = formatTry(totalPrice),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.headlineSmall,
                            color = accent,
                        )
                    }

                    if (isOwnListing) {
                        OutlinedButton(
                            onClick = { onEditOwnListing(listing) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("edit_own_listing_button"),
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Bildirişi Üýtget")
                        }
                    } else {
                        Button(
                            enabled = !isBusy && listing.stockCount > 0,
                            onClick = {
                                val cleanId = pubgPlayerId.trim()
                                if (cleanId.length < 3) {
                                    validationError = if (type == ListingType.UC_PACK) {
                                        "Dogry PUBG Oýunçy ID giriziň (azyndan 3 nyşan)."
                                    } else {
                                        "Gowşuryş üçin PUBG ID ýa-da aragatnaşyk maglumatyny giriziň."
                                    }
                                } else {
                                    validationError = null
                                    onConfirmOrder(quantity, cleanId, buyerNote.trim())
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = ObsidianBackground,
                            ),
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("confirm_order_button"),
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = ObsidianBackground,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(Icons.Filled.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Sargydy Tassykla", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Hero Image or Swipeable Screenshot Pager
                if (listing.customImages.isNotEmpty()) {
                    val pagerState = rememberPagerState(pageCount = { listing.customImages.size })
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(232.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .border(
                                width = 1.dp,
                                brush = Brush.verticalGradient(
                                    colors = listOf(accent.copy(alpha = 0.55f), ObsidianOutline)
                                ),
                                shape = RoundedCornerShape(24.dp),
                            ),
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize(),
                        ) { page ->
                            val dataUri = listing.customImages[page]
                            val bitmap = remember(dataUri) { decodeDataUriToImageBitmap(dataUri) }
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap,
                                    contentDescription = "${listing.title} surat ${page + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clickable { fullscreenImageUri = dataUri },
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, ObsidianBackground.copy(alpha = 0.85f))
                                    )
                                )
                        )
                        if (listing.customImages.size > 1) {
                            StatusPill(
                                text = "${pagerState.currentPage + 1} / ${listing.customImages.size}",
                                containerColor = ObsidianBackground.copy(alpha = 0.85f),
                                contentColor = Color.White,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(12.dp),
                            )
                        }
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp),
                        ) {
                            StatusPill(
                                text = "${type.label} • ${listing.resolvedRegion().label}",
                                containerColor = ObsidianSurface.copy(alpha = 0.9f),
                                contentColor = accent,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = listing.title,
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(216.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .border(
                                width = 1.dp,
                                brush = Brush.verticalGradient(
                                    colors = listOf(accent.copy(alpha = 0.55f), ObsidianOutline)
                                ),
                                shape = RoundedCornerShape(24.dp),
                            ),
                    ) {
                        Image(
                            painter = painterResource(id = artworkResFor(listing.resolvedArtwork())),
                            contentDescription = listing.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, ObsidianBackground.copy(alpha = 0.88f))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp),
                        ) {
                            StatusPill(
                                text = "${type.label} • ${listing.resolvedRegion().label}",
                                containerColor = ObsidianSurface.copy(alpha = 0.9f),
                                contentColor = accent,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = listing.title,
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                            )
                        }
                    }
                }

                // Key Metrics Card
                Surface(
                    color = ObsidianSurface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ObsidianOutline, RoundedCornerShape(18.dp)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        if (type == ListingType.UC_PACK) {
                            MetricItem("UC Mukdary", "${listing.ucAmount} UC", RoyaleGold)
                            MetricItem("Gowşuryş", listing.resolvedDelivery().label, EmeraldSuccess)
                            MetricItem("Ätiýaç", "${listing.stockCount} sany", Color.White)
                        } else {
                            MetricItem("Dereje", "Lv.${listing.accountLevel}", GlacierCyan)
                            MetricItem("Mifik", "${listing.mythicCount}", AmberAccent)
                            MetricItem("Rank", listing.rankTier.ifBlank { "Görkezilmedik" }, RoyaleGold)
                        }
                    }
                }

                // Seller Info & Trusted Badge
                Surface(
                    color = ObsidianSurface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ObsidianOutline, RoundedCornerShape(16.dp)),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.Verified, contentDescription = null, tint = accent)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = listing.sellerName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                )
                                Text(
                                    text = listing.resolvedDelivery().label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (listing.ucAmount > 0 && type == ListingType.OBZOR) {
                                StatusPill(
                                    text = "+${listing.ucAmount} UC Bar",
                                    containerColor = ObsidianSurfaceVariant,
                                    contentColor = RoyaleGold,
                                )
                            }
                        }
                        if (sellerRating != null && sellerRating.reviewCount > 0) {
                            SellerRatingInlineBadge(ratingSummary = sellerRating)
                        }
                    }
                }

                // Description & Highlight Skins
                if (listing.description.isNotBlank() || listing.highlightSkins.isNotEmpty()) {
                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ObsidianOutline, RoundedCornerShape(18.dp)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = if (type == ListingType.UC_PACK) "Paket Düşündirişi" else "Obzor we Inwentar Maglumatlary",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                            )
                            if (listing.description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = listing.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (listing.highlightSkins.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Esasy Eşikler",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    listing.highlightSkins.forEach { skin ->
                                        Surface(
                                            color = ObsidianSurfaceVariant,
                                            shape = RoundedCornerShape(10.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.CheckCircle,
                                                    contentDescription = null,
                                                    tint = EmeraldSuccess,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(skin, style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Seller Buyer Reviews
                if (sellerReviews.isNotEmpty()) {
                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ObsidianOutline, RoundedCornerShape(18.dp)),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Alyjy Teswirleri (${sellerReviews.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                            )
                            sellerReviews.take(4).forEach { review ->
                                Surface(
                                    color = ObsidianSurfaceVariant,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = review.buyerName,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color.White,
                                            )
                                            StarRatingRow(rating = review.rating.toInt(), starSize = 14)
                                        }
                                        if (review.comment.isNotBlank()) {
                                            Text(
                                                text = review.comment,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Checkout Form (only for buyers)
                if (!isOwnListing) {
                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(18.dp)),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Bolt, contentDescription = null, tint = accent)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Gowşuryş Maglumatlary",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                )
                            }

                            if (type == ListingType.UC_PACK) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("Paket Sany", style = MaterialTheme.typography.bodyMedium)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { if (quantity > 1) quantity-- },
                                            enabled = quantity > 1,
                                        ) {
                                            Icon(Icons.Filled.Remove, contentDescription = "Azalt")
                                        }
                                        Text(
                                            text = "$quantity",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.titleMedium,
                                            modifier = Modifier.padding(horizontal = 8.dp),
                                        )
                                        IconButton(
                                            onClick = { if (quantity < maxQty) quantity++ },
                                            enabled = quantity < maxQty,
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = "Köpelt")
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = pubgPlayerId,
                                onValueChange = {
                                    pubgPlayerId = it
                                    validationError = null
                                },
                                label = {
                                    Text(
                                        if (type == ListingType.UC_PACK) "PUBG Oýunçy ID (Hökmany)"
                                        else "PUBG ID ýa-da Aragatnaşyk"
                                    )
                                },
                                placeholder = { Text("Mysal: 5123456789") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = if (type == ListingType.UC_PACK) KeyboardType.Number else KeyboardType.Text
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = accent,
                                    unfocusedBorderColor = ObsidianOutline,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("checkout_player_id_input"),
                            )

                            OutlinedTextField(
                                value = buyerNote,
                                onValueChange = { if (it.length <= 300) buyerNote = it },
                                label = { Text("Satyja Bellik (Hökmany däl)") },
                                placeholder = { Text("Oýundaky adyňyz ýa-da gowşuryş belligi...") },
                                maxLines = 3,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = accent,
                                    unfocusedBorderColor = ObsidianOutline,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("checkout_note_input"),
                            )

                            if (validationError != null) {
                                Text(
                                    text = validationError ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fullscreenImageUri?.let { uri ->
        val fullBitmap = remember(uri) { decodeDataUriToImageBitmap(uri) }
        if (fullBitmap != null) {
            Dialog(
                onDismissRequest = { fullscreenImageUri = null },
                properties = DialogProperties(usePlatformDefaultWidth = false),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.94f))
                        .clickable { fullscreenImageUri = null },
                ) {
                    Image(
                        bitmap = fullBitmap,
                        contentDescription = listing.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                    )
                    IconButton(
                        onClick = { fullscreenImageUri = null },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(20.dp)
                            .clip(CircleShape)
                            .background(ObsidianSurface),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Ýap", tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricItem(
    label: String,
    value: String,
    valueColor: Color,
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = valueColor,
        )
    }
}
