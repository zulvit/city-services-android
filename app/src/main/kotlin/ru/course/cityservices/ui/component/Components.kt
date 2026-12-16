package ru.course.cityservices.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.course.cityservices.R
import ru.course.cityservices.domain.RequestStatus
import ru.course.cityservices.state.RequestCardModel
import ru.course.cityservices.ui.theme.Brand

val colors @Composable get() = MaterialTheme.colorScheme
val CardShape = RoundedCornerShape(22.dp)
val FieldShape = RoundedCornerShape(16.dp)

@Composable
fun BrandMark() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(36.dp).background(Brand, RoundedCornerShape(12.dp)), Alignment.Center) {
            Icon(painterResource(R.drawable.ic_status), null, Modifier.size(23.dp), Color.White)
        }
        Text("Городские услуги", fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
    }
}

@Composable
fun ScreenTitle(text: String, onBack: (() -> Unit)? = null, action: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack, modifier = Modifier.background(colors.surface, CircleShape)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Назад")
            }
            Spacer(Modifier.width(14.dp))
        }
        Text(text, Modifier.weight(1f), fontSize = if (onBack == null) 28.sp else 22.sp,
            fontWeight = FontWeight.Bold, lineHeight = 30.sp, letterSpacing = (-0.6).sp)
        action()
    }
}

@Composable
fun ActionButton(label: String, busy: Boolean = false, onClick: () -> Unit) {
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 54.dp), enabled = !busy, shape = FieldShape) {
        if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        else Text(label, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
    }
}

@Composable
fun Filters(items: List<String>, selected: String, inset: androidx.compose.ui.unit.Dp = 20.dp, onChange: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = inset),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for (label in items) {
            val active = label == selected
            Box(Modifier.heightIn(min = 48.dp)
                .selectable(active, role = Role.Tab) { onChange(label) }, Alignment.Center) {
                Text(label, Modifier.background(if (active) colors.primary else colors.surface, CircleShape)
                    .padding(horizontal = 16.dp, vertical = 9.dp), fontSize = 14.sp,
                    fontWeight = FontWeight.Medium, color = if (active) colors.onPrimary else colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun Panel(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, body: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().clip(CardShape).background(colors.surface)
        .then(if (onClick == null) Modifier else Modifier.clickable(onClick = onClick)).padding(18.dp),
        content = body)
}

@Composable
fun EmptyPanel(icon: ImageVector, title: String, hint: String, label: String, action: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 44.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(icon, null, Modifier.size(76.dp).background(colors.primaryContainer, CircleShape).padding(19.dp),
            colors.onPrimaryContainer)
        Text(title, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        Text(hint, color = colors.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        TextButton(onClick = action) { Text(label) }
    }
}

private data class Glyph(val image: ImageVector, val foreground: Color, val surface: Color)

@Composable
fun ServiceIcon(id: Long, small: Boolean = false) {
    val glyph = when (id) {
        1L -> Glyph(Icons.Rounded.AcUnit, Color(0xFF1765C6), Color(0xFFDEEEFF))
        2L -> Glyph(Icons.Rounded.Lightbulb, Color(0xFFB05D08), Color(0xFFFFE9B8))
        3L -> Glyph(Icons.Rounded.AddRoad, Color(0xFF6E4DC2), Color(0xFFEDE5FF))
        4L -> Glyph(Icons.Rounded.Delete, Color(0xFF087761), Color(0xFFD4F5E9))
        5L -> Glyph(Icons.Rounded.WaterDrop, Color(0xFF1263BA), Color(0xFFDCEFFF))
        6L -> Glyph(Icons.Rounded.Deck, Color(0xFFC04B2F), Color(0xFFFFE5D9))
        7L -> Glyph(Icons.Rounded.LocalParking, Color(0xFF3752B8), Color(0xFFE2E9FF))
        8L -> Glyph(Icons.Rounded.Park, Color(0xFF26753E), Color(0xFFDDF4D9))
        9L -> Glyph(Icons.Rounded.CleaningServices, Color(0xFF9353A5), Color(0xFFF9E6FC))
        else -> Glyph(Icons.Rounded.DirectionsBus, Color(0xFFB84261), Color(0xFFFFE3EC))
    }
    Box(Modifier.size(if (small) 42.dp else 50.dp)
        .background(glyph.surface, RoundedCornerShape(if (small) 14.dp else 17.dp)), Alignment.Center) {
        Icon(glyph.image, null, Modifier.size(if (small) 24.dp else 29.dp), glyph.foreground)
    }
}

@Composable
fun StatusBadge(item: RequestCardModel) {
    val (bg, fg) = when {
        !item.confirmed -> Color(0xFFFFE5DB) to Color(0xFF9E3417)
        item.request.status == RequestStatus.DONE -> Color(0xFFD5F5E5) to Color(0xFF066345)
        item.request.status == RequestStatus.IN_PROGRESS -> Color(0xFFFFEDC4) to Color(0xFF864700)
        item.request.status == RequestStatus.ACCEPTED -> Color(0xFFDFEBFF) to Color(0xFF194FB1)
        else -> Color(0xFFE9E6FD) to Color(0xFF5F40A9)
    }
    Text(if (item.confirmed) item.request.status.title else "В очереди",
        Modifier.background(bg, CircleShape).padding(horizontal = 11.dp, vertical = 5.dp),
        color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
        maxLines = 1, overflow = TextOverflow.Ellipsis)
}
