package com.agiotagemltda.bipe

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext

class OrderRepository(private val api: BaseLinkerApi, private val dao: OrderDao) {

    suspend fun syncOrders(): Int = withContext(Dispatchers.IO) {
        var totalDownloaded = 0
        try {
            var hasMoreOrders = true

            val lastLocalTimestamp = dao.getLastConfirmedTimestamp()
            var dateFrom = if (lastLocalTimestamp != null && lastLocalTimestamp > 0) {
                lastLocalTimestamp + 1
            } else {
                (System.currentTimeMillis() / 1000) - (7 * 24 * 60 * 60) // 7 dias atrás na primeira sincronização
            }

            while (hasMoreOrders) {
                val parametersJson =
                    """{"date_confirmed_from": $dateFrom, "get_unconfirmed_orders": false}"""

                val response = api.getOrders(
                    token = BuildConfig.BASELINKER_TOKEN,
                    parameters = parametersJson
                )

                if (response.status == "SUCCESS" && response.orders != null) {
                    val ordersList = response.orders
                    totalDownloaded += ordersList.size

                    ordersList.forEach { dto ->
                        // 1. Salva os cabeçalhos principais do pedido
                        val orderEntity = OrderEntity(
                            orderId = dto.orderId,
                            externalOrderId = dto.externalOrderId ?: "",
                            deliveryPackageNr = dto.deliveryPackageNr ?: "",
                            orderSource = dto.orderSource ?: "",
                            dateConfirmed = dto.dateConfirmed ?: 0L
                        )
                        dao.insertOrder(orderEntity)

                        // 2. LÓGICA DINÂMICA: Varre e mapeia os produtos reais do BaseLinker
                        dto.products?.let { productsList ->
                            val itemsToInsert = productsList.map { prodDto ->
                                OrderItemEntity(
                                    orderId = dto.orderId,
                                    sku = prodDto.sku ?: "SEM SKU", // Pega o SKU real do painel
                                    ean = prodDto.ean ?: "",        // Pega o EAN real do painel
                                    quantityRequired = prodDto.quantity ?: 1,
                                    quantityScanned = 0
                                )
                            }
                            // Salva em lote todos os itens reais deste pedido na tabela secundária
                            if (itemsToInsert.isNotEmpty()) {
                                dao.insertOrderItems(itemsToInsert)
                            }
                        }
                    }

                    if (ordersList.size == 100) { // Limite máximo da API por chamada
                        val lastOrderDate = ordersList.last().dateConfirmed ?: dateFrom
                        dateFrom = lastOrderDate + 1
                    } else {
                        hasMoreOrders = false
                    }
                } else {
                    hasMoreOrders = false
                }
            }
        } catch (e: Exception) {
            Log.e("OrderRepository", "Erro na sincronização", e)
        }
        return@withContext totalDownloaded
    }

    // Retorna o fluxo contínuo reativo direto do banco de dados (Pesquisa por rastreio OU ID externo)
    fun findOrderWithItems(scannedCode: String): Flow<OrderWithItems?> {
        return dao.getOrderWithItemsUnified(scannedCode)
    }

    // Busca de forma síncrona/isolada no SQLite coletando o primeiro resultado do fluxo e limpa os bipes anteriores
    suspend fun prepareOrderForConference(code: String) = withContext(Dispatchers.IO) {
        val currentOrder = dao.getOrderWithItemsUnified(code).firstOrNull()
        currentOrder?.let { wrapper ->
            dao.resetOrderScannedCount(wrapper.order.orderId)
        }
    }

    suspend fun updateItemProgress(itemId: Int, quantityScanned: Int) =
        withContext(Dispatchers.IO) {
            dao.updateItemScannedCount(itemId, quantityScanned)
        }

    // Entrega o objeto atualizado imediatamente para o ViewModel forçar o Jetpack Compose a atualizar a UI
    suspend fun getOrderByIdDirect(orderId: Int): OrderWithItems? = withContext(Dispatchers.IO) {
        return@withContext dao.getOrderWithItemsById(orderId)
    }
}