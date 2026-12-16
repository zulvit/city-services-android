package ru.course.cityservices.state

import ru.course.cityservices.domain.CityService
import ru.course.cityservices.domain.Notice
import ru.course.cityservices.domain.Profile
import ru.course.cityservices.domain.RequestId
import ru.course.cityservices.domain.RequestStatus
import ru.course.cityservices.domain.RequestValidator
import ru.course.cityservices.domain.ServiceRequest
import ru.course.cityservices.domain.SyncState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class Tab(val title: String) {
    HOME("Главная"), HISTORY("Заявки"), NOTICES("События"), PROFILE("Профиль")
}

data class Draft(
    val serviceId: Long,
    val id: RequestId = RequestId.new(),
    val address: String = "",
    val comment: String = "",
    val checked: Boolean = false,
) {
    val addressError get() = if (checked) RequestValidator.validateAddress(address) else null
    val commentError get() = if (checked) RequestValidator.validateComment(comment) else null
}

private val dateFormat = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.forLanguageTag("ru"))
    .withZone(ZoneId.systemDefault())

data class RequestCardModel(val request: ServiceRequest, val title: String) {
    val number = request.serverId?.toString() ?: request.id.value.take(8).uppercase()
    val date = dateFormat.format(Instant.ofEpochMilli(request.createdAt))
    val confirmed = request.sync == SyncState.SYNCED
}

data class CityState(
    val starting: Boolean = true,
    val busy: Boolean = false,
    val profile: Profile? = null,
    val services: List<CityService> = emptyList(),
    val history: List<RequestCardModel> = emptyList(),
    val notices: List<Notice> = emptyList(),
    val offline: Boolean = false,
    val tab: Tab = Tab.HOME,
    val draft: Draft? = null,
    val detail: RequestId? = null,
    val error: String? = null,
    val message: String? = null,
) {
    val unread get() = notices.count { !it.isRead }
    val active get() = history.count { it.request.status != RequestStatus.DONE }
    val selected get() = history.find { it.request.id == detail }
    fun service(id: Long) = services.firstOrNull { it.id == id }
}

fun List<CityService>.matching(query: String, category: String?): List<CityService> {
    val words = query.trim().lowercase().replace('ё', 'е').split(Regex("\\s+"))
    return filter { item ->
        val text = listOf(item.title, item.category, item.description).joinToString(" ")
            .lowercase().replace('ё', 'е')
        (category == null || item.category == category) && words.all { it in text }
    }
}
