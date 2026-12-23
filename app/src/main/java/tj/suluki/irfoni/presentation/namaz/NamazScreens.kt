package tj.suluki.irfoni.presentation.namaz

import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.width
import java.time.temporal.ChronoField
import tj.suluki.irfoni.presentation.extra.hijriToday
import tj.suluki.irfoni.data.content.ContentRegistry
import tj.suluki.irfoni.presentation.components.sulukChipColors
import tj.suluki.irfoni.util.PrayerAlarms
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.FilterChip
import androidx.compose.material.icons.filled.NotificationsActive
import android.os.Build
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Button
import tj.suluki.irfoni.data.content.NamazStepRefs
import tj.suluki.irfoni.presentation.components.ListenBar
import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import kotlinx.coroutines.delay
import tj.suluki.irfoni.data.content.NamazArticles
import tj.suluki.irfoni.data.content.NamazSteps
import tj.suluki.irfoni.data.content.NamazTypes
import tj.suluki.irfoni.domain.model.NamazKind
import tj.suluki.irfoni.presentation.components.ArabicText
import tj.suluki.irfoni.presentation.components.ChoiceChips
import tj.suluki.irfoni.presentation.components.EmptyState
import tj.suluki.irfoni.presentation.components.GoldCard
import tj.suluki.irfoni.presentation.components.NavRow
import tj.suluki.irfoni.presentation.components.SectionTitle
import tj.suluki.irfoni.presentation.components.SulukTopBar
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.navigation.Routes
import tj.suluki.irfoni.presentation.theme.SulukColors
import tj.suluki.irfoni.util.Cities
import tj.suluki.irfoni.util.DayTimes
import tj.suluki.irfoni.util.PrayerTimes
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
fun NamazScreen(nav: NavHostController) {
    val c = LocalAppContainer.current
    val settings by c.settings.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        SulukTopBar("Намоз", onBack = { nav.popBackStack() })
        ChoiceChips(listOf(0, 1, 2), tab, { listOf("Ҳамаи намозҳо", "Тартиби намоз", "Аҳком")[it] }, { tab = it })
        when (tab) {
            0 -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    NavRow("Вақтҳои намоз ва қибла", "Ҳисоби вақт барои шаҳри шумо ва самти Каъба", Icons.Filled.AccessTime, { nav.navigate(Routes.PRAYER_TIMES) })
                }
                item {
                    NavRow("Зикрҳои баъди намоз", "Истиғфор, Оят-ул-курсӣ, 33×3, таҳлил — худкор", Icons.Filled.Autorenew, { nav.navigate(Routes.zikrFlow("after_prayer")) })
                }
                NamazKind.entries.forEach { kind ->
                    val list = NamazTypes.filter { it.kind == kind }
                    if (list.isNotEmpty()) {
                        item { SectionTitle(kind.title) }
                        items(list, key = { it.id }) { n ->
                            NavRow(n.title, n.rakats, null, { nav.navigate(Routes.namaz(n.id)) })
                        }
                    }
                }
            }
            1 -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Text(
                        "Тартиби намози дуракъатӣ (мазҳаби ҳанафӣ). Дар намозҳои се ва чорракъатӣ баъд аз ракъати дуввум қаъдаи аввал (танҳо Аттаҳиёт) карда, бархеста идома медиҳед.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SulukColors.Muted,
                    )
                }
                items(NamazSteps, key = { it.title }) { s ->
                    GoldCard {
                        Text(s.title, style = MaterialTheme.typography.titleMedium, color = SulukColors.GoldLight)
                        Spacer(Modifier.height(6.dp))
                        ArabicText(s.arabic, scale = settings.arabicScale, size = 22f)
                        Spacer(Modifier.height(6.dp))
                        ListenBar(s.arabic, "ns_${s.title}", NamazStepRefs.entries.firstOrNull { s.title.startsWith(it.key) }?.value ?: "")
                        Spacer(Modifier.height(6.dp))
                        Text(s.reading, style = MaterialTheme.typography.bodyLarge, color = SulukColors.GoldLight)
                        Spacer(Modifier.height(4.dp))
                        Text(s.meaning, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory)
                        if (s.note.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(s.note, style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted)
                        }
                    }
                }
            }
            else -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(NamazArticles, key = { it.id }) { a ->
                    NavRow(a.title, a.summary, null, { nav.navigate(Routes.article(a.id)) })
                }
            }
        }
    }
}

