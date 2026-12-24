package com.example.astroapp.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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
import com.example.astroapp.ui.charts.NatalWheelChart
import com.example.astroapp.ui.map.TurkeyAstroMap
import com.example.astroapp.ui.map.houseFocusText
import com.example.astroapp.ui.map.normalizeAstroFilter
import com.example.astroapp.ui.map.planetShortCode
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class AstroTab(val label: String) {
    NATAL("Doğum Haritası"),
    ASTROCARTOGRAPHY("Türkiye Astrokartografi")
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

internal fun normalizeTurkish(text: String): String = text
    .lowercase(Locale("tr", "TR"))
    .replace('ç', 'c')
    .replace('ğ', 'g')
    .replace('ı', 'i')
    .replace('ö', 'o')
    .replace('ş', 's')
    .replace('ü', 'u')
    .trim()
