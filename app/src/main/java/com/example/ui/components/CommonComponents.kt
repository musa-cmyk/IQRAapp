package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.theme.*

@Composable
fun StatusBadge(
  text: String,
  statusType: String, // "LANJUT", "ULANG", "HADIR", "IZIN", "SAKIT", "ALPHA", "ACTIVE", "PENDING", "REJECTED", "INACTIVE", "DRAFT", "FINAL", "CLOSED"
  modifier: Modifier = Modifier
) {
  val (bg, fg) = when (statusType.uppercase()) {
    "LANJUT", "HADIR", "ACTIVE", "FINAL" -> StatusLanjutBg to StatusLanjut
    "ULANG", "PENDING", "DRAFT" -> StatusUlangBg to StatusUlang
    "IZIN" -> StatusIzinBg to StatusIzin
    "SAKIT" -> StatusSakitBg to StatusSakit
    "ALPHA", "REJECTED" -> StatusAlphaBg to StatusAlpha
    else -> Color(0xFFF1F5F9) to Color(0xFF64748B)
  }

  Surface(
    color = bg,
    shape = RoundedCornerShape(6.dp),
    modifier = modifier
  ) {
    Text(
      text = text,
      color = fg,
      fontSize = 11.sp,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      letterSpacing = 0.5.sp
    )
  }
}

@Composable
fun AttendanceSegmentedControl(
  selected: AttendanceStatus,
  onSelected: (AttendanceStatus) -> Unit,
  modifier: Modifier = Modifier
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .height(52.dp)
      .background(Color(0xFFF1F5F9), RoundedCornerShape(12.dp))
      .padding(4.dp),
    horizontalArrangement = Arrangement.spacedBy(4.dp)
  ) {
    AttendanceStatus.values().forEach { status ->
      val isSelected = selected == status
      val (bg, fg) = if (isSelected) {
        when (status) {
          AttendanceStatus.HADIR -> StatusHadir to Color.White
          AttendanceStatus.IZIN -> StatusIzin to Color.White
          AttendanceStatus.SAKIT -> StatusSakit to Color.White
          AttendanceStatus.ALPHA -> StatusAlpha to Color.White
        }
      } else {
        Color.Transparent to TextSecondary
      }

      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight()
          .clip(RoundedCornerShape(8.dp))
          .background(bg)
          .clickable { onSelected(status) }
          .testTag("att_btn_${status.name.lowercase()}"),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = status.label,
          color = fg,
          fontSize = 14.sp,
          fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )
      }
    }
  }
}

@Composable
fun ResultSegmentedControl(
  selected: ResultStatus,
  onSelected: (ResultStatus) -> Unit,
  modifier: Modifier = Modifier
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .height(54.dp)
      .background(Color(0xFFF1F5F9), RoundedCornerShape(12.dp))
      .padding(4.dp),
    horizontalArrangement = Arrangement.spacedBy(6.dp)
  ) {
    val lanjutSelected = selected == ResultStatus.LANJUT
    Box(
      modifier = Modifier
        .weight(1f)
        .fillMaxHeight()
        .clip(RoundedCornerShape(10.dp))
        .background(if (lanjutSelected) StatusLanjut else Color.Transparent)
        .clickable { onSelected(ResultStatus.LANJUT) }
        .testTag("result_lanjut"),
      contentAlignment = Alignment.Center
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(
          Icons.Default.CheckCircle,
          contentDescription = null,
          tint = if (lanjutSelected) Color.White else StatusLanjut,
          modifier = Modifier.size(18.dp)
        )
        Text(
          text = "LANJUT",
          color = if (lanjutSelected) Color.White else TextPrimary,
          fontWeight = FontWeight.Bold,
          fontSize = 15.sp
        )
      }
    }

    val ulangSelected = selected == ResultStatus.ULANG
    Box(
      modifier = Modifier
        .weight(1f)
        .fillMaxHeight()
        .clip(RoundedCornerShape(10.dp))
        .background(if (ulangSelected) StatusUlang else Color.Transparent)
        .clickable { onSelected(ResultStatus.ULANG) }
        .testTag("result_ulang"),
      contentAlignment = Alignment.Center
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(
          Icons.Default.Refresh,
          contentDescription = null,
          tint = if (ulangSelected) Color.White else StatusUlang,
          modifier = Modifier.size(18.dp)
        )
        Text(
          text = "ULANG",
          color = if (ulangSelected) Color.White else TextPrimary,
          fontWeight = FontWeight.Bold,
          fontSize = 15.sp
        )
      }
    }
  }
}