@Composable
fun NamazDetailScreen(nav: NavHostController, id: String) {
    val n = NamazTypes.firstOrNull { it.id == id }
    Column(Modifier.fillMaxSize()) {
        SulukTopBar(n?.title ?: "Намоз", onBack = { nav.popBackStack() })
        if (n == null) {
            EmptyState("Ёфт нашуд")
            return@Column
        }
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            GoldCard(highlight = true) {
                Text(n.kind.title.uppercase(), style = MaterialTheme.typography.labelMedium, color = SulukColors.Gold)
                Text(n.rakats, style = MaterialTheme.typography.titleLarge, color = SulukColors.Ivory, fontWeight = FontWeight.Bold)
            }
            Section("Вақт", n.time)
            Section("Кай ва барои чӣ", n.situation)
            if (n.surahs.isNotBlank()) Section("Сураҳо", n.surahs)
            Section("Ният", n.niyyah)
            if (n.method.isNotBlank()) Section("Тартиб ва нуктаҳо", n.method)
            val riteId = when (n.id) {
                "jumua" -> "khutba_juma"
                "eid" -> "khutba_eid"
                "janaza" -> "janaza"
                else -> null
            }
            if (riteId != null) {
                Button(
                    onClick = { nav.navigate(Routes.rite(riteId)) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = SulukColors.Gold, contentColor = SulukColors.EmeraldNight),
                ) {
                    Text(
                        when (riteId) {
                            "khutba_juma" -> "Хутбаи ҷумъа: матн, хониш, маъно ва овоз"
                            "khutba_eid" -> "Хутбаи ид: матн, хониш, маъно ва овоз"
                            else -> "Ҷаноза ва дафн: аз аввал то охир"
                        },
                    )
                }
            }
            OutlinedButton(onClick = { nav.navigate(Routes.NAMAZ) }, modifier = Modifier.fillMaxWidth()) {
                Text("Тартиби намоз қадам ба қадам", color = SulukColors.GoldLight)
            }
        }
    }
}

