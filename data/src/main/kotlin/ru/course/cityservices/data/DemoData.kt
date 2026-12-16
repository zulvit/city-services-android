package ru.course.cityservices.data

import androidx.room.withTransaction
import java.util.concurrent.TimeUnit
import ru.course.cityservices.data.local.CityDatabase
import ru.course.cityservices.data.local.RequestRow
import ru.course.cityservices.data.local.ServerRow
import ru.course.cityservices.domain.Profile
import ru.course.cityservices.domain.RequestStatus
import ru.course.cityservices.domain.SyncState

/** Наполняем только профиль RUT. Существующие заявки и их статусы не меняются. */
internal suspend fun CityDatabase.prepareSession(profile: Profile) = withTransaction {
    requests().recoverInterrupted(profile.id)
    if (profile.id != "demo:1") return@withTransaction
    val now = System.currentTimeMillis()
    suspend fun seed(
        id: Long,
        service: Long,
        days: Long,
        status: RequestStatus,
        address: String,
        comment: String,
    ) {
        val clientId = "v1-$id"
        if (requests().find(profile.id, clientId) != null) return
        val time = now - TimeUnit.DAYS.toMillis(days)
        val serverRow = ServerRow(id, profile.id, clientId, service, comment, address, time, status.title)
        check(server().insert(serverRow) != -1L)
        val local = RequestRow(
            clientId, profile.id, service, comment, address, time, status.title, SyncState.SYNCED.name, id, time,
        )
        check(requests().insert(local) != -1L)
    }
    seed(100001, 1, 3, RequestStatus.IN_PROGRESS, "ул. Ленина, 12", "Тротуар у дома не расчищен третий день.")
    seed(100002, 2, 6, RequestStatus.DONE, "ул. Ленина, 12", "Фонарь у подъезда не горит с пятницы.")
    seed(100003, 4, 1, RequestStatus.ACCEPTED, "пр. Мира, 4", "Контейнер во дворе переполнен.")
}
