package ru.course.cityservices.domain

import java.util.UUID

data class Profile(
    val id: String,
    val username: String,
    val displayName: String,
    val isDemo: Boolean,
)

data class CityService(
    val id: Long,
    val title: String,
    val description: String,
    val category: String,
)

data class RequestId(val value: String) {
    init {
        require(value.isNotBlank())
    }

    companion object {
        fun new() = RequestId(UUID.randomUUID().toString())
    }
}

enum class RequestStatus(val title: String) {
    CREATED("Создана"),
    ACCEPTED("Принята"),
    IN_PROGRESS("В работе"),
    DONE("Выполнена");

    fun next(): RequestStatus? = when (this) {
        CREATED -> ACCEPTED
        ACCEPTED -> IN_PROGRESS
        IN_PROGRESS -> DONE
        DONE -> null
    }

    companion object {
        fun fromTitle(title: String): RequestStatus? = entries.firstOrNull { it.title == title }
    }
}

// Доставка и выполнение независимы. Например, CREATED + FAILED означает,
// что данные сохранены и подтверждение сервера ещё не получено.
enum class SyncState { PENDING, SENDING, FAILED, SYNCED }

data class ServiceRequest(
    val id: RequestId,
    val ownerId: String,
    val serviceId: Long,
    val comment: String,
    val address: String,
    val createdAt: Long,
    val status: RequestStatus,
    val sync: SyncState,
    val serverId: Long? = null,
)

data class Notice(
    val id: Long,
    val ownerId: String,
    val requestId: RequestId,
    val serviceId: Long,
    val text: String,
    val createdAt: Long,
    val isRead: Boolean,
)

/** Ожидаемая ошибка с безопасным сообщением для пользователя. */
class CityException(override val message: String) : Exception(message)
