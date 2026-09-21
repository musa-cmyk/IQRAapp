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
import com.example.data.DataProvider
import com.example.model.AuditLog
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.*

@Composable
fun AdminAuditLogScreen(
  modifier: Modifier = Modifier
) {
  var searchQuery by remember { mutableStateOf("") }
  var selectedRoleFilter by remember { mutableStateOf("Semua") }
  val logs = DataProvider.auditLogs

  val filteredLogs = logs.filter { log ->
    val matchSearch = log.actor.contains(searchQuery, ignoreCase = true) ||
      log.action.contains(searchQuery, ignoreCase = true) ||
      log.entity.contains(searchQuery, ignoreCase = true) ||
      log.details.contains(searchQuery, ignoreCase = true)
    val matchRole = if (selectedRoleFilter == "Semua") true else log.role == selectedRoleFilter
    matchSearch && matchRole
  }

  var selectedLogForDetail by remember { mutableStateOf<AuditLog?>(null) }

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
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("Cari pelaku, aksi, atau entitas log...") },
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
          val isSel = selectedRoleFilter == role
          FilterChip(
            selected = isSel,
            onClick = { selectedRoleFilter = role },
            label = { Text(role, fontSize = 12.sp) }
          )
        }
      }
    }

    // Log list (#35)
    if (filteredLogs.isEmpty()) {
      item {
        EmptyStateCard(
          title = "Log Tidak Ditemukan",
          description = "Tidak ada rekaman jejak aktivitas yang sesuai dengan kata kunci."
        )
      }
    } else {
      items(filteredLogs) { log ->
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .clickable { selectedLogForDetail = log },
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
                color = if (log.role == "Admin") Color(0xFFEFF6FF) else EmeraldLight,
                shape = RoundedCornerShape(4.dp)
              ) {
                Text(
                  text = "${log.role.uppercase()} • ${log.actor}",
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  color = if (log.role == "Admin") Color(0xFF1D4ED8) else IslamicGreenDark,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
              }

              Text(
                text = log.timestamp,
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

            Text(
              text = "Entitas: ${log.entity}",
              fontSize = 12.sp,
              color = TextSecondary
            )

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

  // Detail Modal without raw JSON clutter (#35)
  if (selectedLogForDetail != null) {
    val l = selectedLogForDetail!!
    AlertDialog(
      onDismissRequest = { selectedLogForDetail = null },
      title = { Text("Detail Jejak Aktivitas", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Waktu: ${l.timestamp}", fontSize = 12.sp, color = TextSecondary)
          Text("Pelaku: ${l.actor} (${l.role})", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
          Text("Tipe Aksi: ${l.action}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = IslamicGreenDark)
          Text("Target Entitas: ${l.entity}", fontSize = 12.sp, color = TextSecondary)
          Divider()
          Text("Catatan Perubahan:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
          Surface(
            color = Color(0xFFF1F5F9),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(l.details, fontSize = 12.sp, modifier = Modifier.padding(10.dp), color = TextPrimary)
          }
        }
      },
      confirmButton = {
        Button(
          onClick = { selectedLogForDetail = null },
          colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary)
        ) {
          Text("Tutup", fontWeight = FontWeight.Bold)
        }
      }
    )
  }
}
