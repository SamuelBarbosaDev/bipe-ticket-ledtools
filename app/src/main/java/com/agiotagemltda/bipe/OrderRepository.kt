package com.agiotagemltda.bipe

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class OrderRepository(private val api: BaseLinkerApi) {

    suspend fun fetchOrderByExternalId(externalId: String): OrderDto? = withContext(Dispatchers.IO) {
        try {
            // Utilizamos o filtro de ID externo conforme a documentação
            val parametersJson = """{"filter_external_order_id": "$externalId"}"""

            val response = api.getOrders(
                token = BuildConfig.BASELINKER_TOKEN, // Certifique-se de que seu token está acessível
                parameters = parametersJson
            )

            if (response.status == "SUCCESS" && !response.orders.isNullOrEmpty()) {
                return@withContext response.orders.first()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return@withContext null
    }
}