package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DeliverySpeed
import com.example.data.Listing
import com.example.data.ListingStatus
import com.example.data.ListingType
import com.example.data.ServerRegion
import com.example.data.ShowcaseArtwork
import com.example.data.StandardUcPresets
import com.example.data.decodeDataUriToImageBitmap
import com.example.data.encodePickedImageToDataUri
import com.example.ui.theme.GlacierCyan
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RoyaleGold
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateOrEditListingScreen(
    initialType: ListingType,
    editingListing: Listing?,
    currentUserId: String,
    sellerDisplayName: String,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSubmitCreate: (Listing) -> Unit,
    onSubmitUpdate: (Listing) -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val isEditing = editingListing != null
    var selectedType by remember(editingListing, initialType) {
        mutableStateOf(editingListing?.resolvedType() ?: initialType)
    }
    var title by remember(editingListing) { mutableStateOf(editingListing?.title ?: "") }
    var description by remember(editingListing) { mutableStateOf(editingListing?.description ?: "") }
    var priceText by remember(editingListing) {
        mutableStateOf(
            if (editingListing != null) {
                if (editingListing.priceTry % 1.0 == 0.0) editingListing.priceTry.toLong().toString()
                else editingListing.priceTry.toString()
            } else ""
        )
    }
    var ucAmountText by remember(editingListing) {
        mutableStateOf(editingListing?.ucAmount?.takeIf { it > 0 }?.toString() ?: "")
    }
    var stockText by remember(editingListing) {
        mutableStateOf(editingListing?.stockCount?.toString() ?: if (selectedType == ListingType.UC_PACK) "25" else "1")
    }
    var selectedRegion by remember(editingListing) {
        mutableStateOf(editingListing?.resolvedRegion() ?: ServerRegion.GLOBAL)
    }
    var selectedDelivery by remember(editingListing) {
        mutableStateOf(
            editingListing?.resolvedDelivery()
                ?: if (selectedType == ListingType.UC_PACK) DeliverySpeed.INSTANT else DeliverySpeed.MANUAL
        )
    }
    var selectedArtwork by remember(editingListing) {
        mutableStateOf(
            editingListing?.resolvedArtwork()
                ?: if (selectedType == ListingType.UC_PACK) ShowcaseArtwork.UC_CRATE else ShowcaseArtwork.OBZOR_MYTHIC
        )
    }
    var levelText by remember(editingListing) {
        mutableStateOf(editingListing?.accountLevel?.takeIf { it > 0 }?.toString() ?: "")
    }
    var mythicText by remember(editingListing) {
        mutableStateOf(editingListing?.mythicCount?.takeIf { it > 0 }?.toString() ?: "")
    }
    var rankTier by remember(editingListing) { mutableStateOf(editingListing?.rankTier ?: "") }
    var skinTagInput by remember { mutableStateOf("") }
    val skinTags = remember(editingListing) {
        mutableStateListOf<String>().apply {
            addAll(editingListing?.highlightSkins ?: emptyList())
        }
    }
    val customImages = remember(editingListing) {
        mutableStateListOf<String>().apply {
            addAll(editingListing?.customImages ?: emptyList())
        }
    }
    var isProcessingImages by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(3),
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            isProcessingImages = true
            val remainingSlots = (3 - customImages.size).coerceAtLeast(0)
            var skippedCount = 0
            uris.take(remainingSlots).forEach { uri ->
                val encoded = encodePickedImageToDataUri(context, uri)
                if (encoded != null) {
                    customImages.add(encoded)
                } else {
                    skippedCount++
                }
            }
            if (skippedCount > 0) {
                errorMessage = "Käbir suratlar ölçegi sebäpli goşulmady."
            }
            isProcessingImages = false
        }
    }

    val accent = if (selectedType == ListingType.UC_PACK) RoyaleGold else GlacierCyan

    Scaffold(
        containerColor = ObsidianBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditing) "Bildirişi Üýtget" else "Täze Bildiriş Goş",
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("create_listing_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Yza gaýt")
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
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ObsidianOutline),
            ) {
                Box(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Button(
                        enabled = !isBusy && !isProcessingImages,
                        onClick = {
                            val cleanTitle = title.trim()
                            val parsedPrice = priceText.replace(",", ".").toDoubleOrNull()
                            val parsedUc = ucAmountText.toLongOrNull() ?: 0L
                            val parsedStock = stockText.toLongOrNull() ?: 1L
                            val parsedLevel = levelText.toLongOrNull() ?: 0L
                            val parsedMythic = mythicText.toLongOrNull() ?: 0L

                            when {
                                cleanTitle.length !in 3..80 -> {
                                    errorMessage = "Sözbaşy 3 bilen 80 harp aralygynda bolmaly."
                                }
                                parsedPrice == null || parsedPrice <= 0.0 || parsedPrice > 100000.0 -> {
                                    errorMessage = "Dogry baha giriziň (1 - 100.000 TMT)."
                                }
                                selectedType == ListingType.UC_PACK && parsedUc <= 0L -> {
                                    errorMessage = "UC paketi üçin UC mukdaryny giriziň."
                                }
                                parsedStock < 1L || parsedStock > 9999L -> {
                                    errorMessage = "Ätiýaç sany 1 bilen 9999 aralygynda bolmaly."
                                }
                                selectedType == ListingType.OBZOR && parsedLevel !in 0L..150L -> {
                                    errorMessage = "Hasap derejesi 0 bilen 150 aralygynda bolmaly."
                                }
                                else -> {
                                    errorMessage = null
                                    val candidate = Listing(
                                        id = editingListing?.id ?: "",
                                        sellerId = editingListing?.sellerId ?: currentUserId,
                                        sellerName = sellerDisplayName,
                                        listingType = selectedType.name,
                                        title = cleanTitle,
                                        description = description.trim().take(500),
                                        priceTry = parsedPrice,
                                        ucAmount = parsedUc,
                                        serverRegion = selectedRegion.name,
                                        deliverySpeed = selectedDelivery.name,
                                        accountLevel = if (selectedType == ListingType.OBZOR) parsedLevel else 0L,
                                        mythicCount = if (selectedType == ListingType.OBZOR) parsedMythic else 0L,
                                        rankTier = if (selectedType == ListingType.OBZOR) rankTier.trim().take(40) else "",
                                        highlightSkins = skinTags.toList(),
                                        customImages = customImages.toList(),
                                        showcaseImageKey = selectedArtwork.key,
                                        status = editingListing?.status ?: ListingStatus.ACTIVE.name,
                                        stockCount = parsedStock,
                                        createdAt = editingListing?.createdAt,
                                    )
                                    if (isEditing) onSubmitUpdate(candidate) else onSubmitCreate(candidate)
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = ObsidianBackground,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("publish_listing_button"),
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = ObsidianBackground,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isEditing) "Üýtgeşmeleri Ýatda Sakla" else "Bildirişi Paýlaş",
                                fontWeight = FontWeight.Bold,
                            )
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
                if (!isEditing) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ListingType.entries.forEachIndexed { index, type ->
                            SegmentedButton(
                                selected = selectedType == type,
                                onClick = {
                                    selectedType = type
                                    if (type == ListingType.UC_PACK) {
                                        selectedDelivery = DeliverySpeed.INSTANT
                                        selectedArtwork = ShowcaseArtwork.UC_CRATE
                                        if (stockText == "1") stockText = "25"
                                    } else {
                                        selectedDelivery = DeliverySpeed.MANUAL
                                        selectedArtwork = ShowcaseArtwork.OBZOR_MYTHIC
                                        stockText = "1"
                                    }
                                },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = ListingType.entries.size,
                                ),
                                modifier = Modifier.testTag("type_toggle_${type.name.lowercase()}"),
                            ) {
                                Text(type.label)
                            }
                        }
                    }
                }

                // Quick UC Presets
                if (selectedType == ListingType.UC_PACK && !isEditing) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Çalt UC Paketi Şablonlary",
                            style = MaterialTheme.typography.labelMedium,
                            color = RoyaleGold,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(StandardUcPresets) { preset ->
                                FilterChip(
                                    selected = ucAmountText == preset.ucAmount.toString(),
                                    onClick = {
                                        ucAmountText = preset.ucAmount.toString()
                                        title = preset.title
                                        priceText = preset.suggestedPriceTry.toLong().toString()
                                        description = preset.description
                                        selectedArtwork = ShowcaseArtwork.UC_CRATE
                                    },
                                    label = { Text("${preset.ucAmount} UC") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RoyaleGold,
                                        selectedLabelColor = ObsidianBackground,
                                        containerColor = ObsidianSurface,
                                    ),
                                )
                            }
                        }
                    }
                }

                // Core Inputs
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 80) title = it },
                    label = { Text("Bildiriş Sözbaşysy") },
                    placeholder = {
                        Text(
                            if (selectedType == ListingType.UC_PACK) "Mysal: 660 UC Çalt ID Ýükleme"
                            else "Mysal: 76 Lv Fatih + M416 Buz Diýary Lv.7"
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = ObsidianOutline,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("listing_title_input"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("Baha (TMT)") },
                        placeholder = { Text("185") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent,
                            unfocusedBorderColor = ObsidianOutline,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("listing_price_input"),
                    )

                    OutlinedTextField(
                        value = ucAmountText,
                        onValueChange = { if (it.all { ch -> ch.isDigit() }) ucAmountText = it },
                        label = {
                            Text(if (selectedType == ListingType.UC_PACK) "UC Mukdary" else "Hasapdaky UC")
                        },
                        placeholder = { Text("660") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent,
                            unfocusedBorderColor = ObsidianOutline,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("listing_uc_input"),
                    )
                }

                if (selectedType == ListingType.OBZOR) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = levelText,
                            onValueChange = { if (it.all { ch -> ch.isDigit() }) levelText = it },
                            label = { Text("Dereje") },
                            placeholder = { Text("75") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = mythicText,
                            onValueChange = { if (it.all { ch -> ch.isDigit() }) mythicText = it },
                            label = { Text("Mifik Sany") },
                            placeholder = { Text("24") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = rankTier,
                            onValueChange = { if (it.length <= 40) rankTier = it },
                            label = { Text("Rank") },
                            placeholder = { Text("As / Fatih") },
                            singleLine = true,
                            modifier = Modifier.weight(1.2f),
                        )
                    }

                    // Highlight Skins Tag Builder
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Esasy Kostýum / Ýarag Bellikleri (Iň köp 6)",
                            style = MaterialTheme.typography.labelMedium,
                            color = GlacierCyan,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = skinTagInput,
                                onValueChange = { if (it.length <= 40) skinTagInput = it },
                                placeholder = { Text("Mysal: M416 Buz Lv.7") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            Button(
                                enabled = skinTagInput.trim().isNotEmpty() && skinTags.size < 6,
                                onClick = {
                                    skinTags.add(skinTagInput.trim())
                                    skinTagInput = ""
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(52.dp),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Bellik goş")
                            }
                        }
                        if (skinTags.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                skinTags.forEachIndexed { idx, tag ->
                                    InputChip(
                                        selected = true,
                                        onClick = { skinTags.removeAt(idx) },
                                        label = { Text(tag) },
                                        trailingIcon = {
                                            Icon(
                                                Icons.Filled.Close,
                                                contentDescription = "Aýyr",
                                                modifier = Modifier.size(16.dp),
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                // Real Obzor / Listing Screenshots via Android Photo Picker (Zero-permission)
                Surface(
                    color = ObsidianSurface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ObsidianOutline, RoundedCornerShape(16.dp)),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Hakyky Ekran Suratlary (${customImages.size}/3)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = accent,
                                )
                                Text(
                                    text = "Galereýadan obzor ýa-da inwentar suratlaryny goşup bilersiňiz.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            OutlinedButton(
                                enabled = customImages.size < 3 && !isProcessingImages,
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("pick_obzor_photos_button"),
                            ) {
                                if (isProcessingImages) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Surat Saýla")
                                }
                            }
                        }

                        if (customImages.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(customImages.size) { index ->
                                    val dataUri = customImages[index]
                                    val bitmap = remember(dataUri) { decodeDataUriToImageBitmap(dataUri) }
                                    Box(
                                        modifier = Modifier
                                            .size(92.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
                                    ) {
                                        if (bitmap != null) {
                                            Image(
                                                bitmap = bitmap,
                                                contentDescription = "Saýlanan surat ${index + 1}",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                        IconButton(
                                            onClick = { customImages.removeAt(index) },
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(ObsidianBackground.copy(alpha = 0.8f)),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = "Suraty aýyr",
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = stockText,
                        onValueChange = { if (it.all { ch -> ch.isDigit() }) stockText = it },
                        label = { Text("Ätiýaç Sany") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }

                // Region & Delivery Speed
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Serwer Sebiti", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ServerRegion.entries) { region ->
                            FilterChip(
                                selected = selectedRegion == region,
                                onClick = { selectedRegion = region },
                                label = { Text(region.label) },
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Gowşuryş Görnüşi", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(DeliverySpeed.entries) { speed ->
                            FilterChip(
                                selected = selectedDelivery == speed,
                                onClick = { selectedDelivery = speed },
                                label = { Text(speed.label) },
                            )
                        }
                    }
                }

                // Artwork Picker (Fallback Cover)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Witrina Kapak Suraty", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ShowcaseArtwork.entries.forEach { artwork ->
                            val isSelected = selectedArtwork == artwork
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ObsidianSurface)
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) accent else ObsidianOutline,
                                        shape = RoundedCornerShape(14.dp),
                                    )
                                    .clickable { selectedArtwork = artwork }
                                    .padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Image(
                                    painter = painterResource(id = artworkResFor(artwork)),
                                    contentDescription = artwork.label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = artwork.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 500) description = it },
                    label = { Text("Giňişleýin Düşündiriş") },
                    placeholder = { Text("Gowşuryş şertleri, hasap baglary ýa-da goşmaça bellikler...") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("listing_description_input"),
                )

                if (errorMessage != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = errorMessage ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }
        }
    }
}
