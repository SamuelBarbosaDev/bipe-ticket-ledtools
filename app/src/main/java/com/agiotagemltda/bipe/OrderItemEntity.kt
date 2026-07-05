package com.agiotagemltda.bipe // Ajuste o pacote conforme a sua estrutura

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "order_items_table")
data class OrderItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val orderId: Int, // Chave que liga este item ao pedido pai
    val sku: String, // Adicionado! Código identificador do produto (ex: LTTN03)
    val ean: String, // Código de barras do produto para validação (ex: 7823061590517)
    val quantityRequired: Int, // Quantidade que o cliente comprou
    val quantityScanned: Int = 0 // Quantidade que já foi bipada na expedição
)