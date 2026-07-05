package com.agiotagemltda.bipe

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = AppDatabase.getDatabase(applicationContext)
        val dao = database.orderDao()
        val api = BaseLinkerApi.create()
        val repository = OrderRepository(api, dao)
        val viewModel = OrderViewModel(repository)

        setContent {
            MaterialTheme {
                val uiState by viewModel.uiState.collectAsState()

                MainScreen(
                    currentOrderWithItems = uiState.currentOrderWithItems,
                    isSyncing = uiState.isSyncing,
                    feedbackMessage = uiState.feedbackMessage,
                    isErrorEvent = uiState.isErrorEvent,
                    isSyncSuccess = uiState.isSyncSuccess,
                    onSyncClick = { viewModel.syncOrders() },
                    onSearchOrder = { code -> viewModel.searchOrder(code) },
                    onProductEanScanned = { ean -> viewModel.checkProductEan(ean) },
                    onFinishConference = { viewModel.finishConference() }
                )
            }
        }
    }
}