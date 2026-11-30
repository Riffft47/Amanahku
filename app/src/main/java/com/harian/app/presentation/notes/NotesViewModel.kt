package com.harian.app.presentation.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.harian.app.data.local.entity.NoteCategory
import com.harian.app.data.local.entity.NoteEntity
import com.harian.app.data.repository.NoteRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NotesUiState(
    val notes: List<NoteEntity> = emptyList(),
    val filtered: List<NoteEntity> = emptyList(),
    val query: String = "",
    val categoryFilter: NoteCategory? = null,
    val grid: Boolean = true,
    val editorId: Long? = null,
    val editorTitle: String = "",
    val editorContent: String = "",
    val editorCategory: NoteCategory = NoteCategory.PRIBADI,
    val editorPinned: Boolean = false,
    val message: String? = null
)

@HiltViewModel
class NotesViewModel @Inject constructor(private val repo: NoteRepository) : ViewModel() {

    private val _state = MutableStateFlow(NotesUiState())
    val state: StateFlow<NotesUiState> = _state

    init {
        repo.observeAll().onEach { notes ->
            _state.value = _state.value.copy(notes = notes)
            applyFilter()
        }.launchIn(viewModelScope)

        viewModelScope.launch {
            while (true) {
                delay(1200)
                autosave()
            }
        }
    }

    private fun applyFilter() {
        val s = _state.value
        var list = s.notes
        if (s.categoryFilter != null) list = list.filter { it.category == s.categoryFilter }
        if (s.query.isNotBlank()) {
            val q = s.query.lowercase()
            list = list.filter { it.title.lowercase().contains(q) || it.content.lowercase().contains(q) }
        }
        _state.value = s.copy(filtered = list)
    }

    fun setQuery(q: String) {
        _state.value = _state.value.copy(query = q)
        applyFilter()
    }

    fun setCategory(category: NoteCategory?) {
        _state.value = _state.value.copy(categoryFilter = category)
        applyFilter()
    }

    fun toggleGrid() {
        _state.value = _state.value.copy(grid = !_state.value.grid)
    }

    fun open(note: NoteEntity?) {
        _state.value = _state.value.copy(
            editorId = note?.id,
            editorTitle = note?.title ?: "",
            editorContent = note?.content ?: "",
            editorCategory = note?.category ?: NoteCategory.PRIBADI,
            editorPinned = note?.pinned ?: false
        )
    }

    fun closeEditor() {
        viewModelScope.launch { autosave(force = true) }
        _state.value = _state.value.copy(editorId = null, editorTitle = "", editorContent = "", editorPinned = false)
    }

    fun setTitle(value: String) {
        _state.value = _state.value.copy(editorTitle = value)
    }

    fun setContent(value: String) {
        _state.value = _state.value.copy(editorContent = value)
    }

    fun setEditorCategory(value: NoteCategory) {
        _state.value = _state.value.copy(editorCategory = value)
        viewModelScope.launch { autosave(force = true) }
    }

    fun setPinned(value: Boolean) {
        _state.value = _state.value.copy(editorPinned = value)
        viewModelScope.launch { autosave(force = true) }
    }

    /** Autosave: hanya menyimpan jika ada isi dan berubah. */
    private suspend fun autosave(force: Boolean = false) {
        val s = _state.value
        if (s.editorTitle.isBlank() && s.editorContent.isBlank()) return
        val now = System.currentTimeMillis()
        if (s.editorId == null) {
            if (s.editorTitle.isBlank() && s.editorContent.isBlank()) return
            val id = repo.insert(
                NoteEntity(
                    title = s.editorTitle,
                    content = s.editorContent,
                    category = s.editorCategory,
                    pinned = s.editorPinned,
                    createdAt = now,
                    updatedAt = now
                )
            )
            _state.value = _state.value.copy(editorId = id)
        } else {
            val existing = repo.getById(s.editorId) ?: return
            if (!force && existing.title == s.editorTitle && existing.content == s.editorContent &&
                existing.category == s.editorCategory && existing.pinned == s.editorPinned
            ) return
            repo.update(
                existing.copy(
                    title = s.editorTitle,
                    content = s.editorContent,
                    category = s.editorCategory,
                    pinned = s.editorPinned,
                    updatedAt = now
                )
            )
        }
    }

    fun delete(note: NoteEntity) {
        viewModelScope.launch {
            repo.delete(note.id)
            _state.value = _state.value.copy(message = "Catatan dihapus.")
        }
    }

    fun togglePin(note: NoteEntity) {
        viewModelScope.launch { repo.update(note.copy(pinned = !note.pinned, updatedAt = System.currentTimeMillis())) }
    }

    fun clearMessage() {
        _state.value = _state.value.copy(message = null)
    }
}
