package com.example.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DataProvider
import com.example.model.Teacher
import com.example.model.TeacherStatus
import com.example.ui.theme.*

@Composable
fun LoginScreen(
  onLoginAsTeacher: (Teacher) -> Unit,
  onLoginAsAdmin: () -> Unit,
  onNavigateToRegister: () -> Unit,
  modifier: Modifier = Modifier
) {
  var selectedRoleTab by remember { mutableStateOf("GURU") } // "GURU" or "ADMIN"
  var email by remember { mutableStateOf("nurul@sekolah.sch.id") }
  var password by remember { mutableStateOf("123456") }
  var isPasswordVisible by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  val scrollState = rememberScrollState()

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(AppBackground)
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(scrollState)
        .padding(horizontal = 24.dp, vertical = 32.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      Spacer(modifier = Modifier.height(16.dp))

      // App Logo with original adaptive icon styling
      Box(
        modifier = Modifier
          .size(72.dp)
          .clip(RoundedCornerShape(18.dp))
          .background(Color(0xFF166534)),
        contentAlignment = Alignment.Center
      ) {
        Image(
          painter = painterResource(id = R.drawable.iqra_icon_1789912466269),
          contentDescription = "Logo IQRAapp",
          modifier = Modifier
            .size(54.dp)
            .clip(RoundedCornerShape(12.dp)),
          contentScale = ContentScale.Fit
        )
      }

      Spacer(modifier = Modifier.height(16.dp))

      Text(
        text = "IQRAapp",
        fontSize = 26.sp,
        fontWeight = FontWeight.Bold,
        color = TextPrimary,
        letterSpacing = 0.5.sp
      )
      Text(
        text = "Sistem Monitoring & Evaluasi Pembelajaran Qur'an",
        fontSize = 13.sp,
        color = TextSecondary,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
      )

      Spacer(modifier = Modifier.height(28.dp))

      // Role Selection Tab
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F5F9))
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(4.dp),
          horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Box(
            modifier = Modifier
              .weight(1f)
              .height(42.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(if (selectedRoleTab == "GURU") IslamicGreenPrimary else Color.Transparent)
              .clickable {
                selectedRoleTab = "GURU"
                email = "nurul@sekolah.sch.id"
                errorMessage = null
              }
              .testTag("tab_login_guru"),
            contentAlignment = Alignment.Center
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Icon(
                Icons.Default.School,
                contentDescription = null,
                tint = if (selectedRoleTab == "GURU") Color.White else TextSecondary,
                modifier = Modifier.size(18.dp)
              )
              Text(
                text = "Pengajar / Guru",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (selectedRoleTab == "GURU") Color.White else TextSecondary
              )
            }
          }

          Box(
            modifier = Modifier
              .weight(1f)
              .height(42.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(if (selectedRoleTab == "ADMIN") IslamicGreenPrimary else Color.Transparent)
              .clickable {
                selectedRoleTab = "ADMIN"
                email = "admin@sekolah.sch.id"
                errorMessage = null
              }
              .testTag("tab_login_admin"),
            contentAlignment = Alignment.Center
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Icon(
                Icons.Default.AdminPanelSettings,
                contentDescription = null,
                tint = if (selectedRoleTab == "ADMIN") Color.White else TextSecondary,
                modifier = Modifier.size(18.dp)
              )
              Text(
                text = "Administrator",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (selectedRoleTab == "ADMIN") Color.White else TextSecondary
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(20.dp))

      // Login Card
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AppSurface),
        border = BorderStroke(1.dp, BorderSubtle)
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          Text(
            text = if (selectedRoleTab == "GURU") "Masuk Portal Pengajar" else "Masuk Portal Administrator",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
          )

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
            value = email,
            onValueChange = {
              email = it
              errorMessage = null
            },
            label = { Text("Alamat Email") },
            placeholder = { Text(if (selectedRoleTab == "GURU") "guru@sekolah.sch.id" else "admin@sekolah.sch.id") },
            leadingIcon = {
              Icon(Icons.Outlined.Email, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
            },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("input_login_email")
          )

          OutlinedTextField(
            value = password,
            onValueChange = {
              password = it
              errorMessage = null
            },
            label = { Text("Kata Sandi") },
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
            modifier = Modifier
              .fillMaxWidth()
              .testTag("input_login_password")
          )

          Spacer(modifier = Modifier.height(4.dp))

          Button(
            onClick = {
              if (email.isBlank() || password.isBlank()) {
                errorMessage = "Email dan kata sandi tidak boleh kosong"
                return@Button
              }

              if (selectedRoleTab == "ADMIN") {
                onLoginAsAdmin()
              } else {
                // Check teacher in DataProvider
                val teacher = DataProvider.teachers.find { it.email.equals(email.trim(), ignoreCase = true) }
                if (teacher != null) {
                  if (teacher.status == TeacherStatus.ACTIVE) {
                    onLoginAsTeacher(teacher)
                  } else if (teacher.status == TeacherStatus.PENDING) {
                    errorMessage = "Akun pengajar Anda (${teacher.name}) masih berstatus MENUNGGU PERSETUJUAN admin sekolah."
                  } else {
                    errorMessage = "Status akun pengajar Anda tidak aktif (${teacher.status.name}). Hubungi admin sekolah."
                  }
                } else {
                  // If not found in mock list, log in with default active teacher
                  val activeTeacher = DataProvider.teachers.firstOrNull { it.status == TeacherStatus.ACTIVE }
                    ?: DataProvider.loggedInTeacher
                  onLoginAsTeacher(activeTeacher)
                }
              }
            },
            colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("btn_submit_login")
          ) {
            Text(
              text = if (selectedRoleTab == "GURU") "Masuk sebagai Guru" else "Masuk sebagai Administrator",
              fontWeight = FontWeight.Bold,
              fontSize = 14.sp
            )
          }

          // Demo quick login helpers
          if (selectedRoleTab == "GURU") {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "Pilih akun demo: ",
                fontSize = 11.sp,
                color = TextSecondary
              )
              Text(
                text = "Ustadzah Nurul",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = IslamicGreenPrimary,
                modifier = Modifier
                  .clickable {
                    email = "nurul@sekolah.sch.id"
                    password = "demo"
                  }
                  .padding(4.dp)
              )
              Text("•", fontSize = 11.sp, color = TextMuted)
              Text(
                text = "Ust. Zulkifli (Pending)",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = StatusPending,
                modifier = Modifier
                  .clickable {
                    email = "zulkifli@sekolah.sch.id"
                    password = "demo"
                  }
                  .padding(4.dp)
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(24.dp))

      // Register option for teachers
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        Text(
          text = "Belum memiliki akun pengajar?",
          fontSize = 13.sp,
          color = TextSecondary
        )
        Text(
          text = "Daftar di sini",
          fontSize = 13.sp,
          fontWeight = FontWeight.Bold,
          color = IslamicGreenPrimary,
          modifier = Modifier
            .clickable { onNavigateToRegister() }
            .testTag("btn_to_registration")
        )
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}
