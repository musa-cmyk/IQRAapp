package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.auth.AuthRepository
import com.example.data.auth.SessionRestoreResult
import com.example.data.license.LicenseRepository
import com.example.data.license.LicenseStatus
import com.example.data.user.UserRepository
import com.example.model.UserProfile
import com.example.ui.admin.*
import com.example.ui.auth.LoginScreen
import com.example.ui.auth.TeacherRegistrationScreen
import com.example.ui.teacher.*
import com.example.ui.splash.AnimatedSplashScreen
import com.example.ui.update.AppUpdateInfoButton
import com.example.ui.theme.*
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        // Layar pembuka beranimasi ditumpuk di atas aplikasi. Pemeriksaan akun berjalan
        // di bawahnya; saat selesai (dan animasi minimum tuntas) layar pembuka memudar,
        // memperlihatkan halaman login/beranda yang sudah siap.
        var showSplash by rememberSaveable { mutableStateOf(true) }
        var startupCheckFinished by remember { mutableStateOf(false) }
        // Setelah layar pembuka selesai (juga setelah layar diputar), kembalikan latar
        // jendela dari hijau ke warna latar aplikasi.
        LaunchedEffect(showSplash) {
          if (!showSplash) {
            window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(AppBackground.toArgb()))
          }
        }
        Box(modifier = Modifier.fillMaxSize()) {
          IqraAppRoot(
            onClearViewModelStore = { viewModelStore.clear() },
            onStartupCheckFinished = { startupCheckFinished = true }
          )
          if (showSplash) {
            AnimatedSplashScreen(
              isReady = startupCheckFinished,
              onFinished = { showSplash = false }
            )
          }
        }
      }
    }
  }
}

enum class UserRole {
  TEACHER, ADMIN
}

enum class TeacherTab {
  HOME, SETORAN, KELOMPOK, SISWA, MATERI
}

