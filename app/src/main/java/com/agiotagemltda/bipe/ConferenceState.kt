package com.agiotagemltda.bipe

// Representa o pedido e o progresso da conferência em tempo real
data class ConferenceState(
    val orderId: Int,
    val externalOrderId: String,
    val deliveryPackageNr: String,
    val orderSource: String,
    val items: List<ConferenceItem>
)

data class ConferenceItem(
    val sku: String,
    val ean: String,
    val quantityRequired: Int,
    val quantityScanned: Int = 0
) {
    val isComplete: Boolean get() = quantityScanned >= quantityRequired
}
