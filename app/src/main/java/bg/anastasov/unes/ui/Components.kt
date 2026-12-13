package bg.anastasov.unes.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Натискане с пружина и лека вибрация. */
fun Modifier.press(enabled: Boolean = true, haptic: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.95f else 1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "press")
    val h = LocalHapticFeedback.current
    this
        .scale(s)
        .clickable(src, null, enabled) {
            if (haptic) h.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
}

@Composable
fun T(
    text: String,
    size: TextUnit = 15.sp,
    color: Color = U.text,
    weight: Int = 500,
    family: FontFamily = Body,
    modifier: Modifier = Modifier,
    align: TextAlign = TextAlign.Start,
    lineHeight: TextUnit = TextUnit.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    spacing: TextUnit = TextUnit.Unspecified,
) {
    BasicText(
        text,
        modifier,
        style = TextStyle(
            color = color, fontSize = size, fontWeight = FontWeight(weight), fontFamily = family,
            textAlign = align, lineHeight = if (lineHeight == TextUnit.Unspecified) size * 1.35f else lineHeight,
            letterSpacing = spacing
        ),
        maxLines = maxLines
    )
}

@Composable
fun H(text: String, size: TextUnit = 24.sp, color: Color = U.text, weight: Int = 600, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Start) =
    T(text, size, color, weight, Display, modifier, align, lineHeight = size * 1.12f)

@Composable
fun M(text: String, size: TextUnit = 12.sp, color: Color = U.mute, modifier: Modifier = Modifier) =
    T(text, size, color, 500, Mono, modifier)

@Composable
fun Toggle(on: Boolean, onChange: (Boolean) -> Unit) {
    val x by animateDpAsState(if (on) 23.dp else 3.dp, spring(Spring.DampingRatioMediumBouncy), label = "tg")
    val bg by animateColorAsState(if (on) U.lilac else U.dim, label = "tgc")
    Box(
        Modifier.size(50.dp, 30.dp).clip(RoundedCornerShape(15.dp)).background(bg).press { onChange(!on) }
    ) {
        Box(Modifier.offset(x = x, y = 3.dp).size(24.dp).clip(CircleShape).background(Color.White))
    }
}

@Composable
fun SetRow(title: String, sub: String, on: Boolean, last: Boolean = false, onChange: (Boolean) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                T(title, 15.sp, weight = 600)
                T(sub, 13.sp, U.mute)
            }
            Spacer(Modifier.width(12.dp))
            Toggle(on, onChange)
        }
        if (!last) Box(Modifier.fillMaxWidth().height(1.dp).background(U.line))
    }
}

@Composable
fun Card(
    modifier: Modifier = Modifier,
    color: Color = U.card,
    radius: Dp = 26.dp,
    pad: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    var m = modifier.clip(RoundedCornerShape(radius)).background(color)
    if (onClick != null) m = Modifier.press(onClick = onClick).then(m)
    Column(m.padding(pad), content = content)
}

@Composable
fun PillButton(
    text: String,
    modifier: Modifier = Modifier,
    bg: Color = U.peach,
    fg: Color = U.ink,
    icon: String? = null,
    height: Dp = 54.dp,
    outline: Boolean = false,
    onClick: () -> Unit
) {
    val base = Modifier.press(onClick = onClick).then(modifier).height(height).clip(RoundedCornerShape(height / 2))
    val m = if (outline) base.border(1.5.dp, U.dim, RoundedCornerShape(height / 2)) else base.background(bg)
    Row(m.padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        if (icon != null) { Ico(icon, if (outline) U.text else fg, 20.dp, 2.3f); Spacer(Modifier.width(10.dp)) }
        T(text, 16.sp, if (outline) U.text else fg, 700)
    }
}

@Composable
fun Chip(text: String, color: Color = U.ink, border: Color = U.ink.copy(alpha = 0.45f)) {
    Box(Modifier.border(1.5.dp, border, RoundedCornerShape(16.dp)).padding(horizontal = 12.dp, vertical = 4.dp)) {
        T(text, 13.sp, color)
    }
}

@Composable
fun Tag(text: String, bg: Color, fg: Color) {
    Box(Modifier.clip(RoundedCornerShape(16.dp)).background(bg).padding(horizontal = 12.dp, vertical = 5.dp)) { T(text, 13.sp, fg) }
}

@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(U.card2).padding(4.dp)) {
        options.forEachIndexed { i, o ->
            val bg by animateColorAsState(if (i == selected) U.lilac else Color.Transparent, label = "seg")
            Box(
                Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(14.dp)).background(bg).press { onSelect(i) },
                contentAlignment = Alignment.Center
            ) { T(o, 14.sp, if (i == selected) U.bg else U.mute, if (i == selected) 700 else 600) }
        }
    }
}

@Composable
fun RoundIconButton(icon: String, bg: Color = U.card2, fg: Color = U.mute, size: Dp = 40.dp, desc: String = "", onClick: () -> Unit) {
    Box(Modifier.press(onClick = onClick).size(size).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        Ico(icon, fg, size * 0.5f, 2.2f)
    }
}

