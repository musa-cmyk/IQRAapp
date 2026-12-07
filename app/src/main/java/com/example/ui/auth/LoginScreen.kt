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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.auth.AuthRepository
import com.example.data.auth.AuthResult
import com.example.data.auth.SavedLoginManager
import com.example.model.UserProfile
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
  onLoginSuccess: (UserProfile) -> Unit,
  onNavigateToRegister: () -> Unit,
  modifier: Modifier = Modifier,
  authRepository: AuthRepository = remember { AuthRepository() }
) {
  val context = LocalContext.current
  val savedLogin = remember { SavedLoginManager(context) }

  var selectedRoleTab by remember { mutableStateOf("GURU") } // Visual contextual tab only
  var email by remember { mutableStateOf(savedLogin.lastEmail) }
  var password by remember { mutableStateOf("") }
  var isPasswordVisible by remember { mutableStateOf(false) }

  var isLoading by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  // Simpan login di perangkat
  var rememberLogin by remember { mutableStateOf(savedLogin.rememberLogin) }
  var usedSavedCredential by remember { mutableStateOf(false) }
  var isLoadingSaved by remember { mutableStateOf(false) }

  // Lupa kata sandi
  var showResetDialog by remember { mutableStateOf(false) }
  var resetEmail by remember { mutableStateOf("") }
  var isSendingReset by remember { mutableStateOf(false) }
  var resetError by remember { mutableStateOf<String?>(null) }
  var resetSuccess by remember { mutableStateOf<String?>(null) }

  val coroutineScope = rememberCoroutineScope()
  val scrollState = rememberScrollState()

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(AppBackground)
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .imePadding()
        .verticalScroll(scrollState)
        .padding(horizontal = 24.dp, vertical = 32.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      Spacer(modifier = Modifier.height(16.dp))

      // App Logo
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

      Spacer(modifier = Modifier.height(24.dp))

      // Contextual Role Tab (Visual only: actual authorization is strictly determined by Firestore)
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
              .clickable(enabled = !isLoading) {
                selectedRoleTab = "GURU"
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
              .clickable(enabled = !isLoading) {
                selectedRoleTab = "ADMIN"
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
              usedSavedCredential = false
              errorMessage = null
            },
            label = { Text("Alamat Email") },
            placeholder = { Text(if (selectedRoleTab == "GURU") "guru@sekolah.sch.id" else "admin@sekolah.sch.id") },
            leadingIcon = {
              Icon(Icons.Outlined.Email, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
            },
            singleLine = true,
            enabled = !isLoading,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("input_login_email")
          )

          OutlinedTextField(
            value = password,
            onValueChange = {
              password = it
              usedSavedCredential = false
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
            enabled = !isLoading,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("input_login_password")
          )

          // Tautan lupa kata sandi
          Text(
            text = "Lupa kata sandi?",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = IslamicGreenPrimary,
            modifier = Modifier
              .align(Alignment.End)
              .clickable(enabled = !isLoading) {
                resetEmail = email.trim()
                resetError = null
                resetSuccess = null
                showResetDialog = true
              }
              .padding(vertical = 4.dp)
              .testTag("btn_forgot_password")
          )

          // Simpan login di perangkat
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .fillMaxWidth()
              .clickable(enabled = !isLoading) { rememberLogin = !rememberLogin }
              .testTag("chk_remember_login")
          ) {
            Checkbox(
              checked = rememberLogin,
              onCheckedChange = { rememberLogin = it },
              enabled = !isLoading,
              colors = CheckboxDefaults.colors(checkedColor = IslamicGreenPrimary)
            )
            Column {
              Text("Simpan login di perangkat ini", fontSize = 13.sp, fontWeight = FontWeight.Medium)
              Text(
                "Email diingat; kata sandi disimpan aman di Google Password Manager.",
                fontSize = 11.sp,
                color = TextSecondary
              )
            }
          }

          Spacer(modifier = Modifier.height(4.dp))

          Button(
            onClick = {
              if (isLoading) return@Button
              if (email.isBlank() || password.isBlank()) {
                errorMessage = "Email dan kata sandi tidak boleh kosong"
                return@Button
              }

              coroutineScope.launch {
                isLoading = true
                errorMessage = null

                when (val result = authRepository.signIn(email, password)) {
                  is AuthResult.Success -> {
                    isLoading = false
                    val profile = result.data

                    // Role validation:
                    // If user tried to log in through the Admin tab, verify they actually have ADMIN role
                    if (selectedRoleTab == "ADMIN" && !profile.isAdmin) {
                      authRepository.signOut()
                      errorMessage = "Akses ditolak. Akun Anda terdaftar sebagai Pengajar, bukan Administrator."
                      return@launch
                    }

                    // Simpan login di perangkat (jika dicentang)
                    savedLogin.rememberLogin = rememberLogin
                    if (rememberLogin) {
                      savedLogin.rememberEmail(email)
                      if (!usedSavedCredential) {
                        savedLogin.offerToSavePassword(context, email, password)
                      }
                    }

                    // Strict access granted by authoritative profile
                    onLoginSuccess(profile)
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
              .testTag("btn_submit_login")
          ) {
            if (isLoading) {
              CircularProgressIndicator(
                color = Color.White,
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.dp
              )
            } else {
              Text(
                text = if (selectedRoleTab == "GURU") "Masuk sebagai Guru" else "Masuk sebagai Administrator",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
              )
            }
          }

          // Masuk dengan login tersimpan (Google Password Manager)
          OutlinedButton(
            onClick = {
              coroutineScope.launch {
                isLoadingSaved = true
                errorMessage = null
                when (val r = savedLogin.loadSavedPassword(context)) {
                  is SavedLoginManager.LoadResult.Found -> {
                    email = r.email
                    password = r.password
                    usedSavedCredential = true
                  }
                  SavedLoginManager.LoadResult.NoneSaved ->
                    errorMessage = "Belum ada login tersimpan di perangkat ini. Masuk sekali dengan centang \"Simpan login\" aktif."
                  SavedLoginManager.LoadResult.Cancelled -> {}
                  is SavedLoginManager.LoadResult.Failed -> errorMessage = r.message
                }
                isLoadingSaved = false
              }
            },
            enabled = !isLoading && !isLoadingSaved,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = IslamicGreenDark),
            border = BorderStroke(1.dp, BorderSubtle),
            modifier = Modifier
              .fillMaxWidth()
              .height(44.dp)
              .testTag("btn_use_saved_login")
          ) {
            if (isLoadingSaved) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = IslamicGreenPrimary)
            } else {
              Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Gunakan login tersimpan", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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
            .clickable(enabled = !isLoading) { onNavigateToRegister() }
            .testTag("btn_to_registration")
        )
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }

  if (showResetDialog) {
    AlertDialog(
      onDismissRequest = { if (!isSendingReset) showResetDialog = false },
      title = { Text("Atur Ulang Kata Sandi", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          if (resetSuccess != null) {
            Text(resetSuccess!!, fontSize = 13.sp, color = TextPrimary)
          } else {
            Text(
              "Masukkan email akun Anda. Kami akan mengirim link untuk membuat kata sandi baru.",
              fontSize = 13.sp,
              color = TextSecondary
            )
            OutlinedTextField(
              value = resetEmail,
              onValueChange = {
                resetEmail = it
                resetError = null
              },
              label = { Text("Email") },
              singleLine = true,
              enabled = !isSendingReset,
              isError = resetError != null,
              modifier = Modifier.fillMaxWidth().testTag("input_reset_email")
            )
            if (resetError != null) {
              Text(resetError!!, fontSize = 12.sp, color = StatusAlpha)
            }
          }
        }
      },
      confirmButton = {
        if (resetSuccess != null) {
          TextButton(onClick = { showResetDialog = false }) { Text("Tutup") }
        } else {
          Button(
            onClick = {
              coroutineScope.launch {
                isSendingReset = true
                resetError = null
                when (val result = authRepository.sendPasswordReset(resetEmail)) {
                  is AuthResult.Success -> resetSuccess = result.data
                  is AuthResult.Error -> resetError = result.message
                  else -> {}
                }
                isSendingReset = false
              }
            },
            enabled = !isSendingReset,
            colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
            modifier = Modifier.testTag("btn_send_reset")
          ) {
            if (isSendingReset) {
              CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
              Text("Kirim Link")
            }
          }
        }
      },
      dismissButton = {
        if (resetSuccess == null) {
          TextButton(onClick = { showResetDialog = false }, enabled = !isSendingReset) { Text("Batal") }
        }
      }
    )
  }
}
