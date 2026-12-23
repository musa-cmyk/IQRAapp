package com.example.ui.splash

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val SplashGreenDeep = Color(0xFF0B3B24)
private val SplashGreen = Color(0xFF14532D)
private val SplashGreenLight = Color(0xFF23854B)
/** Warna kotak logo — sama persis dengan logo di layar login. */
private val LogoTileGreen = Color(0xFF166534)
private val SplashGold = Color(0xFFD4AF37)
private val SplashGoldSoft = Color(0xFFF3E3A3)

/** Lama minimum animasi pembuka agar seluruh rangkaian sempat tampil. */
private const val MIN_INTRO_MS = 2600L
private const val EXIT_MS = 450

/**
 * Layar pembuka beranimasi IQRAapp.
 *
 * Urutan: ornamen bintang delapan (rub el hizb) berputar pelan & muncul → logo memantul masuk
 * dengan gelombang cahaya → huruf "IQRAapp" muncul satu per satu → tagline → status
 * dengan titik memantul. Pemeriksaan akun berjalan di latar belakang; layar ini baru
 * selesai jika [isReady] true DAN animasi minimum sudah tuntas, lalu memudar keluar.
 */
@Composable
fun AnimatedSplashScreen(
  isReady: Boolean,
  onFinished: () -> Unit,
  modifier: Modifier = Modifier
) {
  val ready by rememberUpdatedState(isReady)
  val finish by rememberUpdatedState(onFinished)

  // Animasi masuk
  val ornamentAlpha = remember { Animatable(0f) }
  val logoScale = remember { Animatable(0.55f) }
  val logoAlpha = remember { Animatable(0f) }
  val taglineAlpha = remember { Animatable(0f) }
  val bottomAlpha = remember { Animatable(0f) }
  // Animasi keluar
  val exitAlpha = remember { Animatable(1f) }
  val exitScale = remember { Animatable(1f) }

  val title = "IQRAapp"
  val letterProgress = remember { title.map { Animatable(0f) } }

  LaunchedEffect(Unit) {
    launch { ornamentAlpha.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
    launch {
      delay(150)
      launch { logoAlpha.animateTo(1f, tween(500)) }
      logoScale.animateTo(1f, spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessLow))
    }
    launch {
      delay(900)
      letterProgress.forEachIndexed { i, anim ->
        launch {
          delay(i * 70L)
          anim.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow))
        }
      }
    }
    launch {
      delay(1500)
      taglineAlpha.animateTo(1f, tween(600))
    }
    launch {
      delay(1800)
      bottomAlpha.animateTo(1f, tween(500))
    }

    delay(MIN_INTRO_MS)
    // Tunggu pemeriksaan akun selesai (status di bawah terus beranimasi)
    while (!ready) delay(100)

    launch { exitScale.animateTo(1.06f, tween(EXIT_MS, easing = FastOutSlowInEasing)) }
    exitAlpha.animateTo(0f, tween(EXIT_MS, easing = FastOutSlowInEasing))
    finish()
  }

  // Animasi berulang
  val infinite = rememberInfiniteTransition(label = "splash")
  val rotation by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(tween(24000, easing = LinearEasing)),
    label = "rotation"
  )
  val ripple by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing)),
    label = "ripple"
  )
  val dotPhase by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
    label = "dots"
  )

  // Pesan status bergantian
  val messages = remember {
    listOf("Menyiapkan halaman", "Memeriksa akun", "Memuat data pembelajaran")
  }
  // Titik tengah logo yang sebenarnya (agar bintang & gelombang tepat di belakang logo)
  var logoCenter by remember { mutableStateOf<Offset?>(null) }

  var messageIndex by remember { mutableIntStateOf(0) }
  LaunchedEffect(Unit) {
    delay(1800)
    while (true) {
      delay(1400)
      messageIndex = (messageIndex + 1) % messages.size
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .alpha(exitAlpha.value)
      // Tahan sentuhan agar layar di bawahnya tidak tertekan selama animasi
      .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
      .background(
        Brush.radialGradient(
          colors = listOf(SplashGreenLight, SplashGreen, SplashGreenDeep),
          radius = 1400f
        )
      )
      .testTag("animated_splash"),
    contentAlignment = Alignment.Center
  ) {
    // Ornamen geometris latar
    Canvas(
      modifier = Modifier
        .fillMaxSize()
        .alpha(ornamentAlpha.value)
    ) {
      val center = logoCenter ?: Offset(size.width / 2f, size.height * 0.42f)
      val base = size.minDimension
      // Satu bintang delapan yang tegas (tanpa bintang/lingkaran kedua yang tampak seperti bayangan)
      rotate(rotation, pivot = center) {
        drawEightPointStar(center, base * 0.42f, SplashGold.copy(alpha = 0.22f), 1.5.dp.toPx())
      }
      // Gelombang cahaya dari logo
      for (k in 0..1) {
        val p = (ripple + k * 0.5f) % 1f
        drawCircle(
          color = SplashGoldSoft.copy(alpha = (1f - p) * 0.35f * logoAlpha.value),
          radius = base * (0.16f + 0.22f * p),
          center = center,
          style = Stroke(width = 1.5.dp.toPx())
        )
      }
    }

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .scale(exitScale.value)
        .offset(y = (-24).dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      // Logo — sama persis dengan logo di layar login (kotak hijau 72dp, sudut 18dp,
      // gambar 54dp sudut 12dp), hanya diperbesar 1,5x.
      Box(
        modifier = Modifier
          .onGloballyPositioned { logoCenter = it.boundsInRoot().center }
          .scale(logoScale.value)
          .alpha(logoAlpha.value)
          .size(108.dp)
          .clip(RoundedCornerShape(27.dp))
          .background(LogoTileGreen),
        contentAlignment = Alignment.Center
      ) {
        Image(
          painter = painterResource(id = R.drawable.iqra_icon_1789912466269),
          contentDescription = "Logo IQRAapp",
          modifier = Modifier
            .size(81.dp)
            .clip(RoundedCornerShape(18.dp)),
          contentScale = ContentScale.Fit
        )
      }

      Spacer(modifier = Modifier.height(28.dp))

      // Judul muncul huruf demi huruf
      Row(horizontalArrangement = Arrangement.Center) {
        title.forEachIndexed { i, ch ->
          val p = letterProgress[i].value
          Text(
            text = ch.toString(),
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp,
            color = Color.White,
            modifier = Modifier
              .alpha(p.coerceIn(0f, 1f))
              .offset(y = ((1f - p) * 18f).dp)
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text = "Sistem Monitoring & Evaluasi Pembelajaran Qur'an",
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = Color.White.copy(alpha = 0.78f),
        textAlign = TextAlign.Center,
        modifier = Modifier
          .padding(horizontal = 32.dp)
          .alpha(taglineAlpha.value)
          .offset(y = ((1f - taglineAlpha.value) * 8f).dp)
      )
    }

    // Bagian bawah: status + titik memantul
    Column(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(bottom = 44.dp)
        .alpha(bottomAlpha.value),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        for (i in 0..2) {
          val t = ((dotPhase - i * 0.18f) % 1f + 1f) % 1f
          val bounce = if (t < 0.5f) sin(t * 2f * PI.toFloat()) else 0f
          Box(
            modifier = Modifier
              .offset(y = (-bounce * 8f).dp)
              .size(8.dp)
              .alpha(0.5f + bounce * 0.5f)
              .clip(CircleShape)
              .background(SplashGold)
          )
        }
      }
      Spacer(modifier = Modifier.height(14.dp))
      Crossfade(targetState = messages[messageIndex], label = "status") { msg ->
        Text(
          text = msg,
          fontSize = 12.sp,
          color = Color.White.copy(alpha = 0.7f),
          letterSpacing = 0.4.sp
        )
      }
    }

  }
}

/** Bintang delapan sudut (dua persegi berpotongan 45°). */
private fun DrawScope.drawEightPointStar(center: Offset, radius: Float, color: Color, strokeWidth: Float) {
  for (square in 0..1) {
    val path = Path()
    for (corner in 0..3) {
      val angle = (PI / 4 * square + PI / 2 * corner + PI / 4).toFloat()
      val x = center.x + radius * cos(angle)
      val y = center.y + radius * sin(angle)
      if (corner == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color, style = Stroke(width = strokeWidth))
  }
}
