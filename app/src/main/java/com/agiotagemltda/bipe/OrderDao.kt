package com.agiotagemltda.bipe

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface OrderDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertOrder(order: OrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertOrderItems(items: List<OrderItemEntity>)

    // CORREÇÃO: O retorno agora escuta a tabela principal orders_table
    @Transaction
    @Query("SELECT * FROM orders_table WHERE deliveryPackageNr = :scannedCode OR externalOrderId = :scannedCode LIMIT 1")
    fun getOrderWithItemsUnified(scannedCode: String): Flow<OrderWithItems?>

    @Query("SELECT MAX(dateConfirmed) FROM orders_table")
    fun getLastConfirmedTimestamp(): Long?

    @Query("UPDATE order_items_table SET quantityScanned = :scanned WHERE id = :itemId")
    fun updateItemScannedCount(itemId: Int, scanned: Int)

    @Query("UPDATE order_items_table SET quantityScanned = 0 WHERE orderId = :orderId")
    fun resetOrderScannedCount(orderId: Int)

    // NOVO: Busca rápida síncrona para atualizar o estado do ViewModel pós-bipe
    @Transaction
    @Query("SELECT * FROM orders_table WHERE orderId = :orderId LIMIT 1")
    fun getOrderWithItemsById(orderId: Int): OrderWithItems?
}