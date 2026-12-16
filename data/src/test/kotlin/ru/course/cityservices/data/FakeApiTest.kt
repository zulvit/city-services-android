package ru.course.cityservices.data

import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.course.cityservices.data.remote.FakeApi
import ru.course.cityservices.data.remote.RequestDto
import ru.course.cityservices.data.remote.ServerLedger
import ru.course.cityservices.data.remote.SubmitDto

class FakeApiTest {
    private val saved = mutableMapOf<Pair<String, String>, RequestDto>()
    private val server = object : ServerLedger {
        override suspend fun register(body: SubmitDto, now: Long) =
            saved.getOrPut(body.ownerId to body.clientId) {
                RequestDto(saved.size + 1L, body, "Создана", now)
            }

        override suspend fun advance(ownerId: String) = saved.values.filter { it.body.ownerId == ownerId }
    }
    private val body = SubmitDto("client", "owner", 1, "Текст заявки", "дом 1")

    @Test
    fun demoCredentialsAreChecked() = runTest {
        val api = FakeApi(server)
        assertNull(api.login("RUT", "wrong"))
        assertNull(api.login("", "RUT"))
        assertNotNull(api.login(" RUT ", "RUT"))
    }

    @Test
    fun originalEightServicesAndBothExtensionsAreAvailableOffline() = runTest {
        val api = FakeApi(server).apply { offline = true }
        val catalog = CatalogRepository(api).services()
        assertEquals((1L..10L).toList(), catalog.map { it.id })
        assertEquals("Уборка двора", catalog.single { it.id == 9L }.title)
        assertEquals("Общественный транспорт", catalog.last().title)
    }

    @Test
    fun fourSuccessfulRequestsAreIndependentOfOtherTests() = runTest {
        val api = FakeApi(server)
        repeat(4) {
            assertEquals("Создана", api.createRequest(body.copy(clientId = it.toString())).status)
        }
        assertEquals(4, saved.size)
    }

    @Test
    fun networkLossBeforeRegistrationDoesNotWriteToServer() = runTest {
        val api = FakeApi(server).apply { offline = true }
        assertTrue(runCatching { api.createRequest(body) }.exceptionOrNull() is IOException)
        assertTrue(saved.isEmpty())
    }

    @Test
    fun lostReplyCanBeReproducedOnTheFirstRequestAndRetried() = runTest {
        val first = FakeApi(server, now = { 12L }, afterCommit = { throw IOException() })
        assertTrue(runCatching { first.createRequest(body) }.exceptionOrNull() is IOException)
        val second = FakeApi(server, now = { 34L })
        val result = second.createRequest(body)
        assertEquals(12L, result.acceptedAt)
        assertEquals(1, saved.size)
        assertEquals(listOf(result), second.getRequests("owner"))
        assertTrue(second.getRequests("other").isEmpty())
    }
}
