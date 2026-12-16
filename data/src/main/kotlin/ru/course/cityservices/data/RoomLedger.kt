package ru.course.cityservices.data

import androidx.room.withTransaction
import ru.course.cityservices.data.local.CityDatabase
import ru.course.cityservices.data.local.ServerRow
import ru.course.cityservices.data.remote.RequestDto
import ru.course.cityservices.data.remote.ServerLedger
import ru.course.cityservices.data.remote.SubmitDto
import ru.course.cityservices.domain.CityException
import ru.course.cityservices.domain.RequestStatus

/** Уникальный индекс (owner_id, client_id) исключает повторную регистрацию. */
internal class RoomLedger(private val database: CityDatabase) : ServerLedger {
    private val dao = database.server()

    override suspend fun register(body: SubmitDto, now: Long): RequestDto =
        database.withTransaction {
            val row = ServerRow(
                ownerId = body.ownerId,
                clientId = body.clientId,
                serviceId = body.serviceId,
                comment = body.comment,
                address = body.address,
                acceptedAt = now,
                status = RequestStatus.CREATED.title,
            )
            val id = dao.insert(row)
            val registered = if (id == -1L) {
                checkNotNull(dao.find(body.ownerId, body.clientId)).toDto()
            } else {
                row.copy(id = id).toDto()
            }
            if (registered.body != body) throw CityException("Этот номер уже занят другой заявкой")
            registered
        }

    override suspend fun advance(ownerId: String): List<RequestDto> = database.withTransaction {
        val changed = mutableListOf<ServerRow>()
        val result = dao.all(ownerId).map { row ->
            val next = row.status.toStatus().next()
            if (next == null) row.toDto()
            else row.copy(status = next.title).also { changed.add(it) }.toDto()
        }
        if (changed.isNotEmpty()) dao.update(changed)
        result
    }

    private fun ServerRow.toDto() = RequestDto(
        id = id,
        body = SubmitDto(clientId, ownerId, serviceId, comment, address),
        status = status,
        acceptedAt = acceptedAt,
    )
}
