package ru.course.cityservices.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import ru.course.cityservices.data.local.CityDatabase
import ru.course.cityservices.data.remote.FakeApi
import ru.course.cityservices.domain.CityException
import ru.course.cityservices.domain.Profile

@RunWith(AndroidJUnit4::class)
class LegacyImporterTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val db = Room.inMemoryDatabaseBuilder(context, CityDatabase::class.java).build()
    private val api = FakeApi(RoomLedger(db))
    private val importer = LegacyImporter(db, CatalogRepository(api))
    private val profile = Profile("local:1", "student@example.org", "Иван", false)
    private val row = """{
        "id": "c1ff66c0-baaf-4e56-a766-6442a870abb5",
        "account": "student@example.org",
        "serviceId": 9,
        "address": "ул. Лесная, д. 8",
        "comment": "У второго подъезда скопились ветки после обрезки деревьев.",
        "createdAt": 1764586800000,
        "status": "Принята"
    }"""

    @After
    fun close() = db.close()

    @Test
    fun repeatedImportDoesNotResetAdvancedStatus() = runBlocking {
        assertEquals(1, importer.restore(profile.id, profile, "[$row]"))
        val repository = RequestRepository(db, api, {})
        repository.refresh(profile.id)
        assertEquals(0, importer.restore(profile.id, profile, "[$row]"))
        val saved = db.requests().history(profile.id).single()
        assertEquals("В работе", saved.status)
        assertEquals(saved.serverId, db.server().all(profile.id).single().id)
        assertEquals("c1ff66c0-baaf-4e56-a766-6442a870abb5", saved.id)
        assertEquals(1764586800000L, saved.createdAt)
    }

    @Test
    fun anotherOwnerInvalidStatusAndCorruptFileAreRejected() = runBlocking {
        for (invalid in listOf(
            row.replace("student", "other"),
            row.replace("Принята", "Неизвестно"),
            row.replace("1764586800000", "0"),
            row.replace("6442a870abb5", "not-an-id"),
            "broken",
        )) {
            val result = runCatching { importer.restore(profile.id, profile, "[$row,$invalid]") }
            assertTrue(result.exceptionOrNull() is CityException)
        }
        assertTrue(db.requests().history(profile.id).isEmpty())
        assertTrue(db.server().all(profile.id).isEmpty())
    }

    @Test
    fun conflictingRowsRollBackClientAndSimulator() = runBlocking {
        val conflict = row.replace("Лесная", "Садовая")
        val result = runCatching { importer.restore(profile.id, profile, "[$row,$conflict]") }
        assertTrue(result.exceptionOrNull() is CityException)
        assertTrue(db.requests().history(profile.id).isEmpty())
        assertTrue(db.server().all(profile.id).isEmpty())
    }
}
