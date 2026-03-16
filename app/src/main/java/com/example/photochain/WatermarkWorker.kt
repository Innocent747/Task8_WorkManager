package com.example.photochain

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.delay

class WatermarkWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val compressedPath = inputData.getString("compressed_path")
            ?: return Result.failure(workDataOf("error" to "Файл после сжатия не найден"))

        for (p in 0..100 step 10) {
            delay(120)
            setProgress(workDataOf("progress" to p, "status" to "Добавляем водяной знак..."))
        }

        val watermarkedPath = compressedPath.replace(".jpg", "_watermarked.jpg")
        return Result.success(workDataOf("watermarked_path" to watermarkedPath))
    }
}