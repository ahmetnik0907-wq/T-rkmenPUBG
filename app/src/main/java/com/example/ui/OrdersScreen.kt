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
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ListingType
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.SellerReview
import com.example.data.UiState
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlacierCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.RoyaleGold
import com.example.ui.theme.RoyaleGoldContainer

@Composable
fun OrdersScreen(
    myPurchasesState: UiState<List<Order>>,
    sellerOrdersState: UiState<List<Order>>,
    reviewsByOrderId: Map<String, SellerReview>,
    isBusy: Boolean,
    onSellerUpdateOrder: (orderId: String, status: OrderStatus, deliveryInfo: String) -> Unit,
    onBuyerUpdateOrder: (orderId: String, status: OrderStatus) -> Unit,
    onOpenChat: (Order) -> Unit,
    onSubmitReview: (order: Order, rating: Int, comment: String, onSuccess: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedSegment by remember { mutableIntStateOf(0) } // 0: Satyn Alanlarym, 1: Satuwlarym
    var deliveryDialogOrder by remember { mutableStateOf<Order?>(null) }
    var deliveryNoteInput by remember { mutableStateOf("") }

    var reviewDialogOrder by remember { mutableStateOf<Order?>(null) }
    var reviewStars by remember { mutableIntStateOf(5) }
    var reviewComment by remember { mutableStateOf("") }

    val incomingPendingCount = (sellerOrdersState as? UiState.Success)?.data
        ?.count { it.resolvedStatus() == OrderStatus.PENDING || it.resolvedStatus() == OrderStatus.PROCESSING }
        ?: 0

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Sargyt Yzarlaýjy",
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
        )
        Spacer(modifier = Modifier.height(12.dp))

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = selectedSegment == 0,
                onClick = { selectedSegment = 0 },
                shape = SegmentedButtonDefaults.itemShape(0, 2),
                modifier = Modifier.testTag("orders_tab_purchases"),
            ) {
                Text("Satyn Alanlarym")
            }
            SegmentedButton(
                selected = selectedSegment == 1,
                onClick = { selectedSegment = 1 },
                shape = SegmentedButtonDefaults.itemShape(1, 2),
                modifier = Modifier.testTag("orders_tab_sales"),
            ) {
                Text(
                    if (incomingPendingCount > 0) "Satuwlarym ($incomingPendingCount)"
                    else "Satuwlarym"
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        val activeState = if (selectedSegment == 0) myPurchasesState else sellerOrdersState
        when (activeState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = RoyaleGold)
                }
            }

            is UiState.Error -> {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = activeState.message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }

            is UiState.Success -> {
                val orders = activeState.data
                if (orders.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                contentDescription = null,
                                tint = RoyaleGold.copy(alpha = 0.7f),
                                modifier = Modifier.size(48.dp),
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (selectedSegment == 0) "Entek sargyt bermediňiz"
                                else "Entek gelen sargyt ýok",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (selectedSegment == 0) "Bazar bölümden UC paketi ýa-da Obzor satyn alyp bilersiňiz."
                                else "Bildiriş goýanyňyzda gelen sargytlar şu ýerde görkeziler.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(orders, key = { it.id }) { order ->
                            OrderCard(
                                order = order,
                                existingReview = reviewsByOrderId[order.id],
                                isSellerView = selectedSegment == 1,
                                isBusy = isBusy,
                                onStartProcessing = {
                                    onSellerUpdateOrder(
                                        order.id,
                                        OrderStatus.PROCESSING,
                                        "Sargydyňyz işe alyndy.",
                                    )
                                },
                                onOpenDeliverDialog = {
                                    deliveryDialogOrder = order
                                    deliveryNoteInput = if (order.resolvedType() == ListingType.UC_PACK) {
                                        "ID ${order.pubgPlayerId} hasabyna ${order.ucAmount * order.quantity} UC ugradyldy."
                                    } else {
                                        "Hasap geçiriş maglumatlary alyja ugradyldy."
                                    }
                                },
                                onSellerCancel = {
                                    onSellerUpdateOrder(
                                        order.id,
                                        OrderStatus.CANCELLED,
                                        "Satyjy tarapyndan ýatyryldy.",
                                    )
                                },
                                onBuyerConfirm = {
                                    onBuyerUpdateOrder(order.id, OrderStatus.COMPLETED)
                                },
                                onBuyerCancel = {
                                    onBuyerUpdateOrder(order.id, OrderStatus.CANCELLED)
                                },
                                onOpenChat = { onOpenChat(order) },
                                onOpenReviewDialog = {
                                    reviewDialogOrder = order
                                    reviewStars = 5
                                    reviewComment = ""
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    deliveryDialogOrder?.let { order ->
        AlertDialog(
            onDismissRequest = { deliveryDialogOrder = null },
            title = { Text("Sargydy Gowşur") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${order.listingTitle} • Nyşana ID: ${order.pubgPlayerId}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = deliveryNoteInput,
                        onValueChange = { if (it.length <= 300) deliveryNoteInput = it },
                        label = { Text("Gowşuryş / Amaly Bellik") },
                        placeholder = { Text("UC ýükleme belgisi ýa-da gowşuryş habary") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSellerUpdateOrder(
                            order.id,
                            OrderStatus.DELIVERED,
                            deliveryNoteInput.ifBlank { "Gowşuryldy." },
                        )
                        deliveryDialogOrder = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldSuccess,
                        contentColor = ObsidianBackground,
                    ),
                ) {
                    Text("Gowşuryldy Belle")
                }
            },
            dismissButton = {
                TextButton(onClick = { deliveryDialogOrder = null }) {
                    Text("Goýbolsun Et")
                }
            },
        )
    }

    reviewDialogOrder?.let { order ->
        AlertDialog(
            onDismissRequest = { reviewDialogOrder = null },
            title = { Text("Satyjyny Bahalandyr") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "${order.sellerName} • ${order.listingTitle}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    StarRatingRow(
                        rating = reviewStars,
                        onRatingChange = { reviewStars = it },
                        starSize = 28,
                    )
                    OutlinedTextField(
                        value = reviewComment,
                        onValueChange = { if (it.length <= 300) reviewComment = it },
                        label = { Text("Teswir (Hökmany däl)") },
                        placeholder = { Text("Çalt we ygtybarly gowşuryş!") },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("review_comment_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy,
                    onClick = {
                        onSubmitReview(order, reviewStars, reviewComment) {
                            reviewDialogOrder = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyaleGold,
                        contentColor = ObsidianBackground,
                    ),
                    modifier = Modifier.testTag("submit_review_button"),
                ) {
                    Text("Bahany Ugrat", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { reviewDialogOrder = null }) {
                    Text("Goýbolsun Et")
                }
            },
        )
    }
}

@Composable
private fun OrderCard(
    order: Order,
    existingReview: SellerReview?,
    isSellerView: Boolean,
    isBusy: Boolean,
    onStartProcessing: () -> Unit,
    onOpenDeliverDialog: () -> Unit,
    onSellerCancel: () -> Unit,
    onBuyerConfirm: () -> Unit,
    onBuyerCancel: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenReviewDialog: () -> Unit,
) {
    val status = order.resolvedStatus()
    val (badgeBg, badgeFg) = orderStatusColors(status)

    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianOutline, RoundedCornerShape(18.dp))
            .testTag("order_card_${order.id}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatusPill(
                    text = status.label,
                    containerColor = badgeBg,
                    contentColor = badgeFg,
                )
                Text(
                    text = formatTimestamp(order.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = order.listingTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                    Text(
                        text = if (isSellerView) "Alyjy: ${order.buyerName} • ${order.quantity} sany"
                        else "Satyjy: ${order.sellerName} • ${order.quantity} sany",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = formatTry(order.totalPriceTry),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = RoyaleGold,
                )
            }

            Surface(
                color = ObsidianSurfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Nyşana ID / Aragatnaşyk: ${order.pubgPlayerId}",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = GlacierCyan,
                    )
                    if (order.buyerNote.isNotBlank()) {
                        Text(
                            text = "Alyjy Belligi: ${order.buyerNote}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (order.deliveryInfo.isNotBlank()) {
                        Text(
                            text = "Gowşuryş: ${order.deliveryInfo}",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldSuccess,
                        )
                    }
                }
            }

            // Live Order Chat Button
            OutlinedButton(
                onClick = onOpenChat,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("order_chat_button_${order.id}"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Chat,
                    contentDescription = null,
                    tint = GlacierCyan,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isSellerView) "Alyjy bilen Canly Söhbet" else "Satyjy bilen Canly Söhbet",
                    color = GlacierCyan,
                )
            }

            if (isSellerView && (status == OrderStatus.PENDING || status == OrderStatus.PROCESSING)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (status == OrderStatus.PENDING) {
                        OutlinedButton(
                            enabled = !isBusy,
                            onClick = onStartProcessing,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Işe Al", maxLines = 1)
                        }
                    }
                    Button(
                        enabled = !isBusy,
                        onClick = onOpenDeliverDialog,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldSuccess,
                            contentColor = ObsidianBackground,
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Gowşur", maxLines = 1)
                    }
                    TextButton(
                        enabled = !isBusy,
                        onClick = onSellerCancel,
                    ) {
                        Text("Ýatyr", color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            if (!isSellerView && status == OrderStatus.DELIVERED) {
                Button(
                    enabled = !isBusy,
                    onClick = onBuyerConfirm,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldSuccess,
                        contentColor = ObsidianBackground,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Gowşuryşy Tassykla we Tamamla", fontWeight = FontWeight.Bold)
                }
            }

            if (!isSellerView && status == OrderStatus.PENDING) {
                OutlinedButton(
                    enabled = !isBusy,
                    onClick = onBuyerCancel,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Sargydy Ýatyr", color = MaterialTheme.colorScheme.error)
                }
            }

            // Seller Rating CTA / Submitted Review Display
            if (!isSellerView && status == OrderStatus.COMPLETED) {
                if (existingReview == null) {
                    Button(
                        enabled = !isBusy,
                        onClick = onOpenReviewDialog,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyaleGold,
                            contentColor = ObsidianBackground,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rate_seller_button_${order.id}"),
                    ) {
                        Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Satyjyny Bahalandyr", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Surface(
                        color = RoyaleGoldContainer.copy(alpha = 0.65f),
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
                                    text = "Beren Bahaňyz",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RoyaleGold,
                                )
                                StarRatingRow(rating = existingReview.rating.toInt(), starSize = 14)
                            }
                            if (existingReview.comment.isNotBlank()) {
                                Text(
                                    text = existingReview.comment,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
