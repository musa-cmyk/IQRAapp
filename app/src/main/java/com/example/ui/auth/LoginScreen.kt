package com.example.ui.auth

import android.widget.Toast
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.auth.AuthRepository
import com.example.data.auth.AuthResult
import com.example.data.auth.SavedAccount
import com.example.data.auth.SavedLoginManager
import com.example.model.UserProfile
import com.example.ui.theme.*
import com.example.ui.update.AppUpdateInfoButton
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
  onLoginSuccess: (UserProfile) -> Unit,
  onNavigateToRegister: () -> Unit,
  modifier: Modifier = Modifier,
  authRepository: AuthRepository = remember { AuthRepository() },
  savedLogin: SavedLoginManager = LocalContext.current.let { context -> remember { SavedLoginManager(context) } }
) {
  val context = LocalContext.current

  var savedAccounts by remember { mutableStateOf(savedLogin.accounts()) }
  var showSavedAccounts by remember { mutableStateOf(false) }

  // Akun tersimpan tidak ditampilkan di layar utama, jadi email juga tidak diisikan otomatis.
  var email by remember { mutableStateOf(if (savedAccounts.isEmpty()) savedLogin.lastEmail else "") }
  var password by remember { mutableStateOf("") }
  var isPasswordVisible by remember { mutableStateOf(false) }

  var isLoading by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  // Simpan login di perangkat
  var rememberLogin by remember { mutableStateOf(savedLogin.rememberLogin) }

  // Lupa kata sandi
  var showResetDialog by remember { mutableStateOf(false) }
  var resetEmail by remember { mutableStateOf("") }
  var isSendingReset by remember { mutableStateOf(false) }
  var resetError by remember { mutableStateOf<String?>(null) }
  var resetSuccess by remember { mutableStateOf<String?>(null) }

  val coroutineScope = rememberCoroutineScope()
  val scrollState = rememberScrollState()

  fun submitLogin(loginEmail: String, loginPassword: String, fromSaved: Boolean) {
    if (isLoading) return
    coroutineScope.launch {
      isLoading = true
      errorMessage = null
      when (val result = authRepository.signIn(loginEmail, loginPassword)) {
        is AuthResult.Success -> {
          // Satu gerbang masuk: peran (Admin/Guru) ditentukan oleh profil di Firestore.
          val profile = result.data
          if (!fromSaved) savedLogin.rememberLogin = rememberLogin
          if (fromSaved || rememberLogin) {
            if (!savedLogin.save(loginEmail, profile.name, loginPassword)) {
              Toast.makeText(context, "Login tidak dapat disimpan di HP ini.", Toast.LENGTH_LONG).show()
            }
          } else {
            savedLogin.remove(loginEmail)
          }
          isLoading = false
          onLoginSuccess(profile)
        }
        is AuthResult.Error -> {
          isLoading = false
          email = loginEmail
          errorMessage = if (fromSaved && result.isWrongCredential) {
            // Kata sandi sudah diganti di tempat lain: simpanan lama tidak berguna lagi.
            savedLogin.remove(loginEmail)
            savedAccounts = savedLogin.accounts()
            "Kata sandi akun ini sudah berubah. Masukkan kata sandi yang baru."
          } else {
            result.message
          }
        }
        else -> isLoading = false
      }
    }
  }

  fun loginWithSaved(account: SavedAccount) {
    if (isLoading) return
    coroutineScope.launch {
      val savedPassword = savedLogin.password(account.email)
      if (savedPassword == null) {
        savedAccounts = savedLogin.accounts()
        email = account.email
        errorMessage = "Login tersimpan tidak dapat dibuka. Masukkan kata sandi sekali lagi."
      } else {
        submitLogin(account.email, savedPassword, fromSaved = true)
      }
    }
  }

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
            text = "Masuk ke IQRAapp",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
          )
          Text(
            text = "Untuk guru dan admin. Halaman yang terbuka menyesuaikan peran akun Anda.",
            fontSize = 12.sp,
            color = TextSecondary,
            modifier = Modifier.offset(y = (-8).dp)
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
            placeholder = { Text("nama@sekolah.sch.id") },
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

          // Simpan login (kiri) + Lupa kata sandi (kanan) dalam satu baris
          Row(
            modifier = Modifier.fillMaxWidth().offset(y = (-6).dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable(enabled = !isLoading) { rememberLogin = !rememberLogin }
                .padding(end = 6.dp)
                .testTag("chk_remember_login")
            ) {
              Checkbox(
                checked = rememberLogin,
                onCheckedChange = { rememberLogin = it },
                enabled = !isLoading,
                colors = CheckboxDefaults.colors(checkedColor = IslamicGreenPrimary),
                modifier = Modifier.size(36.dp)
              )
              Text("Simpan login", fontSize = 13.sp, color = TextPrimary)
            }
            Text(
              text = "Lupa kata sandi?",
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
              color = IslamicGreenPrimary,
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable(enabled = !isLoading) {
                  resetEmail = email.trim()
                  resetError = null
                  resetSuccess = null
                  showResetDialog = true
                }
                .padding(vertical = 6.dp, horizontal = 4.dp)
                .testTag("btn_forgot_password")
            )
          }

          Spacer(modifier = Modifier.height(4.dp))

          Button(
            onClick = {
              if (isLoading) return@Button
              if (email.isBlank() || password.isBlank()) {
                errorMessage = "Email dan kata sandi tidak boleh kosong"
                return@Button
              }

              submitLogin(email, password, fromSaved = false)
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
                text = "Masuk",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
              )
            }
          }

          if (savedAccounts.isNotEmpty()) {
            TextButton(
              onClick = { showSavedAccounts = true },
              enabled = !isLoading,
              colors = ButtonDefaults.textButtonColors(contentColor = IslamicGreenPrimary),
              modifier = Modifier.align(Alignment.CenterHorizontally).testTag("btn_saved_accounts")
            ) {
              Icon(Icons.Default.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Login tersimpan", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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

    // Ikon info (i): versi terpasang & pembaruan aplikasi
    AppUpdateInfoButton(
      modifier = Modifier
        .align(Alignment.TopEnd)
        .statusBarsPadding()
        .padding(top = 4.dp, end = 8.dp)
    )
  }

  if (showSavedAccounts) {
    AlertDialog(
      onDismissRequest = { showSavedAccounts = false },
      containerColor = AppSurface,
      title = { Text("Login tersimpan", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
      text = {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Text("Ketuk akun untuk langsung masuk.", fontSize = 13.sp, color = TextSecondary)
          savedAccounts.forEach { account ->
            SavedAccountRow(
              account = account,
              enabled = !isLoading,
              onClick = {
                showSavedAccounts = false
                loginWithSaved(account)
              },
              onRemove = {
                savedLogin.remove(account.email)
                savedAccounts = savedLogin.accounts()
                if (savedAccounts.isEmpty()) showSavedAccounts = false
              }
            )
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showSavedAccounts = false }) { Text("Tutup", color = IslamicGreenPrimary) }
      }
    )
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

/** Satu akun tersimpan: ketuk untuk langsung masuk, X untuk menghapusnya dari perangkat ini. */
@Composable
private fun SavedAccountRow(
  account: SavedAccount,
  enabled: Boolean,
  onClick: () -> Unit,
  onRemove: () -> Unit
) {
  Surface(
    onClick = onClick,
    enabled = enabled,
    shape = RoundedCornerShape(10.dp),
    color = AppSurface,
    border = BorderStroke(1.dp, BorderSubtle),
    modifier = Modifier.fillMaxWidth().testTag("saved_account_row")
  ) {
    Row(
      modifier = Modifier.padding(start = 12.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Icon(Icons.Default.AccountCircle, contentDescription = null, tint = IslamicGreenPrimary, modifier = Modifier.size(24.dp))
      Column(modifier = Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 8.dp)) {
        Text(
          text = account.name.ifBlank { account.email },
          fontSize = 13.sp,
          fontWeight = FontWeight.SemiBold,
          color = TextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        if (account.name.isNotBlank()) {
          Text(
            text = account.email,
            fontSize = 11.sp,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }
      IconButton(onClick = onRemove, enabled = enabled) {
        Icon(
          Icons.Default.Close,
          contentDescription = "Hapus login tersimpan ${account.email}",
          tint = TextMuted,
          modifier = Modifier.size(16.dp)
        )
      }
    }
  }
}
