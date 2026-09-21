package com.example.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DataProvider
import com.example.ui.theme.*

@Composable
fun TeacherRegistrationScreen(
  onRegistrationSuccess: () -> Unit,
  onSwitchToLogin: () -> Unit,
  modifier: Modifier = Modifier
) {
  var name by remember { mutableStateOf("") }
  var nip by remember { mutableStateOf("") }
  var email by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var isSubmittedPending by remember { mutableStateOf(false) }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(AppBackground)
  ) {
    if (isSubmittedPending) {
      // Pending State Screen (#6)
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
      ) {
        Box(
          modifier = Modifier
            .size(72.dp)
            .background(Color(0xFFFEF3C7), CircleShape),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.HourglassTop,
            contentDescription = null,
            tint = StatusPending,
            modifier = Modifier.size(36.dp)
          )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
          text = "Pendaftaran Berhasil!",
          fontSize = 20.sp,
          fontWeight = FontWeight.Bold,
          color = TextPrimary
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
          text = "Akun Anda sedang dalam proses verifikasi oleh Administrator Sekolah. Kami akan memberitahukan setelah pendaftaran Anda disetujui.",
          fontSize = 14.sp,
          color = TextSecondary,
          textAlign = TextAlign.Center,
          lineHeight = 20.sp
        )

        Spacer(modifier = Modifier.height(24.dp))

        Surface(
          color = Color(0xFFF8FAF9),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, BorderSubtle),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Nama Pendaftar: $name", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text("Email: $email", fontSize = 12.sp, color = TextSecondary)
            Text("Status Akun: MENUNGGU PERSETUJUAN", fontSize = 12.sp, color = StatusPending, fontWeight = FontWeight.Bold)
          }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
          onClick = onRegistrationSuccess,
          colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text("Masuk ke Beranda Demo", fontWeight = FontWeight.Bold)
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        item {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Box(
              modifier = Modifier
                .size(54.dp)
                .background(EmeraldLight, CircleShape),
              contentAlignment = Alignment.Center
            ) {
              Icon(Icons.Default.MenuBook, contentDescription = null, tint = IslamicGreenPrimary, modifier = Modifier.size(28.dp))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text("Daftar Akun Pengajar", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text("IQRAapp • Monitoring Pembelajaran Qur'an", fontSize = 12.sp, color = TextSecondary)
          }
        }

        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = AppSurface),
            border = BorderStroke(1.dp, BorderSubtle)
          ) {
            Column(
              modifier = Modifier.padding(18.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nama Lengkap & Gelar *") },
                placeholder = { Text("Contoh: Ustadzah Nurul, S.Pd.I") },
                singleLine = true,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("reg_input_name")
              )

              OutlinedTextField(
                value = nip,
                onValueChange = { nip = it },
                label = { Text("NIP / Nomor Induk Guru *") },
                placeholder = { Text("Contoh: 199208152020012014") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
              )

              OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Alamat Email Sekolah *") },
                placeholder = { Text("nama@school.sch.id") },
                singleLine = true,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("reg_input_email")
              )

              OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Nomor WhatsApp Aktif *") },
                placeholder = { Text("0812-3456-7890") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
              )

              OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Kata Sandi *") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
              )

              Spacer(modifier = Modifier.height(4.dp))

              Button(
                onClick = {
                  if (name.isNotBlank() && email.isNotBlank()) {
                    DataProvider.registerTeacher(name, nip, email, phone)
                    isSubmittedPending = true
                  }
                },
                colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("btn_kirim_registrasi")
              ) {
                Text("Kirim Pendaftaran", fontWeight = FontWeight.Bold, fontSize = 14.sp)
              }

              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(top = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text("Sudah punya akun?", fontSize = 13.sp, color = TextSecondary)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  "Masuk di sini",
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Bold,
                  color = IslamicGreenPrimary,
                  modifier = Modifier
                    .clickable { onSwitchToLogin() }
                    .testTag("btn_back_to_login")
                )
              }
            }
          }
        }
      }
    }
  }
}
