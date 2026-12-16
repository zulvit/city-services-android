package ru.course.cityservices.data.remote

internal data class UserDto(val id: Long, val username: String, val displayName: String)

internal data class ServiceDto(
    val id: Long,
    val title: String,
    val description: String,
    val category: String,
)

internal data class SubmitDto(
    val clientId: String,
    val ownerId: String,
    val serviceId: Long,
    val comment: String,
    val address: String,
)

internal data class RequestDto(
    val id: Long,
    val body: SubmitDto,
    val status: String,
    val acceptedAt: Long,
)

internal interface CityApi {
    suspend fun login(username: String, password: String): UserDto?
    /** Каталог доступен автономно. Реальному адаптеру понадобится локальная копия. */
    suspend fun getServices(): List<ServiceDto>
    suspend fun createRequest(body: SubmitDto): RequestDto
    suspend fun getRequests(ownerId: String): List<RequestDto>
}

/** Хранилище имитатора сервера. Не имеет доступа к очереди клиента. */
internal interface ServerLedger {
    suspend fun register(body: SubmitDto, now: Long): RequestDto
    suspend fun advance(ownerId: String): List<RequestDto>
}
