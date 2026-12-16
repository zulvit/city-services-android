package ru.course.cityservices.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.course.cityservices.state.CityState
import ru.course.cityservices.state.Tab
import ru.course.cityservices.state.matching
import ru.course.cityservices.ui.component.*
import ru.course.cityservices.ui.theme.Brand
import ru.course.cityservices.ui.theme.Ink

@Composable
fun ServicesScreen(state: CityState, navigate: (Tab) -> Unit, open: (Long) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("Все") }
    val focus = LocalFocusManager.current
    val categories = remember(state.services) { listOf("Все") + state.services.map { it.category }.distinct() }
    val visible = remember(state.services, query, category) {
        state.services.matching(query, category.takeUnless { it == "Все" })
    }
    val name = state.profile?.displayName.orEmpty().substringBefore(' ')
    LazyVerticalGrid(
        columns = GridCells.Adaptive(131.dp), modifier = Modifier.fillMaxSize().testTag("catalog"),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 26.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { BrandMark() }
                IconButton({ navigate(Tab.NOTICES) }, Modifier.background(colors.surface, CircleShape)) {
                    BadgedBox(badge = { if (state.unread > 0) Badge { Text(state.unread.toString()) } }) {
                        Icon(Icons.Rounded.NotificationsNone, "Уведомления")
                    }
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Box(Modifier.fillMaxWidth().clip(CardShape)) {
                Cityscape(Modifier.matchParentSize(), compact = true)
                Column(Modifier.fillMaxWidth().heightIn(min = 150.dp).padding(horizontal = 20.dp, vertical = 17.dp),
                    verticalArrangement = Arrangement.Center) {
                    Text("Здравствуйте,", color = Ink, fontSize = 20.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium)
                    Text("$name!", Modifier.fillMaxWidth(0.55f), color = Ink, fontSize = 26.sp,
                        lineHeight = 32.sp, letterSpacing = (-0.65).sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(9.dp))
                    Row(Modifier.clip(CircleShape).background(Color.White)
                        .clickable { navigate(Tab.HISTORY) }.heightIn(min = 43.dp).padding(horizontal = 13.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(if (state.active > 0) "Активные · ${state.active}" else "Мои заявки",
                            color = Brand, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, Modifier.size(17.dp), Brand)
                    }
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(Modifier.fillMaxWidth()) {
                Text("Каталог услуг", Modifier.padding(top = 8.dp, bottom = 14.dp), fontSize = 25.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
                BasicTextField(query, { query = it.take(100) },
                    Modifier.fillMaxWidth().testTag("search").semantics { contentDescription = "Поиск услуг" },
                    singleLine = true, textStyle = TextStyle(color = colors.onSurface, fontSize = 16.sp),
                    cursorBrush = SolidColor(colors.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() })
                ) { field ->
                    Row(Modifier.fillMaxWidth().background(colors.surface, FieldShape).heightIn(min = 52.dp)
                        .padding(start = 16.dp, end = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Search, null, tint = colors.onSurfaceVariant)
                        Spacer(Modifier.width(10.dp))
                        Box(Modifier.weight(1f)) {
                            if (query.isEmpty()) Text("Найти услугу", color = colors.onSurfaceVariant)
                            field()
                        }
                        if (query.isNotEmpty()) IconButton({ query = "" }) {
                            Icon(Icons.Rounded.Close, "Очистить поиск")
                        }
                    }
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Filters(categories, category, 0.dp) { category = it; focus.clearFocus() }
        }
        if (visible.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
            EmptyPanel(Icons.Rounded.SearchOff, "Ничего не найдено", "Попробуйте другое название или категорию.",
                "Сбросить фильтры") { query = ""; category = "Все"; focus.clearFocus() }
        }
        items(visible, key = { it.id }) { service ->
            Panel(Modifier.heightIn(min = 145.dp)
                .testTag("service-${service.id}"), { open(service.id) }) {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    ServiceIcon(service.id)
                    Icon(Icons.Rounded.NorthEast, null, Modifier.size(19.dp), tint = colors.outline)
                }
                Spacer(Modifier.height(13.dp))
                Text(service.title, fontSize = 16.sp, lineHeight = 20.sp, letterSpacing = (-0.3).sp,
                    fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(service.category, color = colors.onSurfaceVariant, fontSize = 13.sp, lineHeight = 16.sp)
            }
        }
    }
}
