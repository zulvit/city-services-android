package ru.course.cityservices.state

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.course.cityservices.analytic.AnalyticsTracker
import ru.course.cityservices.domain.AuthRepository
import ru.course.cityservices.domain.CatalogPort
import ru.course.cityservices.domain.CityException
import ru.course.cityservices.domain.CreateRequestUseCase
import ru.course.cityservices.domain.Profile
import ru.course.cityservices.domain.RequestId
import ru.course.cityservices.domain.RequestPort
import ru.course.cityservices.domain.SyncState

class CityViewModel(
    private val saved: SavedStateHandle,
    private val auth: AuthRepository,
    private val catalog: CatalogPort,
    private val requests: RequestPort,
    private val create: CreateRequestUseCase,
    private val simulateOffline: (Boolean) -> Unit,
    private val importArchive: suspend (String, String) -> Int,
    private val clearNotifications: () -> Unit,
) : ViewModel() {
    private val events = AnalyticsTracker()
    private val commands = Mutex()
    private val mutable = MutableStateFlow(CityState())
    val state = mutable.asStateFlow()
    private var screen: CityState
        get() = mutable.value
        set(value) { mutable.value = value }

    init {
        runCommand {
            val user = auth.restore()
            if (user != null) enter(user, restore = true)
        }
    }

    /** Периодическое обновление останавливается вместе с видимой Activity. */
    suspend fun poll() {
        while (true) {
            delay(30_000)
            if (screen.profile != null && !screen.busy && !screen.offline) refresh(silent = true)
        }
    }

    private fun runCommand(silent: Boolean = false, action: suspend () -> Unit) {
        if (screen.busy) return
        if (!silent) screen = screen.copy(busy = true, error = null)
        viewModelScope.launch {
            commands.withLock {
                try {
                    action()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (e: Exception) {
                    if (!silent) {
                        val text = (e as? CityException)?.message ?: "Не удалось выполнить действие. Повторите попытку."
                        if (screen.profile == null) screen = screen.copy(error = text)
                        else screen = screen.copy(message = text)
                    }
                } finally {
                    if (!silent) screen = screen.copy(starting = false, busy = false)
                }
            }
        }
    }

    fun login(name: String, secret: String, local: Boolean) = runCommand {
        val user = if (local) auth.local(name.trim(), secret.trim()) else auth.login(name.trim(), secret)
        enter(user, restore = false)
    }

    private suspend fun enter(user: Profile, restore: Boolean) {
        val same = restore && saved.get<String>("owner") == user.id
        val offline = same && saved.get<Boolean>("offline") == true
        simulateOffline(offline)
        val services = catalog.services()
        val tab = Tab.entries.find { same && it.name == saved.get<String>("tab") } ?: Tab.HOME
        val serviceId = saved.get<Long>("service")?.takeIf { id -> same && services.any { it.id == id } }
        val draft = serviceId?.let {
            Draft(it, saved.get<String>("uuid")?.let(::RequestId) ?: RequestId.new(),
                saved["address"] ?: "", saved["comment"] ?: "")
        }
        val detail = saved.get<String>("detail")?.takeIf { same }?.let(::RequestId)
        if (!same) clearNavigation()
        saved["owner"] = user.id
        screen = CityState(
            starting = true, busy = true, profile = user, services = services,
            tab = tab, draft = draft, detail = detail, offline = offline
        )
        events.track(if (restore) "session_restored" else "login")
        reload(user.id)
        if (draft != null && screen.history.any { it.request.id == draft.id }) show(draft.id)
        if (screen.selected == null && screen.detail != null) closeDetails()
        if (!offline && (screen.history.isEmpty() || screen.history.any { !it.confirmed })) {
            synchronize(user.id)
        }
    }

    private suspend fun reload(owner: String) {
        val rows = requests.history(owner).map { request ->
            RequestCardModel(request, screen.service(request.serviceId)?.title ?: "Городская услуга")
        }
        val notices = requests.notices(owner)
        if (screen.profile?.id == owner) screen = screen.copy(history = rows, notices = notices)
    }

    private suspend fun synchronize(owner: String) {
        try {
            requests.refresh(owner)
        } finally {
            reload(owner)
        }
    }

    fun refresh(silent: Boolean = false) {
        val owner = screen.profile?.id ?: return
        runCommand(silent) {
            if (screen.profile?.id == owner) {
                synchronize(owner)
                if (!silent) screen = screen.copy(message = "Статусы обновлены")
            }
        }
    }

    fun offline(enabled: Boolean) {
        val owner = screen.profile?.id ?: return
        runCommand {
            simulateOffline(enabled)
            saved["offline"] = enabled
            screen = screen.copy(offline = enabled)
            if (!enabled) synchronize(owner)
        }
    }

    fun logout() = runCommand {
        auth.logout()
        clearNotifications()
        simulateOffline(false)
        clearNavigation()
        saved.remove<String>("owner")
        saved.remove<Boolean>("offline")
        screen = CityState(starting = false)
    }

    fun navigate(tab: Tab) {
        if (screen.busy) return
        closeDetails()
        saved["tab"] = tab.name
        screen = screen.copy(tab = tab)
    }

    private fun clearNavigation() {
        saved.remove<String>("tab")
        closeDetails()
    }

    private fun closeDetails() {
        saved.remove<Long>("service")
        for (key in listOf("detail", "uuid", "address", "comment")) saved.remove<String>(key)
        screen = screen.copy(draft = null, detail = null)
    }

    fun back() {
        if (screen.busy) return
        if (screen.draft != null || screen.detail != null) closeDetails() else navigate(Tab.HOME)
    }

    fun startForm(serviceId: Long) {
        if (!screen.busy && screen.service(serviceId) != null) edit(Draft(serviceId))
    }

    fun edit(draft: Draft) {
        if (screen.busy) return
        saved["service"] = draft.serviceId
        saved["uuid"] = draft.id.value
        saved["address"] = draft.address
        saved["comment"] = draft.comment
        screen = screen.copy(draft = draft)
    }

    fun submit() {
        val owner = screen.profile?.id ?: return
        val draft = screen.draft?.copy(checked = true) ?: return
        edit(draft)
        if (draft.addressError != null || draft.commentError != null) return
        runCommand {
            val row = create(owner, draft.serviceId, draft.comment, draft.address, draft.id)
            events.track(if (row.sync == SyncState.SYNCED) "request_sent" else "request_queued")
            reload(owner)
            saved["tab"] = Tab.HISTORY.name
            screen = screen.copy(tab = Tab.HISTORY)
            show(row.id)
        }
    }

    fun retry(id: RequestId) {
        val owner = screen.profile?.id ?: return
        runCommand {
            requests.retry(owner, id)
            reload(owner)
            if (screen.offline) screen = screen.copy(message = "Для отправки включите связь в профиле")
        }
    }

    fun show(id: RequestId) {
        if (screen.history.none { it.request.id == id }) return
        closeDetails()
        saved["detail"] = id.value
        screen = screen.copy(detail = id)
    }

    fun openNotification(id: String, event: Long) {
        viewModelScope.launch {
            commands.withLock {
                val notice = screen.notices.find { it.id == event && it.requestId.value == id }
                    ?: return@withLock
                show(notice.requestId)
                markRead(event)
            }
        }
    }

    fun markRead(event: Long? = null) {
        val owner = screen.profile?.id ?: return
        runCommand {
            requests.markRead(owner, event)
            reload(owner)
        }
    }

    fun importFile(uri: String) {
        val owner = screen.profile?.takeUnless { it.isDemo }?.id ?: return
        runCommand {
            val count = importArchive(owner, uri)
            reload(owner)
            screen = screen.copy(message = "Загружено заявок: $count")
        }
    }

    fun dismissMessage() { screen = screen.copy(message = null) }
    fun clearError() { screen = screen.copy(error = null) }
}