enum class Tab(val title: String, val icon: String) { TODAY("Днес", Ic.HOME), SLEEP("Сън", Ic.MOON), GUIDE("Наръчник", Ic.BOOK), ME("Аз", Ic.USER) }

/** Плаващата долна лента с фенера в средата. */
@Composable
fun TabBar(active: Tab, bg: Color, onTab: (Tab) -> Unit, onLantern: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 20.dp).height(98.dp), contentAlignment = Alignment.BottomCenter) {
        Row(
            Modifier.fillMaxWidth().height(68.dp).shadow(24.dp, RoundedCornerShape(34.dp), ambientColor = Color.Black, spotColor = Color.Black)
                .clip(RoundedCornerShape(34.dp)).background(bg).padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceAround
        ) {
            TabBtn(Tab.TODAY, active, onTab); TabBtn(Tab.SLEEP, active, onTab)
            Spacer(Modifier.width(62.dp))
            TabBtn(Tab.GUIDE, active, onTab); TabBtn(Tab.ME, active, onTab)
        }
        Box(
            Modifier.padding(bottom = 36.dp).size(76.dp).clip(CircleShape).background(U.peach.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier.press(onClick = onLantern).size(62.dp).shadow(14.dp, CircleShape, spotColor = U.peach).clip(CircleShape).background(U.peach),
                contentAlignment = Alignment.Center
            ) { Lantern(U.ink, 36.dp) }
        }
    }
}

@Composable
private fun TabBtn(t: Tab, active: Tab, onTab: (Tab) -> Unit) {
    val on = t == active
    val bg by animateColorAsState(if (on) U.lilac.copy(alpha = 0.16f) else Color.Transparent, label = "tab")
    Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(bg).press { onTab(t) }, contentAlignment = Alignment.Center) {
        Ico(t.icon, if (on) U.lilac else U.faint, 22.dp)
    }
}

/** Картата с изрез горе вляво (за баджа „Следва“). Мерките са от дизайна при ширина 334. */
class NotchShape(private val radius: Float = 34f) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val d = density.density
        val r = radius * d
        val w = size.width; val h = size.height
        fun p(v: Float) = v * d
        val path = Path().apply {
            moveTo(p(130f), 0f)
            lineTo(w - r, 0f)
            arcTo(androidx.compose.ui.geometry.Rect(w - 2 * r, 0f, w, 2 * r), -90f, 90f, false)
            lineTo(w, h - r)
            arcTo(androidx.compose.ui.geometry.Rect(w - 2 * r, h - 2 * r, w, h), 0f, 90f, false)
            lineTo(r, h)
            arcTo(androidx.compose.ui.geometry.Rect(0f, h - 2 * r, 2 * r, h), 90f, 90f, false)
            lineTo(0f, p(74f))
            arcTo(androidx.compose.ui.geometry.Rect(0f, p(52f), p(44f), p(96f)), 180f, 90f, false)
            lineTo(p(96f), p(52f))
            arcTo(androidx.compose.ui.geometry.Rect(p(70f), 0f, p(122f), p(52f)), 90f, -90f, false)
            lineTo(p(122f), p(8f))
            arcTo(androidx.compose.ui.geometry.Rect(p(122f), 0f, p(138f), p(16f)), 180f, 90f, false)
            close()
        }
        return Outline.Generic(path)
    }
}

@Composable
fun NotchCard(
    brush: Brush,
    badge: String,
    badgeIcon: String,
    height: Dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier.fillMaxWidth().height(height)) {
        Box(Modifier.matchParentSize().clip(NotchShape()).background(brush))
        Row(
            Modifier.height(42.dp).clip(RoundedCornerShape(21.dp)).background(U.peach).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Ico(badgeIcon, U.ink, 16.dp, 2.2f); Spacer(Modifier.width(6.dp)); T(badge, 14.sp, U.ink, 700)
        }
        content()
    }
}

@Composable
fun Dots(count: Int, active: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(count) { i ->
            val w by animateDpAsState(if (i == active) 26.dp else 8.dp, spring(Spring.DampingRatioMediumBouncy), label = "dot")
            Box(Modifier.size(w, 8.dp).clip(RoundedCornerShape(4.dp)).background(if (i == active) U.peach else U.track))
        }
    }
}

/** Долен лист върху затъмнен фон. */
@Composable
fun Sheet(onClose: () -> Unit, bg: Color = U.bg, content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0x99000000)).pointerTap(onClose), contentAlignment = Alignment.BottomCenter) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)).background(bg)
                .pointerTap {}.navigationBarsPadding().padding(start = 22.dp, end = 22.dp, top = 12.dp, bottom = 22.dp)
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).size(40.dp, 5.dp).clip(RoundedCornerShape(3.dp)).background(U.dim))
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}

fun Modifier.pointerTap(onTap: () -> Unit): Modifier = composed {
    val cb by rememberUpdatedState(onTap)
    pointerInput(Unit) { detectTapGestures { cb() } }
}
