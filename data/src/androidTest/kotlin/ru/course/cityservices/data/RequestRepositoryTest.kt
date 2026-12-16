package ru.course.cityservices.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.IOException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import ru.course.cityservices.data.local.CityDatabase
import ru.course.cityservices.data.remote.FakeApi
import ru.course.cityservices.domain.CityException
import ru.course.cityservices.domain.CreateRequestUseCase
import ru.course.cityservices.domain.Notice
import ru.course.cityservices.domain.NotificationGateway
import ru.course.cityservices.domain.Profile
import ru.course.cityservices.domain.RequestId
import ru.course.cityservices.domain.RequestStatus
import ru.course.cityservices.domain.SyncState

@RunWith(AndroidJUnit4::class)
class RequestRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val db = Room.inMemoryDatabaseBuilder(context, CityDatabase::class.java).build()
    private val api = FakeApi(RoomLedger(db))
    private val published = mutableListOf<Notice>()
    private val gateway = NotificationGateway { published.add(it) }
    private val repository = RequestRepository(db, api, gateway)
    private val create = CreateRequestUseCase(repository)

    @After
    fun close() = db.close()

    @Test
    fun concurrentReplayCreatesOneRecordAndOneNotice() = runBlocking {
        val id = RequestId.new()
        val results = List(3) {
            async { create("a", 2, "Фонарь не горит", "ул. Лесная, д. 5", id) }
        }.awaitAll()
        assertEquals(1, results.distinct().size)
        assertEquals(1, db.server().all("a").size)
        assertEquals(1, repository.history("a").size)
        assertEquals(1, repository.notices("a").size)
        assertEquals(1, published.size)
        val conflict = runCatching { create("a", 2, "Иная проблема", "ул. Лесная, д. 5", id) }
        assertTrue(conflict.exceptionOrNull() is CityException)
    }

    @Test
    fun wrongOwnerCannotSeeReadOrRetryRequest() = runBlocking {
        val first = create("a", 3, "Яма у подъезда", "дом 5")
        val notice = repository.notices("a").single()
        assertTrue(repository.history("b").isEmpty())
        assertTrue(repository.notices("b").isEmpty())
        repository.markRead("b", notice.id)
        assertFalse(repository.notices("a").single().isRead)
        assertTrue(runCatching { repository.retry("b", first.id) }.exceptionOrNull() is CityException)
        repository.markRead("a", notice.id)
        assertTrue(repository.notices("a").single().isRead)
    }

    @Test
    fun blockedNotificationDoesNotBreakLocalSave() = runBlocking {
        val blocked = RequestRepository(db, api, NotificationGateway { throw SecurityException() })
        val result = CreateRequestUseCase(blocked)("a", 1, "Не убран снег", "дом 5")
        assertEquals(SyncState.SYNCED, result.sync)
        assertEquals(result.id, blocked.notices("a").single().requestId)
    }

    @Test
    fun refreshRetriesOfflineRowThenAdvancesWithoutDuplicatingFinalEvent() = runBlocking {
        api.offline = true
        val offline = create("a", 1, "Не убран снег", "дом 5")
        assertEquals(SyncState.FAILED, offline.sync)
        assertTrue(db.server().all("a").isEmpty())
        assertTrue(runCatching { repository.refresh("a") }.exceptionOrNull() is CityException)
        assertEquals(offline, repository.history("a").single())
        api.offline = false
        for (status in RequestStatus.entries) {
            repository.refresh("a")
            val request = repository.history("a").single()
            assertEquals(offline.id, request.id)
            assertEquals(SyncState.SYNCED, request.sync)
            assertEquals(status, request.status)
        }
        repository.refresh("a")
        assertEquals(4, published.size)
        assertEquals(4, repository.notices("a").size)
        repository.markRead("a")
        assertTrue(repository.notices("a").all { it.isRead })
    }

    @Test
    fun lostResponseAndRetryUseTheSameServerNumber() = runBlocking {
        val failing = FakeApi(RoomLedger(db), afterCommit = { throw IOException() })
        val failed = RequestRepository(db, failing, gateway)
        val local = CreateRequestUseCase(failed)("a", 1, "Не убран снег", "дом 5")
        assertEquals(SyncState.FAILED, local.sync)
        val registered = db.server().all("a").single()
        val restored = repository.retry("a", local.id)
        assertEquals(registered.id, restored.serverId)
        assertEquals(SyncState.SYNCED, restored.sync)
        assertEquals(1, db.server().all("a").size)
        assertEquals(1, published.size)
    }

    @Test
    fun interruptedSendingCanResumeOnNextSession() = runBlocking {
        val user = Profile("local:1", "student@example.org", "Иван", false)
        api.offline = true
        val local = create(user.id, 2, "Фонарь не горит", "дом 5")
        val stored = db.requests().history(user.id).single()
        db.requests().update(stored.copy(sync = "SENDING"))
        db.prepareSession(user)
        assertEquals(SyncState.FAILED, repository.history(user.id).single().sync)
        api.offline = false
        repository.refresh(user.id)
        assertEquals(local.id, repository.history(user.id).single().id)
        assertEquals(SyncState.SYNCED, repository.history(user.id).single().sync)
    }
}
