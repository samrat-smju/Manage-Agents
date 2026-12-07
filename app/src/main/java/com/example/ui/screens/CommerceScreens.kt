package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.ThizViewModel
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.ThizAmber
import com.example.ui.theme.ThizCyan
import com.example.ui.theme.ThizEmerald
import com.example.ui.theme.ThizRose

@Composable
fun ProductsInventoryScreen(
    vm: ThizViewModel,
    products: List<Product>,
    stockMovements: List<StockMovement>
) {
    var searchQuery by remember { mutableStateOf("") }
    var availableOnly by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("All") }
    var showAuditLog by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val categories = remember(products) { listOf("All") + products.map { it.category }.distinct().sorted() }
    val filtered = remember(products, searchQuery, availableOnly, selectedCategory) {
        products.filter { p ->
            (!availableOnly || p.availableQty > 0L) &&
                (selectedCategory == "All" || p.category == selectedCategory) &&
                (searchQuery.isBlank() ||
                    p.name.contains(searchQuery, true) ||
                    p.sku.contains(searchQuery, true) ||
                    p.barcode.contains(searchQuery, true))
        }
    }

    if (showAddDialog || editingProduct != null) {
        ProductEditorDialog(
            initial = editingProduct ?: Product(),
            onDismiss = { showAddDialog = false; editingProduct = null },
            onSave = {
                vm.saveProduct(it)
                showAddDialog = false
                editingProduct = null
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Products & Inventory",
                subtitle = "${products.size} SKUs • Live stock & movement audit log",
                actionLabel = "+ Product",
                onAction = { showAddDialog = true }
            )
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search name, SKU, or barcode") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("product_search_input")
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = availableOnly,
                        onClick = { availableOnly = !availableOnly },
                        label = { Text("Available Only") }
                    )
                }
                item {
                    FilterChip(
                        selected = showAuditLog,
                        onClick = { showAuditLog = !showAuditLog },
                        label = { Text("Stock Log (${stockMovements.size})") }
                    )
                }
                items(categories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }
        }

        if (showAuditLog) {
            items(stockMovements, key = { it.id }) { mov ->
                Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(mov.productName, style = MaterialTheme.typography.titleSmall)
                            Text(mov.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusBadge(
                            text = "${if (mov.delta >= 0) "+" else ""}${mov.delta} (${mov.previousQty}→${mov.newQty})",
                            color = if (mov.delta >= 0) ThizEmerald else ThizAmber
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { prod ->
                val statusEnum = prod.stockStatusEnum
                val color = when (statusEnum) {
                    ProductStatus.IN_STOCK -> ThizEmerald
                    ProductStatus.LOW_STOCK, ProductStatus.RESERVED -> ThizAmber
                    else -> ThizRose
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${prod.sku} • ${prod.category}", style = MaterialTheme.typography.labelSmall, color = ThizCyan)
                                Text(prod.name, style = MaterialTheme.typography.titleMedium)
                            }
                            StatusBadge(statusEnum.label, color)
                        }
                        Text(
                            "Price: ৳${prod.effectivePrice.toInt()} (Cost: ৳${prod.costPrice.toInt()}) • Avail: ${prod.availableQty} • Reserved: ${prod.reservedQty} • Sold: ${prod.soldQty}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { vm.adjustStock(prod, 5L, "Restock +5") }) { Text("+5 Stock") }
                            OutlinedButton(onClick = { vm.adjustStock(prod, -1L, "Manual adjustment -1") }) { Text("-1 Stock") }
                            TextButton(onClick = { editingProduct = prod }) { Text("Edit") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductEditorDialog(
    initial: Product,
    onDismiss: () -> Unit,
    onSave: (Product) -> Unit
) {
    var sku by remember { mutableStateOf(initial.sku.ifBlank { "THZ-${(100..999).random()}" }) }
    var name by remember { mutableStateOf(initial.name) }
    var category by remember { mutableStateOf(initial.category.ifBlank { "Electronics" }) }
    var selling by remember { mutableStateOf(if (initial.sellingPrice > 0) initial.sellingPrice.toString() else "1200") }
    var cost by remember { mutableStateOf(if (initial.costPrice > 0) initial.costPrice.toString() else "750") }
    var qty by remember { mutableStateOf(initial.availableQty.toString()) }
    var keywords by remember { mutableStateOf(initial.keywords) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Add Product" else "Edit Product") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Product Name") })
                OutlinedTextField(value = sku, onValueChange = { sku = it }, label = { Text("SKU") })
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = selling, onValueChange = { selling = it }, label = { Text("Selling ৳") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = cost, onValueChange = { cost = it }, label = { Text("Cost ৳") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("Available Qty") })
                OutlinedTextField(value = keywords, onValueChange = { keywords = it }, label = { Text("Keywords / Bangla Aliases") })
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    initial.copy(
                        sku = sku,
                        name = name,
                        category = category,
                        sellingPrice = selling.toDoubleOrNull() ?: 0.0,
                        costPrice = cost.toDoubleOrNull() ?: 0.0,
                        availableQty = qty.toLongOrNull() ?: 0L,
                        keywords = keywords
                    )
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun OrdersScreen(
    vm: ThizViewModel,
    orders: List<Order>,
    products: List<Product>
) {
    var statusFilter by remember { mutableStateOf<OrderStatus?>(null) }
    var showCreateOrder by remember { mutableStateOf(false) }

    if (showCreateOrder) {
        CreateOrderDialog(
            products = products,
            onDismiss = { showCreateOrder = false },
            onCreate = {
                vm.saveOrder(it)
                showCreateOrder = false
            }
        )
    }

    val filtered = orders.filter { statusFilter == null || it.orderStatusEnum == statusFilter }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Order Management",
                subtitle = "${orders.size} total orders • Auto stock reservation & restoration",
                actionLabel = "+ Order",
                onAction = { showCreateOrder = true }
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(selected = statusFilter == null, onClick = { statusFilter = null }, label = { Text("All") })
                }
                items(OrderStatus.entries) { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = st },
                        label = { Text(st.label) }
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { order ->
            val st = order.orderStatusEnum
            val color = when (st) {
                OrderStatus.DELIVERED, OrderStatus.CONFIRMED -> ThizEmerald
                OrderStatus.CANCELLED, OrderStatus.RETURNED -> ThizRose
                else -> ThizAmber
            }
            val missingFields = order.phone.isBlank() || order.address.isBlank()
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${order.orderNumber} • ${order.customerName}", style = MaterialTheme.typography.titleMedium)
                        StatusBadge(st.label, color)
                    }
                    Text("${order.productName} x${order.quantity} • Total: ৳${order.totalAmount.toInt()}", style = MaterialTheme.typography.bodySmall)
                    Text("Phone: ${order.phone.ifBlank { "MISSING" }} • Address: ${order.address.ifBlank { "MISSING" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (missingFields && st in listOf(OrderStatus.NEW_ORDER, OrderStatus.AWAITING_CONFIRMATION)) {
                        Text("Warning: Verify phone & address before confirming.", style = MaterialTheme.typography.labelSmall, color = ThizAmber)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (st in listOf(OrderStatus.NEW_ORDER, OrderStatus.AWAITING_CONFIRMATION)) {
                            item { FilledTonalButton(onClick = { vm.advanceOrderStatus(order, OrderStatus.CONFIRMED) }) { Text("Confirm") } }
                        }
                        if (st == OrderStatus.CONFIRMED) {
                            item { FilledTonalButton(onClick = { vm.advanceOrderStatus(order, OrderStatus.SHIPPED) }) { Text("Mark Shipped") } }
                        }
                        if (st in listOf(OrderStatus.CONFIRMED, OrderStatus.PROCESSING, OrderStatus.READY_TO_SHIP, OrderStatus.SHIPPED)) {
                            item { Button(onClick = { vm.advanceOrderStatus(order, OrderStatus.DELIVERED) }) { Text("Delivered") } }
                            item { OutlinedButton(onClick = { vm.advanceOrderStatus(order, OrderStatus.CANCELLED) }) { Text("Cancel & Restore") } }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateOrderDialog(
    products: List<Product>,
    onDismiss: () -> Unit,
    onCreate: (Order) -> Unit
) {
    var selectedProd by remember { mutableStateOf(products.firstOrNull()) }
    var custName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("1") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Order") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (products.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(products) { p ->
                            FilterChip(selected = selectedProd?.id == p.id, onClick = { selectedProd = p }, label = { Text(p.name) })
                        }
                    }
                }
                OutlinedTextField(value = custName, onValueChange = { custName = it }, label = { Text("Customer Name") })
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") })
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Delivery Address") })
                OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("Quantity") })
            }
        },
        confirmButton = {
            Button(onClick = {
                val q = (qty.toLongOrNull() ?: 1L).coerceAtLeast(1L)
                val unit = selectedProd?.effectivePrice ?: 0.0
                val delivery = if (address.contains("Dhaka", true)) 70.0 else 130.0
                onCreate(
                    Order(
                        customerName = custName,
                        phone = phone,
                        address = address,
                        productId = selectedProd?.id ?: "",
                        productName = selectedProd?.name ?: "Custom Item",
                        quantity = q,
                        unitPrice = unit,
                        deliveryCharge = delivery,
                        totalAmount = unit * q + delivery,
                        status = OrderStatus.NEW_ORDER.name
                    )
                )
            }) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun CustomersCrmScreen(
    vm: ThizViewModel,
    customers: List<Customer>
) {
    var showAdd by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add Customer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") })
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") })
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.saveCustomer(Customer(name = name, phone = phone, address = address))
                    name = ""; phone = ""; address = ""; showAdd = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Customers / CRM",
                subtitle = "${customers.size} profiles • Repeat & VIP customer tracking",
                actionLabel = "+ Customer",
                onAction = { showAdd = true }
            )
        }
        items(customers, key = { it.id }) { cust ->
            Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(cust.name, style = MaterialTheme.typography.titleMedium)
                        StatusBadge(cust.status, if (cust.status == "RETURNING" || cust.status == "VIP") ThizEmerald else ThizCyan)
                    }
                    Text("${cust.phone} • ${cust.address}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Orders: ${cust.totalOrders} • Total Spent: ৳${cust.totalSpent.toInt()}", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
