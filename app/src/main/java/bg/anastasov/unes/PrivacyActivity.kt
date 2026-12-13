package bg.anastasov.unes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bg.anastasov.unes.ui.*

/** Обяснение защо Унес чете данни от Health Connect (изисква се от системата). */
class PrivacyActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            Column(
                Modifier.fillMaxSize().background(U.bg).verticalScroll(rememberScrollState()).statusBarsPadding().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Lantern(U.peach, 56.dp)
                H("Унес и твоите данни", 24.sp)
                T("Унес чете от Health Connect само съня (с фазите) и вариабилността на пулса (HRV). Нищо не записва там.", 16.sp, U.textSoft)
                T("Данните се използват само на телефона: за оценка на нощта, за хипнограмата и за съветите в приложението. Няма сървър, акаунт, реклами или проследяване.", 16.sp, U.textSoft)
                T("Достъпът се спира по всяко време от Health Connect → Приложения → Унес.", 16.sp, U.textSoft)
                T("Разработено от Ивайло Анастасов", 13.sp, U.mute)
                PillButton("Разбрах", Modifier.fillMaxWidth()) { finish() }
            }
        }
    }
}
