package ru.course.cityservices.ui.screen

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import ru.course.cityservices.domain.Notice
import ru.course.cityservices.state.CityState
import ru.course.cityservices.ui.component.*
import ru.course.cityservices.util.TimeFormat
import kotlin.time.Instant

@OptIn(kotlin.time.ExperimentalTime::class)
@Composable
fun NoticesScreen(state: CityState, readAll: () -> Unit, open: (Notice) -> Unit, history: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 0.dp, 20.dp, 25.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            ScreenTitle("Уведомления") {
                if (state.unread > 0) IconButton(readAll, Modifier.background(colors.surface, CircleShape)) {
                    Icon(Icons.Rounded.DoneAll, "Прочитать все", tint = colors.primary)
                }
            }
        }
        if (state.notices.isEmpty()) item {
            EmptyPanel(Icons.Rounded.NotificationsNone, "Пока нет событий",
                "Здесь появятся сообщения о создании заявок и смене статусов.", "Мои заявки", history)
        }
        items(state.notices, key = { it.id }) { notice ->
            Panel(Modifier.testTag("notice"), onClick = { open(notice) }) {
                Row {
                    ServiceIcon(notice.serviceId, small = true)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(state.service(notice.serviceId)?.title ?: "Заявка", fontSize = 17.sp,
                            fontWeight = if (notice.isRead) FontWeight.Medium else FontWeight.Bold)
                        Text(notice.text, fontSize = 15.sp, lineHeight = 21.sp, color = colors.onSurfaceVariant)
                        Text(TimeFormat.relative(Instant.fromEpochMilliseconds(notice.createdAt)),
                            fontSize = 13.sp, color = colors.onSurfaceVariant)
                    }
                    if (!notice.isRead) Box(Modifier.padding(top = 5.dp).size(9.dp).background(colors.primary, CircleShape))
                }
            }
        }
    }
}

private fun Context.canNotify() = getSystemService(NotificationManager::class.java).areNotificationsEnabled()

@Composable
private fun NotificationSettings() {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(context.canNotify()) }
    var requested by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
        requested = true
    }
    LifecycleResumeEffect(context) {
        granted = context.canNotify()
        onPauseOrDispose { }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Системные уведомления", fontWeight = FontWeight.SemiBold)
            Text(if (granted) "Включены" else "Только внутри приложения", fontSize = 14.sp, color = colors.onSurfaceVariant)
        }
        Switch(granted, {
            if (!granted && !requested && Build.VERSION.SDK_INT >= 33) {
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
            }
        })
    }
}

@Composable
fun ProfileScreen(state: CityState, toggle: (Boolean) -> Unit, importFile: (String) -> Unit, logout: () -> Unit) {
    val user = state.profile ?: return
    var confirm by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        it?.let { importFile(it.toString()) }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ScreenTitle("Профиль")
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(60.dp).background(colors.primaryContainer, CircleShape), Alignment.Center) {
                    Text(user.displayName.take(1).uppercase(), fontWeight = FontWeight.Bold,
                        fontSize = 25.sp, color = colors.onPrimaryContainer)
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(user.displayName, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text(if (user.isDemo) "Демопрофиль RUT" else user.username, color = colors.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(if (user.isDemo) "Учебная учётная запись с примерами заявок." else
                "Локальный профиль. История привязана к почте на этом устройстве.",
                color = colors.onSurfaceVariant, fontSize = 14.sp, lineHeight = 20.sp)
        }
        Panel {
            NotificationSettings()
            HorizontalDivider(Modifier.padding(vertical = 14.dp), color = colors.outlineVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Режим без связи", fontWeight = FontWeight.SemiBold)
                    Text("Приостановить отправку и обновление статусов", fontSize = 14.sp,
                        lineHeight = 20.sp, color = colors.onSurfaceVariant)
                }
                Switch(state.offline, toggle, enabled = !state.busy, modifier = Modifier.padding(start = 12.dp).testTag("offline"))
            }
            if (!user.isDemo) {
                HorizontalDivider(Modifier.padding(top = 14.dp), color = colors.outlineVariant)
                TextButton({ picker.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                    enabled = !state.busy) {
                    Icon(Icons.Rounded.FileOpen, null, Modifier.size(19.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Импорт заявок из JSON")
                }
                Text("Принимаются только записи с почтой текущего профиля.", fontSize = 13.sp,
                    lineHeight = 18.sp, color = colors.onSurfaceVariant)
            }
        }
        OutlinedButton({ confirm = true }, Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = FieldShape,
            enabled = !state.busy) {
            Icon(Icons.AutoMirrored.Rounded.Logout, null, Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Выйти из профиля", fontSize = 16.sp)
        }
        Text("Городские услуги 2.0 · Учебная версия\nСервер работает на устройстве. Заявки не передаются городским службам.",
            color = colors.onSurfaceVariant, fontSize = 13.sp, lineHeight = 19.sp)
        Spacer(Modifier.height(20.dp))
    }
    if (confirm) AlertDialog(onDismissRequest = { confirm = false }, title = { Text("Выйти из профиля?") },
        text = { Text("Заявки и уведомления сохранятся на устройстве. Они будут доступны при следующем входе.") },
        confirmButton = { TextButton({ confirm = false; logout() }) { Text("Выйти") } },
        dismissButton = { TextButton({ confirm = false }) { Text("Отмена") } })
}
