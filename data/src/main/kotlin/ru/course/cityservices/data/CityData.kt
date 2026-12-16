package ru.course.cityservices.data

import android.content.Context
import ru.course.cityservices.data.local.CityDatabase
import ru.course.cityservices.data.local.SessionStore
import ru.course.cityservices.data.local.sessionStore
import ru.course.cityservices.data.remote.FakeApi
import ru.course.cityservices.domain.AuthRepository
import ru.course.cityservices.domain.CatalogPort
import ru.course.cityservices.domain.NotificationGateway
import ru.course.cityservices.domain.RequestPort

/** Создаётся один раз в точке сборки приложения. */
class CityData(context: Context, notifications: NotificationGateway) {
    private val database = CityDatabase.open(context)
    private val sessions = SessionStore(context.applicationContext.sessionStore)
    private val api = FakeApi(RoomLedger(database))

    val auth: AuthRepository = SessionRepository(sessions, api, database::prepareSession)
    val catalog: CatalogPort = CatalogRepository(api)
    val requests: RequestPort = RequestRepository(database, api, notifications)

    fun setOffline(offline: Boolean) {
        api.offline = offline
    }

    suspend fun importJson(ownerId: String, json: String): Int =
        LegacyImporter(database, catalog).restore(ownerId, sessions.load(), json)
}
