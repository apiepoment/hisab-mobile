package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ObservationJournalEntity
import com.example.domain.astronomy.VisibilityStatus
import com.example.ui.HisabUiState
import com.example.ui.components.EditorialCard
import com.example.ui.components.VisibilityStatusBadge
import com.example.ui.theme.MonoMetricStyle
import java.util.Locale

@Composable
fun ObservationScreen(
    state: HisabUiState,
    defaultObserverName: String,
    journals: List<ObservationJournalEntity>,
    onBack: () -> Unit,
    onSave: (title: String, observer: String, sky: String, instrument: String, status: String, notes: String, photoUri: String?) -> Unit,
    onDelete: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("obs_add_fab"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.cd_add_observation))
            }
        },
    ) { inner ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                    Column {
                        Text("OBSERVASI HILAL", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text("Jurnal Pengamatan", style = MaterialTheme.typography.titleLarge)
                    }
                }
            }

            if (journals.isEmpty()) {
                item {
                    EditorialCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                Icons.Outlined.Visibility,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp),
                            )
                            Text("Belum ada catatan observasi", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Tekan tombol + untuk mencatat lokasi, kondisi langit, alat optik, status hilal, dan foto pengamatan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(journals, key = { it.id }) { entry ->
                    val statusEnum = when (entry.visibilityStatus) {
                        "TERLIHAT" -> VisibilityStatus.MET
                        "TIDAK_TERLIHAT" -> VisibilityStatus.NOT_MET
                        else -> VisibilityStatus.MARGINAL
                    }
                    val statusText = when (entry.visibilityStatus) {
                        "TERLIHAT" -> "Terlihat"
                        "TIDAK_TERLIHAT" -> "Tidak Terlihat"
                        else -> "Tidak Pasti"
                    }
                    EditorialCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${entry.observedDateLabel} • ${entry.locationName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    "${String.format(Locale.US, "%.4f", entry.latitudeDeg)}°, ${String.format(Locale.US, "%.4f", entry.longitudeDeg)}°",
                                    style = MonoMetricStyle.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                                )
                            }
                            IconButton(onClick = { onDelete(entry.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.cd_delete))
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            VisibilityStatusBadge(status = statusEnum, customLabel = statusText)
                            Text(
                                "Langit: ${entry.skyCondition} • Alat: ${entry.instrument}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (entry.notes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(entry.notes, style = MaterialTheme.typography.bodySmall)
                        }
                        if (!entry.photoUri.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            AsyncImage(
                                model = Uri.parse(entry.photoUri),
                                contentDescription = stringResource(R.string.cd_photo_attachment),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Pengamat: ${entry.observerName}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddObservationDialog(
            locationName = state.activeLocation.name,
            defaultObserverName = defaultObserverName,
            onDismiss = { showAddDialog = false },
            onSave = { title, obs, sky, instr, status, notes, photoUri ->
                onSave(title, obs, sky, instr, status, notes, photoUri)
                showAddDialog = false
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddObservationDialog(
    locationName: String,
    defaultObserverName: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String?) -> Unit,
) {
    var title by remember { mutableStateOf("Rukyat Hilal — $locationName") }
    var observer by remember { mutableStateOf(defaultObserverName) }
    var sky by remember { mutableStateOf("Cerah") }
    var instrument by remember { mutableStateOf("Teleskop") }
    var status by remember { mutableStateOf("TIDAK_TERLIHAT") }
    var notes by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<Uri?>(null) }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri -> if (uri != null) photoUri = uri }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Catat Observasi Hilal") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Judul Pengamatan") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    OutlinedTextField(
                        value = observer,
                        onValueChange = { observer = it },
                        label = { Text("Nama Pengamat") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    Text("Status Hilal", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("TERLIHAT" to "Terlihat", "TIDAK_TERLIHAT" to "Tidak Terlihat", "TIDAK_PASTI" to "Tidak Pasti").forEach { (k, lbl) ->
                            FilterChip(selected = status == k, onClick = { status = k }, label = { Text(lbl) })
                        }
                    }
                }
                item {
                    Text("Kondisi Langit", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Cerah", "Berawan Tipis", "Mendung", "Kabut").forEach { cond ->
                            FilterChip(selected = sky == cond, onClick = { sky = cond }, label = { Text(cond) })
                        }
                    }
                }
                item {
                    Text("Instrumen", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Mata Telanjang", "Binokular", "Teleskop", "Kamera CCD").forEach { inst ->
                            FilterChip(selected = instrument == inst, onClick = { instrument = inst }, label = { Text(inst) })
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Catatan Lapangan") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (photoUri != null) "Foto Dipilih (Ubah)" else "Pilih Foto Langit")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, observer, sky, instrument, status, notes, photoUri?.toString()) },
            ) { Text("Simpan Jurnal") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}
