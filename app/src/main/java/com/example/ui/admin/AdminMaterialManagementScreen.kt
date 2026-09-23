package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.firestore.MaterialDocStatus
import com.example.model.firestore.MaterialDocType
import com.example.model.firestore.MaterialDocument
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminMaterialManagementScreen(
  modifier: Modifier = Modifier,
  viewModel: AdminMaterialViewModel = remember { AdminMaterialViewModel() }
) {
  val uiState by viewModel.uiState.collectAsState()
  var materialToDelete by remember { mutableStateOf<MaterialDocument?>(null) }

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
        // Top Header
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Manajemen Materi Pembelajaran",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
              )
              Text(
                text = "Kelola modul, video, dan panduan KBM (${uiState.materials.size} materi)",
                fontSize = 12.sp,
                color = TextSecondary
              )
            }

            Button(
              onClick = { viewModel.openCreateDialog() },
              colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.testTag("btn_add_material")
            ) {
              Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Tambah", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
          }
        }

        // Messages
        if (uiState.errorMessage != null) {
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(10.dp),
              colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
              border = BorderStroke(1.dp, Color(0xFFFCA5A5))
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(Icons.Default.Error, contentDescription = null, tint = StatusAlpha)
                Text(
                  text = uiState.errorMessage!!,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Medium,
                  color = StatusAlpha,
                  modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { viewModel.clearMessages() }, modifier = Modifier.size(24.dp)) {
                  Icon(Icons.Default.Close, contentDescription = "Tutup", tint = StatusAlpha, modifier = Modifier.size(16.dp))
                }
              }
            }
          }
        }

        if (uiState.successMessage != null) {
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(10.dp),
              colors = CardDefaults.cardColors(containerColor = EmeraldLight),
              border = BorderStroke(1.dp, EmeraldBorder)
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = IslamicGreenPrimary)
                Text(
                  text = uiState.successMessage!!,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Bold,
                  color = IslamicGreenDark,
                  modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { viewModel.clearMessages() }, modifier = Modifier.size(24.dp)) {
                  Icon(Icons.Default.Close, contentDescription = "Tutup", tint = IslamicGreenDark, modifier = Modifier.size(16.dp))
                }
              }
            }
          }
        }

        // Empty state
        if (uiState.materials.isEmpty()) {
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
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
                Icon(Icons.Default.LibraryBooks, contentDescription = null, tint = TextMuted, modifier = Modifier.size(40.dp))
                Text(
                  text = "Belum ada materi pembelajaran yang terdaftar.",
                  fontSize = 14.sp,
                  color = TextSecondary
                )
              }
            }
          }
        } else {
          items(uiState.materials, key = { it.id }) { mat ->
            AdminMaterialCard(
              material = mat,
              onEdit = { viewModel.openEditDialog(mat) },
              onDelete = { materialToDelete = mat }
            )
          }
        }
      }
    }

    // Material Form Dialog (Create / Edit)
    if (uiState.showDialog) {
      MaterialFormDialog(
        editingMaterial = uiState.editingMaterial,
        isSaving = uiState.isSaving,
        onDismiss = { viewModel.dismissDialog() },
        onSave = { id, title, desc, cat, type, url, status, order ->
          viewModel.saveMaterial(id, title, desc, cat, type, url, status, order)
        }
      )
    }

    // Delete Confirmation Dialog
    if (materialToDelete != null) {
      AlertDialog(
        onDismissRequest = { materialToDelete = null },
        title = { Text("Hapus Materi", fontWeight = FontWeight.Bold) },
        text = {
          Text("Apakah Anda yakin ingin menghapus materi \"${materialToDelete!!.title}\"? Tindakan ini tidak dapat dibatalkan.")
        },
        confirmButton = {
          Button(
            onClick = {
              val id = materialToDelete!!.id
              materialToDelete = null
              viewModel.deleteMaterial(id)
            },
            colors = ButtonDefaults.buttonColors(containerColor = StatusAlpha)
          ) {
            Text("Hapus", fontWeight = FontWeight.Bold)
          }
        },
        dismissButton = {
          OutlinedButton(onClick = { materialToDelete = null }) {
            Text("Batal")
          }
        }
      )
    }
  }
}

