package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.*
import com.example.util.DateUtils

@Composable
fun AdminAuditLogScreen(
  viewModel: AdminAuditLogViewModel = viewModel(),
  modifier: Modifier = Modifier
) {
  val uiState by viewModel.uiState.collectAsState()
  val filteredLogs = uiState.filteredLogs

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(AppBackground),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // Header (#35)
    item {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = "Audit Log & Jejak Aktivitas",
          fontSize = 20.sp,
          fontWeight = FontWeight.Bold,
          color = TextPrimary
        )
        Text(
          text = "Pencatatan riwayat setiap perubahan data secara transparan dan akuntabel",
          fontSize = 12.sp,
          color = TextSecondary
        )
      }
    }

    // Search and Filters (#35)
    item {
      OutlinedTextField(
        value = uiState.searchQuery,
        onValueChange = { viewModel.updateSearchQuery(it) },
        placeholder = { Text("Cari pelaku, aksi, entitas, atau periode...") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("search_audit_log")
      )
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        listOf("Semua", "Admin", "Guru").forEach { role ->
          val isSel = uiState.selectedRoleFilter == role
          FilterChip(
            selected = isSel,
            onClick = { viewModel.updateRoleFilter(role) },
            label = { Text(role, fontSize = 12.sp) },
            modifier = Modifier.testTag("chip_role_${role.lowercase()}")
          )
        }
      }
    }

    // Log list (#35)
    if (uiState.errorMessage != null) {
      item {
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("audit_error_card"),
          shape = RoundedCornerShape(12.dp),
          colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
          border = BorderStroke(1.dp, Color(0xFFFECACA))
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(
                Icons.Default.Warning,
                contentDescription = null,
                tint = StatusAlpha,
                modifier = Modifier.size(20.dp)
              )
              Text(
                text = "Gagal Memuat Jejak Audit",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = StatusAlpha
              )
            }
            Text(
              text = uiState.errorMessage ?: "Gagal memuat jejak audit. Silakan coba lagi.",
              fontSize = 12.sp,
              color = TextSecondary
            )
            TextButton(
              onClick = { viewModel.retry() },
              colors = ButtonDefaults.textButtonColors(contentColor = StatusAlpha),
              contentPadding = PaddingValues(0.dp),
              modifier = Modifier.testTag("btn_retry_audit")
            ) {
              Text("Coba Lagi", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
          }
        }
      }
    } else if (uiState.isLoading) {
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
          contentAlignment = Alignment.Center
        ) {
          CircularProgressIndicator(color = IslamicGreenPrimary)
        }
      }
    } else if (filteredLogs.isEmpty()) {
      item {
        EmptyStateCard(
          title = "Log Tidak Ditemukan",
          description = if (uiState.searchQuery.isNotBlank()) "Tidak ada rekaman jejak aktivitas yang sesuai dengan kata kunci."
          else "Belum ada rekaman jejak audit pada sistem."
        )
      }
    } else {
      items(filteredLogs) { log ->
        val isRoleAdmin = log.actorRole.equals("ADMIN", ignoreCase = true)
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .clickable { viewModel.selectLogForDetail(log) }
            .testTag("audit_item_${log.id}"),
          shape = RoundedCornerShape(12.dp),
          colors = CardDefaults.cardColors(containerColor = AppSurface),
          border = BorderStroke(1.dp, BorderSubtle)
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Surface(
                color = if (isRoleAdmin) Color(0xFFEFF6FF) else EmeraldLight,
                shape = RoundedCornerShape(4.dp)
              ) {
                Text(
                  text = "${log.actorRole.uppercase()} • ${log.actorId.take(12)}",
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  color = if (isRoleAdmin) Color(0xFF1D4ED8) else IslamicGreenDark,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
              }

              Text(
                text = DateUtils.formatDateTime(log.createdAt),
                fontSize = 11.sp,
                color = TextMuted
              )
            }

            Text(
              text = log.action,
              fontSize = 14.sp,
              fontWeight = FontWeight.Bold,
              color = TextPrimary
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                text = "Entitas: ${log.entityType} (${log.entityId.take(12)})",
                fontSize = 12.sp,
                color = TextSecondary
              )
              if (!log.periodId.isNullOrEmpty()) {
                Text(
                  text = "Periode: ${log.periodId}",
                  fontSize = 11.sp,
                  color = TextMuted
                )
              }
            }

            Surface(
              color = Color(0xFFF8FAF9),
              shape = RoundedCornerShape(6.dp),
              modifier = Modifier.fillMaxWidth()
            ) {
              Text(
                text = log.details,
                fontSize = 12.sp,
                color = TextPrimary,
                modifier = Modifier.padding(8.dp)
              )
            }
          }
        }
      }
    }
  }

  // Detail Modal with full information & before/after if available (#35)
  if (uiState.selectedLogForDetail != null) {
    val l = uiState.selectedLogForDetail!!
    AlertDialog(
      onDismissRequest = { viewModel.selectLogForDetail(null) },
      title = { Text("Detail Jejak Aktivitas", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Waktu: ${DateUtils.formatDateTime(l.createdAt)}", fontSize = 12.sp, color = TextSecondary)
          Text("Pelaku: ${l.actorId} (${l.actorRole})", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
          Text("Tipe Aksi: ${l.action}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = IslamicGreenDark)
          Text("Entitas: ${l.entityType} [ID: ${l.entityId}]", fontSize = 12.sp, color = TextSecondary)
          if (!l.periodId.isNullOrBlank()) {
            Text("ID Periode: ${l.periodId}", fontSize = 12.sp, color = TextSecondary)
          }
          Divider()
          Text("Catatan Perubahan:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
          Surface(
            color = Color(0xFFF1F5F9),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(l.details, fontSize = 12.sp, modifier = Modifier.padding(10.dp), color = TextPrimary)
          }

          if (!l.before.isNullOrEmpty() || !l.after.isNullOrEmpty()) {
            Divider()
            Text("Data Sebelum / Sesudah:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            if (!l.before.isNullOrEmpty()) {
              Text("Sebelum: ${l.before}", fontSize = 11.sp, color = TextSecondary)
            }
            if (!l.after.isNullOrEmpty()) {
              Text("Sesudah: ${l.after}", fontSize = 11.sp, color = IslamicGreenDark)
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = { viewModel.selectLogForDetail(null) },
          colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary)
        ) {
          Text("Tutup", fontWeight = FontWeight.Bold)
        }
      }
    )
  }
}
