package com.example.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Listing
import com.example.data.ListingStatus
import com.example.data.ListingType
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.SellerRatingSummary
import com.example.data.UiState
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlacierCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RoyaleGold

@Composable
fun SellerHubScreen(
    myListingsState: UiState<List<Listing>>,
    sellerOrdersState: UiState<List<Order>>,
    myRating: SellerRatingSummary?,
    isBusy: Boolean,
    onCreateClick: (ListingType) -> Unit,
    onEditListing: (Listing) -> Unit,
    onUpdateStatus: (String, ListingStatus) -> Unit,
    onDeleteListing: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var deletingListing by remember { mutableStateOf<Listing?>(null) }

    val listings = (myListingsState as? UiState.Success)?.data.orEmpty()
    val orders = (sellerOrdersState as? UiState.Success)?.data.orEmpty()
    val activeCount = listings.count { it.resolvedStatus() == ListingStatus.ACTIVE }
    val completedSales = orders.count { it.resolvedStatus() == OrderStatus.COMPLETED }
    val totalRevenue = orders
        .filter { it.resolvedStatus() == OrderStatus.COMPLETED || it.resolvedStatus() == OrderStatus.DELIVERED }
        .sumOf { it.totalPriceTry }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "seller_header") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Satyjy Paneli",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                    )
                    SellerRatingInlineBadge(ratingSummary = myRating)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StatTile(
                        title = "Işjeň Bildiriş",
                        value = "$activeCount",
                        accent = RoyaleGold,
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        title = "Tamamlanan",
                        value = "$completedSales",
                        accent = EmeraldSuccess,
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        title = "Jemi Girdeji",
                        value = formatTry(totalRevenue),
                        accent = GlacierCyan,
                        modifier = Modifier.weight(1.3f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { onCreateClick(ListingType.UC_PACK) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyaleGold,
                            contentColor = ObsidianBackground,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("seller_add_uc_button"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("UC Paketi Sat", maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = { onCreateClick(ListingType.OBZOR) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("seller_add_obzor_button"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Obzor Paýlaş", maxLines = 1)
                    }
                }
            }
        }

        when (myListingsState) {
            is UiState.Loading -> {
                item(key = "seller_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = RoyaleGold)
                    }
                }
            }

            is UiState.Error -> {
                item(key = "seller_error") {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = myListingsState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }

            is UiState.Success -> {
                if (listings.isEmpty()) {
                    item(key = "seller_empty") {
                        Surface(
                            color = ObsidianSurface,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ObsidianOutline, RoundedCornerShape(18.dp)),
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Sell,
                                    contentDescription = null,
                                    tint = RoyaleGold,
                                    modifier = Modifier.size(40.dp),
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Entek satyjy bildirişiňiz ýok",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Ýokardaky düwmelerden çaltlyk bilen UC paketi ýa-da PUBG hasap obzor bildirişini döredip bilersiňiz.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    item(key = "my_listings_title") {
                        Text(
                            text = "Bildirişlerim (${listings.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    items(listings, key = { it.id }) { listing ->
                        SellerListingManageCard(
                            listing = listing,
                            isBusy = isBusy,
                            onEdit = { onEditListing(listing) },
                            onTogglePause = {
                                val next = if (listing.resolvedStatus() == ListingStatus.ACTIVE) {
                                    ListingStatus.PAUSED
                                } else {
                                    ListingStatus.ACTIVE
                                }
                                onUpdateStatus(listing.id, next)
                            },
                            onMarkSold = { onUpdateStatus(listing.id, ListingStatus.SOLD) },
                            onRequestDelete = { deletingListing = listing },
                        )
                    }
                }
            }
        }
    }

    deletingListing?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingListing = null },
            title = { Text("Bildirişi Poz") },
            text = { Text("\"${target.title}\" bildirişini hemişelik pozmak isleýärsiňizmi?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteListing(target.id)
                        deletingListing = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Poz")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingListing = null }) {
                    Text("Goýbolsun Et")
                }
            },
        )
    }
}

@Composable
private fun StatTile(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.border(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(accent.copy(alpha = 0.45f), ObsidianOutline)
            ),
            shape = RoundedCornerShape(16.dp),
        ),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SellerListingManageCard(
    listing: Listing,
    isBusy: Boolean,
    onEdit: () -> Unit,
    onTogglePause: () -> Unit,
    onMarkSold: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    val status = listing.resolvedStatus()
    val (bg, fg) = listingStatusColors(status)

    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianOutline, RoundedCornerShape(18.dp)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(text = listing.resolvedType().label, containerColor = ObsidianBackground, contentColor = RoyaleGold)
                    StatusPill(text = status.label, containerColor = bg, contentColor = fg)
                }
                Text(
                    text = formatTry(listing.priceTry),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = RoyaleGold,
                )
            }

            Text(
                text = listing.title,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        enabled = !isBusy,
                        onClick = onTogglePause,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(
                            imageVector = if (status == ListingStatus.ACTIVE) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (status == ListingStatus.ACTIVE) "Sakla" else "Ýaýla")
                    }

                    if (status != ListingStatus.SOLD) {
                        TextButton(
                            enabled = !isBusy,
                            onClick = onMarkSold,
                        ) {
                            Text("Satyldy Belle")
                        }
                    }
                }

                Row {
                    IconButton(onClick = onEdit, enabled = !isBusy) {
                        Icon(Icons.Filled.Edit, contentDescription = "Bildirişi üýtget", tint = GlacierCyan)
                    }
                    IconButton(onClick = onRequestDelete, enabled = !isBusy) {
                        Icon(Icons.Filled.Delete, contentDescription = "Bildirişi poz", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}
