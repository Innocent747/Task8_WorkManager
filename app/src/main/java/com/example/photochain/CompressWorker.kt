package com.example.photochain

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.delay

class CompressWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val inputPath = inputData.getString("input_path")
            ?: return Result.failure(workDataOf("error" to "Не передан путь исходного файла"))

        for (p in 0..100 step 10) {
            delay(120)
            setProgress(workDataOf("progress" to p, "status" to "Сжимаем фото..."))
        }

        // Для проверки ошибки раскомментируй:
        // return Result.failure(workDataOf("error" to "Ошибка сжатия"))

        val compressedPath = inputPath.replace(".jpg", "_compressed.jpg")
        return Result.success(workDataOf("compressed_path" to compressedPath))
    }
}