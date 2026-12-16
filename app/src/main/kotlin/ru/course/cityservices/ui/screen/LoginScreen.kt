package ru.course.cityservices.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.course.cityservices.ui.component.*
import ru.course.cityservices.ui.theme.Ink

@Composable
fun LoginScreen(error: String?, busy: Boolean, clear: () -> Unit, login: (String, String, Boolean) -> Unit) {
    var local by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable(local) { mutableStateOf("") }
    var secret by remember(local) { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val submit = { focus.clearFocus(); login(name, secret, local) }
    Column(Modifier.fillMaxSize().background(colors.surface).verticalScroll(rememberScrollState())) {
        Box(Modifier.fillMaxWidth().heightIn(min = 195.dp).aspectRatio(1.86f)) {
            Cityscape(Modifier.fillMaxSize())
            Box(Modifier.padding(22.dp, 16.dp)) {
                CompositionLocalProvider(LocalContentColor provides Ink) { BrandMark() }
            }
        }
        Column(Modifier.padding(horizontal = 24.dp, vertical = 23.dp)) {
            Text("Добро пожаловать", fontWeight = FontWeight.Bold, fontSize = 28.sp,
                lineHeight = 33.sp, letterSpacing = (-0.7).sp)
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth().background(colors.surfaceVariant, FieldShape).padding(4.dp)) {
                listOf("Учётная запись", "Локальный вход").forEachIndexed { index, text ->
                    val selected = local == (index == 1)
                    Box(Modifier.weight(1f)
                        .then(if (selected) Modifier.background(colors.surface, RoundedCornerShape(12.dp)) else Modifier)
                        .selectable(selected, role = Role.Tab) {
                            if (!selected) {
                                local = !local
                                visible = false
                                clear()
                                focus.clearFocus()
                            }
                        }.heightIn(min = 46.dp).padding(3.dp), Alignment.Center) {
                        Text(text, color = if (selected) colors.primary else colors.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold, fontSize = 14.sp, textAlign = TextAlign.Center)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(name, { name = it.take(if (local) 80 else 64); clear() },
                Modifier.fillMaxWidth().testTag("login"), label = { Text(if (local) "Ваше имя" else "Логин") },
                leadingIcon = { Icon(Icons.Rounded.PersonOutline, null) }, singleLine = true,
                shape = FieldShape, enabled = !busy, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next))
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(secret, { secret = it.take(254); clear() }, Modifier.fillMaxWidth().testTag("secret"),
                label = { Text(if (local) "Электронная почта" else "Пароль") }, singleLine = true,
                leadingIcon = { Icon(if (local) Icons.Rounded.AlternateEmail else Icons.Rounded.LockOpen, null) },
                trailingIcon = {
                    if (!local) IconButton(onClick = { visible = !visible }) {
                        Icon(if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            if (visible) "Скрыть пароль" else "Показать пароль")
                    }
                }, shape = FieldShape, enabled = !busy,
                visualTransformation = if (local || visible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = if (local) KeyboardType.Email else KeyboardType.Password,
                    imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }))
            if (error != null) Text(error, Modifier.padding(top = 10.dp), color = colors.error)
            Spacer(Modifier.height(20.dp))
            ActionButton(if (local) "Открыть профиль" else "Войти", busy, submit)
            if (!local) {
                Spacer(Modifier.height(10.dp))
                FilledTonalButton({ login("RUT", "RUT", false) }, Modifier.fillMaxWidth().heightIn(min = 51.dp),
                    shape = FieldShape, enabled = !busy,
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = colors.primaryContainer,
                        contentColor = colors.onPrimaryContainer)) {
                    Icon(Icons.Rounded.School, null, Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Войти в демопрофиль RUT", fontSize = 15.sp)
                }
            }
            Text(if (local) "Почта разделяет профили на устройстве. Подтверждение личности не требуется."
                else "Учебная версия. Обращения остаются на устройстве и не поступают в городские службы.",
                Modifier.fillMaxWidth().padding(top = 18.dp), color = colors.onSurfaceVariant, fontSize = 13.sp,
                lineHeight = 18.sp, textAlign = TextAlign.Center)
        }
    }
}
