package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CoconutOrder
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

val PATTIKONDA_VILLAGES = listOf(
    "Pattikonda Town (HQ)",
    "Chinna Hulthi",
    "Pedda Hulthi",
    "Jonnagiri",
    "Pernallur",
    "Virupapuram",
    "Devanagudi",
    "Buradagunta",
    "Kallumudi",
    "Gandlapalli",
    "Chintakunta",
    "Yerragudi",
    "Other Village"
)

fun sendSmsAlert(context: android.content.Context, phoneNumber: String, message: String) {
    try {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("smsto:$phoneNumber")
            putExtra("sms_body", message)
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        // Fallback
    }
}

fun sendWhatsAppAlert(context: android.content.Context, phoneNumber: String, message: String) {
    try {
        val cleanNumber = phoneNumber.replace(Regex("[^0-9+]"), "")
        val url = "https://api.whatsapp.com/send?phone=$cleanNumber&text=${Uri.encode(message)}"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    } catch (e: Exception) {
        // Fallback
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainDashboardScreen(
    orderViewModel: OrderViewModel,
    aiViewModel: AiViewModel,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val orders by orderViewModel.orders.collectAsState()
    val marketPrices by orderViewModel.marketPrices.collectAsState()
    val aiState by aiViewModel.aiState.collectAsState()

    val currentPricePerBag = (marketPrices["pricePerBag"] as? Number)?.toDouble() ?: 1450.0

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showPriceDialog by remember { mutableStateOf(false) }
    var newPriceInput by remember { mutableStateOf(currentPricePerBag.toInt().toString()) }

    // Form state for new booking
    var shopName by remember { mutableStateOf("") }
    var selectedVillage by remember { mutableStateOf(PATTIKONDA_VILLAGES[0]) }
    var ownerName by remember { mutableStateOf("") }
    var contactNumber by remember { mutableStateOf("") }
    var bagCountInput by remember { mutableStateOf("2") }
    var deliveryAddress by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    val currentUser = Firebase.auth.currentUser
    val userId = currentUser?.uid ?: "anonymous"

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("SMR Dry Coconut Wholesale", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("Pattikonda Mandal Wholesale & Retail", style = MaterialTheme.typography.bodySmall)
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showPriceDialog = true },
                        modifier = Modifier.testTag("update_price_btn")
                    ) {
                        Icon(Icons.Default.AttachMoney, contentDescription = "Update Market Price")
                    }
                    IconButton(
                        onClick = {
                            Firebase.auth.signOut()
                            onSignOut()
                        },
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(Icons.Default.Logout, contentDescription = "Sign Out")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    icon = { Icon(Icons.Default.List, contentDescription = null) },
                    label = { Text("Orders") },
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.testTag("tab_orders")
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Map, contentDescription = null) },
                    label = { Text("Roadmap") },
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.testTag("tab_roadmap")
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Notifications, contentDescription = null) },
                    label = { Text("Alerts") },
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    modifier = Modifier.testTag("tab_alerts")
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.QrCode, contentDescription = null) },
                    label = { Text("QR Booking") },
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    modifier = Modifier.testTag("tab_qr")
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) },
                    label = { Text("AI Advisor") },
                    selected = selectedTab == 4,
                    onClick = {
                        selectedTab = 4
                        val summary = orders.joinToString("\n") {
                            "Shop: ${it.shopName}, Village: ${it.villageName}, Bags: ${it.bagCount}, Price/Bag: ₹${it.pricePerBag}, Status: ${it.status}"
                        }
                        aiViewModel.analyzeOrdersAndForecast(summary.ifBlank { "No orders yet." })
                    },
                    modifier = Modifier.testTag("tab_ai")
                )
            }
        },
        floatingActionButton = {
            if (selectedTab == 0) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("add_order_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "New Order Booking", tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            when (selectedTab) {
                0 -> OrdersListTab(orders, currentPricePerBag, orderViewModel, onOpenPriceDialog = { showPriceDialog = true })
                1 -> RoadmapTab(orders)
                2 -> AlertsTab(orders)
                3 -> QrBookingTab()
                4 -> AiAdvisorTab(aiState)
            }
        }
    }

    if (showPriceDialog) {
        AlertDialog(
            onDismissRequest = { showPriceDialog = false },
            title = { Text("Update Daily Market Price") },
            text = {
                Column {
                    Text("Set today's wholesale price per bag (50 coconuts) as per market rate:")
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = newPriceInput,
                        onValueChange = { newPriceInput = it },
                        label = { Text("Price per Bag (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("market_price_input")
                    )
                    val parsed = newPriceInput.toDoubleOrNull() ?: currentPricePerBag
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Retail Single Piece Rate: ₹${String.format("%.2f", parsed / 50.0)} / coconut", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = newPriceInput.toDoubleOrNull()
                        if (parsed != null && parsed > 0) {
                            orderViewModel.updateMarketPrice(parsed)
                            showPriceDialog = false
                        }
                    },
                    modifier = Modifier.testTag("save_market_price_btn")
                ) {
                    Text("Update Market Price")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPriceDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Book Dry Coconut Order (Today's Rate: ₹${currentPricePerBag.toInt()}/bag)") },
            text = {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(440.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        if (formError != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = formError ?: "",
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(8.dp),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = shopName,
                            onValueChange = { shopName = it },
                            label = { Text("Retail Shop Name *") },
                            modifier = Modifier.fillMaxWidth().testTag("shop_name_input"),
                            singleLine = true
                        )
                    }
                    item {
                        Text("Select Village (Pattikonda Mandal):", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        var expanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = expanded,
                            onExpandedChange = { expanded = !expanded }
                        ) {
                            OutlinedTextField(
                                value = selectedVillage,
                                onValueChange = {},
                                readOnly = true,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                                modifier = Modifier.fillMaxWidth().menuAnchor().testTag("village_dropdown")
                            )
                            ExposedDropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false }
                            ) {
                                PATTIKONDA_VILLAGES.forEach { village ->
                                    DropdownMenuItem(
                                        text = { Text(village) },
                                        onClick = {
                                            selectedVillage = village
                                            expanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = ownerName,
                            onValueChange = { ownerName = it },
                            label = { Text("Shop Owner Name *") },
                            modifier = Modifier.fillMaxWidth().testTag("owner_name_input"),
                            singleLine = true
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = contactNumber,
                            onValueChange = { contactNumber = it },
                            label = { Text("Contact Phone Number *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.fillMaxWidth().testTag("contact_input"),
                            singleLine = true
                        )
                    }
                    item {
                        val bags = bagCountInput.toIntOrNull() ?: 0
                        val coconuts = bags * 50
                        val totalCost = bags * currentPricePerBag
                        Column {
                            OutlinedTextField(
                                value = bagCountInput,
                                onValueChange = { bagCountInput = it },
                                label = { Text("Number of Bags (1 Bag = 50 Coconuts) *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth().testTag("bags_input"),
                                singleLine = true
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Total Coconuts: $coconuts pcs | Total Cost: ₹${String.format("%.2f", totalCost)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = deliveryAddress,
                            onValueChange = { deliveryAddress = it },
                            label = { Text("Delivery Address / Landmark *") },
                            modifier = Modifier.fillMaxWidth().testTag("address_input")
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val bags = bagCountInput.toIntOrNull() ?: 0
                        if (shopName.isBlank() || ownerName.isBlank() || contactNumber.isBlank() || bags <= 0 || deliveryAddress.isBlank()) {
                            formError = "Please fill all required fields and enter valid bag count."
                            return@Button
                        }
                        isSubmitting = true
                        formError = null
                        orderViewModel.addOrder(
                            shopName = shopName.trim(),
                            villageName = selectedVillage,
                            ownerName = ownerName.trim(),
                            contactNumber = contactNumber.trim(),
                            bagCount = bags,
                            pricePerBag = currentPricePerBag,
                            deliveryAddress = deliveryAddress.trim(),
                            userId = userId
                        ) { success, err ->
                            isSubmitting = false
                            if (success) {
                                shopName = ""
                                ownerName = ""
                                contactNumber = ""
                                bagCountInput = "2"
                                deliveryAddress = ""
                                showAddDialog = false
                            } else {
                                formError = err ?: "Failed to save order."
                            }
                        }
                    },
                    enabled = !isSubmitting,
                    modifier = Modifier.testTag("submit_order_button")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Text("Confirm Booking")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun OrdersListTab(
    orders: List<CoconutOrder>,
    currentPricePerBag: Double,
    orderViewModel: OrderViewModel,
    onOpenPriceDialog: () -> Unit
) {
    val totalBags = orders.sumOf { it.bagCount }
    val totalCoconuts = orders.sumOf { it.coconutCount }
    val totalRevenue = orders.sumOf { it.totalPrice }
    val pendingCount = orders.count { it.status == "Pending" }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        // Today's Market Price Banner Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            onClick = onOpenPriceDialog
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Today's Market Rate", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text("₹${currentPricePerBag.toInt()} / Bag (50 pcs)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text("Retail: ₹${String.format("%.2f", currentPricePerBag / 50.0)} per coconut", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                }
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Edit Price", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Summary Header Card
        Card(
            modifier = Modifier.fillMaxWidth().testTag("summary_card"),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Orders", style = MaterialTheme.typography.bodySmall)
                        Text("${orders.size}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Bags", style = MaterialTheme.typography.bodySmall)
                        Text("$totalBags", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Coconuts", style = MaterialTheme.typography.bodySmall)
                        Text("$totalCoconuts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Pending", style = MaterialTheme.typography.bodySmall)
                        Text("$pendingCount", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Divider()
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Total Bookings Value:", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Text("₹${String.format("%.2f", totalRevenue)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Pattikonda Mandal Live Bookings",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (orders.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Storefront, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.outline)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("No orders booked yet. Tap + to add first order.", color = MaterialTheme.colorScheme.outline)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(orders, key = { it.orderId }) { order ->
                    OrderCard(order, orderViewModel)
                }
            }
        }
    }
}

@Composable
fun OrderCard(order: CoconutOrder, orderViewModel: OrderViewModel) {
    val context = LocalContext.current
    val statusColor = when (order.status) {
        "Delivered" -> MaterialTheme.colorScheme.tertiary
        "Dispatched" -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.error
    }

    val alertMessage = "SMR Coconut Hub Alert: Order for ${order.shopName} (${order.villageName}) is now [${order.status}]. Qty: ${order.bagCount} Bags (${order.coconutCount} pcs @ ₹${order.pricePerBag.toInt()}/bag). Total: ₹${order.totalPrice.toInt()}. Delivery: ${order.deliveryAddress}. Thank you!"

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = order.shopName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    color = statusColor.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = order.status,
                        color = statusColor,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Village: ${order.villageName}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text("Owner: ${order.ownerName} | Ph: ${order.contactNumber}", style = MaterialTheme.typography.bodyMedium)
            Text("Delivery: ${order.deliveryAddress}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Spacer(modifier = Modifier.height(8.dp))
            Divider()
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${order.bagCount} Bags (${order.coconutCount} pcs)",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Rate: ₹${order.pricePerBag.toInt()}/bag | Total: ₹${order.totalPrice.toInt()}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (order.status == "Pending") {
                        OutlinedButton(
                            onClick = { orderViewModel.updateStatus(order.orderId, "Dispatched") },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("Dispatch", fontSize = 11.sp)
                        }
                    } else if (order.status == "Dispatched") {
                        Button(
                            onClick = { orderViewModel.updateStatus(order.orderId, "Delivered") },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("Deliver", fontSize = 11.sp)
                        }
                    }
                    IconButton(
                        onClick = { orderViewModel.deleteOrder(order.orderId) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Phone Alert buttons (SMS & WhatsApp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { sendSmsAlert(context, order.contactNumber, alertMessage) },
                    modifier = Modifier.weight(1f).height(36.dp),
                    contentPadding = PaddingValues(4.dp)
                ) {
                    Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("SMS Alert", fontSize = 12.sp)
                }
                Button(
                    onClick = { sendWhatsAppAlert(context, order.contactNumber, alertMessage) },
                    modifier = Modifier.weight(1f).height(36.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                    contentPadding = PaddingValues(4.dp)
                ) {
                    Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("WhatsApp", fontSize = 12.sp, color = Color.White)
                }
            }
        }
    }
}

@Composable
fun AlertsTab(orders: List<CoconutOrder>) {
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Booking Alerts & SMS Log", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        Text("Instant notification alerts for each shop booking & status update", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Spacer(modifier = Modifier.height(16.dp))

        if (orders.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) {
                Text("No alerts or bookings recorded yet.", color = MaterialTheme.colorScheme.outline)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(orders, key = { it.orderId }) { order ->
                    val alertText = "Alert: Order #${order.orderId.take(6)} - ${order.shopName} (${order.villageName}) booked ${order.bagCount} Bags (${order.coconutCount} pcs @ ₹${order.pricePerBag.toInt()}/bag). Total: ₹${order.totalPrice.toInt()}. Status: ${order.status}."
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Shop: ${order.shopName}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Surface(
                                    color = if (order.status == "Delivered") MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(order.status, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Village: ${order.villageName} | Contact: ${order.contactNumber}", fontSize = 12.sp)
                            Text("Quantity: ${order.bagCount} Bags = ${order.coconutCount} pcs | Total: ₹${order.totalPrice.toInt()}", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { sendSmsAlert(context, order.contactNumber, alertText) },
                                    modifier = Modifier.height(32.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Text("Send SMS Alert", fontSize = 11.sp)
                                }
                                Button(
                                    onClick = { sendWhatsAppAlert(context, order.contactNumber, alertText) },
                                    modifier = Modifier.height(32.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Text("Send WhatsApp", fontSize = 11.sp, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RoadmapTab(orders: List<CoconutOrder>) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Pattikonda Mandal Village Delivery Roadmap", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Live delivery tracking & route addresses across all mandal villages", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        
        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(PATTIKONDA_VILLAGES) { village ->
                val villageOrders = orders.filter { it.villageName.contains(village, ignoreCase = true) }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(village, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Badge(containerColor = if (villageOrders.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline) {
                                Text("${villageOrders.size} Orders", modifier = Modifier.padding(6.dp))
                            }
                        }

                        if (villageOrders.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            villageOrders.forEach { ord ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text("• Shop: ${ord.shopName} (${ord.bagCount} Bags / ₹${ord.totalPrice.toInt()})", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text("  Owner: ${ord.ownerName} | Ph: ${ord.contactNumber}", fontSize = 12.sp)
                                        Text("  Address: ${ord.deliveryAddress}", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                                        Text("  Status: ${ord.status}", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("No pending delivery assigned to this village.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QrBookingTab() {
    val context = LocalContext.current
    val webUrl = "https://smr-dry-coconut-wholesale.in"

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(100.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(8.dp))
            Text("Free Cloud Web App URL for Village Shops", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Text("Send this link to all retail shops across Pattikonda mandal villages to let them book dry coconut stock free of cost.", style = MaterialTheme.typography.bodySmall, textAlign = androidx.compose.ui.text.style.TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Your Live Web App Link:", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(webUrl, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                val clip = android.content.ClipData.newPlainText("SMR Web App URL", webUrl)
                                clipboard.setPrimaryClip(clip)
                            },
                            modifier = Modifier.weight(1f).height(42.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy Link")
                        }
                        Button(
                            onClick = {
                                val sendIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, "SMR Coconut Hub - Pattikonda Mandal Official Online Booking Link for Village Shops: $webUrl")
                                    type = "text/plain"
                                }
                                val shareIntent = Intent.createChooser(sendIntent, "Share Web App URL")
                                context.startActivity(shareIntent)
                            },
                            modifier = Modifier.weight(1f).height(42.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366))
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share WhatsApp", color = Color.White)
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Step-by-Step Guide for Village Shops", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("1. Tap 'Copy Link' or 'Share WhatsApp' above.", fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("2. Send the link to retail shop owners in Pattikonda, Chinna Hulthi, Pedda Hulthi, Jonnagiri, Pernallur, etc.", fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("3. Village shops open the link on any mobile browser (Chrome/Safari) free of cost — no app download required!", fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("4. Vendors see today's market price per bag and place orders instantly with auto alerts to SMR shop.", fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
fun AiAdvisorTab(aiState: AiViewModel.AiState) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(8.dp))
            Text("SMR Wholesale AI Advisor", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        Text("Demand Forecasting, Stock Planning & Delivery Route Optimization", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth().weight(1f),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
        ) {
            Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                when (aiState) {
                    is AiViewModel.AiState.Idle, is AiViewModel.AiState.Loading -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Analyzing Pattikonda Mandal orders with Gemini AI...")
                        }
                    }
                    is AiViewModel.AiState.Streaming -> {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            item {
                                Text(aiState.text, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    is AiViewModel.AiState.Success -> {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            item {
                                Text(aiState.text, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    is AiViewModel.AiState.Error -> {
                        Text(
                            text = "Error: ${aiState.message}",
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }
        }
    }
}
