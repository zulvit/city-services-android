package ru.course.cityservices.data

import ru.course.cityservices.data.local.NoticeRow
import ru.course.cityservices.data.local.RequestRow
import ru.course.cityservices.data.remote.RequestDto
import ru.course.cityservices.data.remote.SubmitDto
import ru.course.cityservices.domain.CityException
import ru.course.cityservices.domain.Notice
import ru.course.cityservices.domain.RequestId
import ru.course.cityservices.domain.RequestStatus
import ru.course.cityservices.domain.ServiceRequest
import ru.course.cityservices.domain.SyncState

internal fun String.toStatus(): RequestStatus =
    RequestStatus.fromTitle(this) ?: throw CityException("Неизвестный статус заявки. Данные не изменены")

internal fun RequestRow.toDomain() = ServiceRequest(
    id = RequestId(id),
    ownerId = ownerId,
    serviceId = serviceId,
    comment = comment,
    address = address,
    createdAt = createdAt,
    status = status.toStatus(),
    sync = SyncState.entries.firstOrNull { it.name == sync }
        ?: throw CityException("Неизвестное состояние отправки"),
    serverId = serverId,
)

internal fun ServiceRequest.toPendingRow() = RequestRow(
    id = id.value,
    ownerId = ownerId,
    serviceId = serviceId,
    comment = comment,
    address = address,
    createdAt = createdAt,
    status = RequestStatus.CREATED.title,
    sync = SyncState.PENDING.name,
    serverId = null,
    confirmedAt = null,
)

internal fun RequestRow.toSubmitDto() = SubmitDto(id, ownerId, serviceId, comment, address)

internal fun RequestDto.confirmedRow(existing: RequestRow?): RequestRow {
    if (existing != null && (existing.toSubmitDto() != body ||
            (existing.serverId != null && existing.serverId != id))) {
        throw CityException("Ответ сервера не соответствует заявке")
    }
    val next = status.toStatus()
    val prior = existing?.status?.toStatus()
    if (prior != null && next < prior) throw CityException("Сервер вернул устаревшие данные")
    return RequestRow(
        id = body.clientId,
        ownerId = body.ownerId,
        serviceId = body.serviceId,
        comment = body.comment,
        address = body.address,
        createdAt = existing?.createdAt ?: acceptedAt,
        status = next.title,
        sync = SyncState.SYNCED.name,
        serverId = id,
        confirmedAt = acceptedAt,
    )
}

internal fun NoticeRow.toDomain() =
    Notice(id, ownerId, RequestId(requestId), serviceId, text, createdAt, isRead)
