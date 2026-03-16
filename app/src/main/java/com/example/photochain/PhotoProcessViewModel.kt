package com.example.photochain

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

data class PhotoUiState(
    val isRunning: Boolean = false,
    val statusText: String = "Нажмите кнопку, чтобы начать обработку",
    val progress: Float = 0f, // 0f..1f
    val resultText: String = "",
    val chainWorkId: UUID? = null
)

class PhotoProcessViewModel(application: Application) : AndroidViewModel(application) {

    private val workManager = WorkManager.getInstance(application)

    private val _uiState = MutableStateFlow(PhotoUiState())
    val uiState: StateFlow<PhotoUiState> = _uiState.asStateFlow()

    fun startChain() {
        val input = workDataOf("input_path" to "DCIM/Camera/photo_001.jpg")

        val compress = OneTimeWorkRequestBuilder<CompressWorker>()
            .setInputData(input)
            .addTag("photo_chain_step")
            .build()

        val watermark = OneTimeWorkRequestBuilder<WatermarkWorker>()
            .addTag("photo_chain_step")
            .build()

        val upload = OneTimeWorkRequestBuilder<UploadWorker>()
            .addTag("photo_chain_step")
            .build()

        workManager.beginWith(compress).then(watermark).then(upload).enqueue()

        _uiState.value = PhotoUiState(
            isRunning = true,
            statusText = "Сжимаем фото...",
            progress = 0f,
            resultText = "",
            chainWorkId = upload.id
        )
    }

    fun observeChain() {
        val chainId = _uiState.value.chainWorkId ?: return

        viewModelScope.launch {
            workManager.getWorkInfoByIdFlow(chainId).collect { info ->
                if (info == null) return@collect

                // Статус и прогресс берем из текущего WorkInfo (для финального шага),
                // а общий статус шагов дополнительно уточняем через теги ниже.
                val progressValue = info.progress.getInt("progress", -1)
                val status = info.progress.getString("status")

                if (progressValue in 0..100 && !status.isNullOrBlank()) {
                    _uiState.value = _uiState.value.copy(
                        statusText = status,
                        progress = progressValue / 100f
                    )
                }

                when (info.state) {
                    WorkInfo.State.SUCCEEDED -> {
                        val remotePath = info.outputData.getString("remote_path").orEmpty()
                        _uiState.value = _uiState.value.copy(
                            isRunning = false,
                            statusText = "Готово!",
                            progress = 1f,
                            resultText = "Готово! Фото загружено: $remotePath"
                        )
                    }

                    WorkInfo.State.FAILED -> {
                        val err = info.outputData.getString("error").orEmpty()
                        _uiState.value = _uiState.value.copy(
                            isRunning = false,
                            statusText = "Ошибка",
                            resultText = "Ошибка: ${if (err.isBlank()) "неизвестная" else err}"
                        )
                    }

                    WorkInfo.State.CANCELLED -> {
                        _uiState.value = _uiState.value.copy(
                            isRunning = false,
                            statusText = "Отменено",
                            resultText = "Цепочка отменена"
                        )
                    }

                    else -> Unit
                }
            }
        }

        // Отдельно мониторим все шаги, чтобы видеть правильный текущий заголовок
        viewModelScope.launch {
            workManager.getWorkInfosByTagFlow("photo_chain_step").collect { works ->
                if (works.isEmpty()) return@collect

                // Ищем активный шаг
                val running = works.firstOrNull { it.state == WorkInfo.State.RUNNING }
                if (running != null) {
                    val p = running.progress.getInt("progress", 0).coerceIn(0, 100)
                    val s = running.progress.getString("status") ?: "Обработка..."
                    _uiState.value = _uiState.value.copy(
                        statusText = s,
                        progress = p / 100f
                    )
                }

                // Если любой шаг упал, считаем цепочку ошибкой
                val failed = works.firstOrNull { it.state == WorkInfo.State.FAILED }
                if (failed != null) {
                    val err = failed.outputData.getString("error").orEmpty()
                    _uiState.value = _uiState.value.copy(
                        isRunning = false,
                        statusText = "Ошибка",
                        resultText = "Цепочка прервана: ${if (err.isBlank()) "неизвестная ошибка" else err}"
                    )
                }
            }
        }
    }
}