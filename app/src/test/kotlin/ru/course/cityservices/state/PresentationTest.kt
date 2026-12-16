package ru.course.cityservices.state

import org.junit.Assert.*
import org.junit.Test
import ru.course.cityservices.domain.CityService
import ru.course.cityservices.domain.RequestId
import ru.course.cityservices.domain.RequestStatus
import ru.course.cityservices.domain.ServiceRequest
import ru.course.cityservices.domain.SyncState

class PresentationTest {
    private val catalog = listOf(
        CityService(1, "Деревья", "Сломанная ветка", "Зелёные зоны"),
        CityService(2, "Освещение", "Фонарь во дворе", "Дворы"),
    )

    @Test
    fun searchMatchesWordsAcrossFieldsWithoutCaseOrYoDistinction() {
        assertEquals(listOf(catalog.first()), catalog.matching(" ЗЕЛЕНЫЕ   ветка ", null))
        assertEquals(listOf(catalog.last()), catalog.matching("фонарь", "Дворы"))
        assertTrue(catalog.matching("фонарь", "Зелёные зоны").isEmpty())
    }

    @Test
    fun checkedFormClearsErrorsIndependentlyAndRetainsKey() {
        val blank = Draft(1)
        assertNull(blank.addressError)
        val checked = blank.copy(checked = true)
        assertNotNull(checked.addressError)
        assertNotNull(checked.commentError)
        val withAddress = checked.copy(address = "Лесная, 5")
        assertNull(withAddress.addressError)
        assertNotNull(withAddress.commentError)
        assertEquals(blank.id, withAddress.id)
    }

    @Test
    fun localAndConfirmedNumbersReferToTheSameRequest() {
        val request = ServiceRequest(RequestId("acc28abc-0aea-45eb-9a4f-d78be4c0de34"), "owner",
            2L, "Не работает фонарь", "ул. Лесная, 1", 1730123456789L,
            RequestStatus.CREATED, SyncState.FAILED, null)
        val pending = RequestCardModel(request, "Освещение")
        val synced = pending.copy(request = request.copy(serverId = 123L, sync = SyncState.SYNCED))
        assertEquals("ACC28ABC", pending.number)
        assertFalse(pending.confirmed)
        assertEquals("123", synced.number)
        assertTrue(synced.confirmed)
        assertEquals(pending.request.id, synced.request.id)
    }
}
