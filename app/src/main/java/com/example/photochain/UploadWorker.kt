package com.example.photochain

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.delay

class UploadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val watermarkedPath = inputData.getString("watermarked_path")
            ?: return Result.failure(workDataOf("error" to "Нет файла для загрузки"))

        for (p in 0..100 step 10) {
            delay(120)
            setProgress(workDataOf("progress" to p, "status" to "Загружаем в облако..."))
        }

        val fileName = watermarkedPath.substringAfterLast("/")
        val remotePath = "cloud://uploads/$fileName"

        return Result.success(workDataOf("remote_path" to remotePath))
    }
}