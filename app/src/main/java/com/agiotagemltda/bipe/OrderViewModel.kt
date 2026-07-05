package com.agiotagemltda.bipe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class OrderUiState(
    val isLoading: Boolean = false,
    val feedbackMessage: String = "",
    val isErrorEvent: Boolean = false,
    val isSuccessEvent: Boolean = false,
    val activeConference: ConferenceState? = null,

    // NOVO: Guarda o item que está aguardando a câmera ler a bolinha de cor
    val pendingColorValidationItem: ConferenceItem? = null
)

class OrderViewModel(private val repository: OrderRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(OrderUiState())
    val uiState: StateFlow<OrderUiState> = _uiState.asStateFlow()

    // EAN genérico para todas as cadeiras gamer
    private val GENERIC_GAMER_EAN = "7823061590517"

    fun searchOrderFromLabel(scannedText: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, feedbackMessage = "Buscando pedido...")
            val cleanId = scannedText.trim()
            val orderDto = repository.fetchOrderByExternalId(cleanId)

            if (orderDto != null) {
                val conferenceItems = orderDto.products?.map { prod ->
                    ConferenceItem(
                        sku = prod.sku?.uppercase() ?: "SEM SKU",
                        ean = prod.ean ?: "",
                        quantityRequired = prod.quantity ?: 1
                    )
                } ?: emptyList()

                val conferenceState = ConferenceState(
                    orderId = orderDto.orderId,
                    externalOrderId = orderDto.externalOrderId ?: "",
                    deliveryPackageNr = orderDto.deliveryPackageNr ?: "",
                    orderSource = orderDto.orderSource ?: "",
                    items = conferenceItems
                )

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    activeConference = conferenceState,
                    isSuccessEvent = true,
                    feedbackMessage = "Pedido localizado! Bipe os produtos."
                )
            } else {
                triggerErrorEffect("Pedido não encontrado na base.")
            }
        }
    }

    fun checkProductEan(scannedEan: String) {
        val currentConference = _uiState.value.activeConference ?: return
        val cleanEan = scannedEan.trim()

        // EXCEÇÃO: Se for o EAN genérico da cadeira
        if (cleanEan == GENERIC_GAMER_EAN) {
            // Procura se neste pedido existe alguma Cadeira Gamer que ainda não foi bipada
            val gamerChairItem = currentConference.items.find {
                it.sku.startsWith("GAMER--") && !it.isComplete
            }

            if (gamerChairItem != null) {
                // Ativa o Modo de Validação de Cor na Tela
                _uiState.value = _uiState.value.copy(
                    pendingColorValidationItem = gamerChairItem,
                    feedbackMessage = "Aponte a câmera para a bolinha da cor ${extractColorName(gamerChairItem.sku)}"
                )
                return
            }
        }

        // Fluxo Normal (Para produtos com EAN único)
        val itemIndex = currentConference.items.indexOfFirst { it.ean == cleanEan || (cleanEan == GENERIC_GAMER_EAN && it.sku.startsWith("GAMER--")) }

        if (itemIndex != -1) {
            val item = currentConference.items[itemIndex]
            if (!item.isComplete) {
                updateItemProgress(itemIndex)
            } else {
                triggerErrorEffect("Cuidado: Quantidade excedente para este item!")
            }
        } else {
            triggerErrorEffect("ERRO: Produto não pertence a este pedido!")
        }
    }

    // Chamada quando a câmera detecta a cor correta da bolinha
    fun confirmColorValidation() {
        val pendingItem = _uiState.value.pendingColorValidationItem ?: return
        val currentConference = _uiState.value.activeConference ?: return

        val itemIndex = currentConference.items.indexOfFirst { it.sku == pendingItem.sku }

        if (itemIndex != -1) {
            // Retira a tela de validação de cor e atualiza a quantidade
            _uiState.value = _uiState.value.copy(pendingColorValidationItem = null)
            updateItemProgress(itemIndex)
        }
    }

    // Cancelar a validação de cor (Botão voltar)
    fun cancelColorValidation() {
        _uiState.value = _uiState.value.copy(
            pendingColorValidationItem = null,
            feedbackMessage = "Validação cancelada. Bipe o EAN novamente."
        )
    }

    fun confirmItemManually(sku: String) {
        val currentConference = _uiState.value.activeConference ?: return
        val itemIndex = currentConference.items.indexOfFirst { it.sku == sku }
        if (itemIndex != -1 && !currentConference.items[itemIndex].isComplete) {
            updateItemProgress(itemIndex)
        }
    }

    private fun updateItemProgress(itemIndex: Int) {
        val currentConference = _uiState.value.activeConference ?: return
        val item = currentConference.items[itemIndex]

        val updatedItems = currentConference.items.toMutableList()
        updatedItems[itemIndex] = item.copy(quantityScanned = item.quantityScanned + 1)

        val updatedConference = currentConference.copy(items = updatedItems)
        val isAllChecked = updatedItems.all { it.isComplete }

        _uiState.value = _uiState.value.copy(
            activeConference = updatedConference,
            isSuccessEvent = isAllChecked,
            feedbackMessage = if (isAllChecked) "Caixa Completa!" else "Item ${item.sku} conferido!"
        )
    }

    private fun triggerErrorEffect(message: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = false, feedbackMessage = message, isErrorEvent = true, isSuccessEvent = false)
            delay(1500)
            _uiState.value = _uiState.value.copy(isErrorEvent = false)
        }
    }

    fun clearConference() {
        _uiState.value = OrderUiState(feedbackMessage = "Pronto para a próxima etiqueta.")
    }

    fun finishConference() {
        // Limpa a tela atual e exibe uma mensagem de sucesso para a próxima caixa
        _uiState.value = OrderUiState(
            feedbackMessage = "Conferência finalizada com sucesso! Pronto para a próxima etiqueta.",
            isSuccessEvent = true
        )
    }

    // Extrai "VERMELHO" do SKU "GAMER--VERMELHO"
    fun extractColorName(sku: String): String {
        return sku.substringAfter("--", "DESCONHECIDA").uppercase()
    }

    fun getExpectedEnumColor(sku: String): DetectedColor {
        return when (extractColorName(sku)) {
            "VERMELHO" -> DetectedColor.VERMELHO
            "VERDE" -> DetectedColor.VERDE
            "AZUL" -> DetectedColor.AZUL
            "ROSA" -> DetectedColor.ROSA
            "BRANCO" -> DetectedColor.BRANCO
            "BLACK", "PRETO" -> DetectedColor.PRETO
            else -> DetectedColor.DESCONHECIDO
        }
    }
}