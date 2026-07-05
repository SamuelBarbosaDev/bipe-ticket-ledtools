package com.agiotagemltda.bipe

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agiotagemltda.bipe.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MainScreen(
    activeConference: ConferenceState?,
    isLoading: Boolean,
    feedbackMessage: String,
    isErrorEvent: Boolean,
    isSuccessEvent: Boolean,
    onSearchOrder: (String) -> Unit,
    onProductEanScanned: (String) -> Unit,
    onManualItemConfirm: (String) -> Unit,
    onFinishConference: () -> Unit,
    onClearConference: () -> Unit,
    pendingColorValidationItem: ConferenceItem?,
    onColorValidationSuccess: () -> Unit,
    onColorValidationCancel: () -> Unit,
    viewModel: OrderViewModel
) {
    BackHandler(enabled = activeConference != null) { onClearConference() }

    var isManualOrderEntry by remember { mutableStateOf(false) }
    var orderInput by remember { mutableStateOf("") }
    var eanInput by remember { mutableStateOf("") }
    val view = LocalView.current

    // Observador para verificar se o teclado está aberto
    val isKeyboardOpen = WindowInsets.isImeVisible

    val backgroundColor by animateColorAsState(
        targetValue = if (isErrorEvent) Color(0xFFFFD6D6) else BackgroundLight,
        label = "BgColor"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Conferência", fontWeight = FontWeight.SemiBold, color = TextPrimary) },
                navigationIcon = {
                    if (activeConference != null) {
                        IconButton(onClick = onClearConference) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )
        },
        modifier = Modifier.background(backgroundColor)
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(backgroundColor)
                .padding(16.dp)
                .imePadding(), // Colocamos o imePadding na Column principal para empurrar a tela toda
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isLoading) LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), color = LedToolsOrange
            )

            // FEEDBACK VISUAL
            if (feedbackMessage.isNotEmpty() && !isLoading) {
                val cardColor = when {
                    isErrorEvent -> Color(0xFFFF3B30).copy(alpha = 0.12f)
                    isSuccessEvent -> Color(0xFF28A745).copy(alpha = 0.12f)
                    else -> LedToolsOrange.copy(alpha = 0.12f)
                }
                val textColor = when {
                    isErrorEvent -> Color(0xFFFF3B30)
                    isSuccessEvent -> Color(0xFF28A745)
                    else -> LedToolsOrange
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardColor),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                ) {
                    Text(
                        text = feedbackMessage,
                        color = textColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(12.dp)
                    )
                }
            }

            // ================= ESTRUTURA PRINCIPAL (AS 3 TELAS) =================
            if (activeConference == null) {
                // ================= TELA 1: BUSCAR PEDIDO =================
                if (!isManualOrderEntry) {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp)).background(Color.Black)
                    ) {
                        CameraScanner(
                            modifier = Modifier.fillMaxSize(),
                            analyzer = OrderLabelAnalyzer { id ->
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                onSearchOrder(id)
                            })
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedButton(
                        onClick = { isManualOrderEntry = true },
                        modifier = Modifier.fillMaxWidth().height(54.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, tint = LedToolsOrange)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Digitar ID do Pedido Manualmente", color = TextPrimary)
                    }
                } else {
                    OutlinedTextField(
                        value = orderInput,
                        onValueChange = { orderInput = it },
                        label = { Text("Digite o ID do Pedido") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearchOrder(orderInput) }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LedToolsOrange,
                            focusedLabelColor = LedToolsOrange,
                            focusedTextColor = TextPrimary,
                        )
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { onSearchOrder(orderInput) },
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = LedToolsOrange)
                    ) {
                        Text("Buscar Pedido", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(onClick = {
                        isManualOrderEntry = false
                    }) { Text("Voltar para Câmera", color = LedToolsOrange) }
                }

            } else if (pendingColorValidationItem != null) {
                // ================= TELA 3: VALIDAÇÃO DA BOLINHA DE COR =================
                val colorName = viewModel.extractColorName(pendingColorValidationItem.sku)
                val expectedEnum = viewModel.getExpectedEnumColor(pendingColorValidationItem.sku)

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "CADEIRA GAMER DETECTADA",
                            fontWeight = FontWeight.Bold,
                            color = LedToolsOrange
                        )
                        Text("Aponte o círculo para a bolinha de cor:", fontSize = 14.sp)
                        Text(
                            colorName,
                            fontWeight = FontWeight.Black,
                            fontSize = 24.sp,
                            color = Color.Black
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier.fillMaxWidth().height(300.dp)
                        .clip(RoundedCornerShape(24.dp)).background(Color.Black)
                ) {
                    ColorScanner(
                        modifier = Modifier.fillMaxSize(),
                        analyzer = ColorAnalyzer(expectedColor = expectedEnum) {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            onColorValidationSuccess()
                        }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedButton(
                    onClick = onColorValidationCancel,
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red)
                ) {
                    Text("Cancelar Leitura de Cor")
                }

            } else {
                // ================= TELA 2: CONFERIR PRODUTOS (EAN) =================

                // Info do pedido - Só mostra se o teclado NÃO estiver aberto para ganhar espaço
                AnimatedVisibility(
                    visible = !isKeyboardOpen,
                    enter = expandVertically(animationSpec = tween(300)) + fadeIn(),
                    exit = shrinkVertically(animationSpec = tween(300)) + fadeOut()
                ) {
                    Column {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    "Pedido: ${activeConference.externalOrderId}",
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Caixa: ${activeConference.deliveryPackageNr}",
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }

                // Câmera do Leitor de EAN - Oculta suavemente se o teclado abrir
                AnimatedVisibility(
                    visible = !isKeyboardOpen,
                    enter = expandVertically(animationSpec = tween(300)) + fadeIn(),
                    exit = shrinkVertically(animationSpec = tween(300)) + fadeOut()
                ) {
                    Column {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(150.dp)
                                .clip(RoundedCornerShape(16.dp)).background(Color.Black)
                        ) {
                            CameraScanner(
                                modifier = Modifier.fillMaxSize(),
                                analyzer = BarcodeAnalyzer { ean ->
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_PRESS)
                                    onProductEanScanned(ean)
                                })
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }

                // Campo manual para EAN
                OutlinedTextField(
                    value = eanInput,
                    onValueChange = { eanInput = it },
                    label = { Text("Ou Digite o EAN aqui...") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (eanInput.isNotBlank()) {
                                onProductEanScanned(eanInput.trim())
                                eanInput = ""
                            }
                        }
                    ),
                    leadingIcon = {
                        Icon(
                            Icons.Default.QrCodeScanner,
                            contentDescription = null,
                            tint = LedToolsOrange
                        )
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                if (eanInput.isNotBlank()) {
                                    onProductEanScanned(eanInput.trim())
                                    eanInput = ""
                                }
                            }
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Verificar EAN", tint = LedToolsOrange
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LedToolsOrange,
                        focusedLabelColor = LedToolsOrange,
                        focusedTextColor = TextPrimary,
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Lista de Itens - Agora com flexibilidade de espaço
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(activeConference.items) { item ->
                        val isMissingEan = item.ean.isBlank()

                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (item.isComplete) Color(0xFFE2F6E5) else SurfaceWhite
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp).fillMaxWidth()) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically // Centraliza os itens no eixo Y
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("SKU: ${item.sku}", fontWeight = FontWeight.Bold, color = TextPrimary)
                                        if (isMissingEan) {
                                            Text(
                                                "⚠️ PRODUTO SEM EAN CADASTRADO",
                                                fontSize = 11.sp,
                                                color = Color(0xFFFF9500),
                                                fontWeight = FontWeight.Bold
                                            )
                                        } else {
                                            Text(
                                                "EAN: ${item.ean}",
                                                fontSize = 12.sp,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                    Text(
                                        "${item.quantityScanned}/${item.quantityRequired}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                        color = if (item.isComplete) Color(0xFF28A745) else TextPrimary
                                    )
                                }

                                // Botão manual para itens sem EAN
                                if (isMissingEan && !item.isComplete) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = { onManualItemConfirm(item.sku) },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color.Gray)
                                    ) {
                                        Text("Confirmar Manualmente")
                                    }
                                }
                            }
                        }
                    }
                }

                if (activeConference.items.all { it.isComplete }) {
                    Button(
                        onClick = onFinishConference,
                        modifier = Modifier.fillMaxWidth().height(54.dp).padding(top = 8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF34C759))
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Finalizar e Fechar Caixa", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}