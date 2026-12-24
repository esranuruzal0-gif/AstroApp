package com.example.astroapp.ui.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import com.example.astroapp.domain.model.BirthInput
import com.example.astroapp.domain.model.PlanetPosition
import kotlin.math.cos
import kotlin.math.sin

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
fun LegendChip(color: Color, label: String) {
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
