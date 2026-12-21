package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.astronomy.EphemerisRow
import com.example.domain.astronomy.VisibilityStatus
import com.example.ui.theme.BrandBurgundy
import com.example.ui.theme.BrandBurgundyDeep
import com.example.ui.theme.BrandSand
import com.example.ui.theme.BrandSky
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorContainer
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import kotlin.math.abs

/**
 * Displays the user's silver/white embossed HISAB Mobile logo over a rich Burgundy surface
 * so the emblem and typography have crisp editorial contrast.
 */
@Composable
fun HisabLogoBanner(
    modifier: Modifier = Modifier,
    height: Dp = 64.dp,
) {
    val cd = stringResource(R.string.cd_hisab_logo)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(BrandBurgundyDeep, BrandBurgundy),
                ),
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.hisab_logo_full),
            contentDescription = cd,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .height(height),
        )
    }
}

@Composable
fun HisabEmblemMark(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
) {
    val cd = stringResource(R.string.cd_hisab_logo)
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(BrandBurgundyDeep, BrandBurgundy),
                ),
            )
            .padding(4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.hisab_emblem_fg),
            contentDescription = cd,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
fun EditorialCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
        ) {
            Column(modifier = Modifier.padding(16.dp), content = content)
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
        ) {
            Column(modifier = Modifier.padding(16.dp), content = content)
        }
    }
}

@Composable
fun MetricTile(
    label: String,
    value: String,
    unit: String = "",
    subtitle: String? = null,
    accentColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = value,
                    style = MonoMetricStyle.copy(
                        fontSize = MaterialTheme.typography.titleLarge.fontSize,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                    ),
                    maxLines = 1,
                )
                if (unit.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 2.dp),
                    )
                }
            }
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun VisibilityStatusBadge(
    status: VisibilityStatus,
    customLabel: String? = null,
    modifier: Modifier = Modifier,
) {
    val (bg, fg, icon) = when (status) {
        VisibilityStatus.MET -> Triple(StatusSuccessContainer, StatusSuccess, Icons.Outlined.CheckCircle)
        VisibilityStatus.MARGINAL -> Triple(StatusWarningContainer, StatusWarning, Icons.Outlined.WarningAmber)
        VisibilityStatus.NOT_MET -> Triple(StatusErrorContainer, StatusError, Icons.Outlined.Cancel)
        VisibilityStatus.GEOMETRIC_ONLY -> Triple(StatusInfoContainer, StatusInfo, Icons.Outlined.Info)
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = customLabel ?: status.labelId,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun DisclaimerBanner(
    modifier: Modifier = Modifier,
    text: String = stringResource(R.string.disclaimer_official),
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(18.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

/**
 * Renders the astronomical lunar disk illumination fraction accurately using Canvas paths.
 */
@Composable
fun MoonPhaseGraphic(
    illuminationPercent: Double,
    isWaxing: Boolean,
    size: Dp = 96.dp,
    modifier: Modifier = Modifier,
    darkDiskColor: Color = Color(0xFF28181A),
    litDiskColor: Color = BrandSand,
    glowColor: Color = BrandSky.copy(alpha = 0.25f),
) {
    val fraction = (illuminationPercent / 100.0).coerceIn(0.0, 1.0)
    val cd = stringResource(R.string.cd_moon_phase)
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "$cd ${String.format("%.1f", illuminationPercent)}%" },
    ) {
        val radius = this.size.minDimension * 0.41f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)

        // Subtle observatory halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glowColor, Color.Transparent),
                center = center,
                radius = radius * 1.38f,
            ),
            radius = radius * 1.38f,
            center = center,
        )

        // Unlit disk (earthshine base)
        drawCircle(color = darkDiskColor, radius = radius, center = center)
        drawCircle(
            color = litDiskColor.copy(alpha = 0.28f),
            radius = radius,
            center = center,
            style = Stroke(width = 1.5f),
        )

        if (fraction > 0.005) {
            if (fraction >= 0.995) {
                drawCircle(color = litDiskColor, radius = radius, center = center)
            } else {
                // Draw lit hemisphere + terminator ellipse
                val ovalHalfWidth = (abs(1.0 - 2.0 * fraction) * radius).toFloat()
                val circleRect = Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius)
                val ellipseRect = Rect(
                    center.x - ovalHalfWidth,
                    center.y - radius,
                    center.x + ovalHalfWidth,
                    center.y + radius,
                )
                val path = Path()
                if (isWaxing) {
                    // Right half lit
                    path.arcTo(circleRect, -90f, 180f, true)
                    if (fraction < 0.5) {
                        // Crescent: subtract inner right ellipse
                        path.arcTo(ellipseRect, 90f, -180f, false)
                    } else {
                        // Gibbous: add inner left ellipse
                        path.arcTo(ellipseRect, 90f, 180f, false)
                    }
                } else {
                    // Left half lit
                    path.arcTo(circleRect, 90f, 180f, true)
                    if (fraction < 0.5) {
                        path.arcTo(ellipseRect, -90f, -180f, false)
                    } else {
                        path.arcTo(ellipseRect, -90f, 180f, false)
                    }
                }
                path.close()
                drawPath(path = path, color = litDiskColor)
            }
        }
    }
}

