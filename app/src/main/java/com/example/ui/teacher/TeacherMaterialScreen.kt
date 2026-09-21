package com.example.ui.teacher

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DataProvider
import com.example.model.MaterialType
import com.example.ui.theme.*

@Composable
fun TeacherMaterialScreen(
  modifier: Modifier = Modifier
) {
  var selectedCategory by remember { mutableStateOf("Semua") }
  val materials = DataProvider.materials

  val categories = listOf("Semua", "Pedoman Guru", "Video Tahsin", "Buku Panduan", "Materi Qur'an")
  val filteredMaterials = if (selectedCategory == "Semua") {
    materials
  } else {
    materials.filter { it.category == selectedCategory }
  }

  var openedMaterialTitle by remember { mutableStateOf<String?>(null) }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(AppBackground),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // Header
    item {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = "Materi & Sumber Belajar",
          fontSize = 20.sp,
          fontWeight = FontWeight.Bold,
          color = TextPrimary
        )
        Text(
          text = "Modul resmi dan pedoman KBM yang disediakan Administrator",
          fontSize = 12.sp,
          color = TextSecondary
        )
      }
    }

    // Category Filter Chips
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        categories.take(3).forEach { cat ->
          val isSel = selectedCategory == cat
          FilterChip(
            selected = isSel,
            onClick = { selectedCategory = cat },
            label = { Text(cat, fontSize = 12.sp) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = IslamicGreenPrimary,
              selectedLabelColor = Color.White
            )
          )
        }
      }
    }

    // Material Cards List (#23)
    items(filteredMaterials) { mat ->
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("material_card_${mat.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = AppSurface),
        border = BorderStroke(1.dp, BorderSubtle)
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Surface(
              color = when (mat.type) {
                MaterialType.VIDEO -> Color(0xFFFEE2E2)
                MaterialType.PDF -> Color(0xFFEFF6FF)
                MaterialType.IQRA_GUIDE -> EmeraldLight
                MaterialType.LINK -> Color(0xFFF3E8FF)
              },
              shape = RoundedCornerShape(6.dp)
            ) {
              Text(
                text = mat.type.label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = when (mat.type) {
                  MaterialType.VIDEO -> Color(0xFFDC2626)
                  MaterialType.PDF -> Color(0xFF2563EB)
                  MaterialType.IQRA_GUIDE -> IslamicGreenDark
                  MaterialType.LINK -> Color(0xFF7C3AED)
                },
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
              )
            }

            Text(
              text = mat.category,
              fontSize = 11.sp,
              color = TextSecondary,
              fontWeight = FontWeight.Medium
            )
          }

          Text(
            text = mat.title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
          )

          Text(
            text = mat.description,
            fontSize = 12.sp,
            color = TextSecondary,
            lineHeight = 17.sp
          )

          Divider(color = BorderSubtle, thickness = 0.5.dp)

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Hanya dapat diakses (Read-only)",
              fontSize = 11.sp,
              color = TextMuted
            )

            Button(
              onClick = { openedMaterialTitle = mat.title },
              colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
              shape = RoundedCornerShape(8.dp),
              contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
              Icon(
                imageVector = if (mat.type == MaterialType.PDF) Icons.Default.PictureAsPdf else Icons.Default.OpenInNew,
                contentDescription = null,
                modifier = Modifier.size(14.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = if (mat.type == MaterialType.PDF) "Lihat PDF" else "Buka Materi",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }
      }
    }
  }

  // Preview Dialog
  if (openedMaterialTitle != null) {
    AlertDialog(
      onDismissRequest = { openedMaterialTitle = null },
      title = { Text(openedMaterialTitle!!, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
      text = {
        Text("Modul materi sedang dibuka melalui viewer interaktif sekolah. Standar kurikulum IQRAapp tervalidasi.")
      },
      confirmButton = {
        Button(
          onClick = { openedMaterialTitle = null },
          colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary)
        ) {
          Text("Tutup", fontWeight = FontWeight.Bold)
        }
      }
    )
  }
}
