package ru.course.cityservices.domain

class CreateRequestUseCase(
    private val requests: RequestWriter,
    private val now: () -> Long = System::currentTimeMillis,
) {
    suspend operator fun invoke(
        ownerId: String,
        serviceId: Long,
        comment: String,
        address: String,
        id: RequestId = RequestId.new(),
    ): ServiceRequest {
        if (ownerId.isBlank()) throw CityException("Сначала войдите в профиль")
        if (serviceId <= 0) throw CityException("Выберите услугу")
        val errors = RequestValidator.validate(comment, address)
        if (errors.isNotEmpty()) throw CityException(errors.joinToString("\n"))

        return requests.save(
            ServiceRequest(
                id = id,
                ownerId = ownerId,
                serviceId = serviceId,
                comment = comment.trim(),
                address = address.trim(),
                createdAt = now(),
                status = RequestStatus.CREATED,
                sync = SyncState.PENDING,
            )
        )
    }
}