@Composable
fun GradeChipSelector(
  label: String,
  selectedGrade: String,
  onGradeSelected: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = label,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        color = TextPrimary
      )
      val description = when (selectedGrade) {
        "A" -> "Sangat Baik"
        "B" -> "Baik"
        "C" -> "Cukup"
        "D" -> "Perlu Bimbingan"
        else -> ""
      }
      Text(
        text = "$selectedGrade ($description)",
        fontSize = 12.sp,
        color = TextSecondary,
        fontWeight = FontWeight.Medium
      )
    }

    Spacer(modifier = Modifier.height(8.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      listOf("A", "B", "C", "D").forEach { grade ->
        val isSelected = selectedGrade == grade
        val color = when (grade) {
          "A" -> GradeA
          "B" -> GradeB
          "C" -> GradeC
          "D" -> GradeD
          else -> IslamicGreenPrimary
        }

        Surface(
          onClick = { onGradeSelected(grade) },
          shape = RoundedCornerShape(10.dp),
          color = if (isSelected) color else Color(0xFFF8FAFC),
          border = BorderStroke(
            1.dp,
            if (isSelected) color else BorderSubtle
          ),
          modifier = Modifier
            .weight(1f)
            .height(44.dp)
            .testTag("grade_chip_$grade")
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = grade,
              fontWeight = FontWeight.Bold,
              fontSize = 16.sp,
              color = if (isSelected) Color.White else TextPrimary
            )
          }
        }
      }
    }
  }
}

/**
 * Kartu ringkasan angka. Agar tinggi kartu dalam satu baris sama, beri Row
 * `height(IntrinsicSize.Min)` dan kartu `fillMaxHeight()`.
 *
 * @param iconAboveTitle ikon di atas judul, untuk kartu sempit (tiga kolom).
 */
@Composable
fun StatCard(
  title: String,
  value: String,
  subtitle: String? = null,
  icon: ImageVector,
  iconTint: Color = IslamicGreenPrimary,
  iconBg: Color = EmeraldLight,
  modifier: Modifier = Modifier,
  iconAboveTitle: Boolean = false,
  onClick: (() -> Unit)? = null
) {
  Card(
    modifier = modifier
      .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = AppSurface),
    border = BorderStroke(1.dp, BorderSubtle),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
  ) {
    Column(
      modifier = Modifier.fillMaxHeight().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      // weight: bagian judul mengisi sisa tinggi, jadi angka antar kartu tetap sejajar.
      if (iconAboveTitle) {
        Column(
          modifier = Modifier.fillMaxWidth().weight(1f),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          StatCardIcon(icon, iconTint, iconBg)
          StatCardTitle(title)
        }
      } else {
        Row(
          modifier = Modifier.fillMaxWidth().weight(1f),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          StatCardTitle(title, Modifier.weight(1f))
          StatCardIcon(icon, iconTint, iconBg)
        }
      }

      Text(
        text = value,
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        color = TextPrimary
      )

      if (subtitle != null) {
        Text(
          text = subtitle,
          fontSize = 11.sp,
          color = TextSecondary
        )
      }
    }
  }
}

@Composable
private fun StatCardTitle(title: String, modifier: Modifier = Modifier) {
  Text(
    text = title,
    fontSize = 12.sp,
    color = TextSecondary,
    fontWeight = FontWeight.Medium,
    modifier = modifier
  )
}

