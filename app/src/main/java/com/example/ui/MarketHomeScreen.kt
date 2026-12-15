package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Listing
import com.example.data.ListingType
import com.example.data.SellerRatingSummary
import com.example.data.ServerRegion
import com.example.data.UiState
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlacierCyan
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.RoyaleGold
import com.example.ui.theme.RoyaleGoldContainer

@Composable
fun MarketHomeScreen(
    listingsState: UiState<List<Listing>>,
    filterState: MarketFilterState,
    currentUserId: String,
    favoriteIds: Set<String>,
    sellerRatings: Map<String, SellerRatingSummary>,
    onSearchChange: (String) -> Unit,
    onCategoryChange: (MarketFilterCategory) -> Unit,
    onRegionChange: (ServerRegion?) -> Unit,
    onSortChange: (MarketSortOption) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onListingClick: (Listing) -> Unit,
    onCreateClick: (ListingType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeItems = (listingsState as? UiState.Success)?.data.orEmpty()
    val ucCount = activeItems.count { it.resolvedType() == ListingType.UC_PACK }
    val obzorCount = activeItems.count { it.resolvedType() == ListingType.OBZOR }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Brand Header Bar
        item(key = "brand_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_uc_market_icon),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .border(1.dp, RoyaleGold.copy(alpha = 0.7f), RoundedCornerShape(11.dp)),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                        )
                        Text(
                            text = "UC we Obzor Bazary",
                            style = MaterialTheme.typography.bodySmall,
                            color = RoyaleGold,
                        )
                    }
                }

                Surface(
                    color = ObsidianSurface,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.border(1.dp, ObsidianOutline, RoundedCornerShape(50)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(EmeraldSuccess)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "JANLY",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldSuccess,
                        )
                    }
                }
            }
        }

        // Hero Banner
        item(key = "hero_banner") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(RoyaleGold.copy(alpha = 0.65f), ObsidianOutline)
                        ),
                        shape = RoundedCornerShape(24.dp),
                    ),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_banner),
                    contentDescription = "TürkmenPUBG Witrina",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    ObsidianBackground.copy(alpha = 0.94f),
                                    ObsidianBackground.copy(alpha = 0.42f),
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    StatusPill(
                        text = "ÇALT GOWŞURYŞ • TMT",
                        containerColor = RoyaleGoldContainer,
                        contentColor = RoyaleGold,
                    )
                    Text(
                        text = "PUBG UC we Obzor Witrini",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                    )
                    Text(
                        text = "ID arkaly çalt UC ýükleýji we barlanan hasap obzorlary",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = RoyaleGold,
                            shape = RoundedCornerShape(11.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(11.dp))
                                .testTag("hero_sell_button"),
                            onClick = { onCreateClick(ListingType.UC_PACK) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    tint = ObsidianBackground,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Bildiriş Goş",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = ObsidianBackground,
                                )
                            }
                        }
                        Surface(
                            color = ObsidianSurface.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(11.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(11.dp))
                                .border(1.dp, GlacierCyan.copy(alpha = 0.45f), RoundedCornerShape(11.dp)),
                            onClick = { onCreateClick(ListingType.OBZOR) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MilitaryTech,
                                    contentDescription = null,
                                    tint = GlacierCyan,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Obzor Sat",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GlacierCyan,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Stats Strip
        if (activeItems.isNotEmpty()) {
            item(key = "quick_pulse") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, ObsidianOutline, RoundedCornerShape(14.dp)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, tint = RoyaleGold, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "$ucCount UC Paketi",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                            )
                        }
                    }
                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, ObsidianOutline, RoundedCornerShape(14.dp)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.MilitaryTech, contentDescription = null, tint = GlacierCyan, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "$obzorCount Obzor Hasap",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                            )
                        }
                    }
                }
            }
        }

        // Search Bar
        item(key = "search_bar") {
            OutlinedTextField(
                value = filterState.query,
                onValueChange = onSearchChange,
                placeholder = { Text("660 UC, M416 Buz, Fatih hasap gözle...") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Bildiriş gözle",
                        tint = RoyaleGold,
                    )
                },
                trailingIcon = {
                    if (filterState.query.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "Gözlegi arassala")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ObsidianSurface,
                    unfocusedContainerColor = ObsidianSurface,
                    focusedBorderColor = RoyaleGold,
                    unfocusedBorderColor = ObsidianOutline,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("market_search_input"),
            )
        }

        // Category + Region + Sort Filter Chips
        item(key = "filter_chips") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MarketFilterCategory.entries) { category ->
                        val selected = filterState.category == category
                        val isFavChip = category == MarketFilterCategory.FAVORITES
                        FilterChip(
                            selected = selected,
                            onClick = { onCategoryChange(category) },
                            leadingIcon = if (isFavChip) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.Favorite,
                                        contentDescription = null,
                                        tint = if (selected) ObsidianBackground else CrimsonError,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            } else null,
                            label = {
                                Text(
                                    if (isFavChip && favoriteIds.isNotEmpty()) "${category.label} (${favoriteIds.size})"
                                    else category.label
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (isFavChip) CrimsonError else RoyaleGold,
                                selectedLabelColor = if (isFavChip) Color.White else ObsidianBackground,
                                containerColor = ObsidianSurface,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            modifier = Modifier.testTag("filter_cat_${category.name.lowercase()}"),
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = filterState.region == null,
                            onClick = { onRegionChange(null) },
                            label = { Text("Ähli Sebitler") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ObsidianSurfaceVariant,
                                selectedLabelColor = GlacierCyan,
                                containerColor = ObsidianSurface,
                            ),
                        )
                    }
                    items(ServerRegion.entries) { region ->
                        FilterChip(
                            selected = filterState.region == region,
                            onClick = {
                                onRegionChange(if (filterState.region == region) null else region)
                            },
                            label = { Text(region.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ObsidianSurfaceVariant,
                                selectedLabelColor = GlacierCyan,
                                containerColor = ObsidianSurface,
                            ),
                        )
                    }
                }

                // Sort Options Row
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    item {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Sort,
                            contentDescription = "Tertiple",
                            tint = RoyaleGold,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    items(MarketSortOption.entries) { option ->
                        val selected = filterState.sortBy == option
                        FilterChip(
                            selected = selected,
                            onClick = { onSortChange(option) },
                            label = { Text(option.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyaleGoldContainer,
                                selectedLabelColor = RoyaleGold,
                                containerColor = ObsidianSurface,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            modifier = Modifier.testTag("sort_opt_${option.name.lowercase()}"),
                        )
                    }
                }
            }
        }

        // Feed States
        when (listingsState) {
            is UiState.Loading -> {
                item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = RoyaleGold)
                    }
                }
            }

            is UiState.Error -> {
                item(key = "error") {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = listingsState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }

            is UiState.Success -> {
                val itemsList = listingsState.data
                if (itemsList.isEmpty()) {
                    if (filterState.query.isNotBlank() ||
                        filterState.category != MarketFilterCategory.ALL ||
                        filterState.region != null
                    ) {
                        item(key = "empty_filter") {
                            Surface(
                                color = ObsidianSurface,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, ObsidianOutline, RoundedCornerShape(18.dp)),
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Storefront,
                                        contentDescription = null,
                                        tint = AmberAccent,
                                        modifier = Modifier.size(36.dp),
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = if (filterState.category == MarketFilterCategory.FAVORITES) {
                                            "Entek halanan bildirişiňiz ýok"
                                        } else {
                                            "Gözlegiňize laýyk bildiriş tapylmady"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    TextButton(
                                        onClick = {
                                            onSearchChange("")
                                            onCategoryChange(MarketFilterCategory.ALL)
                                            onRegionChange(null)
                                            onSortChange(MarketSortOption.NEWEST)
                                        },
                                    ) {
                                        Text("Süzgüçleri Arassala")
                                    }
                                }
                            }
                        }
                    } else {
                        item(key = "empty_marketplace") {
                            EmptyMarketplaceCard(
                                onCreateUcClick = { onCreateClick(ListingType.UC_PACK) },
                                onCreateObzorClick = { onCreateClick(ListingType.OBZOR) },
                            )
                        }
                    }
                } else {
                    item(key = "result_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Işjeň Bildirişler (${itemsList.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = filterState.sortBy.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = RoyaleGold,
                            )
                        }
                    }
                    items(itemsList, key = { it.id }) { listing ->
                        MarketplaceListingCard(
                            listing = listing,
                            isOwnListing = listing.sellerId == currentUserId,
                            isFavorite = favoriteIds.contains(listing.id),
                            sellerRating = sellerRatings[listing.sellerId],
                            onToggleFavorite = { onToggleFavorite(listing.id) },
                            onClick = { onListingClick(listing) },
                        )
                    }
                }
            }
        }
    }
}
