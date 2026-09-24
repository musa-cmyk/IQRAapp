package com.example.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.auth.AuthRepository
import com.example.data.auth.AuthResult
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun TeacherRegistrationScreen(
  onSwitchToLogin: () -> Unit,
  modifier: Modifier = Modifier,
  authRepository: AuthRepository = remember { AuthRepository() }
) {
  var name by remember { mutableStateOf("") }
  var nip by remember { mutableStateOf("") }
  var email by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var isPasswordVisible by remember { mutableStateOf(false) }

  var isLoading by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  var isSubmittedPending by remember { mutableStateOf(false) }

  val coroutineScope = rememberCoroutineScope()

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(AppBackground)
  ) {
    if (isSubmittedPending) {
      // Pending State Screen
      val pendingScrollState = rememberScrollState()
      Box(
        modifier = Modifier
          .fillMaxSize()
          .statusBarsPadding()
          .navigationBarsPadding(),
        contentAlignment = Alignment.Center
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 480.dp)
            .verticalScroll(pendingScrollState)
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
            text = "Akun Anda menunggu persetujuan Administrator.",
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = IslamicGreenDark,
            textAlign = TextAlign.Center
          )

          Spacer(modifier = Modifier.height(6.dp))

          Text(
            text = "Akun Anda sedang dalam proses verifikasi oleh Administrator Sekolah. Kami akan memberitahukan setelah pendaftaran Anda disetujui.",
            fontSize = 13.sp,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            lineHeight = 18.sp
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
              Text("NIP: $nip", fontSize = 12.sp, color = TextSecondary)
              Text("Email: $email", fontSize = 12.sp, color = TextSecondary)
              Text("No. WhatsApp: $phone", fontSize = 12.sp, color = TextSecondary)
              Text("Peran yang Diminta: Pengajar (TEACHER)", fontSize = 12.sp, color = TextSecondary)
              Text("Status Akun: MENUNGGU PERSETUJUAN (PENDING)", fontSize = 12.sp, color = StatusPending, fontWeight = FontWeight.Bold)
            }
          }

          Spacer(modifier = Modifier.height(24.dp))

          Button(
            onClick = onSwitchToLogin,
            colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("btn_back_to_login_pending")
          ) {
            Text("Kembali ke Halaman Login", fontWeight = FontWeight.Bold, fontSize = 14.sp)
          }
        }
      }
    } else {
      val formScrollState = rememberScrollState()
      Box(
        modifier = Modifier
          .fillMaxSize()
          .statusBarsPadding()
          .navigationBarsPadding()
          .imePadding(),
        contentAlignment = Alignment.TopCenter
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 480.dp)
            .verticalScroll(formScrollState)
            .padding(horizontal = 20.dp, vertical = 20.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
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

          Spacer(modifier = Modifier.height(8.dp))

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
              if (errorMessage != null) {
                Surface(
                  color = Color(0xFFFEF2F2),
                  shape = RoundedCornerShape(8.dp),
                  border = BorderStroke(1.dp, Color(0xFFFECACA)),
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = StatusAlpha, modifier = Modifier.size(16.dp))
                    Text(errorMessage!!, fontSize = 12.sp, color = StatusAlpha, fontWeight = FontWeight.Medium)
                  }
                }
              }

              OutlinedTextField(
                value = name,
                onValueChange = {
                  name = it
                  errorMessage = null
                },
                label = { Text("Nama Lengkap & Gelar *") },
                placeholder = { Text("Contoh: Ustadzah Nurul, S.Pd.I") },
                singleLine = true,
                enabled = !isLoading,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("reg_input_name")
              )

              OutlinedTextField(
                value = nip,
                onValueChange = {
                  nip = it
                  errorMessage = null
                },
                label = { Text("NIP / Nomor Induk Guru *") },
                placeholder = { Text("Contoh: 199208152020012014") },
                singleLine = true,
                enabled = !isLoading,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("reg_input_nip")
              )

              OutlinedTextField(
                value = email,
                onValueChange = {
                  email = it
                  errorMessage = null
                },
                label = { Text("Alamat Email Sekolah *") },
                placeholder = { Text("nama@school.sch.id") },
                singleLine = true,
                enabled = !isLoading,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("reg_input_email")
              )

              OutlinedTextField(
                value = phone,
                onValueChange = {
                  phone = it
                  errorMessage = null
                },
                label = { Text("Nomor WhatsApp Aktif *") },
                placeholder = { Text("0812-3456-7890") },
                singleLine = true,
                enabled = !isLoading,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("reg_input_phone")
              )

              OutlinedTextField(
                value = password,
                onValueChange = {
                  password = it
                  errorMessage = null
                },
                label = { Text("Kata Sandi (Min. 6 Karakter) *") },
                leadingIcon = {
                  Icon(Icons.Outlined.Lock, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                },
                trailingIcon = {
                  IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                    Icon(
                      if (isPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                      contentDescription = if (isPasswordVisible) "Sembunyikan sandi" else "Tampilkan sandi",
                      tint = TextSecondary,
                      modifier = Modifier.size(18.dp)
                    )
                  }
                },
                visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                enabled = !isLoading,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("reg_input_password")
              )

              Spacer(modifier = Modifier.height(4.dp))

              Button(
                onClick = {
                  if (isLoading) return@Button
                  errorMessage = null

                  coroutineScope.launch {
                    isLoading = true
                    when (val result = authRepository.registerTeacher(name, nip, email, phone, password)) {
                      is AuthResult.Success -> {
                        isLoading = false
                        isSubmittedPending = true
                      }
                      is AuthResult.Error -> {
                        isLoading = false
                        errorMessage = result.message
                      }
                      else -> {
                        isLoading = false
                      }
                    }
                  }
                },
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("btn_kirim_registrasi")
              ) {
                if (isLoading) {
                  CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp
                  )
                } else {
                  Text("Kirim Pendaftaran", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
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
                    .clickable(enabled = !isLoading) { onSwitchToLogin() }
                    .testTag("btn_back_to_login")
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(24.dp))
        }
      }
    }
  }
}
