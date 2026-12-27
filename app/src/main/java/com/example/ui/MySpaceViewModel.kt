package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MySpaceRepository
import com.example.data.PaperNote
import com.example.data.RoomThemePreset
import com.example.data.StudyResource
import com.example.data.StudyTask
import com.example.data.TaskStatus
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@OptIn(ExperimentalCoroutinesApi::class)
class MySpaceViewModel(
    private val repository: MySpaceRepository,
    val currentUserId: String,
    val initialDisplayName: String,
    val initialEmail: String
) : ViewModel() {

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _retryTrigger = MutableStateFlow(0)

    private val _isSavingRoom = MutableStateFlow(false)
    val isSavingRoom: StateFlow<Boolean> = _isSavingRoom.asStateFlow()

    private val _onboardingError = MutableStateFlow<String?>(null)
    val onboardingError: StateFlow<String?> = _onboardingError.asStateFlow()

    private val _isSavingNote = MutableStateFlow(false)
    val isSavingNote: StateFlow<Boolean> = _isSavingNote.asStateFlow()

    private val _noteEditorError = MutableStateFlow<String?>(null)
    val noteEditorError: StateFlow<String?> = _noteEditorError.asStateFlow()

    fun retryStreams() {
        _retryTrigger.value += 1
    }

    fun clearOnboardingError() {
        _onboardingError.value = null
    }

    fun clearNoteEditorError() {
        _noteEditorError.value = null
    }

    val profileState: StateFlow<UiState<UserProfile?>> = _retryTrigger
        .flatMapLatest {
            repository.observeProfile(currentUserId)
                .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val root = fsError ?: error
                    Log.w(TAG, "Profile stream error", root)
                    emit(UiState.Error(friendlyFirestoreMessage(root, "Unable to load your room profile.")))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val notesState: StateFlow<UiState<List<PaperNote>>> = _retryTrigger
        .flatMapLatest {
            repository.observeNotes(currentUserId)
                .map<List<PaperNote>, UiState<List<PaperNote>>> { list ->
                    UiState.Success(list.sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L })
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val root = fsError ?: error
                    Log.w(TAG, "Notes stream error", root)
                    emit(UiState.Error(friendlyFirestoreMessage(root, "Unable to load notes.")))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val tasksState: StateFlow<UiState<List<StudyTask>>> = _retryTrigger
        .flatMapLatest {
            repository.observeTasks(currentUserId)
                .map<List<StudyTask>, UiState<List<StudyTask>>> { list ->
                    UiState.Success(list.sortedWith(compareBy<StudyTask> {
                        if (it.dueDateMillis > 0L) it.dueDateMillis else Long.MAX_VALUE
                    }.thenByDescending { it.createdAt?.seconds ?: 0L }))
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val root = fsError ?: error
                    Log.w(TAG, "Tasks stream error", root)
                    emit(UiState.Error(friendlyFirestoreMessage(root, "Unable to load tasks.")))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val resourcesState: StateFlow<UiState<List<StudyResource>>> = _retryTrigger
        .flatMapLatest {
            repository.observeResources(currentUserId)
                .map<List<StudyResource>, UiState<List<StudyResource>>> { list ->
                    UiState.Success(list.sortedByDescending { it.createdAt?.seconds ?: 0L })
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val root = fsError ?: error
                    Log.w(TAG, "Resources stream error", root)
                    emit(UiState.Error(friendlyFirestoreMessage(root, "Unable to load bookshelf resources.")))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    fun savePersonalizedRoom(
        profile: UserProfile,
        existingProfileExists: Boolean,
        onComplete: () -> Unit = {}
    ) {
        if (_isSavingRoom.value) return
        viewModelScope.launch {
            _isSavingRoom.value = true
            _onboardingError.value = null
            try {
                val result = repository.saveProfileExistsOrUpdate(
                    profile = profile.copy(
                        userId = currentUserId,
                        displayName = profile.displayName.trim().take(80).ifBlank { initialDisplayName.ifBlank { "Scholar" } },
                        email = profile.email.trim().take(120).ifBlank { initialEmail.take(120) },
                        onboardingDone = true
                    ),
                    knownExists = existingProfileExists
                )
                result.onSuccess {
                    _messages.tryEmit("Your personalized study room is ready.")
                    onComplete()
                }.onFailure { err ->
                    val msg = friendlyFirestoreMessage(err, "Couldn't save room preferences. Please try again.")
                    _onboardingError.value = msg
                    _messages.tryEmit(msg)
                }
            } finally {
                _isSavingRoom.value = false
            }
        }
    }

    fun applyThemePreset(preset: RoomThemePreset) {
        updateProfileFields(
            mapOf(
                "roomTheme" to preset.name,
                "wallColorHex" to preset.wallHex,
                "wallTexture" to preset.wallTexture.name,
                "floorStyle" to preset.floorStyle.name,
                "deskStyle" to preset.deskStyle.name,
                "chairStyle" to preset.chairStyle.name,
                "bookshelfStyle" to preset.bookshelfStyle.name,
                "curtainStyle" to preset.curtainStyle.name,
                "lightingPreference" to preset.lighting.name,
                "ledColorHex" to preset.ledHex,
                "pinboardBackground" to preset.pinboard.name,
                "posterStyle" to preset.poster.name
            ),
            successMsg = "Applied ${preset.label} theme"
        )
    }

    fun updateProfileFields(fields: Map<String, Any>, successMsg: String? = null) {
        viewModelScope.launch {
            repository.updateProfile(fields)
                .onSuccess { if (successMsg != null) _messages.tryEmit(successMsg) }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Failed to update room.") }
        }
    }

    fun saveNote(existingId: String?, note: PaperNote, onSaved: (String) -> Unit = {}) {
        if (_isSavingNote.value) return
        viewModelScope.launch {
            _isSavingNote.value = true
            _noteEditorError.value = null
            try {
                if (existingId.isNullOrBlank()) {
                    repository.createNote(note.copy(userId = currentUserId))
                        .onSuccess { id ->
                            _messages.tryEmit(if (note.pinned) "Paper pinned to your board!" else "Paper note created!")
                            onSaved(id)
                        }
                        .onFailure {
                            val msg = friendlyFirestoreMessage(it, "Couldn't save note. Please try again.")
                            _noteEditorError.value = msg
                            _messages.tryEmit(msg)
                        }
                } else {
                    repository.updateNote(
                        existingId,
                        mapOf(
                            "title" to note.title.take(160),
                            "body" to note.body.take(6000),
                            "paperType" to note.paperType,
                            "paperColorHex" to note.paperColorHex.take(12),
                            "tornEdgeStyle" to note.tornEdgeStyle,
                            "foldedCorner" to note.foldedCorner,
                            "fontStyle" to note.fontStyle,
                            "fontSizeSp" to note.fontSizeSp.coerceIn(12.0, 22.0),
                            "highlights" to note.highlights.take(10),
                            "paperSize" to note.paperSize,
                            "pinned" to note.pinned,
                            "archived" to note.archived,
                            "trashed" to note.trashed,
                            "pinStyle" to note.pinStyle,
                            "pinColorHex" to note.pinColorHex.take(12),
                            "imageScale" to note.imageScale.coerceIn(0.5, 1.0),
                            "imagesBase64" to note.imagesBase64.filter { it.isNotBlank() && it.length <= 260_000 }.take(3)
                        )
                    ).onSuccess {
                        _messages.tryEmit("Paper note updated.")
                        onSaved(existingId)
                    }.onFailure {
                        val msg = friendlyFirestoreMessage(it, "Couldn't update note. Please try again.")
                        _noteEditorError.value = msg
                        _messages.tryEmit(msg)
                    }
                }
            } finally {
                _isSavingNote.value = false
            }
        }
    }

    fun moveNoteOnPinboard(noteId: String, pinX: Double, pinY: Double, pinRotation: Double, pinScale: Double) {
        viewModelScope.launch {
            repository.updateNote(
                noteId,
                mapOf(
                    "pinX" to pinX.coerceIn(0.0, 1.0),
                    "pinY" to pinY.coerceIn(0.0, 1.0),
                    "pinRotation" to pinRotation.coerceIn(-18.0, 18.0),
                    "pinScale" to pinScale.coerceIn(0.65, 1.6)
                )
            )
        }
    }

    fun setNotePinStyle(noteId: String, pinStyle: String, pinColorHex: String) {
        viewModelScope.launch {
            repository.updateNote(
                noteId,
                mapOf("pinStyle" to pinStyle, "pinColorHex" to pinColorHex)
            )
        }
    }

    fun toggleNotePinned(note: PaperNote, pinNow: Boolean) {
        viewModelScope.launch {
            val updates = mutableMapOf<String, Any>(
                "pinned" to pinNow,
                "archived" to false,
                "trashed" to false
            )
            if (pinNow && note.pinX <= 0.01 && note.pinY <= 0.01) {
                updates["pinX"] = 0.28
                updates["pinY"] = 0.30
            }
            repository.updateNote(note.id, updates)
                .onSuccess {
                    _messages.tryEmit(if (pinNow) "Pinned to wall board." else "Removed from board (kept in notes).")
                }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Update failed.") }
        }
    }

    fun archiveNote(noteId: String, archive: Boolean) {
        viewModelScope.launch {
            repository.updateNote(
                noteId,
                mapOf("archived" to archive, "pinned" to false, "trashed" to false)
            ).onSuccess {
                _messages.tryEmit(if (archive) "Stored in desk drawer." else "Restored from drawer.")
            }
        }
    }

    fun trashNote(noteId: String, trashed: Boolean) {
        viewModelScope.launch {
            repository.updateNote(
                noteId,
                mapOf("trashed" to trashed, "pinned" to false)
            ).onSuccess {
                _messages.tryEmit(if (trashed) "Moved note to bin." else "Note restored.")
            }
        }
    }

    fun deleteNoteForever(noteId: String) {
        viewModelScope.launch {
            repository.deleteNotePermanently(noteId)
                .onSuccess { _messages.tryEmit("Note permanently deleted.") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Failed to delete note.") }
        }
    }

    fun saveTask(existingId: String?, task: StudyTask, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            if (existingId.isNullOrBlank()) {
                repository.createTask(task.copy(userId = currentUserId))
                    .onSuccess {
                        _messages.tryEmit("Task added to board.")
                        onSaved()
                    }
                    .onFailure { _messages.tryEmit(it.localizedMessage ?: "Couldn't add task.") }
            } else {
                repository.updateTask(
                    existingId,
                    mapOf(
                        "title" to task.title.trim().take(180),
                        "description" to task.description.take(1000),
                        "dueDateMillis" to task.dueDateMillis.coerceIn(0L, 4102444800000L),
                        "priority" to task.priority,
                        "category" to task.category.take(60),
                        "status" to task.status,
                        "completedAtMillis" to task.completedAtMillis.coerceIn(0L, 4102444800000L)
                    )
                ).onSuccess {
                    _messages.tryEmit("Task updated.")
                    onSaved()
                }.onFailure {
                    _messages.tryEmit(it.localizedMessage ?: "Couldn't update task.")
                }
            }
        }
    }

    fun setTaskStatus(taskId: String, status: TaskStatus) {
        viewModelScope.launch {
            val completedAt = if (status == TaskStatus.COMPLETED) System.currentTimeMillis() else 0L
            repository.updateTask(
                taskId,
                mapOf("status" to status.name, "completedAtMillis" to completedAt)
            ).onSuccess {
                val msg = when (status) {
                    TaskStatus.COMPLETED -> "Completed! Moved to Completed Tasks."
                    TaskStatus.PENDING -> "Task reopened."
                    TaskStatus.TRASHED -> "Moved to bin."
                }
                _messages.tryEmit(msg)
            }
        }
    }

    fun deleteTaskForever(taskId: String) {
        viewModelScope.launch {
            repository.deleteTaskPermanently(taskId)
                .onSuccess { _messages.tryEmit("Task permanently deleted.") }
        }
    }

    fun addResource(resource: StudyResource, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repository.createResource(resource.copy(userId = currentUserId))
                .onSuccess {
                    _messages.tryEmit("Added to bookshelf.")
                    onSaved()
                }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Couldn't save resource.") }
        }
    }

    fun removeResource(resourceId: String) {
        viewModelScope.launch {
            repository.deleteResource(resourceId)
                .onSuccess { _messages.tryEmit("Removed from bookshelf.") }
        }
    }

    private fun friendlyFirestoreMessage(error: Throwable, fallback: String): String {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        return when (fsError?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Access denied while saving. Please sign out and sign back in."
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                "Can't reach the server right now. Check your internet connection and retry."
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                "Request timed out. Please try again."
            FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ->
                "Too many requests right now. Please wait a moment and try again."
            else -> error.localizedMessage?.takeIf { it.isNotBlank() } ?: fallback
        }
    }

    private companion object {
        const val TAG = "MySpaceVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
