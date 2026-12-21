package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.BrandBurgundy
import com.example.ui.theme.BrandBurgundyDeep
import com.example.ui.theme.BrandSand
import com.example.ui.theme.BrandSky
import com.example.ui.theme.MonoMetricStyle
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

private data class OnboardingSlide(
    val tag: String,
    val title: String,
    val description: String,
    val illustrationIndex: Int,
)

private val onboardingSlides = listOf(
    OnboardingSlide(
        tag = "01 / 04 · Platform Falak",
        title = "Kenali Ekosistem HISAB",
        description = "Platform astronomi Islam modern yang menyatukan kalkulasi hilal multi-metode, ephemeris, dan kalender Hijriah secara offline-first.",
        illustrationIndex = 0,
    ),
    OnboardingSlide(
        tag = "02 / 04 · Multi-Metode",
        title = "Hitung & Bandingkan Kriteria",
        description = "Evaluasi posisi hilal dengan Neo-MABIMS, Wujudul Hilal, Yallop, Odeh, Danjon, serta kriteria kustom secara independen dan transparan.",
        illustrationIndex = 1,
    ),
    OnboardingSlide(
        tag = "03 / 04 · Rukyatul Hilal",
        title = "Panduan Lokasi Observasi",
        description = "Temukan koordinat titik rukyat, arah azimut hilal saat ghurub, waktu terbaik pengamatan, serta catat dokumentasi lapangan.",
        illustrationIndex = 2,
    ),
    OnboardingSlide(
        tag = "04 / 04 · Langit & Ibadah",
        title = "Jelajahi Kalender & Ephemeris",
        description = "Pantau fase Bulan aktual, konversi tanggal Masehi-Hijriah, jadwal salat akurat, dan kompas kiblat dalam satu aplikasi.",
        illustrationIndex = 3,
    ),
)

