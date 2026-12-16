package ru.course.cityservices.data

import androidx.room.withTransaction
import java.io.IOException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.course.cityservices.data.local.CityDatabase
import ru.course.cityservices.data.local.NoticeRow
import ru.course.cityservices.data.local.RequestRow
import ru.course.cityservices.data.remote.CityApi
import ru.course.cityservices.data.remote.RequestDto
import ru.course.cityservices.domain.CityException
import ru.course.cityservices.domain.Notice
import ru.course.cityservices.domain.NotificationGateway
import ru.course.cityservices.domain.RequestId
import ru.course.cityservices.domain.RequestPort
import ru.course.cityservices.domain.ServiceRequest
import ru.course.cityservices.domain.SyncState

internal class RequestRepository(
    private val database: CityDatabase,
    private val api: CityApi,
    private val notifications: NotificationGateway,
    private val now: () -> Long = System::currentTimeMillis,
) : RequestPort {
    private val dao = database.requests()
    // Сериализуем команды, но чтение истории остаётся доступным во время отправки.
    private val commands = Mutex()

    override suspend fun history(ownerId: String): List<ServiceRequest> =
        dao.history(ownerId).map { it.toDomain() }

    override suspend fun notices(ownerId: String): List<Notice> =
        dao.notices(ownerId).map { it.toDomain() }

    override suspend fun markRead(ownerId: String, noticeId: Long?) = dao.markRead(ownerId, noticeId)

    override suspend fun save(request: ServiceRequest): ServiceRequest = commands.withLock {
        if (api.getServices().none { it.id == request.serviceId }) {
            throw CityException("Услуга недоступна")
        }
        val pending = request.toPendingRow()
        val (row, notice) = database.withTransaction {
            if (dao.insert(pending) != -1L) {
                pending to recordNotice(pending, "Заявка сохранена")
            } else {
                val existing = dao.find(pending.ownerId, pending.id)
                if (existing == null || existing.toSubmitDto() != pending.toSubmitDto()) {
                    throw CityException("Этот номер уже занят другой заявкой")
                }
                existing to null
            }
        }
        notice?.let(::publish)
        send(row).toDomain()
    }

    override suspend fun retry(ownerId: String, id: RequestId): ServiceRequest = commands.withLock {
        val row = dao.find(ownerId, id.value) ?: throw CityException("Заявка не найдена")
        send(row).toDomain()
    }

    private suspend fun send(row: RequestRow): RequestRow {
        if (row.sync == SyncState.SYNCED.name) return row
        dao.update(row.copy(sync = SyncState.SENDING.name))
        // Между транзакциями допустим сбой процесса. В очереди остаётся тот же UUID.
        val result = try {
            api.createRequest(row.toSubmitDto()).confirmedRow(row)
        } catch (_: IOException) {
            row.copy(sync = SyncState.FAILED.name)
        } catch (error: CityException) {
            dao.update(row.copy(sync = SyncState.FAILED.name))
            throw error
        }
        dao.update(result)
        return result
    }

    override suspend fun refresh(ownerId: String): Unit = commands.withLock {
        val remote = try {
            api.getRequests(ownerId)
        } catch (_: IOException) {
            throw CityException("Сервер недоступен. На экране сохранённые заявки")
        }
        val events = database.withTransaction {
            // Сопоставление по UUID за одну выборку вместо запроса на каждую заявку.
            val local = dao.history(ownerId).associateBy { it.id }
            remote.mapNotNull { reconcile(ownerId, it, local[it.body.clientId]) }
        }
        events.forEach(::publish)

        // Ответ мог потеряться после регистрации. Сначала сверяем UUID,
        // затем отправляем только ещё не подтверждённые записи.
        var failed = false
        for (row in dao.outbox(ownerId)) {
            if (send(row).sync == SyncState.FAILED.name) failed = true
        }
        if (failed) throw CityException("Часть заявок ожидает отправки. Повторите обновление")
    }

    private suspend fun reconcile(ownerId: String, dto: RequestDto, previous: RequestRow?): Notice? {
        if (dto.body.ownerId != ownerId) throw CityException("Неверный владелец заявки")
        val current = dto.confirmedRow(previous)
        if (previous == null) {
            if (dao.insert(current) == -1L) throw CityException("Не удалось сопоставить заявку")
            return null
        }
        if (previous != current) dao.update(current)
        if (previous.status == current.status) return null
        return recordNotice(current, "Статус изменился: ${previous.status} → ${current.status}")
    }

    private suspend fun recordNotice(row: RequestRow, text: String): Notice {
        val notice = NoticeRow(
            ownerId = row.ownerId,
            requestId = row.id,
            serviceId = row.serviceId,
            text = text,
            createdAt = now(),
        )
        return notice.copy(id = dao.insertNotice(notice)).toDomain()
    }

    private fun publish(notice: Notice) {
        try {
            notifications.show(notice)
        } catch (_: SecurityException) {
            // Отказ в разрешении Android не отменяет сохранённое событие.
        }
    }
}
