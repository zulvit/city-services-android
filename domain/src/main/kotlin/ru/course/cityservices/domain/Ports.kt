package ru.course.cityservices.domain

interface AuthRepository {
    suspend fun restore(): Profile?
    suspend fun login(username: String, password: String): Profile
    suspend fun local(name: String, email: String): Profile
    suspend fun logout()
}

fun interface CatalogPort {
    suspend fun services(): List<CityService>
}

fun interface RequestWriter {
    /** Повтор той же операции с тем же id должен вернуть существующую запись. */
    suspend fun save(request: ServiceRequest): ServiceRequest
}

interface RequestPort : RequestWriter {
    suspend fun history(ownerId: String): List<ServiceRequest>
    suspend fun refresh(ownerId: String)
    suspend fun retry(ownerId: String, id: RequestId): ServiceRequest
    suspend fun notices(ownerId: String): List<Notice>
    suspend fun markRead(ownerId: String, noticeId: Long? = null)
}

fun interface NotificationGateway {
    fun show(notice: Notice)
}
