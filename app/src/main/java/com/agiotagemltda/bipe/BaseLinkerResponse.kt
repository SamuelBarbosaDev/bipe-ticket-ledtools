package com.agiotagemltda.bipe

import com.google.gson.annotations.SerializedName

data class BaseLinkerResponse(
    val status: String, // SUCCESS ou ERROR [cite: 78, 81]
    val orders: List<OrderDto>?
)

data class OrderDto(
    @SerializedName("order_id") val orderId: Int,
    @SerializedName("external_order_id") val externalOrderId: String?,
    @SerializedName("delivery_package_nr") val deliveryPackageNr: String?,
    @SerializedName("order_source") val orderSource: String?,
    @SerializedName("date_confirmed") val dateConfirmed: Long?,

    // MAPEANDO OS PRODUTOS REAIS DO PEDIDO
    @SerializedName("products") val products: List<ProductDto>?
)

data class ProductDto(
    @SerializedName("sku") val sku: String?, // Código de identificação do produto
    @SerializedName("ean") val ean: String?, // Código de barras do produto
    @SerializedName("quantity") val quantity: Int? // Quantidade comprada pelo cliente
)