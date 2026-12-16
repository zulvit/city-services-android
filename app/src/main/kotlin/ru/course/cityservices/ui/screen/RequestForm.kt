package ru.course.cityservices.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.course.cityservices.domain.CityService
import ru.course.cityservices.domain.RequestValidator
import ru.course.cityservices.state.Draft
import ru.course.cityservices.ui.component.*

@Composable
fun RequestForm(
    service: CityService, draft: Draft, busy: Boolean, offline: Boolean,
    edit: (Draft) -> Unit, submit: () -> Unit, back: () -> Unit,
) {
    val focus = LocalFocusManager.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ScreenTitle("Новая заявка", back)
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ServiceIcon(service.id)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(service.category, fontSize = 13.sp, color = colors.onSurfaceVariant)
                    Text(service.title, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(service.description, color = colors.onSurfaceVariant, fontSize = 15.sp, lineHeight = 22.sp)
        }
        val addressError = draft.addressError
        val commentError = draft.commentError
        OutlinedTextField(draft.address, { edit(draft.copy(address = it.take(RequestValidator.MAX_ADDRESS_LENGTH))) },
            Modifier.fillMaxWidth().testTag("address"), label = { Text("Адрес") },
            placeholder = { Text("Улица, дом, подъезд") }, enabled = !busy, singleLine = true,
            leadingIcon = { Icon(Icons.Rounded.Place, null) }, shape = FieldShape,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
            isError = addressError != null, supportingText = addressError?.let { { Text(it) } })
        OutlinedTextField(draft.comment, { edit(draft.copy(comment = it.take(RequestValidator.MAX_COMMENT_LENGTH))) },
            Modifier.fillMaxWidth().testTag("comment"), label = { Text("Комментарий") },
            placeholder = { Text("Опишите ситуацию подробнее") }, enabled = !busy,
            shape = FieldShape, minLines = 5, maxLines = 9, isError = commentError != null,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            supportingText = {
                Row {
                    Text(commentError ?: "Минимум 10 символов", Modifier.weight(1f))
                    Text("${draft.comment.length} / 1000")
                }
            })
        if (offline) Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.CloudOff, null, tint = colors.primary)
            Spacer(Modifier.width(10.dp))
            Text("Без связи заявка останется в очереди до синхронизации.", fontSize = 14.sp)
        }
        ActionButton(if (offline) "Сохранить в очередь" else "Отправить заявку", busy) {
            focus.clearFocus()
            submit()
        }
        Text("Учебный режим. Данные не передаются городским службам.", color = colors.onSurfaceVariant,
            fontSize = 13.sp, lineHeight = 18.sp)
        Spacer(Modifier.height(16.dp))
    }
}