@Composable
fun OnboardingScreen(
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(pageCount = { onboardingSlides.size })
    val scope = rememberCoroutineScope()
    val isFirst = pagerState.currentPage == 0
    val isLast = pagerState.currentPage == onboardingSlides.lastIndex

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Top Bar: Brand Logo & Skip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = BrandBurgundy,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.hisab_logo_full),
                    contentDescription = stringResource(R.string.cd_hisab_logo),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .height(26.dp)
                        .width(98.dp),
                )
            }
            TextButton(
                onClick = {
                    if (isLast) {
                        onComplete()
                    } else {
                        scope.launch { pagerState.animateScrollToPage(onboardingSlides.lastIndex) }
                    }
                },
                modifier = Modifier.testTag("onboarding_skip_button"),
            ) {
                Text(
                    text = "Lewati",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        // Slide Content Pager
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) { page ->
            val slide = onboardingSlides[page]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 12.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Burgundy Illustration Card
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(296.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = BrandBurgundy,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        OnboardingIllustration(
                            index = slide.illustrationIndex,
                            modifier = Modifier.size(196.dp),
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = BrandBurgundyDeep,
                        ) {
                            Text(
                                text = slide.tag,
                                style = MonoMetricStyle.copy(
                                    color = BrandSand,
                                    fontSize = MaterialTheme.typography.bodySmall.fontSize,
                                ),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                Text(
                    text = slide.title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = slide.description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }
        }

        // Bottom Controls: Indicator + Back/Next
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                onboardingSlides.indices.forEach { idx ->
                    val selected = idx == pagerState.currentPage
                    val dotWidth by animateDpAsState(
                        targetValue = if (selected) 32.dp else 8.dp,
                        animationSpec = tween(220),
                        label = "dotWidth",
                    )
                    val dotColor by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        animationSpec = tween(220),
                        label = "dotColor",
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .height(8.dp)
                            .width(dotWidth)
                            .clip(CircleShape)
                            .background(dotColor)
                            .clickable {
                                scope.launch { pagerState.animateScrollToPage(idx) }
                            },
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = {
                        if (!isFirst) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                        }
                    },
                    enabled = !isFirst,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("onboarding_prev_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isFirst) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
                    ),
                ) {
                    Text("Kembali", style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = {
                        if (isLast) {
                            onComplete()
                        } else {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    },
                    modifier = Modifier
                        .weight(2f)
                        .height(52.dp)
                        .testTag("onboarding_next_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text(
                        text = if (isLast) "Mulai Sekarang" else "Lanjutkan",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingIllustration(
    index: Int,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val unit = size.minDimension / 180f

        when (index) {
            0 -> {
                // Slide 1: Discover HISAB (Crescent, orbit rings, star, horizon line)
                drawCircle(
                    color = BrandSand.copy(alpha = 0.35f),
                    radius = 74f * unit,
                    center = Offset(cx, cy),
                    style = Stroke(
                        width = 1.6f * unit,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f * unit, 5f * unit)),
                    ),
                )
                drawCircle(
                    color = BrandSky.copy(alpha = 0.55f),
                    radius = 54f * unit,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.4f * unit),
                )
                // Crescent moon built by subtracting offset circle via Path
                val moonPath = Path().apply {
                    addOval(
                        androidx.compose.ui.geometry.Rect(
                            left = cx - 38f * unit,
                            top = cy - 42f * unit,
                            right = cx + 44f * unit,
                            bottom = cy + 40f * unit,
                        ),
                    )
                }
                val cutPath = Path().apply {
                    addOval(
                        androidx.compose.ui.geometry.Rect(
                            left = cx - 10f * unit,
                            top = cy - 46f * unit,
                            right = cx + 64f * unit,
                            bottom = cy + 28f * unit,
                        ),
                    )
                }
                val crescent = Path.combine(androidx.compose.ui.graphics.PathOperation.Difference, moonPath, cutPath)
                drawPath(path = crescent, color = BrandSand)
                drawCircle(color = BrandSky, radius = 4.5f * unit, center = Offset(cx + 32f * unit, cy - 22f * unit))
                drawCircle(color = BrandSand.copy(alpha = 0.9f), radius = 2.5f * unit, center = Offset(cx + 46f * unit, cy - 6f * unit))
                drawLine(
                    color = BrandSand,
                    start = Offset(24f * unit, 138f * unit),
                    end = Offset(156f * unit, 138f * unit),
                    strokeWidth = 2f * unit,
                    cap = StrokeCap.Round,
                )
            }

            1 -> {
                // Slide 2: Multi-method horizon bars & elongation arc
                drawLine(
                    color = BrandSand,
                    start = Offset(20f * unit, 132f * unit),
                    end = Offset(160f * unit, 132f * unit),
                    strokeWidth = 2f * unit,
                    cap = StrokeCap.Round,
                )
                val barHeights = listOf(42f, 68f, 54f, 84f, 62f, 48f)
                barHeights.forEachIndexed { i, h ->
                    val x = (30f + i * 21f) * unit
                    val col = if (i % 2 == 0) BrandSand.copy(alpha = 0.9f) else BrandSky.copy(alpha = 0.85f)
                    drawRoundRect(
                        color = col,
                        topLeft = Offset(x, 128f * unit - h * unit),
                        size = Size(13f * unit, h * unit),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f * unit, 4f * unit),
                    )
                }
                // Elongation arc above bars
                drawArc(
                    color = BrandSky,
                    startAngle = 205f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(26f * unit, 26f * unit),
                    size = Size(128f * unit, 96f * unit),
                    style = Stroke(
                        width = 2f * unit,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f * unit, 4f * unit)),
                    ),
                )
                drawCircle(color = BrandSand, radius = 6f * unit, center = Offset(90f * unit, 28f * unit))
            }

            2 -> {
                // Slide 3: Rukyatul Hilal Compass & Azimuth Rays
                drawCircle(
                    color = BrandSand.copy(alpha = 0.35f),
                    radius = 70f * unit,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2f * unit),
                )
                drawCircle(
                    color = BrandSky.copy(alpha = 0.5f),
                    radius = 48f * unit,
                    center = Offset(cx, cy),
                    style = Stroke(
                        width = 1.5f * unit,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f * unit, 4f * unit)),
                    ),
                )
                for (deg in 0 until 360 step 45) {
                    val rad = Math.toRadians(deg.toDouble())
                    val inner = if (deg % 90 == 0) 56f else 62f
                    drawLine(
                        color = BrandSand.copy(alpha = if (deg % 90 == 0) 0.95f else 0.55f),
                        start = Offset(cx + cos(rad).toFloat() * inner * unit, cy + sin(rad).toFloat() * inner * unit),
                        end = Offset(cx + cos(rad).toFloat() * 70f * unit, cy + sin(rad).toFloat() * 70f * unit),
                        strokeWidth = if (deg % 90 == 0) 2.5f * unit else 1.5f * unit,
                    )
                }
                // Sightline arrow toward WNW (hilal sunset direction)
                val needle = Path().apply {
                    moveTo(cx - 42f * unit, cy - 26f * unit)
                    lineTo(cx + 8f * unit, cy - 6f * unit)
                    lineTo(cx - 6f * unit, cy + 12f * unit)
                    close()
                }
                drawPath(path = needle, color = BrandSand)
                drawCircle(color = BrandSky, radius = 8f * unit, center = Offset(cx, cy))
                drawCircle(color = BrandBurgundyDeep, radius = 3.5f * unit, center = Offset(cx, cy))
            }

            else -> {
                // Slide 4: Calendar Grid + Sun/Moon Orbital Harmony
                drawRoundRect(
                    color = BrandSand.copy(alpha = 0.2f),
                    topLeft = Offset(34f * unit, 48f * unit),
                    size = Size(112f * unit, 92f * unit),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(14f * unit, 14f * unit),
                )
                drawRoundRect(
                    color = BrandSand,
                    topLeft = Offset(34f * unit, 48f * unit),
                    size = Size(112f * unit, 92f * unit),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(14f * unit, 14f * unit),
                    style = Stroke(width = 2f * unit),
                )
                drawLine(
                    color = BrandSand,
                    start = Offset(34f * unit, 74f * unit),
                    end = Offset(146f * unit, 74f * unit),
                    strokeWidth = 2f * unit,
                )
                for (r in 0..2) {
                    for (c in 0..3) {
                        val dx = (50f + c * 22f) * unit
                        val dy = (88f + r * 18f) * unit
                        val isHi = (r == 1 && c == 2)
                        drawCircle(
                            color = if (isHi) BrandSky else BrandSand.copy(alpha = 0.75f),
                            radius = if (isHi) 5.5f * unit else 3.2f * unit,
                            center = Offset(dx, dy),
                        )
                    }
                }
                // Orbital arc overhead
                drawArc(
                    color = BrandSky,
                    startAngle = 190f,
                    sweepAngle = 160f,
                    useCenter = false,
                    topLeft = Offset(26f * unit, 14f * unit),
                    size = Size(128f * unit, 52f * unit),
                    style = Stroke(width = 2f * unit),
                )
                drawCircle(color = BrandSand, radius = 7f * unit, center = Offset(90f * unit, 15f * unit))
            }
        }
    }
}
