package ru.course.cityservices.data

import androidx.room.withTransaction
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.json.JSONTokener
import ru.course.cityservices.data.local.CityDatabase
import ru.course.cityservices.data.local.RequestRow
import ru.course.cityservices.data.local.ServerRow
import ru.course.cityservices.domain.CatalogPort
import ru.course.cityservices.domain.CityException
import ru.course.cityservices.domain.Profile
import ru.course.cityservices.domain.RequestValidator
import ru.course.cityservices.domain.SyncState

/** Явный перенос архива. Разные applicationId не имеют доступа к общим настройкам. */
internal class LegacyImporter(
    private val database: CityDatabase,
    private val catalog: CatalogPort,
) {
    suspend fun restore(ownerId: String, profile: Profile?, json: String): Int {
        if (profile == null || profile.id != ownerId || profile.isDemo) {
            throw CityException("Для импорта войдите в локальный профиль")
        }
        val services = catalog.services().map { it.id }.toSet()
        val rows = withContext(Dispatchers.Default) { parse(json, profile, services) }
        return database.withTransaction {
            rows.count { insertIfAbsent(it) }
        }
    }

    private fun parse(json: String, profile: Profile, services: Set<Long>): List<RequestRow> {
        if (json.length > 2_000_000) throw CityException("Архив слишком большой")
        try {
            val reader = JSONTokener(json.removePrefix("\uFEFF"))
            val items = reader.nextValue() as? JSONArray ?: invalid()
            if (reader.nextClean() != '\u0000') invalid()
            if (items.length() > 500) throw CityException("В архиве должно быть не больше 500 заявок")
            return List(items.length()) { index ->
                val item = items.getJSONObject(index)
                val accountMatches = !item.has("account") || item.text("account").lowercase() == profile.username
                val idMatches = !item.has("ownerId") || item.text("ownerId") == profile.id
                if ((!item.has("account") && !item.has("ownerId")) || !accountMatches || !idMatches) {
                    throw CityException("В архиве есть заявки другого профиля или не указан владелец")
                }
                val id = item.text("id").lowercase()
                if (id.length != 36 || UUID.fromString(id).toString() != id) invalid()
                val address = item.text("address")
                val comment = if (item.has("comment")) item.text("comment") else ""
                val service = item.number("serviceId")
                val time = item.number("createdAt")
                if (service !in services || time !in 1..253402300799999L ||
                    RequestValidator.validateAddress(address) != null ||
                    comment.length > RequestValidator.MAX_COMMENT_LENGTH
                ) invalid()
                RequestRow(
                    id, profile.id, service, comment, address, time,
                    item.text("status").toStatus().title, SyncState.SYNCED.name, null, time,
                )
            }
        } catch (_: JSONException) {
            invalid()
        } catch (_: IllegalArgumentException) {
            invalid()
        }
    }

    private fun JSONObject.text(key: String) = (opt(key) as? String)?.trim() ?: invalid()

    private fun JSONObject.number(key: String): Long = when (val value = opt(key)) {
        is Long -> value
        is Int -> value.toLong()
        else -> invalid()
    }

    private fun invalid(): Nothing =
        throw CityException("Проверьте формат архива. Ни одна запись не добавлена")

    private suspend fun insertIfAbsent(row: RequestRow): Boolean {
        val existing = database.requests().find(row.ownerId, row.id)
        if (existing != null) {
            if (row.toSubmitDto() != existing.toSubmitDto() || existing.createdAt != row.createdAt) invalid()
            return false
        }
        // Восстанавливаем журнал имитатора вместе с клиентской записью,
        // чтобы импортированная история участвовала в последующих обновлениях.
        val serverId = database.server().insert(
            ServerRow(
                ownerId = row.ownerId,
                clientId = row.id,
                serviceId = row.serviceId,
                comment = row.comment,
                address = row.address,
                acceptedAt = row.createdAt,
                status = row.status,
            )
        )
        if (serverId == -1L || database.requests().insert(row.copy(serverId = serverId)) == -1L) invalid()
        return true
    }
}
