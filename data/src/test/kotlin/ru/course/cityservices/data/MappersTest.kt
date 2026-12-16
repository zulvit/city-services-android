package ru.course.cityservices.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import ru.course.cityservices.data.remote.RequestDto
import ru.course.cityservices.domain.CityException
import ru.course.cityservices.domain.RequestId
import ru.course.cityservices.domain.RequestStatus
import ru.course.cityservices.domain.ServiceRequest
import ru.course.cityservices.domain.SyncState

class MappersTest {
    private val request = ServiceRequest(
        RequestId("uuid"), "owner", 2, "Не горит фонарь", "ул. Лесная, д. 5", 12L,
        RequestStatus.CREATED, SyncState.PENDING,
    )
    private val local = request.toPendingRow()
    private val response = RequestDto(123L, local.toSubmitDto(), "Принята", 45L)

    @Test
    fun roundTripAndConfirmationKeepLocalIdentity() {
        assertEquals(request, local.toDomain())
        val confirmed = response.confirmedRow(local)
        assertEquals(45L, confirmed.confirmedAt)
        assertEquals(
            request.copy(status = RequestStatus.ACCEPTED, sync = SyncState.SYNCED, serverId = 123),
            confirmed.toDomain(),
        )
    }

    @Test
    fun unknownStatusOrSyncFailsExplicitly() {
        assertThrows(CityException::class.java) { local.copy(status = "???").toDomain() }
        assertThrows(CityException::class.java) { local.copy(sync = "???").toDomain() }
        assertThrows(CityException::class.java) { response.copy(status = "???").confirmedRow(local) }
    }

    @Test
    fun unexpectedAccountOrIdCannotReplaceTheOriginal() {
        assertThrows(CityException::class.java) { response.confirmedRow(local.copy(ownerId = "other")) }
        assertThrows(CityException::class.java) { response.confirmedRow(local.copy(id = "other")) }
        assertThrows(CityException::class.java) { response.confirmedRow(local.copy(serverId = 1L)) }
    }

    @Test
    fun staleSnapshotCannotUndoProgress() {
        val accepted = response.confirmedRow(local)
        assertThrows(CityException::class.java) { response.copy(status = "Создана").confirmedRow(accepted) }
    }
}