@Composable
private fun StatCardIcon(icon: ImageVector, tint: Color, background: Color) {
  Box(
    modifier = Modifier
      .size(32.dp)
      .background(background, RoundedCornerShape(8.dp))
      .testTag("stat_card_icon"),
    contentAlignment = Alignment.Center
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = tint,
      modifier = Modifier.size(18.dp)
    )
  }
}

@Composable
fun ProgressBarCustom(
  completed: Int,
  total: Int,
  modifier: Modifier = Modifier
) {
  val ratio = if (total > 0) completed.toFloat() / total.toFloat() else 0f
  val percentage = (ratio * 100).toInt()

  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Text(
        text = "$completed / $total siswa sudah tercatat",
        fontSize = 13.sp,
        color = TextPrimary,
        fontWeight = FontWeight.SemiBold
      )
      Text(
        text = "$percentage%",
        fontSize = 13.sp,
        color = IslamicGreenPrimary,
        fontWeight = FontWeight.Bold
      )
    }

    Spacer(modifier = Modifier.height(6.dp))

    LinearProgressIndicator(
      progress = { ratio.coerceIn(0f, 1f) },
      modifier = Modifier
        .fillMaxWidth()
        .height(8.dp)
        .clip(RoundedCornerShape(4.dp)),
      color = EmeraldSecondary,
      trackColor = Color(0xFFE2E8F0)
    )
  }
}

@Composable
fun StudentAvatar(
  name: String,
  size: Dp = 44.dp,
  modifier: Modifier = Modifier
) {
  val initials = name.split(" ")
    .take(2)
    .mapNotNull { it.firstOrNull()?.uppercase() }
    .joinToString("")
    .ifEmpty { "S" }

  Box(
    modifier = modifier
      .size(size)
      .background(EmeraldLight, CircleShape)
      .border(1.dp, EmeraldBorder, CircleShape),
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = initials,
      fontSize = (size.value * 0.38f).sp,
      fontWeight = FontWeight.Bold,
      color = IslamicGreenDark
    )
  }
}

@Composable
fun EmptyStateCard(
  title: String,
  description: String,
  icon: ImageVector = Icons.Outlined.FolderOpen,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = AppSurface),
    border = BorderStroke(1.dp, BorderSubtle)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      Box(
        modifier = Modifier
          .size(56.dp)
          .background(Color(0xFFF1F5F9), CircleShape),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = TextMuted,
          modifier = Modifier.size(28.dp)
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

      Text(
        text = title,
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        color = TextPrimary,
        textAlign = TextAlign.Center
      )

      Spacer(modifier = Modifier.height(6.dp))

      Text(
        text = description,
        fontSize = 13.sp,
        color = TextSecondary,
        textAlign = TextAlign.Center,
        lineHeight = 18.sp
      )

      if (actionLabel != null && onAction != null) {
        Spacer(modifier = Modifier.height(18.dp))
        Button(
          onClick = onAction,
          colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
          shape = RoundedCornerShape(10.dp)
        ) {
          Text(text = actionLabel, fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
fun ErrorStateBanner(
  message: String,
  onRetry: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(12.dp),
    colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
    border = BorderStroke(1.dp, Color(0xFFFECACA))
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Icon(
        imageVector = Icons.Default.ErrorOutline,
        contentDescription = null,
        tint = StatusAlpha,
        modifier = Modifier.size(22.dp)
      )

      Text(
        text = message,
        fontSize = 13.sp,
        color = Color(0xFF991B1B),
        modifier = Modifier.weight(1f)
      )

      if (onRetry != null) {
        TextButton(
          onClick = onRetry,
          colors = ButtonDefaults.textButtonColors(contentColor = StatusAlpha)
        ) {
          Text("Coba Lagi", fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
      }
    }
  }
}

@Composable
fun SkeletonPlaceholder(
  modifier: Modifier = Modifier,
  shape: RoundedCornerShape = RoundedCornerShape(8.dp)
) {
  Box(
    modifier = modifier
      .background(Color(0xFFE2E8F0), shape)
  )
}
