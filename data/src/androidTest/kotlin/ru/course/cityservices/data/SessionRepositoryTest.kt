package ru.course.cityservices.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import ru.course.cityservices.data.local.CityDatabase
import ru.course.cityservices.data.local.SessionStore
import ru.course.cityservices.data.remote.FakeApi
import ru.course.cityservices.domain.CityException

@RunWith(AndroidJUnit4::class)
class SessionRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val db = Room.inMemoryDatabaseBuilder(context, CityDatabase::class.java).build()
    private val file = File(context.cacheDir, "${UUID.randomUUID()}.preferences_pb")
    private val job = SupervisorJob()
    private val store = PreferenceDataStoreFactory.create(
        scope = CoroutineScope(job + Dispatchers.IO),
        produceFile = { file },
    )
    private val sessions = SessionStore(store)
    private val api = FakeApi(RoomLedger(db))
    private val auth = SessionRepository(sessions, api, db::prepareSession)

    @After
    fun close() {
        runBlocking { job.cancelAndJoin() }
        db.close()
        file.delete()
    }

    @Test
    fun normalizedMailIdentifiesTheLocalProfile() = runBlocking {
        assertNull(auth.restore())
        val first = auth.local(" Иван ", " Student@Example.org ")
        assertEquals("Иван", first.displayName)
        assertEquals("student@example.org", first.username)
        assertEquals(first, auth.restore())
        auth.logout()
        assertNull(auth.restore())
        val second = auth.local("Другой", "other@example.org")
        assertNotEquals(first.id, second.id)
        assertEquals(first.id, auth.local("Иван", "student@example.org").id)
    }

    @Test
    fun invalidInputNeverOpensASession() = runBlocking {
        assertTrue(runCatching { auth.local(" ", "a@b.c") }.exceptionOrNull() is CityException)
        assertTrue(runCatching { auth.local("Иван", "oops") }.exceptionOrNull() is CityException)
        assertTrue(runCatching { auth.login("RUT", "wrong") }.exceptionOrNull() is CityException)
        assertNull(auth.restore())
    }

    @Test
    fun restoresNumericSessionFromTheOriginalApp() = runBlocking {
        store.edit {
            it[longPreferencesKey("user_id")] = 1L
            it[stringPreferencesKey("username")] = "RUT"
            it[stringPreferencesKey("display_name")] = "RUT MIIT"
        }
        val restored = checkNotNull(auth.restore())
        assertEquals("demo:1", restored.id)
        assertTrue(restored.isDemo)
        assertEquals(3, db.requests().history(restored.id).size)
        auth.logout()
        assertEquals(restored, auth.login("RUT", "RUT"))
        assertEquals(3, db.requests().history(restored.id).size)
    }
}
