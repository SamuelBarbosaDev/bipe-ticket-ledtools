package com.agiotagemltda.bipe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

data class OrderUiState(
    val isSyncing: Boolean = false,
    val feedbackMessage: String = "",
    val currentOrderWithItems: OrderWithItems? = null,
    val isErrorEvent: Boolean = false,
    val isSyncSuccess: Boolean = false
)

class OrderViewModel(private val repository: OrderRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(OrderUiState())
    val uiState: StateFlow<OrderUiState> = _uiState.asStateFlow()

    private var dbObservationJob: Job? = null

    fun syncOrders() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSyncing = true, isSyncSuccess = false, feedbackMessage = "Buscando novos pedidos no BaseLinker...")
            val count = repository.syncOrders()
            _uiState.value = _uiState.value.copy(
                isSyncing = false,
                isSyncSuccess = true,
                feedbackMessage = "Sincronização concluída! $count novos pedidos adicionados."
            )
        }
    }

    fun searchOrder(code: String) {
        dbObservationJob?.cancel()

        viewModelScope.launch {
            repository.prepareOrderForConference(code)

            dbObservationJob = launch {
                repository.findOrderWithItems(code).collect { result ->
                    if (result != null) {
                        val isAllChecked = result.items.all { it.quantityScanned >= it.quantityRequired }
                        _uiState.value = _uiState.value.copy(
                            currentOrderWithItems = result,
                            feedbackMessage = if (isAllChecked) "Pedido completo!" else "Pedido localizado. Bipe os produtos.",
                            isSyncSuccess = isAllChecked
                        )
                    } else {
                        triggerErrorEffect("Pedido não encontrado.")
                    }
                }
            }
        }
    }

    fun checkProductEan(ean: String) {
        val current = _uiState.value.currentOrderWithItems ?: return
        val cleanEan = ean.trim()

        viewModelScope.launch {
            val matchingItem = current.items.find { it.ean == cleanEan }

            if (matchingItem != null) {
                if (matchingItem.quantityScanned < matchingItem.quantityRequired) {
                    val newScannedCount = matchingItem.quantityScanned + 1

                    // 1. Grava o avanço no SQLite local através do repositório
                    repository.updateItemProgress(matchingItem.id, newScannedCount)

                    // 2. Recarrega os dados alterados e força o Jetpack Compose a atualizar a tela
                    val updatedOrder = repository.getOrderByIdDirect(current.order.orderId)
                    val isAllChecked = updatedOrder?.items?.all { it.quantityScanned >= it.quantityRequired } ?: false

                    _uiState.value = _uiState.value.copy(
                        currentOrderWithItems = updatedOrder,
                        isSyncSuccess = true,
                        feedbackMessage = if (isAllChecked) "Pedido completo!" else "Item SKU: ${matchingItem.sku} BIPADO!"
                    )
                } else {
                    triggerErrorEffect("Quantidade deste item já foi preenchida!")
                }
            } else {
                triggerErrorEffect("ERRO: O produto de EAN $cleanEan não pertence a este pedido!")
            }
        }
    }

    private fun triggerErrorEffect(message: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(feedbackMessage = message, isErrorEvent = true, isSyncSuccess = false)
            delay(500)
            _uiState.value = _uiState.value.copy(isErrorEvent = false)
        }
    }

    fun finishConference() {
        dbObservationJob?.cancel()
        _uiState.value = _uiState.value.copy(
            currentOrderWithItems = null,
            isSyncSuccess = true,
            feedbackMessage = "Conferência concluída com sucesso!"
        )
    }
}