package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.data.local.UserPreferences
import com.example.ui.HisabUiState
import com.example.ui.SubScreen
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.EditorialCard
import com.example.ui.components.HisabLogoBanner

@Composable
fun ProfileScreen(
    state: HisabUiState,
    preferences: UserPreferences,
    historyCount: Int,
    journalCount: Int,
    onToggleDarkMode: (Boolean) -> Unit,
    onOpenLocationPicker: () -> Unit,
    onOpenSubScreen: (SubScreen) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text("PENGATURAN & TENTANG", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text("Profil & Preferensi", style = MaterialTheme.typography.headlineMedium)
            }
        }

        // Brand Identity Card using User's Logo
        item {
            HisabLogoBanner(height = 64.dp)
        }

        // Active Location & Display
        item {
            EditorialCard {
                Text("Pengaturan Tampilan & Lokasi", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Outlined.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("Mode Gelap (Obsidian)", style = MaterialTheme.typography.bodyMedium)
                            Text("Nyaman untuk rukyat malam hari", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = preferences.darkModeEnabled, onCheckedChange = onToggleDarkMode)
                }
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(8.dp))
                MenuRow(
                    icon = Icons.Outlined.LocationOn,
                    title = "Lokasi Pengamatan Aktif",
                    subtitle = "${state.activeLocation.name} (${state.activeLocation.timezoneLabel})",
                    onClick = onOpenLocationPicker,
                )
            }
        }

        // Modules & Archive
        item {
            EditorialCard {
                Text("Modul & Data Lokal", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(8.dp))
                MenuRow(
                    icon = Icons.Outlined.History,
                    title = "Riwayat Perhitungan Hisab",
                    subtitle = "$historyCount arsip tersimpan offline",
                    onClick = { onOpenSubScreen(SubScreen.HISTORY) },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                MenuRow(
                    icon = Icons.Outlined.Visibility,
                    title = "Jurnal Observasi Hilal",
                    subtitle = "$journalCount catatan lapangan",
                    onClick = { onOpenSubScreen(SubScreen.OBSERVATION) },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                MenuRow(
                    icon = Icons.Outlined.Explore,
                    title = "Waktu Salat & Kompas Kiblat",
                    subtitle = preferences.prayerMethod.label,
                    onClick = { onOpenSubScreen(SubScreen.WORSHIP) },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                MenuRow(
                    icon = Icons.Outlined.AutoStories,
                    title = "Edukasi Ilmu Falak",
                    subtitle = "Penjelasan 6 metode & rumus",
                    onClick = { onOpenSubScreen(SubScreen.EDUCATION) },
                )
            }
        }

        // About & Engine Info
        item {
            EditorialCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                Text("Tentang HISAB Mobile", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Calculate the Sky. Understand the Hilal.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Versi Aplikasi: 1.0.0 (Offline-First)\n" +
                        "Engine Astronomi: Meeus Ch. 25/47 (ELP2000-lite)\n" +
                        "Skala Waktu: UTC → UT1/TT (Espenak-Meeus ΔT)\n" +
                        "Penyimpanan Lokal: SQLite Room + DataStore",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item { DisclaimerBanner() }
    }
}

@Composable
private fun MenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    EditorialCard(
        onClick = onClick,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.0f),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text(title, style = MaterialTheme.typography.bodyMedium)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
