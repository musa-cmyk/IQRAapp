package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.SchoolProfile
import com.example.ui.theme.*
import java.util.Locale

/** Ajakan mengisi identitas sekolah, atau tombol untuk mengubahnya bila sudah terisi. */
@Composable
fun SchoolProfileCard(state: SchoolProfileUiState, onEdit: () -> Unit) {
  if (!state.isLoaded) return
  Surface(
    color = Color.White,
    shape = RoundedCornerShape(10.dp),
    border = BorderStroke(1.dp, BorderSubtle),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = if (state.profile.isFilled) "Kop surat dan tanda tangan laporan"
        else "Identitas sekolah belum diisi. Laporan dicetak tanpa kop surat.",
        fontSize = 12.sp,
        color = TextSecondary,
        modifier = Modifier.weight(1f)
      )
      TextButton(onClick = onEdit, modifier = Modifier.testTag("btn_edit_school")) {
        Text(
          text = if (state.profile.isFilled) "Ubah" else "Isi sekarang",
          fontSize = 13.sp,
          fontWeight = FontWeight.Bold,
          color = IslamicGreenPrimary
        )
      }
    }
  }
}

@Composable
fun SchoolLetterhead(school: SchoolProfile) {
  Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
    if (school.isFilled) {
      Text(
        text = school.name.uppercase(Locale("id", "ID")),
        fontSize = 16.sp,
        fontWeight = FontWeight.Black,
        color = IslamicGreenDark,
        textAlign = TextAlign.Center
      )
      if (school.unit.isNotBlank()) {
        Text(school.unit, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextPrimary, textAlign = TextAlign.Center)
      }
      if (school.contactLine.isNotBlank()) {
        Text(school.contactLine, fontSize = 10.sp, color = TextSecondary, textAlign = TextAlign.Center)
      }
      Spacer(modifier = Modifier.height(8.dp))
    }
    HorizontalDivider(thickness = 2.dp, color = IslamicGreenDark)
    HorizontalDivider(thickness = 0.5.dp, color = IslamicGreenDark, modifier = Modifier.padding(top = 2.dp))
  }
}

@Composable
fun SchoolSignatures(school: SchoolProfile, date: String) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
    Signature("Mengetahui,", "Kepala Sekolah", school.principalName, school.principalId, Modifier.weight(1f))
    Signature(
      school.dateLine(date), "Koordinator Tahsin & Qur'an", school.coordinatorName, school.coordinatorId, Modifier.weight(1f)
    )
  }
}

@Composable
private fun Signature(opening: String, position: String, name: String, id: String, modifier: Modifier) {
  Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
    Text(opening, fontSize = 11.sp, color = TextSecondary, textAlign = TextAlign.Center)
    Text(position, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    Spacer(modifier = Modifier.height(48.dp))
    if (name.isBlank()) {
      Text("(........................)", fontSize = 11.sp, color = TextSecondary, maxLines = 1)
    } else {
      Text(
        name,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        textDecoration = TextDecoration.Underline,
        textAlign = TextAlign.Center
      )
      if (id.isNotBlank()) {
        Text(SchoolProfile.idLine(id), fontSize = 10.sp, color = TextMuted, textAlign = TextAlign.Center)
      }
    }
  }
}

@Composable
fun SchoolProfileDialog(state: SchoolProfileUiState, onDismiss: () -> Unit, onSave: (SchoolProfile) -> Unit) {
  var draft by remember { mutableStateOf(state.profile) }

  @Composable
  fun field(label: String, value: String, tag: String, hint: String = "", max: Int, change: (String) -> SchoolProfile) {
    OutlinedTextField(
      value = value,
      onValueChange = { draft = change(it.take(max)) },
      label = { Text(label, fontSize = 13.sp) },
      placeholder = if (hint.isEmpty()) null else ({ Text(hint, fontSize = 13.sp, color = TextMuted) }),
      singleLine = true,
      enabled = !state.isSaving,
      shape = RoundedCornerShape(10.dp),
      modifier = Modifier.fillMaxWidth().testTag(tag)
    )
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = AppSurface,
    title = { Text("Identitas sekolah", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary) },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text(
          "Dicetak di kop surat dan tanda tangan laporan. Yang wajib hanya nama sekolah; bagian yang kosong tidak dicetak.",
          fontSize = 12.sp,
          color = TextSecondary
        )
        field("Nama sekolah", draft.name, "school_name", max = SchoolProfile.MAX_LONG) { draft.copy(name = it) }
        field("Unit atau keterangan", draft.unit, "school_unit", "Boleh dikosongkan", SchoolProfile.MAX_LONG) { draft.copy(unit = it) }
        field("Alamat", draft.address, "school_address", max = SchoolProfile.MAX_ADDRESS) { draft.copy(address = it) }
        field("Telepon", draft.phone, "school_phone", max = SchoolProfile.MAX_SHORT) { draft.copy(phone = it) }
        field("Kota untuk tanggal tanda tangan", draft.city, "school_city", max = SchoolProfile.MAX_SHORT) { draft.copy(city = it) }
        field("Nama kepala sekolah", draft.principalName, "school_principal", max = SchoolProfile.MAX_LONG) { draft.copy(principalName = it) }
        field("NIP atau NIY kepala sekolah", draft.principalId, "school_principal_id", "Contoh: NIY. 1234", SchoolProfile.MAX_SHORT) { draft.copy(principalId = it) }
        field("Nama koordinator tahsin", draft.coordinatorName, "school_coordinator", max = SchoolProfile.MAX_LONG) { draft.copy(coordinatorName = it) }
        field("NIP atau NIY koordinator", draft.coordinatorId, "school_coordinator_id", "Contoh: NIY. 1234", SchoolProfile.MAX_SHORT) { draft.copy(coordinatorId = it) }
      }
    },
    confirmButton = {
      Column(horizontalAlignment = Alignment.End) {
        state.errorMessage?.let {
          Text(it, fontSize = 12.sp, color = StatusAlpha, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).testTag("school_error"))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          TextButton(onClick = onDismiss, enabled = !state.isSaving) { Text("Batal", color = TextSecondary) }
          Button(
            onClick = { onSave(draft) },
            enabled = !state.isSaving,
            colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("btn_save_school")
          ) { Text(if (state.isSaving) "Menyimpan..." else "Simpan", fontWeight = FontWeight.Bold) }
        }
      }
    }
  )
}
