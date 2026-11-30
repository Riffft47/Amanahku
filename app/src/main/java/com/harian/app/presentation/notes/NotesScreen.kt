package com.harian.app.presentation.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.harian.app.core.util.Formatters
import com.harian.app.data.local.entity.NoteCategory
import com.harian.app.data.local.entity.NoteEntity
import com.harian.app.ui.components.EmptyState
import com.harian.app.ui.components.HarianCard

@Composable
fun NotesScreen(onBack: () -> Unit, viewModel: NotesViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()

    if (state.editorId != null || state.editorTitle.isNotEmpty() || state.editorContent.isNotEmpty()) {
        NoteEditor(state = state, viewModel = viewModel, onBack = { viewModel.closeEditor() })
        return
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { viewModel.open(null) }) {
                Icon(Icons.Filled.Add, contentDescription = "Tambah catatan")
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali") }
                Text("Catatan", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                IconButton(onClick = viewModel::toggleGrid) {
                    Icon(
                        if (state.grid) Icons.Filled.ViewList else Icons.Filled.GridView,
                        contentDescription = "Ubah tampilan"
                    )
                }
            }
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::setQuery,
                label = { Text("Cari catatan") },
                modifier = Modifier.fillMaxWidth()
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                item {
                    FilterChip(selected = state.categoryFilter == null, onClick = { viewModel.setCategory(null) }, label = { Text("Semua") })
                }
                items(NoteCategory.entries.size) { index ->
                    val cat = NoteCategory.entries[index]
                    FilterChip(
                        selected = state.categoryFilter == cat,
                        onClick = { viewModel.setCategory(cat) },
                        label = { Text(cat.name.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }
            if (state.filtered.isEmpty()) {
                EmptyState("Belum ada catatan. Tekan + untuk mulai menulis — catatan tersimpan otomatis.")
            } else if (state.grid) {
                LazyVerticalGrid(columns = GridCells.Fixed(2), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.filtered.size) { index ->
                        val note = state.filtered[index]
                        NoteCard(
                            note = note,
                            onClick = { viewModel.open(note) },
                            onPin = { viewModel.togglePin(note) },
                            onDelete = { viewModel.delete(note) }
                        )
                    }
                }
            } else {
                LazyVerticalGrid(columns = GridCells.Fixed(1), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.filtered.size) { index ->
                        val note = state.filtered[index]
                        NoteCard(
                            note = note,
                            onClick = { viewModel.open(note) },
                            onPin = { viewModel.togglePin(note) },
                            onDelete = { viewModel.delete(note) }
                        )
                    }
                }
            }
        }
    }

    state.message?.let { msg ->
        AlertDialog(
            onDismissRequest = viewModel::clearMessage,
            confirmButton = { TextButton(onClick = viewModel::clearMessage) { Text("OK") } },
            text = { Text(msg) }
        )
    }
}

@Composable
private fun NoteCard(note: NoteEntity, onClick: () -> Unit, onPin: () -> Unit, onDelete: () -> Unit) {
    HarianCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(0.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    note.title.ifBlank { "Tanpa judul" },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onPin) {
                    Icon(
                        Icons.Filled.PushPin,
                        contentDescription = "Pin",
                        tint = if (note.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "Hapus")
                }
            }
            Text(
                note.content,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "${note.category.name} · ${Formatters.dateTime(note.updatedAt)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = onClick) { Text("Buka") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoteEditor(state: NotesUiState, viewModel: NotesViewModel, onBack: () -> Unit) {
    Scaffold { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali") }
                Text("Edit Catatan", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = { viewModel.setPinned(!state.editorPinned) }) {
                    Icon(
                        Icons.Filled.PushPin,
                        contentDescription = "Pin",
                        tint = if (state.editorPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            OutlinedTextField(
                value = state.editorTitle,
                onValueChange = viewModel::setTitle,
                label = { Text("Judul") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = state.editorContent,
                onValueChange = viewModel::setContent,
                label = { Text("Isi catatan") },
                modifier = Modifier.fillMaxWidth().weight(1f)
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                items(NoteCategory.entries.size) { index ->
                    val cat = NoteCategory.entries[index]
                    FilterChip(
                        selected = state.editorCategory == cat,
                        onClick = { viewModel.setEditorCategory(cat) },
                        label = { Text(cat.name) }
                    )
                }
            }
            Text(
                "Tersimpan otomatis ke database lokal.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