/**
 * 24-hour altitude chart comparing Sun (warm gold/amber) and Moon (burgundy) relative to 0° horizon.
 */
@Composable
fun AltitudeCurveChart(
    rows: List<EphemerisRow>,
    highlightHour: Int? = null,
    modifier: Modifier = Modifier,
) {
    val cd = stringResource(R.string.cd_sky_chart)
    val horizonColor = MaterialTheme.colorScheme.outline
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val sunColor = Color(0xFFC48214)
    val moonColor = MaterialTheme.colorScheme.primary

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(horizontal = 10.dp, vertical = 14.dp)
                .semantics { contentDescription = cd },
        ) {
            if (rows.isEmpty()) return@Canvas
            val w = this.size.width
            val h = this.size.height
            val minAlt = -90.0
            val maxAlt = 90.0

            fun xForIndex(i: Int): Float = (i.toFloat() / (rows.size - 1).coerceAtLeast(1)) * w
            fun yForAlt(alt: Double): Float {
                val clamped = alt.coerceIn(minAlt, maxAlt)
                return ((maxAlt - clamped) / (maxAlt - minAlt)).toFloat() * h
            }

            // Grid lines at +60, +30, 0, -30, -60
            listOf(60.0, 30.0, -30.0, -60.0).forEach { deg ->
                val y = yForAlt(deg)
                drawLine(color = gridColor, start = Offset(0f, y), end = Offset(w, y), strokeWidth = 1f)
            }
            // Horizon 0°
            val yZero = yForAlt(0.0)
            drawLine(
                color = horizonColor,
                start = Offset(0f, yZero),
                end = Offset(w, yZero),
                strokeWidth = 2.2f,
            )

            // Sun path
            val sunPath = Path()
            rows.forEachIndexed { idx, row ->
                val x = xForIndex(idx)
                val y = yForAlt(row.sunAltDeg)
                if (idx == 0) sunPath.moveTo(x, y) else sunPath.lineTo(x, y)
            }
            drawPath(
                path = sunPath,
                color = sunColor,
                style = Stroke(width = 4.5f, cap = StrokeCap.Round),
            )

            // Moon path
            val moonPath = Path()
            rows.forEachIndexed { idx, row ->
                val x = xForIndex(idx)
                val y = yForAlt(row.moonAltDeg)
                if (idx == 0) moonPath.moveTo(x, y) else moonPath.lineTo(x, y)
            }
            drawPath(
                path = moonPath,
                color = moonColor,
                style = Stroke(width = 4.5f, cap = StrokeCap.Round),
            )

            // Highlight vertical marker (e.g., sunset or current hour)
            if (highlightHour != null && highlightHour in 0..23) {
                val x = xForIndex(highlightHour)
                drawLine(
                    color = StatusInfo.copy(alpha = 0.7f),
                    start = Offset(x, 0f),
                    end = Offset(x, h),
                    strokeWidth = 2f,
                )
                val r = rows[highlightHour]
                drawCircle(color = sunColor, radius = 6f, center = Offset(x, yForAlt(r.sunAltDeg)))
                drawCircle(color = moonColor, radius = 6f, center = Offset(x, yForAlt(r.moonAltDeg)))
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("00:00", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                LegendDot(color = sunColor, label = "Matahari")
                LegendDot(color = moonColor, label = "Bulan")
                LegendDot(color = horizonColor, label = "Ufuk 0°")
            }
            Text("23:00", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
