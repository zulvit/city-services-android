package ru.course.cityservices

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.course.cityservices.state.CityViewModel
import ru.course.cityservices.state.Tab
import ru.course.cityservices.ui.component.colors
import ru.course.cityservices.ui.screen.*

@Composable
fun CityServicesApp(model: CityViewModel) {
    val state by model.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val draft = state.draft
    val current = state.selected
    val nested = draft != null || current != null
    BackHandler(enabled = nested || state.tab != Tab.HOME) { model.back() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it, withDismissAction = true)
            model.dismissMessage()
        }
    }
    Scaffold(
        modifier = Modifier.imePadding(),
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (state.profile != null && !state.starting && !nested) {
                NavigationBar(containerColor = colors.surface, tonalElevation = 0.dp) {
                    Tab.entries.forEach { tab ->
                        val icon = when (tab) {
                            Tab.HOME -> Icons.Rounded.GridView
                            Tab.HISTORY -> Icons.AutoMirrored.Rounded.Assignment
                            Tab.NOTICES -> Icons.Rounded.Notifications
                            Tab.PROFILE -> Icons.Rounded.Person
                        }
                        NavigationBarItem(selected = state.tab == tab, onClick = { model.navigate(tab) },
                            modifier = Modifier.testTag("tab-${tab.name}"),
                            icon = {
                                BadgedBox(badge = {
                                    if (tab == Tab.NOTICES && state.unread > 0) {
                                        Badge { Text(if (state.unread > 99) "99+" else state.unread.toString()) }
                                    }
                                }) { Icon(icon, null) }
                            }, label = { Text(tab.title, fontWeight = FontWeight.Medium) },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = colors.primary,
                                selectedTextColor = colors.primary, indicatorColor = colors.primaryContainer))
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 720.dp).fillMaxSize()) {
                if (state.offline) Text("Нет связи · Заявки сохраняются на устройстве",
                    Modifier.fillMaxWidth().background(colors.primaryContainer).padding(10.dp),
                    color = colors.onPrimaryContainer, style = MaterialTheme.typography.labelMedium,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                when {
                    state.starting -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
                    state.profile == null -> LoginScreen(state.error, state.busy, model::clearError, model::login)
                    else -> key(state.profile?.id) {
                        val holder = rememberSaveableStateHolder()
                        when {
                            draft != null -> state.service(draft.serviceId)?.let {
                                RequestForm(it, draft, state.busy, state.offline, model::edit, model::submit, model::back)
                            }
                            current != null -> RequestDetails(current, state, model::back, { model.refresh() },
                                { model.retry(current.request.id) }, { model.navigate(Tab.PROFILE) })
                            else -> holder.SaveableStateProvider(state.tab.name) {
                                when (state.tab) {
                                    Tab.HOME -> ServicesScreen(state, model::navigate, model::startForm)
                                    Tab.HISTORY -> RequestsScreen(state, { model.refresh() }, model::show) {
                                        model.navigate(Tab.HOME)
                                    }
                                    Tab.NOTICES -> NoticesScreen(state, { model.markRead() },
                                        { model.openNotification(it.requestId.value, it.id) }) { model.navigate(Tab.HISTORY) }
                                    Tab.PROFILE -> ProfileScreen(state, model::offline, model::importFile, model::logout)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
