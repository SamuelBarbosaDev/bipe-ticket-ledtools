package com.agiotagemltda.bipe

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "orders_table")
data class OrderEntity(
    @PrimaryKey
    val orderId: Int,
    val externalOrderId: String,
    val deliveryPackageNr: String,
    val orderSource: String,
    val isChecked: Boolean = false,

    // ADICIONE ESTA LINHA: Necessária para a paginação inteligente de timestamp
    val dateConfirmed: Long = 0L
)