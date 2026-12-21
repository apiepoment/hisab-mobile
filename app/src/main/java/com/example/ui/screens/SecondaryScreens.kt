package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.CalculationHistoryEntity
import com.example.data.local.SavedLocationEntity
import com.example.domain.astronomy.ObserverLocation
import com.example.domain.astronomy.WorshipAndCalendarEngine
import com.example.ui.components.EditorialCard
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import java.util.Locale

@Composable
fun EducationScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    val topics = listOf(
        Triple(
            "Neo-MABIMS (2021)",
            "Kriteria Imkanur Rukyat",
            "Menetapkan dua syarat bersamaan saat Matahari terbenam (ghurub): tinggi hilal minimal 3,0° DAN sudut elongasi minimal 6,4°. Dipakai sebagai acuan regional Indonesia, Brunei Darussalam, Malaysia, dan Singapura.",
        ),
        Triple(
            "Wujudul Hilal",
            "Kriteria Geometris",
            "Menyatakan masuk bulan baru apabila ijtimak (konjungsi) telah terjadi sebelum Matahari terbenam dan Bulan masih berada di atas ufuk (h > 0°) saat Matahari terbenam. Tidak memodelkan peluang optik visibilitas.",
        ),
        Triple(
            "Yallop (1997)",
            "q = (ARCV - f(W')) / 10",
            "f(W') = 11.8371 - 6.3226W' + 0.7319W'² - 0.1018W'³. Membagi peluang kenampakan menjadi Zona A (mudah terlihat) hingga F (di bawah batas model).",
        ),
        Triple(
            "Odeh (2004)",
            "V = ARCV - f(W)",
            "f(W) = 7.1651 - 6.3226W + 0.7319W² - 0.1018W³. Menggunakan data pengamatan global modern ICOP (Zona A ≥ 5.65, B ≥ 2.00, C ≥ -0.96, D < -0.96). Berbeda dari nilai q Yallop.",
        ),
        Triple(
            "Batas Danjon (1936)",
            "Batas Elongasi Geometris",
            "Elongasi minimum sekitar 7° di bawah mana sabit Bulan terputus oleh bayangan topografi kawah dan pegunungan Bulan. Diperlakukan sebagai batas geometris, bukan prediktor tunggal visibilitas.",
        ),
        Triple(
            "Geosentrik vs Toposentrik",
            "Paralaks & Refraksi Atmosfer",
            "Geosentrik diukur dari pusat Bumi; toposentrik dikoreksi ke posisi pengamat di permukaan Bumi (paralaks Bulan bisa mencapai ~1°). Refraksi atmosfer (Bennett) menaikkan posisi tampak dekat ufuk sekitar 0,5° dan tidak boleh diterapkan dua kali.",
        ),
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
                Column {
                    Text("EDUKASI ILMU FALAK", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Panduan Metode & Rumus", style = MaterialTheme.typography.titleLarge)
                }
            }
        }
        items(topics) { (title, subtitle, body) ->
            EditorialCard {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Text(subtitle, style = MonoMetricStyle.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                Spacer(modifier = Modifier.height(6.dp))
                Text(body, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun HistoryScreen(
    history: List<CalculationHistoryEntity>,
    onBack: () -> Unit,
    onLoad: (CalculationHistoryEntity) -> Unit,
    onDelete: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
                Column {
                    Text("ARSIP PERHITUNGAN", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Riwayat Hisab (${history.size})", style = MaterialTheme.typography.titleLarge)
                }
            }
        }
        if (history.isEmpty()) {
            item {
                EditorialCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Text("Belum ada riwayat perhitungan yang disimpan.", style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else {
            items(history, key = { it.id }) { item ->
                EditorialCard(onClick = { onLoad(item) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Ghurub ${item.sunsetTimeLabel} • h ${String.format(Locale.US, "%.2f", item.moonAltitudeDeg)}° • ARCL ${String.format(Locale.US, "%.2f", item.elongationDeg)}°",
                                style = MonoMetricStyle.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                            )
                            Text(
                                "Yallop: ${item.yallopZone} (${String.format(Locale.US, "%.3f", item.yallopQ)}) • Odeh: ${item.odehZone} (${String.format(Locale.US, "%.2f", item.odehV)})",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        IconButton(onClick = { onDelete(item.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.cd_delete))
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (item.neoMabimsMet) StatusSuccessContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Text(
                                if (item.neoMabimsMet) "Neo-MABIMS: Terpenuhi" else "Neo-MABIMS: Belum",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.neoMabimsMet) StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        Text(
                            item.engineVersion,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.CenterVertically),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LocationPickerDialog(
    locations: List<SavedLocationEntity>,
    activeLocationId: Long,
    onDismiss: () -> Unit,
    onSelect: (ObserverLocation) -> Unit,
    onAddCustom: (name: String, lat: Double, lon: Double, elev: Double, offset: Double) -> Unit,
    onDeleteCustom: (Long) -> Unit,
) {
    val context = LocalContext.current
    var showAddForm by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var latText by remember { mutableStateOf("-6.1754") }
    var lonText by remember { mutableStateOf("106.8272") }
    var elevText by remember { mutableStateOf("15") }
    var tzText by remember { mutableStateOf("7") }
    var gpsStatus by remember { mutableStateOf<String?>(null) }

    val readGps: () -> Unit = {
        val loc = getLastKnownLocationSafe(context)
        if (loc != null) {
            latText = String.format(Locale.US, "%.4f", loc.first)
            lonText = String.format(Locale.US, "%.4f", loc.second)
            elevText = String.format(Locale.US, "%.0f", loc.third.coerceAtLeast(0.0))
            if (name.isBlank()) name = "Lokasi GPS Saya"
            gpsStatus = "Koordinat GPS diperoleh."
            showAddForm = true
        } else {
            gpsStatus = "Sinyal lokasi belum tersedia. Masukkan koordinat manual."
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) readGps() else gpsStatus = "Izin lokasi ditolak."
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (showAddForm) "Tambah Lokasi Baru" else "Pilih Lokasi Pengamatan") },
        text = {
            if (showAddForm) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Lokasi") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = latText, onValueChange = { latText = it }, label = { Text("Lintang (°)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = lonText, onValueChange = { lonText = it }, label = { Text("Bujur (°)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = elevText, onValueChange = { elevText = it }, label = { Text("Elevasi (m)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = tzText, onValueChange = { tzText = it }, label = { Text("UTC (+/-)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedButton(
                        onClick = {
                            val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            if (hasFine || hasCoarse) readGps()
                            else permLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ambil dari GPS Perangkat")
                    }
                    if (gpsStatus != null) {
                        Text(gpsStatus!!, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.height(320.dp),
                ) {
                    item {
                        OutlinedButton(
                            onClick = {
                                val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                                val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                                if (hasFine || hasCoarse) readGps()
                                else permLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Outlined.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Gunakan GPS Saat Ini")
                        }
                        if (gpsStatus != null) {
                            Text(gpsStatus!!, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    items(locations, key = { it.id }) { loc ->
                        val isActive = loc.id == activeLocationId
                        Surface(
                            onClick = {
                                onSelect(loc.toDomain())
                                onDismiss()
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(loc.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${String.format(Locale.US, "%.3f", loc.latitudeDeg)}°, ${String.format(Locale.US, "%.3f", loc.longitudeDeg)}° • ${loc.timezoneLabel}",
                                        style = MonoMetricStyle.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                                    )
                                }
                                if (isActive) {
                                    Icon(Icons.Outlined.Check, contentDescription = "Aktif", tint = MaterialTheme.colorScheme.primary)
                                } else if (!loc.isPreset) {
                                    IconButton(onClick = { onDeleteCustom(loc.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus lokasi")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (showAddForm) {
                Button(
                    onClick = {
                        val lat = latText.replace(',', '.').toDoubleOrNull() ?: return@Button
                        val lon = lonText.replace(',', '.').toDoubleOrNull() ?: return@Button
                        val elev = elevText.replace(',', '.').toDoubleOrNull() ?: 10.0
                        val off = tzText.replace(',', '.').toDoubleOrNull() ?: 7.0
                        val finalName = name.trim().ifEmpty { "Lokasi Kustom" }
                        onAddCustom(finalName, lat, lon, elev, off)
                        onDismiss()
                    },
                ) { Text("Simpan Lokasi") }
            } else {
                Button(onClick = { showAddForm = true }) { Text("+ Tambah Manual") }
            }
        },
        dismissButton = {
            TextButton(onClick = { if (showAddForm) showAddForm = false else onDismiss() }) {
                Text(if (showAddForm) "Kembali" else "Tutup")
            }
        },
    )
}

@SuppressLint("MissingPermission")
private fun getLastKnownLocationSafe(context: Context): Triple<Double, Double, Double>? {
    return try {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
        for (p in providers) {
            val l = lm.getLastKnownLocation(p)
            if (l != null) return Triple(l.latitude, l.longitude, l.altitude)
        }
        null
    } catch (_: SecurityException) {
        null
    } catch (_: Exception) {
        null
    }
}
