package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

@Composable
fun SimpleBarChart(
  title: String,
  data: List<Pair<String, Int>>,
  barColor: Color = IslamicGreenPrimary,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = AppSurface),
    border = androidx.compose.foundation.BorderStroke(1.dp, BorderSubtle)
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Text(
        text = title,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        color = TextPrimary
      )

      Spacer(modifier = Modifier.height(16.dp))

      val maxVal = (data.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)

      Row(
        modifier = Modifier
          .fillMaxWidth()
          // Tinggi minimum, bukan tetap: nama hari tidak terpotong saat huruf HP diperbesar.
          .heightIn(min = 130.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
      ) {
        data.forEach { (label, value) ->
          val heightRatio = value.toFloat() / maxVal.toFloat()

          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.weight(1f)
          ) {
            Text(
              text = "$value",
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold,
              color = TextSecondary,
              maxLines = 1,
              softWrap = false
            )
            Spacer(modifier = Modifier.height(4.dp))
            Box(
              modifier = Modifier
                .width(18.dp)
                .height((heightRatio * 90).coerceAtLeast(6f).dp)
                .background(barColor, RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = label,
              fontSize = 10.sp,
              color = TextSecondary,
              // Selalu satu baris agar semua batang berdiri di garis dasar yang sama.
              maxLines = 1,
              softWrap = false
            )
          }
        }
      }
    }
  }
}

@Composable
fun StudentDevelopmentLineChart(
  title: String,
  points: List<Pair<String, Int>>, // e.g. ("10 Sep", 15), ("14 Sep", 16), ("18 Sep", 17), ("20 Sep", 18)
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = AppSurface),
    border = androidx.compose.foundation.BorderStroke(1.dp, BorderSubtle)
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = title,
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold,
          color = TextPrimary
        )
        Text(
          text = "Progres Level & Halaman",
          fontSize = 11.sp,
          color = TextSecondary
        )
      }

      Spacer(modifier = Modifier.height(16.dp))

      Canvas(
        modifier = Modifier
          .fillMaxWidth()
          .height(110.dp)
      ) {
        if (points.size < 2) return@Canvas
        val width = size.width
        val height = size.height
        val stepX = width / (points.size - 1)
        val minVal = (points.minOfOrNull { it.second } ?: 0).coerceAtLeast(0)
        val maxVal = (points.maxOfOrNull { it.second } ?: 20).coerceAtLeast(minVal + 1)
        val range = (maxVal - minVal).toFloat().coerceAtLeast(1f)

        // Draw horizontal grid lines
        for (i in 0..3) {
          val y = height * (i / 3f)
          drawLine(
            color = Color(0xFFF1F5F9),
            start = Offset(0f, y),
            end = Offset(width, y),
            strokeWidth = 1f
          )
        }

        // Draw line chart
        val path = Path()
        points.forEachIndexed { index, pair ->
          val x = index * stepX
          val normalizedY = 1f - ((pair.second - minVal) / range)
          val y = (normalizedY * (height - 30f)) + 15f
          if (index == 0) {
            path.moveTo(x, y)
          } else {
            path.lineTo(x, y)
          }
          // Draw point circle
          drawCircle(
            color = IslamicGreenPrimary,
            radius = 4.5f,
            center = Offset(x, y)
          )
          drawCircle(
            color = Color.White,
            radius = 2.5f,
            center = Offset(x, y)
          )
        }

        drawPath(
          path = path,
          color = IslamicGreenPrimary,
          style = Stroke(width = 3.5f, cap = StrokeCap.Round)
        )
      }

      Spacer(modifier = Modifier.height(8.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        points.forEach { (label, _) ->
          Text(
            text = label,
            fontSize = 10.sp,
            color = TextSecondary
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgressStageBreakdown(
  modifier: Modifier = Modifier,
  stages: List<Triple<String, Int, Color>> = emptyList()
) {
  val displayStages = if (stages.isNotEmpty()) stages else listOf(
    Triple("IQRA 1 - 2", 0, Color(0xFF38BDF8)),
    Triple("IQRA 3 - 4", 0, Color(0xFF34D399)),
    Triple("IQRA 5 - 6", 0, IslamicGreenPrimary),
    Triple("Al-Qur'an", 0, EmeraldSecondary)
  )

  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = AppSurface),
    border = androidx.compose.foundation.BorderStroke(1.dp, BorderSubtle)
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Text(
        text = "Distribusi Tahapan Siswa",
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        color = TextPrimary
      )

      Spacer(modifier = Modifier.height(12.dp))

      val total = displayStages.sumOf { it.second }

      // Horizontal multi-color bar
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(14.dp)
          .border(0.5.dp, BorderSubtle, RoundedCornerShape(7.dp))
      ) {
        if (total > 0) {
          displayStages.forEach { (_, count, color) ->
            if (count > 0) {
              val weight = count.toFloat() / total.toFloat()
              Box(
                modifier = Modifier
                  .weight(weight)
                  .fillMaxHeight()
                  .background(color)
              )
            }
          }
        } else {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .fillMaxHeight()
              .background(Color(0xFFE2E8F0))
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Turun ke baris berikutnya bila tidak muat, bukan memampatkan teks.
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        displayStages.forEach { (label, count, color) ->
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Box(
              modifier = Modifier
                .size(8.dp)
                .background(color, RoundedCornerShape(2.dp))
            )
            Text(
              text = "$label ($count)",
              fontSize = 10.sp,
              color = TextSecondary,
              maxLines = 1,
              softWrap = false
            )
          }
        }
      }
    }
  }
}
