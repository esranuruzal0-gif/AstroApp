package com.example.astroapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.astroapp.domain.data.TurkeyCities
import com.example.astroapp.domain.engine.InterpretationEngine
import com.example.astroapp.domain.engine.NatalChartEngine
import com.example.astroapp.domain.model.BirthInput
import com.example.astroapp.domain.model.NatalChart
import com.example.astroapp.ui.theme.AstroAppTheme
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AstroAppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AstroHomeScreen()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AstroHomeScreen() {
    val cities = remember { TurkeyCities.all }

    var dateText by remember { mutableStateOf("01.01.2000") }
    var timeText by remember { mutableStateOf("15:00") }
    var selectedCity by remember {
        mutableStateOf(cities.firstOrNull { it.name == "İstanbul" } ?: cities.first())
    }
    var citySearchQuery by remember { mutableStateOf("") }
    var showCitySheet by remember { mutableStateOf(false) }
    var chart by remember { mutableStateOf<NatalChart?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val filteredCities = remember(citySearchQuery, cities) {
        val q = normalizeTurkish(citySearchQuery)
        if (q.isBlank()) cities
        else cities.filter { normalizeTurkish(it.name).contains(q) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "AstroApp",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Doğum Haritası ve Yorum Motoru (${cities.size} İl)",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(16.dp))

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
                .height(56.dp)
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

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = {
                try {
                    val dParts = dateText.trim().split(".")
                    val tParts = timeText.trim().split(":")
                    val birthInput = BirthInput(
                        date = LocalDate.of(dParts[2].toInt(), dParts[1].toInt(), dParts[0].toInt()),
                        time = LocalTime.of(tParts[0].toInt(), tParts[1].toInt()),
                        city = selectedCity
                    )
                    chart = NatalChartEngine.calculate(birthInput)
                    errorMessage = null
                } catch (_: Exception) {
                    errorMessage = "Lütfen tarihi GG.AA.YYYY ve saati SS:DD biçiminde gir."
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Haritamı Hesapla")
        }

        errorMessage?.let {
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = it, color = MaterialTheme.colorScheme.error)
        }

        Spacer(modifier = Modifier.height(16.dp))

        chart?.let { result ->
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(result.positions) { pos ->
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
                    label = { Text("İl ara (örn. Kütahya, Burdur)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    items(filteredCities, key = { it.name }) { city ->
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

private fun normalizeTurkish(text: String): String = text
    .lowercase(Locale("tr", "TR"))
    .replace('ç', 'c')
    .replace('ğ', 'g')
    .replace('ı', 'i')
    .replace('i', 'i')
    .replace('ö', 'o')
    .replace('ş', 's')
    .replace('ü', 'u')
    .trim()
