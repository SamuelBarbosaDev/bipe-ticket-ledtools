package com.agiotagemltda.bipe

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.agiotagemltda.bipe.ui.theme.BipeTheme // Verifique se o import do seu tema está correto

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Sem banco de dados! Instanciamos apenas a API e o Repository.
        val api = BaseLinkerApi.create()
        val repository = OrderRepository(api)
        val viewModel = OrderViewModel(repository)

        setContent {
            BipeTheme {
                val uiState by viewModel.uiState.collectAsState()

// ... dentro do setContent na MainActivity.kt

                MainScreen(
                    activeConference = uiState.activeConference,
                    isLoading = uiState.isLoading,
                    feedbackMessage = uiState.feedbackMessage,
                    isErrorEvent = uiState.isErrorEvent,
                    isSuccessEvent = uiState.isSuccessEvent,
                    pendingColorValidationItem = uiState.pendingColorValidationItem, // Puxa o estado da cor
                    onSearchOrder = { code -> viewModel.searchOrderFromLabel(code) },
                    onProductEanScanned = { ean -> viewModel.checkProductEan(ean) },
                    onManualItemConfirm = { sku -> viewModel.confirmItemManually(sku) },
                    onColorValidationSuccess = { viewModel.confirmColorValidation() },
                    onColorValidationCancel = { viewModel.cancelColorValidation() },
                    onFinishConference = { viewModel.finishConference() }, // Agora ele vai encontrar!
                    onClearConference = { viewModel.clearConference() },
                    viewModel = viewModel
                )
            }
        }
    }
}