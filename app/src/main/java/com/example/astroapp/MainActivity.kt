package com.example.astroapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.astroapp.domain.engine.NatalChartEngine
import com.example.astroapp.domain.model.BirthInput
import com.example.astroapp.domain.model.TurkeyCities
import java.time.LocalDate
import java.time.LocalTime

/** Commit 1: sadece motoru doğrulayan geçici ekran. UI commit 3'te gelecek. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) { EngineSmokeTest() }
            }
        }
    }
}

@Composable
private fun EngineSmokeTest() {
    val chart = remember {
        NatalChartEngine.calculate(
            BirthInput(LocalDate.of(2000, 1, 1), LocalTime.of(15, 0), TurkeyCities.all.first())
        )
    }
    LazyColumn(contentPadding = PaddingValues(16.dp)) {
        item { Text("Motor hazır – 01.01.2000 15:00, İstanbul", style = MaterialTheme.typography.titleMedium) }
        items(chart.positions) { p ->
            Text("${p.point.trName}: ${p.degree}° ${p.sign.trName} – ${p.house}. ev")
        }
    }
}