@Composable
private fun AdminMaterialCard(
  material: MaterialDocument,
  onEdit: () -> Unit,
  onDelete: () -> Unit
) {
  val typeEnum = runCatching { MaterialDocType.valueOf(material.type) }.getOrDefault(MaterialDocType.LINK)

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("admin_material_card_${material.id}"),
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
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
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
              text = material.type,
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
            text = "Urutan: ${material.order}",
            fontSize = 11.sp,
            color = TextMuted
          )
        }

        StatusBadge(
          text = material.status,
          statusType = material.status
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

      Text(
        text = "Kategori: ${material.category}  •  URL: ${material.url}",
        fontSize = 11.sp,
        color = TextSecondary
      )

      HorizontalDivider(color = BorderSubtle, thickness = 0.5.dp)

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
      ) {
        OutlinedButton(
          onClick = onEdit,
          shape = RoundedCornerShape(8.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier.testTag("btn_edit_material_${material.id}")
        ) {
          Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Ubah", fontSize = 12.sp)
        }

        Spacer(modifier = Modifier.width(8.dp))

        IconButton(
          onClick = onDelete,
          modifier = Modifier.testTag("btn_delete_material_${material.id}")
        ) {
          Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = StatusAlpha)
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MaterialFormDialog(
  editingMaterial: MaterialDocument?,
  isSaving: Boolean,
  onDismiss: () -> Unit,
  onSave: (id: String?, title: String, desc: String, cat: String, type: String, url: String, status: String, order: Int) -> Unit
) {
  var title by remember { mutableStateOf(editingMaterial?.title ?: "") }
  var description by remember { mutableStateOf(editingMaterial?.description ?: "") }
  var category by remember { mutableStateOf(editingMaterial?.category ?: "Pedoman Guru") }
  var type by remember { mutableStateOf(editingMaterial?.type ?: MaterialDocType.PDF.name) }
  var url by remember { mutableStateOf(editingMaterial?.url ?: "") }
  var status by remember { mutableStateOf(editingMaterial?.status ?: MaterialDocStatus.PUBLISHED.name) }
  var orderText by remember { mutableStateOf((editingMaterial?.order ?: 1).toString()) }

  val availableTypes = listOf(
    MaterialDocType.PDF.name,
    MaterialDocType.VIDEO.name,
    MaterialDocType.LINK.name,
    MaterialDocType.IQRA_GUIDE.name
  )
  val availableStatuses = listOf(
    MaterialDocStatus.PUBLISHED.name,
    MaterialDocStatus.DRAFT.name
  )

  AlertDialog(
    onDismissRequest = { if (!isSaving) onDismiss() },
    title = {
      Text(
        text = if (editingMaterial == null) "Tambah Materi Baru" else "Ubah Materi",
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp
      )
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Judul Materi") },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("input_material_title"),
          singleLine = true
        )

        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Deskripsi") },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("input_material_description"),
          minLines = 2
        )

        OutlinedTextField(
          value = category,
          onValueChange = { category = it },
          label = { Text("Kategori (mis. Pedoman Guru, Video Tahsin)") },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("input_material_category"),
          singleLine = true
        )

        // Type Selector
        Text("Tipe Materi:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          availableTypes.forEach { t ->
            FilterChip(
              selected = type == t,
              onClick = { type = t },
              label = { Text(t, fontSize = 10.sp) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = IslamicGreenPrimary,
                selectedLabelColor = Color.White
              )
            )
          }
        }

        OutlinedTextField(
          value = url,
          onValueChange = { url = it },
          label = { Text("URL Materi (harus diawali http:// atau https://)") },
          placeholder = { Text("https://example.com/modul.pdf") },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("input_material_url"),
          singleLine = true
        )

        // Status Selector (DRAFT / PUBLISHED)
        Text("Status Publikasi:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          availableStatuses.forEach { st ->
            FilterChip(
              selected = status == st,
              onClick = { status = st },
              label = { Text(st, fontSize = 11.sp) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = if (st == MaterialDocStatus.PUBLISHED.name) IslamicGreenPrimary else StatusDraft,
                selectedLabelColor = Color.White
              )
            )
          }
        }

        OutlinedTextField(
          value = orderText,
          onValueChange = { orderText = it },
          label = { Text("Urutan Tampilan (Angka)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("input_material_order"),
          singleLine = true
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val orderInt = orderText.toIntOrNull() ?: 1
          onSave(editingMaterial?.id, title, description, category, type, url, status, orderInt)
        },
        enabled = !isSaving,
        colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
        modifier = Modifier.testTag("btn_save_material")
      ) {
        if (isSaving) {
          CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
        } else {
          Text("Simpan", fontWeight = FontWeight.Bold)
        }
      }
    },
    dismissButton = {
      OutlinedButton(
        onClick = onDismiss,
        enabled = !isSaving,
        modifier = Modifier.testTag("btn_cancel_material")
      ) {
        Text("Batal")
      }
    }
  )
}
