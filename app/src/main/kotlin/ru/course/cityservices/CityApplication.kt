package ru.course.cityservices

import android.app.Application
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.course.cityservices.core.NOTICE_EXTRA
import ru.course.cityservices.core.REQUEST_EXTRA
import ru.course.cityservices.core.SystemNotifications
import ru.course.cityservices.data.CityData
import ru.course.cityservices.domain.CityException
import ru.course.cityservices.domain.CreateRequestUseCase
import ru.course.cityservices.state.CityViewModel

class CityApplication : Application() {
    val container by lazy { AppContainer(this) }
}

class AppContainer(private val context: Context) {
    private val notifications = SystemNotifications(context) { notice ->
        val intent = requireNotNull(context.packageManager.getLaunchIntentForPackage(context.packageName))
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(REQUEST_EXTRA, notice.requestId.value)
            .putExtra(NOTICE_EXTRA, notice.id)
        PendingIntent.getActivity(
            context, notice.id.toInt(), intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }
    private val data = CityData(context, notifications)

    val factory = viewModelFactory {
        initializer {
            CityViewModel(
                createSavedStateHandle(), data.auth, data.catalog, data.requests,
                CreateRequestUseCase(data.requests), data::setOffline,
                ::importArchive, notifications::clear
            )
        }
    }

    private suspend fun importArchive(owner: String, uri: String): Int = withContext(Dispatchers.IO) {
        val document = uri.toUri()
        if (document.scheme != "content") throw CityException("Выберите файл через системное меню")
        val json = context.contentResolver.openInputStream(document)?.bufferedReader()?.use { reader ->
            val buffer = CharArray(8192)
            buildString {
                while (true) {
                    val count = reader.read(buffer)
                    if (count < 0) break
                    if (length + count > 2_000_000) throw CityException("Файл слишком большой")
                    append(buffer, 0, count)
                }
            }
        } ?: throw CityException("Не удалось открыть выбранный файл")
        data.importJson(owner, json)
    }
}
