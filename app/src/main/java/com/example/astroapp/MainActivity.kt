package com.example.astroapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import com.example.astroapp.data.AstroKnowledgeRepository
import com.example.astroapp.data.AuthStore
import com.example.astroapp.data.BirthPrefsStore
import com.example.astroapp.domain.data.TurkeyCities
import com.example.astroapp.domain.engine.AstroLineSummary
import com.example.astroapp.domain.engine.AstrocartographyEngine
import com.example.astroapp.domain.engine.InterpretationEngine
import com.example.astroapp.domain.engine.NatalChartEngine
import com.example.astroapp.domain.model.BirthInput
import com.example.astroapp.domain.model.City
import com.example.astroapp.domain.model.NatalChart
import com.example.astroapp.domain.model.PlanetPosition
import com.example.astroapp.ui.theme.AstroAppTheme
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private enum class AstroTab(val label: String) {
    NATAL("Doğum Haritası"),
    ASTROCARTOGRAPHY("Türkiye Astrokartografi")
}

private enum class AuthMode(val label: String) {
    LOGIN("Giriş Yap"),
    REGISTER("Kayıt Ol")
}

private data class AstroMapLine(
    val planetLabel: String,
    val angle: String,
    val house: Int,
    val longitude: Double,
    val color: Color,
    val isAngleAxis: Boolean,
    val meaning: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AstroAppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val context = LocalContext.current
                    val authStore = remember { AuthStore(context) }
                    var hasSession by remember {
                        mutableStateOf(authStore.isLoggedIn() || authStore.isGuest())
                    }
                    var activeUser by remember {
                        mutableStateOf(authStore.currentUserEmail() ?: "")
                    }
                    var activeUserName by remember {
                        mutableStateOf(authStore.currentUserName() ?: "")
                    }
                    var showRegistrationDialog by remember { mutableStateOf(false) }

                    if (!hasSession) {
                        AuthScreen(
                            authStore = authStore,
                            onAuthenticated = { isRegistration ->
                                activeUser = authStore.currentUserEmail() ?: ""
                                activeUserName = authStore.currentUserName() ?: ""
                                hasSession = true
                                if (isRegistration) {
                                    showRegistrationDialog = true
                                }
                            }
                        )
                    } else {
                        AstroHomeScreen(
                            activeUser = activeUser,
                            activeUserName = activeUserName,
                            authStore = authStore,
                            onLogout = {
                                authStore.logout()
                                activeUser = ""
                                activeUserName = ""
                                showRegistrationDialog = false
                                hasSession = false
                            }
                        )
                    }

                    if (showRegistrationDialog) {
                        AlertDialog(
                            onDismissRequest = { showRegistrationDialog = false },
                            title = { Text("Kayıt başarıyla tamamlandı") },
                            text = { Text("Hesap oluşturuldu.") },
                            confirmButton = {
                                Button(onClick = { showRegistrationDialog = false }) {
                                    Text("Devam Et")
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AuthScreen(
    authStore: AuthStore,
    onAuthenticated: (Boolean) -> Unit
) {
    var mode by remember { mutableStateOf(AuthMode.LOGIN) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "AstroApp",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AuthMode.entries.forEach { current ->
                FilterChip(
                    selected = mode == current,
                    onClick = {
                        mode = current
                        feedback = null
                    },
                    label = { Text(current.label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (mode == AuthMode.REGISTER) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Ad Soyad") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("E-posta") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Şifre") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )

                feedback?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
                    )
                }

                Button(
                    onClick = {
                        val isRegisterMode = mode == AuthMode.REGISTER
                        val ok = when (mode) {
                            AuthMode.LOGIN -> authStore.login(email, password)
                            AuthMode.REGISTER -> authStore.register(email, password, name)
                        }
                        if (ok) {
                            isError = false
                            feedback = if (isRegisterMode) "Kayıt tamamlandı." else "Giriş başarılı."
                            onAuthenticated(isRegisterMode)
                        } else {
                            isError = true
                            feedback = if (isRegisterMode) {
                                "Kayıt başarısız. Geçerli e-posta ve en az 4 karakter şifre girin."
                            } else {
                                "Giriş başarısız. E-posta veya şifre hatalı."
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(mode.label)
                }

                OutlinedButton(
                    onClick = {
                        authStore.continueAsGuest()
                        onAuthenticated(false)
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Misafir Olarak Devam Et")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AstroHomeScreen(
    activeUser: String,
    activeUserName: String = "",
    authStore: AuthStore,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val prefsStore = remember { BirthPrefsStore(context) }
    val knowledgeRepo = remember { AstroKnowledgeRepository(context) }
    val cities: List<City> = remember {
        TurkeyCities.all.distinctBy { it.name }
    }
    val initialBirth: BirthInput = remember { prefsStore.load() }

    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd.MM.yyyy") }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }

    var dateText by remember { mutableStateOf(initialBirth.date.format(dateFormatter)) }
    var timeText by remember { mutableStateOf(initialBirth.time.format(timeFormatter)) }
    var selectedCity by remember { mutableStateOf(initialBirth.city) }

    var citySearchQuery by remember { mutableStateOf("") }
    var showCitySheet by remember { mutableStateOf(false) }
    var showPremiumDialog by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(AstroTab.NATAL) }
    var selectedFilter by remember { mutableStateOf("TUMU") }

    val isGuest = remember(activeUser, authStore) { authStore.isGuest() }
    var isPremium by remember(activeUser, authStore) { mutableStateOf(authStore.isPremium()) }
    val isLocked = isGuest || !isPremium

    val displayName = remember(activeUserName, activeUser) {
        activeUserName.trim().ifBlank { activeUser.substringBefore("@").trim() }
    }

    var chart by remember { mutableStateOf<NatalChart?>(null) }
    var statusMessage by remember { mutableStateOf("Kayıtlı doğum bilgileri yüklendi.") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        chart = NatalChartEngine.calculate(initialBirth)
    }

    LaunchedEffect(isLocked, selectedFilter) {
        if (isLocked && selectedFilter != "TUMU") {
            selectedFilter = "TUMU"
        }
    }

    val filteredCities: List<City> = remember(citySearchQuery, cities) {
        val q = normalizeTurkish(citySearchQuery)
        if (q.isBlank()) cities
        else cities.filter { city -> normalizeTurkish(city.name).contains(q) }
    }

    val activeBirthInput: BirthInput = remember(dateText, timeText, selectedCity) {
        parseBirthDateTime(dateText, timeText, selectedCity).getOrElse { initialBirth }
    }

    val currentChart: NatalChart = remember(chart, activeBirthInput) {
        chart ?: NatalChartEngine.calculate(activeBirthInput)
    }

    val astroSummaries: List<AstroLineSummary> = remember(currentChart, activeBirthInput) {
        AstrocartographyEngine.analyzeTurkey(
            input = activeBirthInput,
            chart = currentChart,
            limit = 12
        )
    }

    val generalChartSummary = remember(currentChart) {
        val sun = currentChart.positions.firstOrNull { planetShortCode(it.point.name) == "SUN" }
        val moon = currentChart.positions.firstOrNull { planetShortCode(it.point.name) == "MOON" }
        val asc = currentChart.positions.firstOrNull {
            normalizeTurkish(it.point.name).contains("yukselen") || normalizeAstroFilter(it.point.name) == "ASC"
        }
        val houseCounts = currentChart.positions.groupingBy { it.house }.eachCount()
        val dominantHouse = houseCounts.maxByOrNull { it.value }?.key
        val parts = buildList {
            sun?.let {
                add("Güneş ${it.sign.name} burcunda ve ${it.house}. evde konumlanarak temel kimlik, yaşam yönü ve görünürlük odağını kuruyor.")
            }
            moon?.let {
                add("Ay ${it.sign.name} burcunda ve ${it.house}. evde yer alarak duygusal ritim, aidiyet ve içsel güvenlik ihtiyacını şekillendiriyor.")
            }
            asc?.let {
                add("Yükselen ${it.sign.name} burcunda; dış dünyaya yansıyan duruş, refleksler ve ilk temas bu eksende belirginleşiyor.")
            }
            dominantHouse?.let { h ->
                add("Haritada en yoğun vurgu ${h}. ev çevresinde toplanıyor; günlük kararların ve uzun vadeli hedeflerin bu alanda olgunlaşması öne çıkıyor.")
            }
        }
        val intro = if (parts.isNotEmpty()) {
            parts.joinToString(" ")
        } else {
            "Haritada ${currentChart.positions.size} temel yerleşim hesaplandı."
        }
        "$intro Gezegen dereceleri, burç-ev eşleşmeleri ve açı yorumları Detaylı Analiz (Premium) bölümünde açılır."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "AstroApp",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (isGuest) {
                    Text(
                        text = "Misafir modu ",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (displayName.isNotBlank()) {
                    Text(
                        text = "$displayName • ${if (isLocked) "Standart hesap" else "Premium"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            TextButton(onClick = onLogout) {
                Text("Çıkış")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = dateText,
                onValueChange = { dateText = it },
                label = { Text("Tarih (GG.AA.YYYY)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = timeText,
                onValueChange = { timeText = it },
                label = { Text("Saat (SS:DD)") },
                singleLine = true,
                modifier = Modifier.weight(0.75f)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(
            onClick = { showCitySheet = true },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Doğum Şehri: ${selectedCity.name}")
                Text("Değiştir", color = MaterialTheme.colorScheme.primary)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    val parsed = parseBirthDateTime(dateText, timeText, selectedCity)
                    if (parsed.isSuccess) {
                        val birthInput = parsed.getOrThrow()
                        prefsStore.save(birthInput)
                        chart = NatalChartEngine.calculate(birthInput)
                        errorMessage = null
                        statusMessage = "Kaydedildi: ${birthInput.city.name} • ${birthInput.date.format(dateFormatter)} ${birthInput.time.format(timeFormatter)}"
                    } else {
                        errorMessage = "Lütfen tarihi GG.AA.YYYY ve saati SS:DD biçiminde giriniz."
                    }
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Kaydet ve Hesapla")
            }

            OutlinedButton(
                onClick = {
                    prefsStore.clear()
                    val reset = prefsStore.load()
                    dateText = reset.date.format(dateFormatter)
                    timeText = reset.time.format(timeFormatter)
                    selectedCity = reset.city
                    chart = NatalChartEngine.calculate(reset)
                    errorMessage = null
                    statusMessage = "Kayıt sıfırlandı (${reset.city.name})."
                },
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Sıfırla")
            }
        }

        errorMessage?.let {
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = it, color = MaterialTheme.colorScheme.error)
        } ?: run {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = statusMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AstroTab.entries.forEach { tab ->
                FilterChip(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    label = { Text(tab.label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (activeTab) {
            AstroTab.NATAL -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        NatalWheelChart(
                            birthInput = activeBirthInput,
                            positions = currentChart.positions
                        )
                    }
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(size = 14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(all = 14.dp)) {
                                Text(
                                    text = "Genel Harita Yorumu",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = generalChartSummary,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }

                    if (isLocked) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                shape = RoundedCornerShape(size = 14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showPremiumDialog = true }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(all = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Detaylı Analiz (Premium)",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Gezegen dereceleri, burç ve ev yerleşimleri için Premium'a geçin.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null
                                    )
                                }
                            }
                        }
                    } else {
                        items(currentChart.positions) { pos ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "${pos.point.name} • ${InterpretationEngine.formatDegree(pos.degree)} ${pos.sign.name} • ${pos.house}. Ev",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = InterpretationEngine.buildSummary(pos),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AstroTab.ASTROCARTOGRAPHY -> {
                val effectiveFilter = if (isLocked) "TUMU" else selectedFilter
                val visibleSummaries = remember(astroSummaries, effectiveFilter) {
                    when (effectiveFilter) {
                        "TUMU" -> astroSummaries
                        "MC", "IC", "ASC", "DSC" -> astroSummaries.filter { it.dominantAngle.startsWith(effectiveFilter) }
                        else -> emptyList()
                    }
                }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        TurkeyAstroMap(
                            selectedCity = activeBirthInput.city,
                            allCities = cities,
                            topCities = astroSummaries,
                            positions = currentChart.positions,
                            selectedFilter = effectiveFilter,
                            isGuest = isLocked,
                            onLockedFilterClick = { showPremiumDialog = true },
                            onFilterSelected = { filter ->
                                if (isLocked && filter != "TUMU") {
                                    showPremiumDialog = true
                                } else {
                                    selectedFilter = filter
                                }
                            },
                            knowledgeRepo = knowledgeRepo
                        )
                    }
                    items(visibleSummaries, key = { summary -> summary.city.name }) { summary ->
                        val houseTheme = houseFocusText(summary.dominantAngle)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = summary.city.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${summary.dominantAngle} • $houseTheme",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = summary.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPremiumDialog) {
        AlertDialog(
            onDismissRequest = { showPremiumDialog = false },
            title = { Text("Premium Özellik") },
            text = { Text("Detaylı doğum haritası analizi ve kartografi için Premiumu aç.") },
            confirmButton = {
                Button(
                    onClick = {
                        showPremiumDialog = false
                        if (isGuest) {
                            onLogout()
                        } else {
                            authStore.unlockPremiumDemo()
                            isPremium = authStore.isPremium()
                        }
                    }
                ) {
                    Text("Premium'u Aç (Demo)")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!isGuest && isPremium) {
                        TextButton(
                            onClick = {
                                authStore.resetPremiumDemo()
                                isPremium = authStore.isPremium()
                                showPremiumDialog = false
                            }
                        ) {
                            Text("Demo Sıfırla")
                        }
                    }
                    TextButton(onClick = { showPremiumDialog = false }) {
                        Text("Kapat")
                    }
                }
            }
        )
    }

    if (showCitySheet) {
        ModalBottomSheet(
            onDismissRequest = {
                showCitySheet = false
                citySearchQuery = ""
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.75f)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Şehir Seç (${filteredCities.size} sonuç)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = citySearchQuery,
                    onValueChange = { citySearchQuery = it },
                    label = { Text("Şehir ara (örn. Ankara)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    items(filteredCities, key = { city -> city.name }) { city ->
                        DropdownMenuItem(
                            text = { Text(city.name) },
                            onClick = {
                                selectedCity = city
                                citySearchQuery = ""
                                showCitySheet = false
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun parseBirthDateTime(
    dateText: String,
    timeText: String,
    city: City
): Result<BirthInput> {
    return runCatching {
        val dParts = dateText.trim().split(".")
        val tParts = timeText.trim().split(":")
        require(dParts.size == 3 && tParts.size == 2)
        require(dParts[0].length in 1..2 && dParts[1].length in 1..2 && dParts[2].length == 4)
        require(tParts[0].length in 1..2 && tParts[1].length in 1..2)

        val day = dParts[0].toInt()
        val month = dParts[1].toInt()
        val year = dParts[2].toInt()
        val hour = tParts[0].toInt()
        val minute = tParts[1].toInt()

        require(year in 1900..2100) { "Yıl 1900-2100 aralığında olmalı." }

        BirthInput(
            date = LocalDate.of(year, month, day),
            time = LocalTime.of(hour, minute),
            city = city
        )
    }
}

@Composable
fun NatalWheelChart(
    birthInput: BirthInput,
    positions: List<PlanetPosition>,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()

    val signLabels = listOf(
        "KOC", "BOGA", "IKIZ", "YEN", "ASL", "BAS",
        "TER", "AKR", "YAY", "OGL", "KOV", "BAL"
    )
    val signColors = listOf(
        Color(0xFFEF5350), Color(0xFF66BB6A), Color(0xFFFFCA28), Color(0xFF42A5F5),
        Color(0xFFFF7043), Color(0xFF26A69A), Color(0xFFAB47BC), Color(0xFF5C6BC0),
        Color(0xFFFFA726), Color(0xFF8D6E63), Color(0xFF29B6F6), Color(0xFF7E57C2)
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1324)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Doğum Haritası",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${birthInput.city.name} • ASC / MC / DC / IC",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp)
                    .background(Color(0xFF131B33), RoundedCornerShape(12.dp))
                    .border(1.dp, Color(0xFF2B385C), RoundedCornerShape(12.dp))
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                ) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val outerR = minOf(size.width, size.height) * 0.47f
                    val zodiacInnerR = outerR * 0.80f
                    val houseInnerR = outerR * 0.56f
                    val aspectR = outerR * 0.36f

                    for (i in 0 until 12) {
                        val startAngle = i * 30f - 180f
                        drawArc(
                            color = signColors[i].copy(alpha = 0.16f),
                            startAngle = startAngle,
                            sweepAngle = 30f,
                            useCenter = true,
                            topLeft = Offset(center.x - outerR, center.y - outerR),
                            size = Size(outerR * 2f, outerR * 2f)
                        )
                        drawArc(
                            color = Color(0xFF5C6BC0).copy(alpha = 0.7f),
                            startAngle = startAngle,
                            sweepAngle = 30f,
                            useCenter = false,
                            topLeft = Offset(center.x - outerR, center.y - outerR),
                            size = Size(outerR * 2f, outerR * 2f),
                            style = Stroke(width = 1.4f)
                        )

                        val labelAngle = Math.toRadians((startAngle + 15f).toDouble())
                        val labelR = (outerR + zodiacInnerR) / 2f
                        val measured = textMeasurer.measure(
                            text = signLabels[i],
                            style = TextStyle(
                                color = Color(0xFFF1F5F9),
                                fontSize = TextUnit(7.5f, TextUnitType.Sp),
                                fontWeight = FontWeight.Bold
                            )
                        )
                        drawText(
                            textLayoutResult = measured,
                            topLeft = Offset(
                                x = center.x + (labelR * cos(labelAngle)).toFloat() - measured.size.width / 2f,
                                y = center.y + (labelR * sin(labelAngle)).toFloat() - measured.size.height / 2f
                            )
                        )
                    }

                    drawCircle(Color(0xFF0E1324), radius = zodiacInnerR, center = center)
                    drawCircle(Color(0xFF7986CB), radius = zodiacInnerR, center = center, style = Stroke(width = 1.6f))
                    drawCircle(Color(0xFF475569), radius = houseInnerR, center = center, style = Stroke(width = 1.2f))
                    drawCircle(Color(0xFF5C6BC0), radius = aspectR, center = center, style = Stroke(width = 1.1f))

                    for (h in 0 until 12) {
                        val deg = (h * 30.0) - 180.0
                        val rad = Math.toRadians(deg)
                        val start = Offset(
                            center.x + (houseInnerR * cos(rad)).toFloat(),
                            center.y + (houseInnerR * sin(rad)).toFloat()
                        )
                        val end = Offset(
                            center.x + (zodiacInnerR * cos(rad)).toFloat(),
                            center.y + (zodiacInnerR * sin(rad)).toFloat()
                        )
                        drawLine(Color(0xFF334155), start, end, strokeWidth = 1f)

                        val numRad = Math.toRadians(deg + 15.0)
                        val numR = (houseInnerR + zodiacInnerR) / 2f
                        val numText = textMeasurer.measure(
                            text = "${h + 1}",
                            style = TextStyle(
                                color = Color(0xFFCBD5E1),
                                fontSize = TextUnit(7.5f, TextUnitType.Sp),
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        drawText(
                            textLayoutResult = numText,
                            topLeft = Offset(
                                x = center.x + (numR * cos(numRad)).toFloat() - numText.size.width / 2f,
                                y = center.y + (numR * sin(numRad)).toFloat() - numText.size.height / 2f
                            )
                        )
                    }

                    drawLine(
                        color = Color(0xFFFFD54F),
                        start = Offset(center.x - outerR, center.y),
                        end = Offset(center.x + outerR, center.y),
                        strokeWidth = 2f
                    )
                    drawLine(
                        color = Color(0xFF4FC3F7),
                        start = Offset(center.x, center.y - outerR),
                        end = Offset(center.x, center.y + outerR),
                        strokeWidth = 2f
                    )

                    val aspectAnchors = mutableListOf<Offset>()
                    positions.take(10).forEachIndexed { idx, pos ->
                        val deg = ((pos.house - 1) * 30.0 + (pos.degree % 30.0)) - 180.0
                        val rad = Math.toRadians(deg)
                        val planetR = (houseInnerR + zodiacInnerR) / 2f
                        val pt = Offset(
                            center.x + (planetR * cos(rad)).toFloat(),
                            center.y + (planetR * sin(rad)).toFloat()
                        )
                        val anchor = Offset(
                            center.x + (aspectR * cos(rad)).toFloat(),
                            center.y + (aspectR * sin(rad)).toFloat()
                        )
                        aspectAnchors.add(anchor)

                        val dotColor = when (idx % 3) {
                            0 -> Color(0xFFFFD54F)
                            1 -> Color(0xFFCE93D8)
                            else -> Color(0xFF81C784)
                        }
                        drawCircle(Color(0xFF0E1324), radius = 5.5f, center = pt)
                        drawCircle(dotColor, radius = 3.8f, center = pt)
                    }

                    for (i in 0 until aspectAnchors.size - 1) {
                        val nextIdx = (i + 2) % aspectAnchors.size
                        val isHarmonic = (i + (if (i % 3 == 0) 1 else 0)) % 2 == 0
                        drawLine(
                            color = if (isHarmonic) Color(0xFF42A5F5).copy(alpha = 0.65f) else Color(0xFFEF5350).copy(alpha = 0.65f),
                            start = aspectAnchors[i],
                            end = aspectAnchors[nextIdx],
                            strokeWidth = 1.3f
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendChip(Color(0xFFEF5350), "Kare / Karşıt")
                LegendChip(Color(0xFF42A5F5), "Üçgen / Altmışlık")
                LegendChip(Color(0xFFFFD54F), "ASC-DSC / MC-IC")
            }
        }
    }
}

@Composable
private fun LegendChip(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .background(color, RoundedCornerShape(50))
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun TurkeyAstroMap(
    selectedCity: City,
    allCities: List<City>,
    topCities: List<AstroLineSummary>,
    positions: List<PlanetPosition>,
    selectedFilter: String,
    isGuest: Boolean,
    onLockedFilterClick: () -> Unit,
    onFilterSelected: (String) -> Unit,
    knowledgeRepo: AstroKnowledgeRepository,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()

    val minLon = 25.4
    val maxLon = 45.1
    val minLat = 35.6
    val maxLat = 42.6

    val angleColors = mapOf(
        "MC" to Color(0xFFFFD54F),
        "IC" to Color(0xFF4FC3F7),
        "ASC" to Color(0xFFCE93D8),
        "DSC" to Color(0xFF81C784)
    )

    var showPlanetLines by remember { mutableStateOf(true) }

    val planetLines: List<AstroMapLine> = remember(positions, selectedCity) {
        positions.take(10).mapIndexed { idx, pos ->
            val shortLabel = planetShortCode(pos.point.name)
            val color = planetLineColor(shortLabel, idx)
            val angle = angleForHouse(pos.house)
            val offsetDeg = ((pos.degree % 30.0) - 15.0) * 0.42 + (idx - 4.5) * 0.55
            val lineLon = (selectedCity.longitude + offsetDeg).coerceIn(26.2, 44.3)
            AstroMapLine(
                planetLabel = shortLabel,
                angle = angle,
                house = pos.house,
                longitude = lineLon,
                color = color,
                isAngleAxis = false,
                meaning = planetMeaning(shortLabel)
            )
        }
    }

    val angleAxisLines: List<AstroMapLine> = remember(selectedCity) {
        listOf(
            AstroMapLine("MC", "MC", 10, (selectedCity.longitude + 0.8).coerceIn(26.2, 44.3), angleColors.getValue("MC"), true, "Görünürlük, mesleki hedefler ve kariyer vurgusu."),
            AstroMapLine("IC", "IC", 4, (selectedCity.longitude - 1.4).coerceIn(26.2, 44.3), angleColors.getValue("IC"), true, "Ev, aile ve köklerle ilgili temalar."),
            AstroMapLine("ASC", "ASC", 1, (selectedCity.longitude - 3.6).coerceIn(26.2, 44.3), angleColors.getValue("ASC"), true, "Kişisel ifade, beden ve ilk izlenim."),
            AstroMapLine("DSC", "DSC", 7, (selectedCity.longitude + 3.4).coerceIn(26.2, 44.3), angleColors.getValue("DSC"), true, "İkili ilişkiler, ortaklıklar ve karşılaşma.")
        )
    }

    val effectiveFilter = if (isGuest) "TUMU" else selectedFilter

    val filteredPlanetLines = remember(planetLines, effectiveFilter) {
        val normalizedFilter = normalizeAstroFilter(effectiveFilter)
        when (normalizedFilter) {
            "TUMU" -> planetLines
            "MC", "IC", "ASC", "DSC" -> planetLines.filter { it.angle == normalizedFilter }
            else -> planetLines.filter { planetShortCode(it.planetLabel) == normalizedFilter }
        }
    }

    val turkeyPolygon = remember {
        listOf(
            26.1 to 40.9, 26.8 to 42.0, 28.1 to 41.4, 29.1 to 41.2, 30.5 to 41.2,
            31.5 to 41.4, 33.4 to 42.0, 35.2 to 41.7, 36.6 to 41.3, 38.4 to 41.0,
            40.5 to 41.2, 41.6 to 41.6, 42.8 to 41.5, 44.5 to 40.1, 44.8 to 39.2,
            44.2 to 37.3, 42.4 to 37.1, 39.1 to 36.8, 36.0 to 36.0, 35.8 to 36.7,
            34.0 to 36.2, 32.1 to 36.1, 29.6 to 36.4, 27.6 to 36.9, 27.2 to 37.8,
            26.3 to 38.7, 26.0 to 39.9
        )
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1324)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Türkiye Astrokartografi",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = showPlanetLines,
                    onClick = { showPlanetLines = !showPlanetLines },
                    label = {
                        Text(
                            text = if (showPlanetLines) "Hatlar: Açık" else "Hatlar: Kapalı",
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val filterChips = listOf("TUMU", "MC", "IC", "ASC", "DSC") + planetLines.map { it.planetLabel }.distinct()
                filterChips.forEach { code ->
                    val isLocked = isGuest && code != "TUMU"
                    FilterChip(
                        selected = effectiveFilter == code,
                        onClick = {
                            if (isLocked) {
                                onLockedFilterClick()
                            } else {
                                onFilterSelected(code)
                            }
                        },
                        label = { Text(code, maxLines = 1, softWrap = false) },
                        trailingIcon = if (isLocked) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(265.dp)
                    .background(Color(0xFF131B33), RoundedCornerShape(12.dp))
                    .border(1.dp, Color(0xFF2B385C), RoundedCornerShape(12.dp))
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp)
                ) {
                    fun toOffset(lon: Double, lat: Double): Offset {
                        val x = ((lon - minLon) / (maxLon - minLon)).toFloat() * size.width
                        val y = (1f - ((lat - minLat) / (maxLat - minLat)).toFloat()) * size.height
                        return Offset(x, y)
                    }

                    val gridColor = Color(0xFF243052)
                    for (lon in 26..44 step 2) {
                        val x = toOffset(lon.toDouble(), minLat).x
                        drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    }
                    for (lat in 36..42 step 1) {
                        val y = toOffset(minLon, lat.toDouble()).y
                        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    }

                    val path = Path().apply {
                        turkeyPolygon.forEachIndexed { i, (lon, lat) ->
                            val pt = toOffset(lon, lat)
                            if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                        }
                        close()
                    }
                    drawPath(path, color = Color(0xFF1E2947))
                    drawPath(path, color = Color(0xFF9FA8DA), style = Stroke(width = 2.2f))

                    allCities.forEach { city ->
                        val pt = toOffset(city.longitude, city.latitude)
                        drawCircle(
                            color = Color(0xFF7986CB).copy(alpha = 0.65f),
                            radius = 2.2f,
                            center = pt
                        )
                    }

                    angleAxisLines
                        .filter { effectiveFilter == "TUMU" || normalizeAstroFilter(effectiveFilter) == it.angle }
                        .forEach { axis ->
                            val x = toOffset(axis.longitude, minLat).x
                            drawLine(
                                color = axis.color.copy(alpha = 0.72f),
                                start = Offset(x, 0f),
                                end = Offset(x, size.height),
                                strokeWidth = 2.3f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 7f))
                            )
                            val tag = textMeasurer.measure(
                                text = axis.angle,
                                style = TextStyle(
                                    color = axis.color,
                                    fontSize = TextUnit(8.5f, TextUnitType.Sp),
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            drawText(
                                textLayoutResult = tag,
                                topLeft = Offset((x - tag.size.width / 2f).coerceIn(0f, size.width - tag.size.width), 2f)
                            )
                        }

                    if (showPlanetLines) {
                        filteredPlanetLines.forEach { line ->
                            val x = toOffset(line.longitude, minLat).x
                            drawLine(
                                color = Color(0xFF0E1324).copy(alpha = 0.75f),
                                start = Offset(x, 0f),
                                end = Offset(x, size.height),
                                strokeWidth = 3.2f,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = line.color.copy(alpha = 0.92f),
                                start = Offset(x, 0f),
                                end = Offset(x, size.height),
                                strokeWidth = 1.7f,
                                cap = StrokeCap.Round
                            )
                            val badge = textMeasurer.measure(
                                text = "${line.planetLabel}·E${line.house}",
                                style = TextStyle(
                                    color = Color(0xFFF8FAFC),
                                    fontSize = TextUnit(7.2f, TextUnitType.Sp),
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            val by = (size.height - badge.size.height - 4f).coerceAtLeast(0f)
                            val bx = (x - badge.size.width / 2f).coerceIn(0f, size.width - badge.size.width)
                            drawRect(
                                color = Color(0xFF0E1324).copy(alpha = 0.88f),
                                topLeft = Offset(bx - 2f, by - 1f),
                                size = Size(badge.size.width + 4f, badge.size.height + 2f)
                            )
                            drawText(badge, topLeft = Offset(bx, by))
                        }
                    }

                    val origin = toOffset(selectedCity.longitude, selectedCity.latitude)
                    topCities.take(6).forEach { item ->
                        val cityPt = toOffset(item.city.longitude, item.city.latitude)
                        val key = item.dominantAngle.substringBefore(" ")
                        val color = angleColors[key] ?: Color(0xFFFFD54F)
                        drawCircle(Color(0xFF0E1324), radius = 6.8f, center = cityPt)
                        drawCircle(color, radius = 4.6f, center = cityPt)

                        val label = textMeasurer.measure(
                            text = "${item.city.name} • $key",
                            style = TextStyle(
                                color = Color(0xFFF1F5F9),
                                fontSize = TextUnit(8.0f, TextUnitType.Sp),
                                fontWeight = FontWeight.Bold
                            )
                        )
                        val lx = (cityPt.x + 7f).coerceIn(0f, size.width - label.size.width)
                        val ly = (cityPt.y - label.size.height - 3f).coerceIn(0f, size.height - label.size.height)
                        drawRect(
                            color = Color(0xFF0E1324).copy(alpha = 0.85f),
                            topLeft = Offset(lx - 2f, ly - 1f),
                            size = Size(label.size.width + 4f, label.size.height + 2f)
                        )
                        drawText(label, topLeft = Offset(lx, ly))
                    }

                    drawCircle(color = Color(0xFF0E1324), radius = 9.5f, center = origin)
                    drawCircle(color = Color(0xFFFF5252), radius = 6.2f, center = origin)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendChip(Color(0xFFFFD54F), "MC")
                LegendChip(Color(0xFF4FC3F7), "IC")
                LegendChip(Color(0xFFCE93D8), "ASC")
                LegendChip(Color(0xFF81C784), "DSC")
            }

            Spacer(modifier = Modifier.height(10.dp))

            DetailedSelectionAnalysisCard(
                selectedFilter = effectiveFilter,
                positions = positions,
                planetLines = planetLines,
                angleAxisLines = angleAxisLines,
                allCities = allCities,
                topCities = topCities,
                selectedCity = selectedCity,
                knowledgeRepo = knowledgeRepo
            )
        }
    }
}

@Composable
private fun DetailedSelectionAnalysisCard(
    selectedFilter: String,
    positions: List<PlanetPosition>,
    planetLines: List<AstroMapLine>,
    angleAxisLines: List<AstroMapLine>,
    allCities: List<City>,
    topCities: List<AstroLineSummary>,
    selectedCity: City,
    knowledgeRepo: AstroKnowledgeRepository
) {
    val normalizedFilter = normalizeAstroFilter(selectedFilter)
    val axisInfo = angleAxisLines.firstOrNull { it.angle == normalizedFilter }
    val matchingLine = planetLines.firstOrNull { planetShortCode(it.planetLabel) == normalizedFilter }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF131B33)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (normalizedFilter == "TUMU") {
                Text(
                    text = "Hatların Geçtiği Şehirler",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFD54F)
                )
                topCities.take(6).forEach { summary ->
                    Text(
                        text = "• ${summary.city.name} • ${summary.dominantAngle}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE2E8F0)
                    )
                }
            } else if (axisInfo != null) {
                val houseNo = when (axisInfo.angle) {
                    "MC" -> 10
                    "IC" -> 4
                    "ASC" -> 1
                    else -> 7
                }
                val matchingPositions = when (axisInfo.angle) {
                    "MC" -> positions.filter { it.house in listOf(9, 10, 11) }
                    "IC" -> positions.filter { it.house in listOf(3, 4, 5) }
                    "ASC" -> positions.filter { it.house in listOf(1, 12, 2) }
                    else -> positions.filter { it.house in listOf(6, 7, 8) }
                }.ifEmpty { positions.take(2) }

                val rulerPlanet = positions.firstOrNull { it.house == houseNo }?.point?.name
                    ?: defaultRulerForAngle(axisInfo.angle)
                val angleMeta = resolveAngleMeta(knowledgeRepo, axisInfo.angle)

                Text(
                    text = "${angleMeta.title} • $houseNo. Ev • Yönetici: $rulerPlanet",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = axisInfo.color
                )
                Text(
                    text = "${angleMeta.mapEffect} ${angleMeta.meaning} ${selectedCity.name} bazlı haritada $houseNo. evden geçer.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFE2E8F0)
                )
                matchingPositions.forEach { pos ->
                    val code = planetShortCode(pos.point.name)
                    val dynamicLine = formatPlanetEffectSafe(
                        repo = knowledgeRepo,
                        code = code,
                        signName = pos.sign.name,
                        house = pos.house
                    )
                    Text(
                        text = "• ${pos.point.name}: ${InterpretationEngine.formatDegree(pos.degree)} ${pos.sign.name} (${pos.house}. Ev) — $dynamicLine",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFCBD5E1)
                    )
                }
            } else if (matchingLine != null) {
                val matchingPositions = positions.filter { planetShortCode(it.point.name) == normalizedFilter }
                val nearestCities = allCities
                    .sortedBy { abs(it.longitude - matchingLine.longitude) }
                    .take(2)
                    .joinToString(", ") { it.name }

                val planetMeta = resolvePlanetMeta(knowledgeRepo, normalizedFilter)

                Text(
                    text = "${planetMeta.name} Hattı • ${matchingLine.house}. Ev (${matchingLine.angle})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = matchingLine.color
                )
                Text(
                    text = "Geçtiği Şehir(ler): $nearestCities (${String.format(Locale.US, "%.2f", matchingLine.longitude)}°D)",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFE2E8F0)
                )
                Text(
                    text = "Harita Etkisi: ${planetMeta.mapEffect} ${planetMeta.meaning}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFE2E8F0)
                )
                if (matchingPositions.isNotEmpty()) {
                    matchingPositions.forEach { pos ->
                        val dynamicLine = formatPlanetEffectSafe(
                            repo = knowledgeRepo,
                            code = normalizedFilter,
                            signName = pos.sign.name,
                            house = pos.house
                        )
                        Text(
                            text = "• ${pos.point.name}: ${InterpretationEngine.formatDegree(pos.degree)} ${pos.sign.name} (${pos.house}. Ev) — $dynamicLine",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                } else {
                    val dynamicLine = formatPlanetEffectSafe(
                        repo = knowledgeRepo,
                        code = normalizedFilter,
                        signName = defaultSignForAngle(matchingLine.angle),
                        house = matchingLine.house
                    )
                    Text(
                        text = "• $dynamicLine",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFCBD5E1)
                    )
                }
            }
        }
    }
}

private fun normalizeAstroFilter(filter: String): String {
    return when (normalizeTurkish(filter).uppercase(Locale.ROOT)) {
        "YUK", "YUKSELEN" -> "ASC"
        "MAR" -> "MARS"
        "GUNES" -> "SUN"
        "AY" -> "MOON"
        "MERKUR" -> "MER"
        "VENUS" -> "VEN"
        "JUPITER", "KUPITER" -> "JUP"
        "SATURN" -> "SAT"
        "URANUS" -> "URA"
        "NEPTUN" -> "NEP"
        "PLUTON" -> "PLU"
        else -> filter.trim().uppercase(Locale.ROOT)
    }
}

private fun defaultRulerForAngle(angle: String): String = when (angle) {
    "MC" -> "Satürn"
    "IC" -> "Ay"
    "ASC" -> "Mars"
    else -> "Venüs"
}

private fun defaultSignForAngle(angle: String): String = when (angle) {
    "MC" -> "Oğlak"
    "IC" -> "Yengeç"
    "ASC" -> "Koç"
    else -> "Terazi"
}

private fun planetShortCode(name: String): String {
    val n = normalizeTurkish(name)
    return when {
        n.contains("gunes") || n.contains("sun") -> "SUN"
        n.contains("ay") || n.contains("moon") -> "MOON"
        n.contains("merkur") || n.contains("mercury") -> "MER"
        n.contains("venus") -> "VEN"
        n.contains("mars") -> "MARS"
        n.contains("jupiter") || n.contains("kupiter") -> "JUP"
        n.contains("saturn") -> "SAT"
        n.contains("uranus") -> "URA"
        n.contains("neptun") -> "NEP"
        n.contains("pluton") || n.contains("pluto") -> "PLU"
        n.contains("chiron") || n.contains("kiron") -> "CHI"
        else -> name.take(3).uppercase(Locale.ROOT)
    }
}

private fun planetLineColor(code: String, idx: Int): Color = when (code) {
    "SUN" -> Color(0xFFFFB74D)
    "MOON" -> Color(0xFFE0E7FF)
    "MER" -> Color(0xFF4DD0E1)
    "VEN" -> Color(0xFFF48FB1)
    "MARS" -> Color(0xFFFF5252)
    "JUP" -> Color(0xFFBA68C8)
    "SAT" -> Color(0xFF90A4AE)
    "URA" -> Color(0xFF64B5F6)
    "NEP" -> Color(0xFF7986CB)
    "PLU" -> Color(0xFFE57373)
    "CHI" -> Color(0xFFAED581)
    else -> listOf(Color(0xFFFFD54F), Color(0xFF4FC3F7), Color(0xFFCE93D8))[idx % 3]
}

private fun angleForHouse(house: Int): String = when (house) {
    10, 9, 11 -> "MC"
    4, 3, 5 -> "IC"
    1, 12, 2 -> "ASC"
    else -> "DSC"
}

private fun planetMeaning(code: String): String = when (code) {
    "VEN" -> "Estetik, uyum ve ilişkiler"
    "JUP" -> "Genişleme, şans ve fırsatlar"
    "SAT" -> "Disiplin, sorumluluk ve sınamalar"
    "PLU" -> "Köklü dönüşüm ve güç"
    "SUN" -> "Kimlik, yaşam enerjisi ve hedef"
    "MOON" -> "Duygusal güven ve aidiyet"
    "MER" -> "İletişim, öğrenme ve ticaret"
    "MARS" -> "Hareket, cesaret ve mücadele"
    "URA" -> "Yenilik, ani değişim ve özgürlük"
    "NEP" -> "Sezgi, ilham ve yaratıcılık"
    "CHI" -> "Şifa, farkındalık ve rehberlik"
    else -> "Astrolojik vurgu hattı"
}

private fun houseFocusText(dominantAngle: String): String = when {
    dominantAngle.startsWith("MC") -> "10. Ev / Kariyer & Görünürlük"
    dominantAngle.startsWith("IC") -> "4. Ev / Ev, Aile & Kökler"
    dominantAngle.startsWith("ASC") -> "1. Ev / Kimlik & İlk İzlenim"
    dominantAngle.startsWith("DSC") -> "7. Ev / İlişkiler & Ortaklıklar"
    else -> "Ev Analizi"
}

private fun normalizeTurkish(text: String): String = text
    .lowercase(Locale("tr", "TR"))
    .replace('ç', 'c')
    .replace('ğ', 'g')
    .replace('ı', 'i')
    .replace('ö', 'o')
    .replace('ş', 's')
    .replace('ü', 'u')
    .trim()

private data class AngleMetaUi(
    val title: String,
    val meaning: String,
    val mapEffect: String
)

private data class PlanetMetaUi(
    val name: String,
    val meaning: String,
    val mapEffect: String,
    val effectTemplate: String
)

private fun resolveAngleMeta(repo: AstroKnowledgeRepository, angle: String): AngleMetaUi {
    val fallback = when (angle) {
        "MC" -> AngleMetaUi(
            title = "MC (Midheaven / Gökyüzü Ortası)",
            meaning = "Haritanın en görünür noktasıdır; kamusal duruşu ve mesleki odak alanını belirler.",
            mapEffect = "Geçtiği şehirlerde görünürlük, mesleki hedefler ve otorite hattını öne çıkarır."
        )
        "IC" -> AngleMetaUi(
            title = "IC (Imum Coeli / Dip Noktası)",
            meaning = "Temellerin ve içsel sığınağın eksenidir; kökleri ve mahremiyet alanını gösterir.",
            mapEffect = "Geçtiği şehirlerde ev düzeni, aile bağları ve içsel güven temasını belirginleştirir."
        )
        "ASC" -> AngleMetaUi(
            title = "ASC (Ascendant / Yükselen)",
            meaning = "Hayata açılan kapıdır; dış duruşu, ilk teması ve refleksleri şekillendirir.",
            mapEffect = "Geçtiği şehirlerde fiziksel tempo, ilk izlenim ve doğrudan girişim alanını güçlendirir."
        )
        else -> AngleMetaUi(
            title = "DSC (Descendant / Alçalan)",
            meaning = "Karşılıklı etkileşim ve denge eksenidir; ortaklık ve sözleşme dinamiğini gösterir.",
            mapEffect = "Geçtiği şehirlerde ilişkiler, danışmanlık ve birlikte üretme hattını vurgular."
        )
    }
    return runCatching {
        val method = repo.javaClass.methods.firstOrNull {
            it.name in listOf("angleInfo", "getAngle", "getAngleInfo", "angle") && it.parameterCount == 1
        } ?: return@runCatching fallback
        val obj = method.invoke(repo, angle) ?: return@runCatching fallback
        val title = readStrProp(obj, "title") ?: fallback.title
        val meaning = readStrProp(obj, "meaning") ?: fallback.meaning
        val mapEffect = readStrProp(obj, "mapEffect") ?: fallback.mapEffect
        AngleMetaUi(title, meaning, mapEffect)
    }.getOrElse { fallback }
}

private fun resolvePlanetMeta(repo: AstroKnowledgeRepository, code: String): PlanetMetaUi {
    val norm = normalizeAstroFilter(code)
    val fallback = when (norm) {
        "SUN" -> PlanetMetaUi("Güneş", "Kimlik, merkezlenme ve görünür olma biçimi.", "Haritada kimlik ve görünürlük çizgisini belirginleştirir.", "{sign} burcunda ve {house}. evde; {rulerSign} ({rulerPlanet}) etkisiyle {houseTheme} hattında çalışır.")
        "MOON" -> PlanetMetaUi("Ay", "Duygusal ritim, aidiyet ve içsel tepki.", "Haritada duygusal ritim ve aidiyet hattını öne çıkarır.", "{sign} burcunda ve {house}. evde; {rulerSign} ({rulerPlanet}) etkisiyle {houseTheme} alanında tepki verir.")
        "MER" -> PlanetMetaUi("Merkür", "İletişim, analiz, öğrenme ve hareketlilik.", "Haritada iletişim, ticaret ve bilgi akışı hattını hızlandırır.", "{sign} burcunda ve {house}. evde; {rulerSign} ({rulerPlanet}) bağlantısıyla {houseTheme} temasını taşır.")
        "VEN" -> PlanetMetaUi("Venüs", "Değer algısı, estetik, uyum ve ilişkiler.", "Haritada çekim, estetik ve uzlaşı çizgisini güçlendirir.", "{sign} burcunda ve {house}. evde; {rulerSign} ({rulerPlanet}) etkisiyle {houseTheme} hattında denge kurar.")
        "MARS" -> PlanetMetaUi("Mars", "Efor, cesaret, rekabet ve fiziksel tempo.", "Haritada eylem, sınır koyma ve rekabet hattını yükseltir.", "{sign} burcunda ve {house}. evde; {rulerSign} ({rulerPlanet}) etkisiyle {houseTheme} için tempo üretir.")
        "JUP" -> PlanetMetaUi("Jüpiter", "Büyüme, fırsat, eğitim ve ufuk genişletme.", "Haritada genişleme, akademik ve kültürel açılım hattını destekler.", "{sign} burcunda ve {house}. evde; {rulerSign} ({rulerPlanet}) etkisiyle {houseTheme} hattını büyütür.")
        "SAT" -> PlanetMetaUi("Satürn", "Sorumluluk, yapı, disiplin ve kalıcılık.", "Haritada sınır, yapı ve sınanma eşiklerini belirginleştirir.", "{sign} burcunda ve {house}. evde; {rulerSign} ({rulerPlanet}) etkisiyle {houseTheme} alanında kalıcılık arar.")
        "URA" -> PlanetMetaUi("Uranüs", "Ani değişim, yenilik, özgürleşme ve kırılım.", "Haritada beklenmedik kırılma ve yenilik çizgisini tetikler.", "{sign} burcunda ve {house}. evde; {rulerSign} ({rulerPlanet}) etkisiyle {houseTheme} hattında değişim açar.")
        "NEP" -> PlanetMetaUi("Neptün", "Sezgi, ilham, belirsizlik ve çözülme.", "Haritada sezgi, sanat ve çözülme etkisini artırır.", "{sign} burcunda ve {house}. evde; {rulerSign} ({rulerPlanet}) etkisiyle {houseTheme} alanında ince bir ton bırakır.")
        "PLU" -> PlanetMetaUi("Plüton", "Derin dönüşüm, güç dinamikleri ve yeniden doğuş.", "Haritada köklü dönüşüm ve güç yoğunluğu hattını çalıştırır.", "{sign} burcunda ve {house}. evde; {rulerSign} ({rulerPlanet}) etkisiyle {houseTheme} hattını dönüştürür.")
        else -> PlanetMetaUi(norm, planetMeaning(norm), planetMeaning(norm), "{sign} burcunda ve {house}. evde; {rulerSign} ({rulerPlanet}) etkisiyle {houseTheme} hattında çalışır.")
    }
    return runCatching {
        val method = repo.javaClass.methods.firstOrNull {
            it.name in listOf("planetInfo", "getPlanet", "getPlanetInfo", "planet") && it.parameterCount == 1
        } ?: return@runCatching fallback
        val obj = method.invoke(repo, norm) ?: return@runCatching fallback
        val name = readStrProp(obj, "name") ?: fallback.name
        val meaning = readStrProp(obj, "meaning") ?: fallback.meaning
        val mapEffect = readStrProp(obj, "mapEffect") ?: fallback.mapEffect
        val tpl = readStrProp(obj, "effectTemplate") ?: fallback.effectTemplate
        PlanetMetaUi(name, meaning, mapEffect, tpl)
    }.getOrElse { fallback }
}

private fun formatPlanetEffectSafe(
    repo: AstroKnowledgeRepository,
    code: String,
    signName: String,
    house: Int
): String {
    val norm = normalizeAstroFilter(code)
    val meta = resolvePlanetMeta(repo, norm)
    val houseTheme = when (house) {
        10, 9, 11 -> "10. Ev — Kariyer, görünürlük ve otorite"
        4, 3, 5 -> "4. Ev — Ev, aile ve kökler"
        1, 12, 2 -> "1. Ev — Beden, dış görünüm ve inisiyatif"
        else -> "7. Ev — İkili ilişkiler ve ortaklıklar"
    }
    val (rulerSign, rulerPlanet) = when (norm) {
        "SUN" -> "Aslan" to "Güneş"
        "MOON" -> "Yengeç" to "Ay"
        "MER" -> "İkizler" to "Merkür"
        "VEN" -> "Terazi" to "Venüs"
        "MARS" -> "Koç" to "Mars"
        "JUP" -> "Yay" to "Jüpiter"
        "SAT" -> "Oğlak" to "Satürn"
        "URA" -> "Kova" to "Uranüs"
        "NEP" -> "Balık" to "Neptün"
        "PLU" -> "Akrep" to "Plüton"
        else -> defaultSignForAngle(angleForHouse(house)) to defaultRulerForAngle(angleForHouse(house))
    }
    return meta.effectTemplate
        .replace("{sign}", signName)
        .replace("{house}", house.toString())
        .replace("{rulerSign}", rulerSign)
        .replace("{rulerPlanet}", rulerPlanet)
        .replace("{houseTheme}", houseTheme)
}

private fun readStrProp(target: Any, propName: String): String? {
    return runCatching {
        val getter = target.javaClass.methods.firstOrNull {
            it.name == "get" + propName.replaceFirstChar { c -> c.uppercaseChar() } && it.parameterCount == 0
        }
        if (getter != null) return@runCatching getter.invoke(target)?.toString()
        val field = target.javaClass.declaredFields.firstOrNull { it.name == propName }
        field?.isAccessible = true
        field?.get(target)?.toString()
    }.getOrNull()
}
