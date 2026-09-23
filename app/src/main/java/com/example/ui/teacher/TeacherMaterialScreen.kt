package com.example.ui.teacher

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.firestore.MaterialDocType
import com.example.model.firestore.MaterialDocument
import com.example.ui.theme.*

@Composable
fun TeacherMaterialScreen(
  modifier: Modifier = Modifier,
  viewModel: TeacherMaterialViewModel = remember { TeacherMaterialViewModel() }
) {
  val uiState by viewModel.uiState.collectAsState()
  val context = LocalContext.current
  var openErrorMessage by remember { mutableStateOf<String?>(null) }

  val filteredMaterials = if (uiState.selectedCategory == "Semua") {
    uiState.materials
  } else {
    uiState.materials.filter { it.category.equals(uiState.selectedCategory, ignoreCase = true) }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(AppBackground)
  ) {
    if (uiState.isLoading) {
      Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
      ) {
        CircularProgressIndicator(color = IslamicGreenPrimary)
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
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
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            uiState.categories.forEach { cat ->
              val isSel = uiState.selectedCategory == cat
              FilterChip(
                selected = isSel,
                onClick = { viewModel.selectCategory(cat) },
                label = { Text(cat, fontSize = 12.sp) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = IslamicGreenPrimary,
                  selectedLabelColor = Color.White
                )
              )
            }
          }
        }

        // Empty state when no materials exist
        if (filteredMaterials.isEmpty()) {
          item {
            Card(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp),
              shape = RoundedCornerShape(12.dp),
              colors = CardDefaults.cardColors(containerColor = AppSurface),
              border = BorderStroke(1.dp, BorderSubtle)
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.MenuBook,
                  contentDescription = null,
                  tint = TextMuted,
                  modifier = Modifier.size(40.dp)
                )
                Text(
                  text = "Belum ada materi yang dipublikasikan.",
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Medium,
                  color = TextSecondary
                )
              }
            }
          }
        } else {
          // Material Cards List
          items(filteredMaterials, key = { it.id }) { mat ->
            MaterialItemCard(
              material = mat,
              onOpenMaterial = {
                try {
                  val trimmedUrl = mat.url.trim()
                  if (trimmedUrl.isBlank()) {
                    openErrorMessage = "Tautan materi tidak tersedia."
                    return@MaterialItemCard
                  }
                  val uri = Uri.parse(trimmedUrl)
                  val scheme = uri.scheme?.lowercase()
                  if (scheme != "http" && scheme != "https") {
                    openErrorMessage = "Tautan materi tidak valid: URL harus diawali http:// atau https://"
                    return@MaterialItemCard
                  }
                  val intent = Intent(Intent.ACTION_VIEW, uri)
                  context.startActivity(intent)
                } catch (e: Exception) {
                  openErrorMessage = "Gagal membuka materi: Tautan tidak valid atau tidak ada aplikasi untuk membukanya."
                }
              }
            )
          }
        }
      }
    }

    // Error Dialog if URL cannot be opened
    if (openErrorMessage != null) {
      AlertDialog(
        onDismissRequest = { openErrorMessage = null },
        title = {
          Text(
            text = "Gagal Membuka Materi",
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
          )
        },
        text = {
          Text(
            text = openErrorMessage!!,
            fontSize = 14.sp,
            color = TextSecondary
          )
        },
        confirmButton = {
          Button(
            onClick = { openErrorMessage = null },
            colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary)
          ) {
            Text("Tutup", fontWeight = FontWeight.Bold)
          }
        }
      )
    }
  }
}

@Composable
private fun MaterialItemCard(
  material: MaterialDocument,
  onOpenMaterial: () -> Unit
) {
  val typeEnum = runCatching { MaterialDocType.valueOf(material.type) }.getOrDefault(MaterialDocType.LINK)

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("material_card_${material.id}"),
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
          color = when (typeEnum) {
            MaterialDocType.VIDEO -> Color(0xFFFEE2E2)
            MaterialDocType.PDF -> Color(0xFFEFF6FF)
            MaterialDocType.IQRA_GUIDE -> EmeraldLight
            MaterialDocType.LINK -> Color(0xFFF3E8FF)
          },
          shape = RoundedCornerShape(6.dp)
        ) {
          Text(
            text = when (typeEnum) {
              MaterialDocType.VIDEO -> "VIDEO"
              MaterialDocType.PDF -> "PDF"
              MaterialDocType.IQRA_GUIDE -> "PANDUAN IQRA"
              MaterialDocType.LINK -> "TAUTAN"
            },
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = when (typeEnum) {
              MaterialDocType.VIDEO -> Color(0xFFDC2626)
              MaterialDocType.PDF -> Color(0xFF2563EB)
              MaterialDocType.IQRA_GUIDE -> IslamicGreenDark
              MaterialDocType.LINK -> Color(0xFF7C3AED)
            },
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
          )
        }

        Text(
          text = material.category,
          fontSize = 11.sp,
          color = TextSecondary,
          fontWeight = FontWeight.Medium
        )
      }

      Text(
        text = material.title,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        color = TextPrimary
      )

      if (material.description.isNotBlank()) {
        Text(
          text = material.description,
          fontSize = 12.sp,
          color = TextSecondary,
          lineHeight = 17.sp
        )
      }

      HorizontalDivider(color = BorderSubtle, thickness = 0.5.dp)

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
          onClick = onOpenMaterial,
          colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
          shape = RoundedCornerShape(8.dp),
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
        ) {
          Icon(
            imageVector = when (typeEnum) {
              MaterialDocType.PDF -> Icons.Default.PictureAsPdf
              MaterialDocType.VIDEO -> Icons.Default.PlayArrow
              else -> Icons.Default.OpenInNew
            },
            contentDescription = null,
            modifier = Modifier.size(14.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = when (typeEnum) {
              MaterialDocType.PDF -> "Lihat PDF"
              MaterialDocType.VIDEO -> "Tonton Video"
              else -> "Buka Materi"
            },
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }
    }
  }
}
