package ru.course.cityservices.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.course.cityservices.domain.RequestId
import ru.course.cityservices.domain.RequestStatus
import ru.course.cityservices.state.CityState
import ru.course.cityservices.state.RequestCardModel
import ru.course.cityservices.ui.component.*

@Composable
fun RequestsScreen(state: CityState, refresh: () -> Unit, open: (RequestId) -> Unit, home: () -> Unit) {
    var filter by rememberSaveable { mutableStateOf("Все") }
    val visible = remember(state.history, filter) {
        state.history.filter {
            when (filter) {
                "Все" -> true
                "В очереди" -> !it.confirmed
                else -> it.confirmed && it.request.status.title == filter
            }
        }
    }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.padding(horizontal = 20.dp)) {
            ScreenTitle("Мои заявки") { RefreshButton(state.busy, refresh) }
        }
        Filters(listOf("Все") + RequestStatus.entries.map { it.title } + "В очереди", filter) { filter = it }
        if (visible.isEmpty()) {
            if (state.history.isEmpty()) {
                EmptyPanel(Icons.AutoMirrored.Rounded.Assignment, "Заявок пока нет",
                    "Выберите услугу, укажите адрес и опишите ситуацию.", "Открыть каталог", home)
            } else {
                EmptyPanel(Icons.Rounded.FilterList, "Таких заявок нет", "Выберите другой статус.",
                    "Показать все") { filter = "Все" }
            }
        }
        LazyColumn(Modifier.testTag("history"), contentPadding = PaddingValues(20.dp, 14.dp, 20.dp, 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            items(visible, key = { it.request.id.value }) { item ->
                Panel(onClick = { open(item.request.id) }) {
                    RequestHeading(item)
                    Spacer(Modifier.height(15.dp))
                    Text(item.request.comment, fontSize = 15.sp, lineHeight = 21.sp,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(12.dp))
                    Address(item.request.address)
                    HorizontalDivider(Modifier.padding(vertical = 14.dp), color = colors.outlineVariant)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusBadge(item)
                        Spacer(Modifier.weight(1f))
                        Text(item.date, fontSize = 12.sp, color = colors.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun RefreshButton(busy: Boolean, action: () -> Unit) {
    IconButton(action, Modifier.background(colors.surface, CircleShape), enabled = !busy) {
        if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        else Icon(Icons.Rounded.Refresh, "Обновить статусы", tint = colors.primary)
    }
}

@Composable
private fun Address(address: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(Icons.Rounded.Place, null, Modifier.size(18.dp), tint = colors.onSurfaceVariant)
        Spacer(Modifier.width(6.dp))
        Text(address, fontSize = 14.sp, lineHeight = 19.sp, color = colors.onSurfaceVariant)
    }
}

@Composable
private fun RequestHeading(item: RequestCardModel) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        ServiceIcon(item.request.serviceId, small = true)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.title, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 22.sp)
            Text("№ ${item.number}", fontSize = 13.sp, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
fun RequestDetails(item: RequestCardModel, state: CityState, back: () -> Unit, refresh: () -> Unit,
                   retry: () -> Unit, profile: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ScreenTitle("Моя заявка", back) { RefreshButton(state.busy, refresh) }
        Panel {
            RequestHeading(item)
            HorizontalDivider(Modifier.padding(vertical = 16.dp), color = colors.outlineVariant)
            Address(item.request.address)
            if (item.request.comment.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(item.request.comment, lineHeight = 23.sp)
            }
            Spacer(Modifier.height(16.dp))
            Text(item.date, color = colors.onSurfaceVariant, fontSize = 13.sp)
        }
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Ход заявки", Modifier.weight(1f), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                StatusBadge(item)
            }
            Spacer(Modifier.height(20.dp))
            if (!item.confirmed) {
                Text("Заявка сохранена на устройстве. После восстановления связи приложение отправит её автоматически. Заполнять форму ещё раз не нужно.",
                    color = colors.onSurfaceVariant, lineHeight = 22.sp)
                Spacer(Modifier.height(15.dp))
                ActionButton(if (state.offline) "Настроить связь" else "Повторить отправку", state.busy,
                    if (state.offline) profile else retry)
            } else {
                for (step in RequestStatus.entries) {
                    val current = step == item.request.status
                    val done = step.ordinal <= item.request.status.ordinal
                    val color = if (done) colors.primary else colors.outlineVariant
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(26.dp).background(color, CircleShape), Alignment.Center) {
                            if (done) Icon(Icons.Rounded.Check, null, Modifier.size(17.dp), colors.onPrimary)
                            else Box(Modifier.size(8.dp).background(colors.surface, CircleShape))
                        }
                        Spacer(Modifier.width(14.dp))
                        Text(step.title, fontWeight = if (current) FontWeight.Bold else FontWeight.Medium,
                            color = if (done) colors.onSurface else colors.onSurfaceVariant)
                    }
                    if (step != RequestStatus.DONE) Box(Modifier.padding(start = 12.dp).width(2.dp)
                        .height(20.dp).background(if (done && !current) colors.primary else colors.outlineVariant))
                }
            }
        }
        Text("В учебном режиме статусы меняются при обновлении вручную и каждые 30 секунд, пока приложение открыто.",
            color = colors.onSurfaceVariant, fontSize = 13.sp, lineHeight = 18.sp)
        Spacer(Modifier.height(18.dp))
    }
}
