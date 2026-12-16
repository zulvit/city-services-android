package ru.course.cityservices.domain

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CreateRequestUseCaseTest {
    private val saved = mutableMapOf<RequestId, ServiceRequest>()
    private val writer = RequestWriter { request -> saved.getOrPut(request.id) { request } }
    private val create = CreateRequestUseCase(writer) { 123L }

    @Test
    fun normalizesFieldsAndUsesLocalTime() = runTest {
        val result = create("owner", 2, "  Не горит фонарь ", "  ул. Садовая, 12  ")
        assertEquals("owner", result.ownerId)
        assertEquals(2L, result.serviceId)
        assertEquals("Не горит фонарь", result.comment)
        assertEquals("ул. Садовая, 12", result.address)
        assertEquals(123L, result.createdAt)
        assertEquals(RequestStatus.CREATED, result.status)
        assertEquals(SyncState.PENDING, result.sync)
        assertEquals(result, saved.getValue(result.id))
    }

    @Test
    fun invalidCommandNeverReachesStorage() = runTest {
        val errors = listOf(
            runCatching { create("", 1, "Текст заявки", "дом 1") },
            runCatching { create("owner", 0, "Текст заявки", "дом 1") },
            runCatching { create("owner", 1, "Текст заявки", "  ") },
            runCatching { create("owner", 1, "Коротко", "дом 1") },
        )
        assertTrue(errors.all { it.exceptionOrNull() is CityException })
        assertTrue(saved.isEmpty())
    }

    @Test
    fun replayUsesTheSameKeyButSeparateCommandsGetDifferentKeys() = runTest {
        val first = create("owner", 1, "Текст заявки", "дом 1")
        val replay = create("owner", 1, "Текст заявки", "дом 1", first.id)
        val second = create("owner", 1, "Текст заявки", "дом 1")
        assertEquals(first, replay)
        assertNotEquals(first.id, second.id)
        assertEquals(2, saved.size)
    }
}
