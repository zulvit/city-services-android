package ru.course.cityservices.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import ru.course.cityservices.data.local.CityDatabase
import ru.course.cityservices.data.remote.FakeApi
import ru.course.cityservices.domain.Profile
import ru.course.cityservices.domain.SyncState

@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val name = "migration-${UUID.randomUUID()}.db"

    @After
    fun cleanUp() {
        context.deleteDatabase(name)
    }

    private suspend fun withDatabase(block: suspend (CityDatabase) -> Unit) {
        val database = CityDatabase.open(context, name)
        try {
            block(database)
        } finally {
            database.close()
        }
    }

    @Test
    fun existingRoomRowsSurviveMigrationAndDatabaseReopen() = runBlocking {
        context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { db ->
            db.execSQL(
                """CREATE TABLE requests (
                    id INTEGER PRIMARY KEY NOT NULL, userId INTEGER NOT NULL, serviceId INTEGER NOT NULL,
                    status TEXT NOT NULL, comment TEXT NOT NULL, address TEXT NOT NULL, createdAt INTEGER NOT NULL)"""
            )
            db.execSQL(
                """INSERT INTO requests VALUES
                    (100001, 1, 1, 'Выполнена', 'Старый комментарий', 'дом 1', 1700000000000),
                    (1700000000012, 1, 2, 'Создана', 'Сбой отправки', 'дом 2', 1700000000012),
                    (100004, 2, 3, 'Принята', 'Другой профиль', 'дом 3', 1700000000007)"""
            )
            db.version = 1
        }
        withDatabase { database ->
            val owner = database.requests().history("demo:1")
            assertEquals(2, owner.size)
            assertEquals("FAILED", owner.first().sync)
            assertNull(owner.first().serverId)
            assertEquals(100001L, owner.last().serverId)
            assertEquals("Другой профиль", database.requests().history("demo:2").single().comment)
            database.prepareSession(Profile("demo:1", "RUT", "RUT MIIT", true))
            val repository = RequestRepository(database, FakeApi(RoomLedger(database)), {})
            repository.refresh("demo:1")
            assertTrue(repository.history("demo:1").all { it.sync == SyncState.SYNCED })
        }
        withDatabase { database ->
            database.prepareSession(Profile("demo:1", "RUT", "RUT MIIT", true))
            val owner = database.requests().history("demo:1")
            assertEquals(4, owner.size)
            assertEquals("Старый комментарий", owner.single { it.serverId == 100001L }.comment)
            assertEquals(4, database.server().all("demo:1").size)
            assertTrue(database.requests().outbox("demo:1").isEmpty())
        }
    }
}
