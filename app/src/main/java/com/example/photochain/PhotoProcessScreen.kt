package com.example.photochain

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun PhotoProcessScreen(viewModel: PhotoProcessViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.chainWorkId) {
        if (state.chainWorkId != null) {
            viewModel.observeChain()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = state.statusText,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (state.isRunning) {
            LinearProgressIndicator(
                progress = { state.progress },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text("${(state.progress * 100).toInt()}%")
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = { viewModel.startChain() },
            enabled = !state.isRunning,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Начать обработку и загрузку")
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (state.resultText.isNotBlank()) {
            Text(
                text = state.resultText,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}