package bg.anastasov.unes.ui

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import bg.anastasov.unes.R

/** Палитра „Слива и праскова“. */
object U {
    val bg = Color(0xFF1B1638)
    val card = Color(0xFF2B2452)
    val card2 = Color(0xFF221D45)
    val line = Color(0xFF332C5E)
    val track = Color(0xFF4A4480)
    val dim = Color(0xFF3B3570)
    val lilac = Color(0xFFB3A4FF)
    val lilacLight = Color(0xFFD6CCFF)
    val peach = Color(0xFFFF9F7C)
    val peachSoft = Color(0xFFFFBFA6)
    val peachLight = Color(0xFFFFC49E)
    val coral = Color(0xFFF2847A)
    val pink = Color(0xFFF27EA5)
    val moon = Color(0xFFFFE7C7)
    val text = Color(0xFFF2ECFF)
    val textSoft = Color(0xFFD8D1F5)
    val mute = Color(0xFFA69FD0)
    val faint = Color(0xFF8C84B8)
    val ink = Color(0xFF2A1626)
    val inkSoft = Color(0xFF4A2C3A)
    val night = Color(0xFF120F26)
    val tabBar = Color(0xEB0E0B20)
    val cream = Color(0xFFFFF3EA)
    // светлата сутрешна страница
    val paper = Color(0xFFFBF4EE)
    val plum = Color(0xFF2B1F4A)
    val plumSoft = Color(0xFF5A4A70)
    val rose = Color(0xFF8A5A6E)
    val violet = Color(0xFF6B4FD8)
    val sand = Color(0xFFE8DCD3)

    val peachCard = Brush.linearGradient(listOf(peachLight, peach, coral))
    val lilacCard = Brush.linearGradient(listOf(lilacLight, lilac, lilac))
    val orb = Brush.radialGradient(listOf(Color(0xFFFFD2B8), peach, Color(0xFFF27E8C)))
}

/** Четирите облика на приложението. */
enum class Look(val title: String, val about: String) {
    A("Циферблат", "24-часов циферблат с целия ден"),
    B("Небосвод", "Небе, което следва вечерта"),
    C("Карти", "Една голяма карта за следващата стъпка"),
    D("Комбинация", "Циферблат, карта и небе заедно");

    companion object {
        fun of(id: String) = entries.firstOrNull { it.name == id } ?: A
    }
}

@OptIn(ExperimentalTextApi::class)
private fun vf(res: Int, w: Int) = Font(res, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))

val Display = FontFamily(vf(R.font.unbounded, 400), vf(R.font.unbounded, 500), vf(R.font.unbounded, 600), vf(R.font.unbounded, 700))
val Body = FontFamily(vf(R.font.onest, 400), vf(R.font.onest, 500), vf(R.font.onest, 600), vf(R.font.onest, 700))
val Mono = FontFamily(vf(R.font.jbmono, 400), vf(R.font.jbmono, 500))