enum class AdminTab {
  DASHBOARD, GURU, SISWA, PERIODE, MATERI, LAPORAN, LOG
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IqraAppRoot(
  onClearViewModelStore: () -> Unit = {},
  onStartupCheckFinished: () -> Unit = {}
) {
  val authRepository = remember { AuthRepository() }
  val userRepository = remember { UserRepository() }
  val licenseRepository = remember { LicenseRepository() }

  // Authentication & Profile State
  var isCheckingSession by remember { mutableStateOf(true) }
  var currentUserProfile by remember { mutableStateOf<UserProfile?>(null) }
  var sessionNotice by remember { mutableStateOf<String?>(null) }
  var startupNetworkError by remember { mutableStateOf<String?>(null) }
  var sessionRetryTrigger by remember { mutableIntStateOf(0) }
  var showRegistrationScreen by remember { mutableStateOf(false) }

  // Teacher navigation state
  var teacherTab by remember { mutableStateOf(TeacherTab.HOME) }
  var activeStudentDetailId by remember { mutableStateOf<String?>(null) }
  var activeReportCardStudentId by remember { mutableStateOf<String?>(null) }

  // Admin navigation state
  var adminTab by remember { mutableStateOf(AdminTab.DASHBOARD) }
  var showPdfPreview by remember { mutableStateOf(false) }
  var selectedPeriodIdForPdf by remember { mutableStateOf("") }

  // Scenario Quick Guide Sheet
  var showScenarioModal by remember { mutableStateOf(false) }

  val coroutineScope = rememberCoroutineScope()

  // Common session invalidation and cleanup helper (FINAL FIX B1 & B2a)
  fun performForcedLogout(notice: String? = "Akun tidak lagi aktif atau telah dihapus. Silakan login kembali.") {
    onClearViewModelStore()
    authRepository.signOut()
    currentUserProfile = null
    sessionNotice = notice
    // Clear user-specific teacher navigation
    activeStudentDetailId = null
    activeReportCardStudentId = null
    teacherTab = TeacherTab.HOME
    // Clear admin navigation & PDF preview
    showPdfPreview = false
    selectedPeriodIdForPdf = ""
    adminTab = AdminTab.DASHBOARD
    // Clear modals & overlays
    showScenarioModal = false
    showRegistrationScreen = false
  }

  fun performLogout() {
    performForcedLogout(notice = null)
  }

  // Android System Back Navigation Handler (FINAL FIX A1)
  val isTeacher = currentUserProfile != null && !currentUserProfile!!.isAdmin
  val isAdmin = currentUserProfile != null && currentUserProfile!!.isAdmin

  val canGoBack = when {
    showScenarioModal -> true
    activeReportCardStudentId != null -> true
    activeStudentDetailId != null -> true
    showPdfPreview -> true
    showRegistrationScreen -> true
    isTeacher && teacherTab != TeacherTab.HOME -> true
    isAdmin && adminTab != AdminTab.DASHBOARD -> true
    else -> false
  }

  BackHandler(enabled = canGoBack) {
    when {
      showScenarioModal -> {
        showScenarioModal = false
      }
      activeReportCardStudentId != null -> {
        activeReportCardStudentId = null
      }
      activeStudentDetailId != null -> {
        activeStudentDetailId = null
      }
      showPdfPreview -> {
        showPdfPreview = false
      }
      showRegistrationScreen -> {
        showRegistrationScreen = false
      }
      isTeacher && teacherTab != TeacherTab.HOME -> {
        teacherTab = TeacherTab.HOME
      }
      isAdmin && adminTab != AdminTab.DASHBOARD -> {
        adminTab = AdminTab.DASHBOARD
      }
    }
  }

  // 1. Authoritative session restore on startup (AC-07 & FINAL FIX B1)
  LaunchedEffect(sessionRetryTrigger) {
    isCheckingSession = true
    startupNetworkError = null
    try {
      when (val res = authRepository.restoreSessionDetailed()) {
        is SessionRestoreResult.Success -> {
          currentUserProfile = res.profile
          startupNetworkError = null
        }
        is SessionRestoreResult.InvalidAccount -> {
          performForcedLogout(res.reason)
        }
        is SessionRestoreResult.InactiveProfile -> {
          performForcedLogout(res.reason)
        }
        is SessionRestoreResult.NetworkError -> {
          // DO NOT force logout on temporary network error!
          startupNetworkError = res.message
        }
        is SessionRestoreResult.NoSession -> {
          performForcedLogout(notice = null)
        }
      }
    } catch (e: Exception) {
      if (e is kotlinx.coroutines.CancellationException) throw e
      startupNetworkError = "Terjadi kendala jaringan saat memverifikasi sesi akun."
    } finally {
      isCheckingSession = false
      onStartupCheckFinished()
    }
  }

  // 2. Real-time Firestore Profile Observer (AC-08 & FINAL FIX B1)
  val activeUid = currentUserProfile?.uid
  LaunchedEffect(activeUid) {
    if (activeUid != null) {
      userRepository.observeUserProfile(activeUid).collect { updatedProfile ->
        if (updatedProfile == null) {
          performForcedLogout("Akun tidak lagi terdaftar dalam sistem. Sesi berakhir.")
        } else if (!updatedProfile.isActive) {
          val reason = when {
            updatedProfile.isInactive -> "Akun Anda telah dinonaktifkan oleh Administrator."
            updatedProfile.isRejected -> "Pendaftaran akun Anda tidak disetujui oleh Administrator."
            updatedProfile.isPending -> "Akun Anda sedang dalam status Menunggu Verifikasi."
            else -> "Status akun tidak aktif. Sesi diakhiri."
          }
          performForcedLogout(reason)
        } else {
          currentUserProfile = updatedProfile
        }
      }
    }
  }

  // 2b. Status lisensi (appConfig/license) — dipantau selama pengguna login
  var isLicenseSuspended by remember { mutableStateOf(false) }
  LaunchedEffect(activeUid) {
    if (activeUid != null) {
      licenseRepository.observe().collect { suspended -> isLicenseSuspended = suspended }
    } else {
      isLicenseSuspended = false
    }
  }

  // 3. Lifecycle-aware Auth Revalidation on Foreground / ON_RESUME (FINAL FIX B1)
  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        if (currentUserProfile != null) {
          coroutineScope.launch {
            val result = authRepository.validateCurrentFirebaseUser()
            if (result.isInvalidAccount) {
              performForcedLogout("Akun tidak lagi aktif atau telah dihapus. Silakan login kembali.")
            } else if (result.isNoUser) {
              performForcedLogout("Sesi autentikasi telah berakhir. Silakan login kembali.")
            }
            // Note: If result.isNetworkError, DO NOT force logout!
          }
        }
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  // 4. Splash / Session Checking Loading State
  if (isCheckingSession) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(AppBackground),
      contentAlignment = Alignment.Center
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
      ) {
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
        Text(
          text = "IQRAapp",
          fontSize = 24.sp,
          fontWeight = FontWeight.Bold,
          color = TextPrimary
        )
        Text(
          text = "Memeriksa sesi autentikasi...",
          fontSize = 13.sp,
          color = TextSecondary
        )
        CircularProgressIndicator(
          color = IslamicGreenPrimary,
          modifier = Modifier.size(28.dp),
          strokeWidth = 2.5.dp
        )
      }
    }
    return
  }

  // 5. Temporary network error on startup validation (Requirement 2 & 5: DO NOT force logout)
  if (startupNetworkError != null && currentUserProfile == null) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(AppBackground)
        .padding(24.dp),
      contentAlignment = Alignment.Center
    ) {
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 420.dp),
        colors = CardDefaults.cardColors(containerColor = AppSurface),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
      ) {
        Column(
          modifier = Modifier.padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
          Box(
            modifier = Modifier
              .size(56.dp)
              .clip(CircleShape)
              .background(Color(0xFFFEF3C7)),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.WifiOff,
              contentDescription = null,
              tint = Color(0xFFD97706),
              modifier = Modifier.size(28.dp)
            )
          }

          Text(
            text = "Koneksi Terputus",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
          )

          Text(
            text = startupNetworkError ?: "Tidak dapat memverifikasi status akun karena kendala jaringan. Sesi login Anda tetap aman.",
            fontSize = 13.sp,
            color = TextSecondary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            lineHeight = 18.sp
          )

          Button(
            onClick = { sessionRetryTrigger++ },
            modifier = Modifier
              .fillMaxWidth()
              .height(46.dp)
              .testTag("btn_retry_session"),
            colors = ButtonDefaults.buttonColors(containerColor = IslamicGreenPrimary),
            shape = RoundedCornerShape(10.dp)
          ) {
            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Coba Lagi", fontWeight = FontWeight.SemiBold)
          }

          OutlinedButton(
            onClick = {
              performForcedLogout(notice = null)
              startupNetworkError = null
            },
            modifier = Modifier
              .fillMaxWidth()
              .height(46.dp)
              .testTag("btn_offline_to_login"),
            shape = RoundedCornerShape(10.dp)
          ) {
            Text("Keluar ke Halaman Login", color = TextSecondary)
          }
        }
      }
    }
    return
  }

  // 6. If not logged in and not registering, show LoginScreen
  if (currentUserProfile == null) {
    if (showRegistrationScreen) {
      TeacherRegistrationScreen(
        authRepository = authRepository,
        onSwitchToLogin = {
          showRegistrationScreen = false
        }
      )
    } else {
      Column(modifier = Modifier.fillMaxSize()) {
        if (sessionNotice != null) {
          Surface(
            color = Color(0xFFFEF2F2),
            border = BorderStroke(1.dp, Color(0xFFFECACA)),
            modifier = Modifier.fillMaxWidth().statusBarsPadding()
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(Icons.Default.Info, contentDescription = null, tint = StatusAlpha, modifier = Modifier.size(18.dp))
              Text(sessionNotice!!, fontSize = 13.sp, color = StatusAlpha, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
              IconButton(onClick = { sessionNotice = null }, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Tutup", tint = StatusAlpha, modifier = Modifier.size(16.dp))
              }
            }
          }
        }
        LoginScreen(
          authRepository = authRepository,
          onLoginSuccess = { profile ->
            sessionNotice = null
            startupNetworkError = null
            // Clear prior navigation state on new login
            activeStudentDetailId = null
            activeReportCardStudentId = null
            showPdfPreview = false
            selectedPeriodIdForPdf = ""
            showScenarioModal = false
            showRegistrationScreen = false
            currentUserProfile = profile
            if (profile.isAdmin) {
              adminTab = AdminTab.DASHBOARD
            } else {
              teacherTab = TeacherTab.HOME
            }
          },
          onNavigateToRegister = {
            sessionNotice = null
            showRegistrationScreen = true
          },
          modifier = Modifier.weight(1f)
        )
      }
    }
    return
  }

  // Authoritative Role strictly derived from Firestore UserProfile
  val currentRole = if (currentUserProfile!!.isAdmin) UserRole.ADMIN else UserRole.TEACHER

  Scaffold(
    topBar = {
      Surface(
        color = AppSurface,
        shadowElevation = 2.dp,
        border = BorderStroke(0.5.dp, BorderSubtle)
      ) {
        Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            // App Brand with adaptive logo
            Row(
              modifier = Modifier.weight(1f, fill = false),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(34.dp)
                  .clip(RoundedCornerShape(8.dp))
                  .background(Color(0xFF166534)),
                contentAlignment = Alignment.Center
              ) {
                Image(
                  painter = painterResource(id = R.drawable.iqra_icon_1789912466269),
                  contentDescription = "Logo IQRAapp",
                  modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(6.dp)),
                  contentScale = ContentScale.Fit
                )
              }
              Column {
                Text(
                  text = "IQRAapp",
                  fontSize = 16.sp,
                  fontWeight = FontWeight.Bold,
                  color = TextPrimary
                )
                Text(
                  text = if (currentRole == UserRole.TEACHER) "Portal Guru & Tahsin" else "Portal Administrator",
                  fontSize = 10.sp,
                  color = TextSecondary,
                  maxLines = 1
                )
              }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Top bar right actions: Role Indicator & Scenario Quick Guide & Logout (spaced 10dp)
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              // Role Badge (Informational only, no admin toggle in teacher screen!)
              Surface(
                color = if (currentRole == UserRole.TEACHER) EmeraldLight else Color(0xFFF1F5F9),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (currentRole == UserRole.TEACHER) EmeraldBorder else BorderSubtle)
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                  Icon(
                    if (currentRole == UserRole.TEACHER) Icons.Default.School else Icons.Default.AdminPanelSettings,
                    contentDescription = null,
                    tint = if (currentRole == UserRole.TEACHER) IslamicGreenDark else TextPrimary,
                    modifier = Modifier.size(13.dp)
                  )
                  Text(
                    text = if (currentRole == UserRole.TEACHER) "Guru" else "Admin",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (currentRole == UserRole.TEACHER) IslamicGreenDark else TextPrimary
                  )
                }
              }

              // Scenario Guide icon button (DEBUG only)
              if (com.example.BuildConfig.DEBUG) {
                IconButton(
                  onClick = { showScenarioModal = true },
                  modifier = Modifier
                    .size(32.dp)
                    .background(EmeraldLight, CircleShape)
                    .testTag("btn_scenario_guide")
                ) {
                  Icon(
                    Icons.Default.Tune,
                    contentDescription = "Skenario Prototype",
                    tint = IslamicGreenDark,
                    modifier = Modifier.size(16.dp)
                  )
                }
              }

              // Pembaruan aplikasi: hanya muncul bila ada versi baru
              AppUpdateInfoButton(onlyWhenAvailable = true)

              // Logout button in header
              IconButton(
                onClick = { performLogout() },
                modifier = Modifier
                  .size(32.dp)
                  .background(Color(0xFFF1F5F9), CircleShape)
                  .testTag("btn_header_logout")
              ) {
                Icon(
                  Icons.Default.Logout,
                  contentDescription = "Keluar / Ganti Akun",
                  tint = TextSecondary,
                  modifier = Modifier.size(16.dp)
                )
              }
            }
          }

          // Banner lisensi ditangguhkan (mode hanya-lihat)
          if (isLicenseSuspended) {
            Surface(
              color = Color(0xFFFEF3C7),
              border = BorderStroke(0.5.dp, Color(0xFFF59E0B)),
              modifier = Modifier.fillMaxWidth().testTag("banner_license_suspended")
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(
                  Icons.Default.Lock,
                  contentDescription = null,
                  tint = Color(0xFFB45309),
                  modifier = Modifier.size(16.dp)
                )
                Text(
                  text = LicenseStatus.SUSPENDED_MESSAGE,
                  fontSize = 12.sp,
                  color = Color(0xFF78350F)
                )
              }
            }
          }

          // Admin horizontal sub-tabs (ONLY visible when role is ADMIN!)
          if (currentRole == UserRole.ADMIN && !showPdfPreview) {
            val allTeachers by userRepository.observeAllTeachers().collectAsState(initial = emptyList())
            val pendingTeacherCount = remember(allTeachers) {
              allTeachers.count { it.status.equals("PENDING", ignoreCase = true) }
            }

            ScrollableTabRow(
              selectedTabIndex = adminTab.ordinal,
              edgePadding = 12.dp,
              containerColor = Color.Transparent,
              contentColor = IslamicGreenPrimary,
              divider = {}
            ) {
              AdminTab.values().forEach { tab ->
                val isSel = adminTab == tab
                Tab(
                  selected = isSel,
                  onClick = { adminTab = tab },
                  text = {
                    Text(
                      text = when (tab) {
                        AdminTab.DASHBOARD -> "Dashboard"
                        AdminTab.GURU -> if (pendingTeacherCount > 0) "Guru ($pendingTeacherCount)" else "Guru"
                        AdminTab.SISWA -> "Siswa"
                        AdminTab.PERIODE -> "Periode"
                        AdminTab.MATERI -> "Materi"
                        AdminTab.LAPORAN -> "Laporan"
                        AdminTab.LOG -> "Audit Log"
                      },
                      fontSize = 12.sp,
                      fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                    )
                  }
                )
              }
            }
          }
        }
      }
    },
    bottomBar = {
      if (currentRole == UserRole.TEACHER && !showRegistrationScreen && activeStudentDetailId == null && activeReportCardStudentId == null) {
        NavigationBar(
          containerColor = AppSurface,
          tonalElevation = 6.dp
        ) {
          NavigationBarItem(
            selected = teacherTab == TeacherTab.HOME,
            onClick = { teacherTab = TeacherTab.HOME },
            icon = { Icon(Icons.Default.Home, contentDescription = "Beranda") },
            label = { Text("Beranda", fontSize = 11.sp) },
            colors = NavigationBarItemDefaults.colors(
              selectedIconColor = IslamicGreenPrimary,
              selectedTextColor = IslamicGreenPrimary,
              indicatorColor = EmeraldLight
            ),
            modifier = Modifier.testTag("nav_teacher_home")
          )
          NavigationBarItem(
            selected = teacherTab == TeacherTab.SETORAN,
            onClick = { teacherTab = TeacherTab.SETORAN },
            icon = { Icon(Icons.Default.EditCalendar, contentDescription = "Setoran") },
            label = { Text("Setoran", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
            colors = NavigationBarItemDefaults.colors(
              selectedIconColor = IslamicGreenPrimary,
              selectedTextColor = IslamicGreenPrimary,
              indicatorColor = EmeraldLight
            ),
            modifier = Modifier.testTag("nav_teacher_setoran")
          )
          NavigationBarItem(
            selected = teacherTab == TeacherTab.KELOMPOK,
            onClick = { teacherTab = TeacherTab.KELOMPOK },
            icon = { Icon(Icons.Default.FolderShared, contentDescription = "Kelompok") },
            label = { Text("Kelompok", fontSize = 11.sp) },
            colors = NavigationBarItemDefaults.colors(
              selectedIconColor = IslamicGreenPrimary,
              selectedTextColor = IslamicGreenPrimary,
              indicatorColor = EmeraldLight
            ),
            modifier = Modifier.testTag("nav_teacher_kelompok")
          )
          NavigationBarItem(
            selected = teacherTab == TeacherTab.SISWA,
            onClick = { teacherTab = TeacherTab.SISWA },
            icon = { Icon(Icons.Default.People, contentDescription = "Siswa") },
            label = { Text("Siswa", fontSize = 11.sp) },
            colors = NavigationBarItemDefaults.colors(
              selectedIconColor = IslamicGreenPrimary,
              selectedTextColor = IslamicGreenPrimary,
              indicatorColor = EmeraldLight
            ),
            modifier = Modifier.testTag("nav_teacher_siswa")
          )
          NavigationBarItem(
            selected = teacherTab == TeacherTab.MATERI,
            onClick = { teacherTab = TeacherTab.MATERI },
            icon = { Icon(Icons.Default.MenuBook, contentDescription = "Materi") },
            label = { Text("Materi", fontSize = 11.sp) },
            colors = NavigationBarItemDefaults.colors(
              selectedIconColor = IslamicGreenPrimary,
              selectedTextColor = IslamicGreenPrimary,
              indicatorColor = EmeraldLight
            ),
            modifier = Modifier.testTag("nav_teacher_materi")
          )
        }
      }
    }
  ) { paddingValues ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(paddingValues)
    ) {
      if (currentRole == UserRole.TEACHER) {
        key(currentUserProfile?.uid) {
          if (activeReportCardStudentId != null) {
            TeacherReportCardScreen(
              studentId = activeReportCardStudentId!!,
              onBack = { activeReportCardStudentId = null }
            )
          } else if (activeStudentDetailId != null) {
            StudentDetailScreen(
              studentId = activeStudentDetailId!!,
              onBack = { activeStudentDetailId = null },
              onNavigateToReportCard = { activeReportCardStudentId = it }
            )
          } else {
            val teacherUid = currentUserProfile?.uid
            when (teacherTab) {
              TeacherTab.HOME -> TeacherHomeScreen(
                onNavigateToSetoran = { teacherTab = TeacherTab.SETORAN },
                onNavigateToStudentDetail = { activeStudentDetailId = it },
                onNavigateToMaterials = { teacherTab = TeacherTab.MATERI },
                onNavigateToGroups = { teacherTab = TeacherTab.KELOMPOK },
                onNavigateToStudents = { teacherTab = TeacherTab.SISWA },
                onLogout = { performLogout() },
                teacherUid = teacherUid
              )
              TeacherTab.SETORAN -> SetoranScreen(
                onNavigateToStudentDetail = { activeStudentDetailId = it },
                onNavigateToHome = { teacherTab = TeacherTab.HOME },
                teacherUid = teacherUid
              )
              TeacherTab.KELOMPOK -> KelompokSayaScreen(
                onNavigateToStudents = { teacherTab = TeacherTab.SISWA },
                teacherUid = teacherUid
              )
              TeacherTab.SISWA -> SiswaSayaScreen(
                onNavigateToStudentDetail = { activeStudentDetailId = it },
                onNavigateToSetoran = { teacherTab = TeacherTab.SETORAN },
                teacherUid = teacherUid
              )
              TeacherTab.MATERI -> TeacherMaterialScreen()
            }
          }
        }
      } else {
        // ADMIN ROLE
        if (showPdfPreview) {
          PdfReportPreviewScreen(
            periodId = selectedPeriodIdForPdf,
            onBack = { showPdfPreview = false }
          )
        } else {
          when (adminTab) {
            AdminTab.DASHBOARD -> AdminDashboardScreen(
              onNavigateToTeachers = { adminTab = AdminTab.GURU },
              onNavigateToStudents = { adminTab = AdminTab.SISWA },
              onNavigateToPeriods = { adminTab = AdminTab.PERIODE },
              onNavigateToReports = { adminTab = AdminTab.LAPORAN },
              onLogout = { performLogout() }
            )
            AdminTab.GURU -> AdminTeacherManagementScreen()
            AdminTab.SISWA -> AdminStudentManagementScreen()
            AdminTab.PERIODE -> AdminPeriodManagementScreen()
            AdminTab.MATERI -> AdminMaterialManagementScreen()
            AdminTab.LAPORAN -> AdminReportScreen(
              onNavigateToPdfPreview = { periodId ->
                selectedPeriodIdForPdf = periodId
                showPdfPreview = true
              }
            )
            AdminTab.LOG -> AdminAuditLogScreen()
          }
        }
      }
    }
  }

  // 9 Required Scenarios Quick Selector Modal (DEBUG only)
  if (com.example.BuildConfig.DEBUG && showScenarioModal) {
    AlertDialog(
      onDismissRequest = { showScenarioModal = false },
      title = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Default.Checklist, contentDescription = null, tint = IslamicGreenPrimary)
          Text("9 Skenario Prototipe", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
      },
      text = {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 420.dp)
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Text(
            text = "Pilih alur skenario untuk langsung membuka antarmuka terkait:",
            fontSize = 12.sp,
            color = TextSecondary
          )

          val scenarios = listOf(
            Triple("1. Registrasi Guru Baru", "Formulir pendaftaran guru dan halaman pending.") {
              performLogout()
              showRegistrationScreen = true
              showScenarioModal = false
            },
            Triple("2. Guru Membuat Kelompok", "Pembuatan kelompok belajar dan alokasi siswa.") {
              if (currentUserProfile?.isTeacher == true) {
                activeStudentDetailId = null
                activeReportCardStudentId = null
                teacherTab = TeacherTab.KELOMPOK
                showScenarioModal = false
              }
            },
            Triple("3. Alur Cepat Setoran Siswa", "Benchmark UX utama: input cepat tilawah & kehadiran.") {
              if (currentUserProfile?.isTeacher == true) {
                activeStudentDetailId = null
                activeReportCardStudentId = null
                teacherTab = TeacherTab.SETORAN
                showScenarioModal = false
              }
            },
            Triple("4. Edit Catatan Setoran", "Koreksi rekaman tilawah di riwayat siswa.") {
              if (currentUserProfile?.isTeacher == true) {
                activeReportCardStudentId = null
                activeStudentDetailId = "S1"
                showScenarioModal = false
              }
            },
            Triple("5. Pengisian Rapor Siswa", "Aspek makhraj, tajwid, kelancaran & catatan.") {
              if (currentUserProfile?.isTeacher == true) {
                activeStudentDetailId = null
                activeReportCardStudentId = "S1"
                showScenarioModal = false
              }
            },
            Triple("6. Admin Persetujuan Guru", "Approval/penolakan registrasi guru pending.") {
              if (currentUserProfile?.isAdmin == true) {
                adminTab = AdminTab.GURU
                showPdfPreview = false
                showScenarioModal = false
              }
            },
            Triple("7. Admin Tutup Periode", "Peringatan rapor draft & penutupan semester.") {
              if (currentUserProfile?.isAdmin == true) {
                adminTab = AdminTab.PERIODE
                showPdfPreview = false
                showScenarioModal = false
              }
            },
            Triple("8. Admin Cetak PDF Laporan", "Preview dokumen resmi siap unduh/cetak.") {
              if (currentUserProfile?.isAdmin == true) {
                adminTab = AdminTab.LAPORAN
                showPdfPreview = true
                showScenarioModal = false
              }
            },
            Triple("9. Guru Akses Materi", "Katalog modul, video tahsin, dan pedoman resmi.") {
              if (currentUserProfile?.isTeacher == true) {
                activeStudentDetailId = null
                activeReportCardStudentId = null
                teacherTab = TeacherTab.MATERI
                showScenarioModal = false
              }
            }
          )

          scenarios.forEach { (title, subtitle, action) ->
            Surface(
              onClick = action,
              shape = RoundedCornerShape(8.dp),
              color = Color(0xFFF8FAF9),
              border = BorderStroke(1.dp, BorderSubtle),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.padding(10.dp)) {
                Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = IslamicGreenDark)
                Text(subtitle, fontSize = 11.sp, color = TextSecondary)
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showScenarioModal = false }) {
          Text("Tutup", fontWeight = FontWeight.Bold)
        }
      }
    )
  }
}
