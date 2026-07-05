package com.agiotagemltda.bipe

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val LedToolsOrange = Color(0xFFF38002)
val BackgroundLight = Color(0xFFF5F5F7)
val SurfaceWhite = Color(0xFFFFFFFF)
val AppleRedAlert = Color(0xFFFFD6D6)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    currentOrderWithItems: OrderWithItems?,
    isSyncing: Boolean,
    feedbackMessage: String,
    isErrorEvent: Boolean,
    isSyncSuccess: Boolean,
    onSyncClick: () -> Unit,
    onSearchOrder: (String) -> Unit,
    onProductEanScanned: (String) -> Unit,
    onFinishConference: () -> Unit
) {
    var textInput by remember { mutableStateOf("") }

    val backgroundColor by animateColorAsState(
        targetValue = if (isErrorEvent) AppleRedAlert else BackgroundLight,
        animationSpec = tween(durationMillis = 200),
        label = "BackgroundFlashAnimation"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Conferência de Pedidos",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 20.sp,
                        letterSpacing = (-0.5).sp,
                        color = Color.Black
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite),
                actions = {
                    IconButton(onClick = onSyncClick) {
                        Icon(Icons.Default.Refresh, contentDescription = "Sincronizar", tint = LedToolsOrange)
                    }
                }
            )
        },
        modifier = Modifier.background(backgroundColor)
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(backgroundColor)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isSyncing) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), color = LedToolsOrange)
            }

            if (feedbackMessage.isNotEmpty() && !isSyncing) {
                val cardColor = when {
                    isErrorEvent -> Color(0xFFFF3B30).copy(alpha = 0.12f)
                    isSyncSuccess -> Color(0xFF28A745).copy(alpha = 0.12f)
                    else -> LedToolsOrange.copy(alpha = 0.08f)
                }
                val textColor = when {
                    isErrorEvent -> Color(0xFFFF3B30)
                    isSyncSuccess -> Color(0xFF28A745)
                    else -> LedToolsOrange
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = cardColor),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                ) {
                    Text(
                        text = feedbackMessage,
                        color = textColor,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(14.dp)
                    )
                }
            }

            if (currentOrderWithItems == null) {
                Spacer(modifier = Modifier.height(30.dp))

                Image(
                    painter = painterResource(id = R.drawable.mascote),
                    contentDescription = "Mascote Led Tools",
                    modifier = Modifier.size(180.dp)
                )

                Spacer(modifier = Modifier.height(32.dp))

                OutlinedTextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    label = { Text("Bipe a etiqueta de envio ou ID") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LedToolsOrange,
                        focusedLabelColor = LedToolsOrange,
                        unfocusedBorderColor = Color.LightGray
                    )
                )

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = {
                        onSearchOrder(textInput)
                        textInput = ""
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = LedToolsOrange)
                ) {
                    Text("Localizar Pedido", fontSize = 16.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }

            } else {
                val order = currentOrderWithItems.order
                val items = currentOrderWithItems.items

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("Pedido: #${order.orderId}", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Origem: ${order.orderSource.uppercase()}", color = Color.Gray, fontSize = 13.sp)
                            Text("Etiqueta: ${order.deliveryPackageNr}", color = Color.Gray, fontSize = 13.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = textInput,
                    onValueChange = { input ->
                        if (input.endsWith("\n") || input.length >= 13) {
                            if (input.isNotBlank()) {
                                onProductEanScanned(input.replace("\n", ""))
                            }
                            textInput = ""
                        } else {
                            textInput = input
                        }
                    },
                    label = { Text("BIPE O CÓDIGO EAN DO PRODUTO") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true,
                    leadingIcon = {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = LedToolsOrange)
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LedToolsOrange,
                        focusedLabelColor = LedToolsOrange
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "ITENS NA CAIXA",
                    modifier = Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 8.dp),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = Color.Gray
                )

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(items) { item ->
                        val isDone = item.quantityScanned >= item.quantityRequired
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isDone) Color(0xFFE2F6E5) else SurfaceWhite
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("SKU: ${item.sku}", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.Black)
                                    Text("EAN: ${item.ean}", fontSize = 12.sp, color = Color.Gray)
                                }
                                Text(
                                    text = "${item.quantityScanned}/${item.quantityRequired}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = if (isDone) Color(0xFF28A745) else Color.Black
                                )
                            }
                        }
                    }
                }

                val allChecked = items.all { it.quantityScanned >= it.quantityRequired }
                if (allChecked) {
                    Button(
                        onClick = onFinishConference,
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF34C759))
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Finalizar e Fechar Caixa", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
        }
    }
}