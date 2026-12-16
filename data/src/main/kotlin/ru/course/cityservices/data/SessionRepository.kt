package ru.course.cityservices.data

import java.util.UUID
import ru.course.cityservices.data.local.SessionStore
import ru.course.cityservices.data.remote.CityApi
import ru.course.cityservices.domain.AuthRepository
import ru.course.cityservices.domain.CityException
import ru.course.cityservices.domain.Profile

internal class SessionRepository(
    private val sessions: SessionStore,
    private val api: CityApi,
    private val prepare: suspend (Profile) -> Unit,
) : AuthRepository {
    override suspend fun restore(): Profile? = sessions.load()?.also { prepare(it) }

    override suspend fun login(username: String, password: String): Profile {
        if (username.isBlank() || password.isBlank()) throw CityException("Введите логин и пароль")
        val user = api.login(username, password)
            ?: throw CityException("Неверное имя пользователя или пароль")
        return start(Profile("demo:${user.id}", user.username, user.displayName, isDemo = true))
    }

    override suspend fun local(name: String, email: String): Profile {
        val displayName = name.trim()
        val account = email.trim().lowercase()
        if (displayName.isEmpty()) throw CityException("Введите имя")
        if (displayName.length > 80) throw CityException("Имя длиннее 80 символов")
        if (account.length > 254 || !EMAIL.matches(account)) {
            throw CityException("Проверьте адрес электронной почты")
        }
        // Ключ связывает разные входы на устройстве. Он не подтверждает личность.
        val id = UUID.nameUUIDFromBytes(account.toByteArray(Charsets.UTF_8))
        return start(Profile("local:$id", account, displayName, isDemo = false))
    }

    private suspend fun start(profile: Profile): Profile {
        prepare(profile)
        sessions.save(profile)
        return profile
    }

    override suspend fun logout() = sessions.clear()

    private companion object {
        val EMAIL = Regex("""[^\s@]+@[^\s@.]+(?:\.[^\s@.]+)+""")
    }
}