@Composable
private fun Section(title: String, body: String) {
    GoldCard {
        Text(title, style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
        Spacer(Modifier.height(4.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory)
    }
}

/** Location chosen in settings: a preset city or the last GPS fix. */
data class Place(val name: String, val lat: Double, val lng: Double, val zone: ZoneId)

@Composable
fun rememberPlace(): Place {
    val c = LocalAppContainer.current
    val extra by c.extra.state.collectAsStateWithLifecycle()
    return remember(extra.cityIndex, extra.useGps, extra.gpsLat, extra.gpsLng) {
        if (extra.useGps && !extra.gpsLat.isNaN() && !extra.gpsLng.isNaN()) {
            Place("Ҷойгиршавии шумо", extra.gpsLat, extra.gpsLng, ZoneId.systemDefault())
        } else {
            val city = Cities.getOrElse(extra.cityIndex) { Cities.first() }
            Place(city.name, city.lat, city.lng, ZoneId.of(city.zone))
        }
    }
}

fun nextPrayer(times: DayTimes, now: LocalTime): Pair<String, LocalTime> {
    val order = listOf("Бомдод" to times.fajr, "Пешин" to times.dhuhr, "Аср" to times.asr, "Шом" to times.maghrib, "Хуфтан" to times.isha)
    return order.firstOrNull { it.second.isAfter(now) } ?: order.first()
}

private val HM = DateTimeFormatter.ofPattern("HH:mm")

@SuppressLint("MissingPermission")
@Composable
fun PrayerTimesScreen(nav: NavHostController) {
    val c = LocalAppContainer.current
    val context = LocalContext.current
    val extra by c.extra.state.collectAsStateWithLifecycle()
    val place = rememberPlace()
    var now by remember { mutableStateOf(LocalTime.now(place.zone)) }
    LaunchedEffect(place) {
        while (true) {
            now = LocalTime.now(place.zone)
            delay(20_000)
        }
    }
    val today = LocalDate.now(place.zone)
    val times = remember(place, today) { PrayerTimes.calculate(today, place.lat, place.lng, place.zone) }
    val week = remember(place, today) { (1..6).map { today.plusDays(it.toLong()) to PrayerTimes.calculate(today.plusDays(it.toLong()), place.lat, place.lng, place.zone) } }
    var showCities by remember { mutableStateOf(false) }
    var gpsMessage by remember { mutableStateOf<String?>(null) }

    fun readGps() {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val loc = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
            .mapNotNull { p -> runCatching { lm.getLastKnownLocation(p) }.getOrNull() }
            .maxByOrNull { it.time }
        if (loc != null) {
            c.extra.update { it.copy(useGps = true, gpsLat = loc.latitude, gpsLng = loc.longitude) }
            gpsMessage = null
        } else {
            gpsMessage = "Ҷойгиршавӣ ҳоло маълум нест. GPS-ро фаъол карда, дар ҳаво як дақиқа истед ва боз кӯшиш кунед, ё шаҳрро интихоб кунед."
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if (granted.values.any { it }) readGps() else gpsMessage = "Иҷозати ҷойгиршавӣ дода нашуд — шаҳрро аз рӯйхат интихоб кунед."
    }

    Column(Modifier.fillMaxSize()) {
        SulukTopBar("Вақти намоз ва қибла", onBack = { nav.popBackStack() })
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val (nextName, nextTime) = nextPrayer(times, now)
            val minutes = ((nextTime.toSecondOfDay() - now.toSecondOfDay() + 86400) % 86400) / 60
            GoldCard(highlight = true) {
                Text(place.name, style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
                Text("Навбатӣ: $nextName — ${nextTime.format(HM)}", style = MaterialTheme.typography.titleLarge, color = SulukColors.Ivory, fontWeight = FontWeight.Bold)
                Text("баъд аз ${minutes / 60} соату ${minutes % 60} дақиқа", style = MaterialTheme.typography.bodyMedium, color = SulukColors.GoldLight)
                Spacer(Modifier.height(10.dp))
                times.list().forEach { (name, t) ->
                    val active = name == nextName
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) SulukColors.Gold.copy(alpha = 0.16f) else Color.Transparent)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    ) {
                        Text(name, color = if (active) SulukColors.GoldLight else SulukColors.Ivory, modifier = Modifier.weight(1f))
                        Text(t.format(HM), color = if (active) SulukColors.GoldLight else SulukColors.Ivory, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showCities = true }) { Text("Шаҳр", color = SulukColors.GoldLight) }
                    OutlinedButton(onClick = {
                        val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                        if (ok) readGps() else permission.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
                    }) {
                        Icon(Icons.Filled.MyLocation, contentDescription = null, tint = SulukColors.GoldLight, modifier = Modifier.size(18.dp))
                        Text(" GPS", color = SulukColors.GoldLight)
                    }
                }
                gpsMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = SulukColors.Ruby) }
            }

            val hijri = remember(today, extra.hijriOffset) { hijriToday(extra.hijriOffset) }
            if (hijri.get(ChronoField.MONTH_OF_YEAR) == 9) RamadanCard(times)

            ReminderCard()

            QiblaCard(place)

            SectionTitle("Ҳафтаи оянда")
            GoldCard(padding = 10.dp) {
                Row(Modifier.fillMaxWidth()) {
                    listOf("Сана", "Бом.", "Пеш.", "Аср", "Шом", "Хуф.").forEach {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = SulukColors.Gold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    }
                }
                week.forEach { (d, t) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        Text("${d.dayOfMonth}.${d.monthValue}", style = MaterialTheme.typography.labelMedium, color = SulukColors.Muted, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                        listOf(t.fajr, t.dhuhr, t.asr, t.maghrib, t.isha).forEach {
                            Text(it.format(HM), style = MaterialTheme.typography.labelMedium, color = SulukColors.Ivory, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                        }
                    }
                }
            }
            Text(
                "Ҳисоб: бомдод 18°, хуфтан 17° (Ҷамъияти ҷаҳонии исломӣ), аср ба мазҳаби ҳанафӣ. Вақтҳоро бо масҷиди маҳал ва тақвими расмӣ муқоиса кунед; фарқи 2–5 дақиқа мумкин аст.",
                style = MaterialTheme.typography.bodySmall,
                color = SulukColors.Muted,
            )
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showCities) {
        AlertDialog(
            onDismissRequest = { showCities = false },
            title = { Text("Интихоби шаҳр", color = SulukColors.GoldLight) },
            text = {
                LazyColumn(Modifier.height(420.dp)) {
                    items(Cities.size) { i ->
                        val sel = !extra.useGps && extra.cityIndex == i
                        Text(
                            (if (sel) "● " else "○ ") + Cities[i].name,
                            color = if (sel) SulukColors.GoldLight else SulukColors.Ivory,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    c.extra.update { it.copy(cityIndex = i, useGps = false) }
                                    showCities = false
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showCities = false }) { Text("Пӯшидан", color = SulukColors.Gold) } },
            containerColor = SulukColors.Emerald,
        )
    }
}

@Composable
private fun QiblaCard(place: Place) {
    val context = LocalContext.current
    val qibla = remember(place) { PrayerTimes.qibla(place.lat, place.lng) }
    val distance = remember(place) { PrayerTimes.distanceKm(place.lat, place.lng) }
    var azimuth by remember { mutableFloatStateOf(Float.NaN) }
    val declination = remember(place) {
        GeomagneticField(place.lat.toFloat(), place.lng.toFloat(), 800f, System.currentTimeMillis()).declination
    }
    DisposableEffect(Unit) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val rot = FloatArray(9)
        val orient = FloatArray(3)
        var smooth = Float.NaN
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(rot, e.values)
                SensorManager.getOrientation(rot, orient)
                val deg = ((Math.toDegrees(orient[0].toDouble()).toFloat() + declination) + 360f) % 360f
                smooth = if (smooth.isNaN()) deg else {
                    var d = deg - smooth
                    if (d > 180) d -= 360
                    if (d < -180) d += 360
                    (smooth + d * 0.15f + 360f) % 360f
                }
                azimuth = smooth
            }

            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        if (sensor != null) sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm.unregisterListener(listener) }
    }
    GoldCard {
        Text("Самти қибла", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
        Text(
            "${qibla.roundToInt()}° аз шимол · то Каъба ${distance.roundToInt()} км",
            style = MaterialTheme.typography.bodyMedium,
            color = SulukColors.Ivory,
        )
        Box(Modifier.fillMaxWidth().height(240.dp), contentAlignment = Alignment.Center) {
            val az = azimuth
            Canvas(Modifier.size(220.dp)) {
                val r = size.minDimension / 2
                val center = Offset(size.width / 2, size.height / 2)
                drawCircle(SulukColors.Gold.copy(alpha = 0.5f), r, center, style = Stroke(2.dp.toPx()))
                drawCircle(SulukColors.Emerald, r - 4.dp.toPx(), center)
                val dialRotation = if (az.isNaN()) 0f else -az
                rotate(dialRotation, center) {
                    for (i in 0 until 72) {
                        val long = i % 18 == 0
                        val a = Math.toRadians(i * 5.0)
                        val len = if (long) 16.dp.toPx() else 7.dp.toPx()
                        val s = Offset(center.x + (r - 6.dp.toPx()) * kotlin.math.sin(a).toFloat(), center.y - (r - 6.dp.toPx()) * kotlin.math.cos(a).toFloat())
                        val e2 = Offset(center.x + (r - 6.dp.toPx() - len) * kotlin.math.sin(a).toFloat(), center.y - (r - 6.dp.toPx() - len) * kotlin.math.cos(a).toFloat())
                        drawLine(if (long) SulukColors.GoldLight else SulukColors.GoldDim, s, e2, strokeWidth = if (long) 3f else 1.5f)
                    }
                    // north marker
                    drawCircle(SulukColors.Ruby, 6.dp.toPx(), Offset(center.x, center.y - r + 28.dp.toPx()))
                    // qibla needle
                    rotate(qibla.toFloat(), center) {
                        val p = Path().apply {
                            moveTo(center.x, center.y - r + 22.dp.toPx())
                            lineTo(center.x - 12.dp.toPx(), center.y)
                            lineTo(center.x + 12.dp.toPx(), center.y)
                            close()
                        }
                        drawPath(p, SulukColors.Gold)
                        // Kaaba glyph
                        val k = 16.dp.toPx()
                        drawRect(Color(0xFF111111), Offset(center.x - k / 2, center.y - r + 2.dp.toPx()), androidx.compose.ui.geometry.Size(k, k))
                        drawRect(SulukColors.Gold, Offset(center.x - k / 2, center.y - r + 6.dp.toPx()), androidx.compose.ui.geometry.Size(k, 2.5f.dp.toPx()))
                    }
                }
                drawCircle(SulukColors.GoldLight, 5.dp.toPx(), center)
            }
        }
        val aligned = !azimuth.isNaN() && kotlin.math.abs(((qibla - azimuth + 540) % 360) - 180) < 5
        Text(
            when {
                azimuth.isNaN() -> "Сенсори компас ёфт нашуд: телефонро ҳамвор дошта, ${qibla.roundToInt()}°-ро аз шимол ҳисоб кунед."
                aligned -> "Шумо рӯ ба қибла ҳастед ✓"
                else -> "Телефонро ҳамвор доред ва гардонед, то тир ба боло (Каъба) нишон диҳад. Барои дақиқӣ телефонро ба шакли ∞ ҳаракат диҳед."
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (aligned) SulukColors.Jade else SulukColors.Muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}


@Composable
private fun RamadanCard(times: DayTimes) {
    val iftar = ContentRegistry.prayer("rm_iftar")
    GoldCard(highlight = true) {
        Text("Рамазон муборак", style = MaterialTheme.typography.titleMedium, color = SulukColors.GoldLight, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            Column(Modifier.weight(1f)) {
                Text("Саҳарӣ то", style = MaterialTheme.typography.labelMedium, color = SulukColors.Muted)
                Text(times.fajr.format(HM), style = MaterialTheme.typography.headlineSmall, color = SulukColors.Ivory, fontWeight = FontWeight.Bold)
            }
            Column(Modifier.weight(1f)) {
                Text("Ифтор", style = MaterialTheme.typography.labelMedium, color = SulukColors.Muted)
                Text(times.maghrib.format(HM), style = MaterialTheme.typography.headlineSmall, color = SulukColors.Ivory, fontWeight = FontWeight.Bold)
            }
        }
        Text(
            "Саҳарӣ пеш аз азони бомдод бас мешавад (беҳтар 5–10 дақиқа пештар). Ифтор — баъди фурӯ рафтани офтоб.",
            style = MaterialTheme.typography.bodySmall,
            color = SulukColors.Muted,
        )
        if (iftar != null) {
            Spacer(Modifier.height(8.dp))
            Text("Дуои ифтор", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold)
            ArabicText(iftar.arabic, size = 20f)
            Text(iftar.reading, style = MaterialTheme.typography.bodyMedium, color = SulukColors.GoldLight)
            ListenBar(iftar.arabic, iftar.id)
        }
    }
}

@Composable
private fun ReminderCard() {
    val c = LocalAppContainer.current
    val context = LocalContext.current
    val extra by c.extra.state.collectAsStateWithLifecycle()
    var denied by remember { mutableStateOf(false) }
    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        denied = !ok
        PrayerAlarms.schedule(context)
    }
    // Reschedule whenever the settings or the place change.
    LaunchedEffect(extra.notifyPrayers, extra.notifyBefore, extra.notifyFriday, extra.cityIndex, extra.useGps, extra.gpsLat, extra.gpsLng) {
        PrayerAlarms.schedule(context)
    }
    fun askIfNeeded() {
        PrayerAlarms.ensureChannel(context)
        if (!PrayerAlarms.canNotify(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    GoldCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = SulukColors.GoldLight, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Огоҳии вақти намоз", style = MaterialTheme.typography.titleMedium, color = SulukColors.GoldLight)
        }
        Text(
            "Барои кадом намозҳо огоҳ кунем? Огоҳӣ бе интернет кор мекунад.",
            style = MaterialTheme.typography.bodySmall,
            color = SulukColors.Muted,
        )
        Spacer(Modifier.height(6.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PrayerAlarms.Keys.forEach { k ->
                val on = k in extra.notifyPrayers
                FilterChip(
                    selected = on,
                    onClick = {
                        if (!on) askIfNeeded()
                        c.extra.update { it.copy(notifyPrayers = if (on) it.notifyPrayers - k else it.notifyPrayers + k) }
                    },
                    label = { Text(PrayerAlarms.Names[k] ?: k, style = MaterialTheme.typography.labelMedium, maxLines = 1) },
                    colors = sulukChipColors(),
                )
            }
        }
        Text("Пеш аз вақт", style = MaterialTheme.typography.labelLarge, color = SulukColors.Gold, modifier = Modifier.padding(top = 6.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(0, 5, 10, 15, 30).forEach { m ->
                FilterChip(
                    selected = extra.notifyBefore == m,
                    onClick = { c.extra.update { it.copy(notifyBefore = m) } },
                    label = { Text(if (m == 0) "Сари вақт" else "$m дақ.") },
                    colors = sulukChipColors(),
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Ёдрасии рӯзи ҷумъа", style = MaterialTheme.typography.bodyMedium, color = SulukColors.Ivory)
                Text("Ҷумъа соати 8:00 — ғусл, сураи Каҳф, салавот", style = MaterialTheme.typography.bodySmall, color = SulukColors.Muted)
            }
            Switch(
                checked = extra.notifyFriday,
                onCheckedChange = { v ->
                    if (v) askIfNeeded()
                    c.extra.update { it.copy(notifyFriday = v) }
                },
                colors = SwitchDefaults.colors(checkedThumbColor = SulukColors.EmeraldNight, checkedTrackColor = SulukColors.Gold),
            )
        }
        if (denied || ((extra.notifyPrayers.isNotEmpty() || extra.notifyFriday) && !PrayerAlarms.canNotify(context))) {
            Text(
                "Иҷозати огоҳиномаҳо дода нашуд. Дар танзимоти телефон → Барномаҳо → «Сулуки Ирфонӣ» → Огоҳиномаҳоро фаъол кунед.",
                style = MaterialTheme.typography.bodySmall,
                color = SulukColors.Ruby,
            )
        }
    }
}
