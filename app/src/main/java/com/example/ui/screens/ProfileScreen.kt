package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Brightness3
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Slideshow
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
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
    onToggleRedLightMode: (Boolean) -> Unit,
    onUpdateReminders: (Boolean?, Boolean?, Boolean?) -> Unit,
    onNotifyMessage: (String) -> Unit,
    onOpenLocationPicker: () -> Unit,
    onOpenSubScreen: (SubScreen) -> Unit,
    onReplaySplash: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onLogoutOrOpenAuth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            pendingAction?.invoke()
        } else {
            onNotifyMessage("Izin notifikasi ditolak — pengingat tidak akan muncul.")
        }
        pendingAction = null
    }

    fun requestOrEnableReminder(enabling: Boolean, apply: () -> Unit) {
        if (!enabling || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            apply()
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            apply()
        } else {
            pendingAction = apply
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val isSignedIn = !preferences.isGuestOffline && preferences.loggedInEmail.isNotBlank()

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

        // Account Card
        item {
            EditorialCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isSignedIn) preferences.loggedInName else "Mode Offline (Tamu)",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = if (isSignedIn) preferences.loggedInEmail else "Akun lokal belum masuk — data tetap tersimpan di perangkat.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onLogoutOrOpenAuth,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("profile_auth_action_button"),
                ) {
                    Icon(
                        imageVector = if (isSignedIn) Icons.AutoMirrored.Outlined.Logout else Icons.Outlined.Person,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = if (isSignedIn) "Keluar / Ganti Akun" else "Masuk / Daftar Akun",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.WbTwilight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("Mode Malam Merah (Observatorium)", style = MaterialTheme.typography.bodyMedium)
                            Text("Menjaga adaptasi gelap mata saat rukyat", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(
                        checked = preferences.redLightModeEnabled,
                        onCheckedChange = onToggleRedLightMode,
                        modifier = Modifier.testTag("profile_red_light_switch"),
                    )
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

        // Automatic Offline Reminders (AlarmManager)
        item {
            EditorialCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Notifikasi & Pengingat Otomatis", style = MaterialTheme.typography.titleSmall)
                }
                Text(
                    "Dijadwalkan secara lokal di perangkat (offline) menggunakan AlarmManager.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))
                ReminderSwitchRow(
                    title = "Jadwal Salat Harian",
                    subtitle = "Subuh, Dzuhur, Ashar, Maghrib, Isya",
                    checked = preferences.remindPrayers,
                    testTag = "remind_prayers_switch",
                    onToggle = { enabled ->
                        requestOrEnableReminder(enabled) { onUpdateReminders(enabled, null, null) }
                    },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ReminderSwitchRow(
                    title = "Ijtimak Berikutnya (H-1 Jam)",
                    subtitle = "Pengingat konjungsi geosentrik bulan baru",
                    checked = preferences.remindIjtimak,
                    testTag = "remind_ijtimak_switch",
                    onToggle = { enabled ->
                        requestOrEnableReminder(enabled) { onUpdateReminders(null, enabled, null) }
                    },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ReminderSwitchRow(
                    title = "Rashdul Qiblat",
                    subtitle = "Harian & Istiwa A'zam (27–28 Mei, 15–16 Jul)",
                    checked = preferences.remindRashdulQiblat,
                    testTag = "remind_rashdul_switch",
                    onToggle = { enabled ->
                        requestOrEnableReminder(enabled) { onUpdateReminders(null, null, enabled) }
                    },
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
                    icon = Icons.Outlined.Map,
                    title = "Peta Visibilitas Hilal Indonesia",
                    subtitle = "Kontur Neo-MABIMS, Yallop & Odeh",
                    onClick = { onOpenSubScreen(SubScreen.VISIBILITY_MAP) },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                MenuRow(
                    icon = Icons.Outlined.CameraAlt,
                    title = "AR Sky Finder",
                    subtitle = "Kamera & reticle sensor menuju hilal",
                    onClick = { onOpenSubScreen(SubScreen.AR_SKY_FINDER) },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                MenuRow(
                    icon = Icons.Outlined.CalendarMonth,
                    title = "Hisab Otomatis 12 Bulan Hijriah",
                    subtitle = "Komparasi 1 tahun & ekspor CSV",
                    onClick = { onOpenSubScreen(SubScreen.ANNUAL_HIJRI) },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                MenuRow(
                    icon = Icons.Outlined.Brightness3,
                    title = "Detektor Gerhana (Kusuf & Khusuf)",
                    subtitle = "Gerhana Matahari & Bulan tahunan",
                    onClick = { onOpenSubScreen(SubScreen.ECLIPSE) },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                MenuRow(
                    icon = Icons.Outlined.AutoStories,
                    title = "Edukasi Ilmu Falak",
                    subtitle = "Penjelasan 6 metode & rumus",
                    onClick = { onOpenSubScreen(SubScreen.EDUCATION) },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                MenuRow(
                    icon = Icons.Outlined.PlayCircleOutline,
                    title = "Putar Ulang Intro Video",
                    subtitle = "Lihat layar pembuka aplikasi",
                    onClick = onReplaySplash,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                MenuRow(
                    icon = Icons.Outlined.Slideshow,
                    title = "Ulangi Pengenalan (Onboarding)",
                    subtitle = "Panduan 4 langkah HISAB Mobile",
                    onClick = onReplayOnboarding,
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

@Composable
private fun ReminderSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onToggle: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            modifier = Modifier.testTag(testTag),
        )
    }
}

