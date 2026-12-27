package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Chair
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.data.MySpaceRepository
import com.example.data.PaperNote
import com.example.data.TaskStatus
import com.example.data.UserProfile
import com.example.ui.MySpaceViewModel
import com.example.ui.UiState
import com.example.ui.components.BookshelfSheetContent
import com.example.ui.components.CalendarScheduleSheetContent
import com.example.ui.components.ClockFocusSheetContent
import com.example.ui.components.DeskQuickSheetContent
import com.example.ui.components.GearWallInspectSheetContent
import com.example.ui.components.RoomCustomizerContent
import com.example.ui.components.RoomFocusTarget
import com.example.ui.components.RoomObject
import com.example.ui.components.StudyRoom3DCanvas
import com.example.ui.components.TrashBinSheetContent
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.NoteEditorScreen
import com.example.ui.screens.NotesCollectionScreen
import com.example.ui.screens.NotesTab
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PinboardScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MySpaceTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MySpaceTheme {
                MySpaceAppRoot()
            }
        }
    }
}

private enum class MainTab(
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector
) {
    ROOM("Room", Icons.Outlined.Chair, Icons.Filled.Chair),
    PINBOARD("Board", Icons.Outlined.PushPin, Icons.Filled.PushPin),
    NOTES("Notes", Icons.Outlined.Description, Icons.Filled.Description),
    TASKS("Tasks", Icons.Outlined.CheckCircle, Icons.Filled.CheckCircle),
    STATS("Stats", Icons.Outlined.Dashboard, Icons.Filled.Dashboard)
}

private sealed interface ActiveSheet {
    data object Customizer : ActiveSheet
    data object Desk : ActiveSheet
    data object GearWall : ActiveSheet
    data object Bookshelf : ActiveSheet
    data object Clock : ActiveSheet
    data object Calendar : ActiveSheet
    data object TrashBin : ActiveSheet
}

@Composable
private fun MySpaceAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            val vm: MySpaceViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val dbId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(dbId)
                        MySpaceViewModel(
                            repository = MySpaceRepository(db),
                            currentUserId = user.uid,
                            initialDisplayName = user.displayName ?: "Scholar",
                            initialEmail = user.email.orEmpty()
                        )
                    }
                }
            )
            MySpaceAuthenticatedApp(vm = vm)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MySpaceAuthenticatedApp(vm: MySpaceViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val notesState by vm.notesState.collectAsStateWithLifecycle()
    val tasksState by vm.tasksState.collectAsStateWithLifecycle()
    val resourcesState by vm.resourcesState.collectAsStateWithLifecycle()
    val isSavingRoom by vm.isSavingRoom.collectAsStateWithLifecycle()
    val onboardingError by vm.onboardingError.collectAsStateWithLifecycle()
    val isSavingNote by vm.isSavingNote.collectAsStateWithLifecycle()
    val noteEditorError by vm.noteEditorError.collectAsStateWithLifecycle()

    LaunchedEffect(vm) {
        vm.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var currentTab by remember { mutableStateOf(MainTab.ROOM) }
    var notesInitialTab by remember { mutableStateOf(NotesTab.ALL) }
    var tasksInitialTab by remember { mutableStateOf(TaskStatus.PENDING) }
    var showOnboardingEditor by remember { mutableStateOf(false) }
    var showNoteEditor by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<PaperNote?>(null) }
    var defaultPinNewNote by remember { mutableStateOf(false) }
    var activeSheet by remember { mutableStateOf<ActiveSheet?>(null) }

    // Camera & move mode state for 3D room
    var isMoveMode by remember { mutableStateOf(false) }
    var selectedMoveObj by remember { mutableStateOf<RoomObject?>(RoomObject.DESK) }

    when (val pState = profileState) {
        UiState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(12.dp))
                    Text("Opening your study room…", style = MaterialTheme.typography.bodyMedium)
                }
            }
            return
        }
        is UiState.Error -> {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Couldn't load your study room", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(pState.message, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = { vm.retryStreams() }) {
                            Text("Retry")
                        }
                        OutlinedButton(onClick = { signOutUser(credentialManager, scope) }) {
                            Text("Sign Out")
                        }
                    }
                }
            }
            return
        }
        is UiState.Success -> {
            val profile = pState.data
            if (profile == null || !profile.onboardingDone || showOnboardingEditor) {
                OnboardingScreen(
                    existingProfile = profile,
                    initialName = vm.initialDisplayName,
                    initialEmail = vm.initialEmail,
                    isEditingExisting = profile?.onboardingDone == true,
                    isSaving = isSavingRoom,
                    errorMessage = onboardingError,
                    onClearError = { vm.clearOnboardingError() },
                    onDismiss = if (profile?.onboardingDone == true) ({
                        vm.clearOnboardingError()
                        showOnboardingEditor = false
                    }) else null,
                    onGenerateRoom = { updatedProfile ->
                        vm.savePersonalizedRoom(
                            profile = updatedProfile,
                            existingProfileExists = profile != null
                        ) {
                            showOnboardingEditor = false
                        }
                    }
                )
                return
            }

            if (showNoteEditor) {
                NoteEditorScreen(
                    existingNote = editingNote,
                    defaultPinOnBoard = defaultPinNewNote,
                    isSaving = isSavingNote,
                    errorMessage = noteEditorError,
                    onClearError = { vm.clearNoteEditorError() },
                    onClose = {
                        vm.clearNoteEditorError()
                        showNoteEditor = false
                        editingNote = null
                    },
                    onSaveNote = { existingId, note ->
                        vm.saveNote(existingId, note) {
                            showNoteEditor = false
                            editingNote = null
                        }
                    }
                )
                return
            }

            val notes = (notesState as? UiState.Success)?.data.orEmpty()
            val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
            val resources = (resourcesState as? UiState.Success)?.data.orEmpty()

            var cameraYaw by remember(profile.userId) { mutableFloatStateOf(profile.cameraYaw.toFloat().coerceIn(-68f, 68f)) }
            var cameraPitch by remember(profile.userId) { mutableFloatStateOf(profile.cameraPitch.toFloat().coerceIn(-26f, 30f)) }
            var cameraZoom by remember(profile.userId) { mutableFloatStateOf(profile.cameraZoom.toFloat().coerceIn(0.85f, 4.5f)) }
            var activeFocus by remember { mutableStateOf<RoomFocusTarget?>(RoomFocusTarget.CHAIR) }

            val focusCamera: (RoomFocusTarget) -> Unit = { target ->
                activeFocus = target
                cameraYaw = target.yaw
                cameraPitch = target.pitch
                cameraZoom = target.zoom
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                val mainContent: @Composable (Modifier) -> Unit = { contentMod ->
                    when (currentTab) {
                        MainTab.ROOM -> {
                            Box(modifier = contentMod.fillMaxSize()) {
                                StudyRoom3DCanvas(
                                    profile = profile,
                                    pinnedNotes = notes.filter { it.pinned && !it.archived && !it.trashed },
                                    pendingTaskCount = tasks.count { it.statusEnum() == TaskStatus.PENDING },
                                    cameraYaw = cameraYaw,
                                    cameraPitch = cameraPitch,
                                    cameraZoom = cameraZoom,
                                    isMoveMode = isMoveMode,
                                    selectedMoveObject = selectedMoveObj,
                                    onCameraChange = { y, p, z ->
                                        activeFocus = null
                                        cameraYaw = y
                                        cameraPitch = p
                                        cameraZoom = z
                                    },
                                    onDoubleTapZoom = { obj ->
                                        if (cameraZoom > 2.2f) {
                                            focusCamera(RoomFocusTarget.CHAIR)
                                        } else {
                                            when (obj) {
                                                RoomObject.GEAR_WALL, RoomObject.BOOKSHELF -> {
                                                    cameraYaw = 55f; cameraPitch = 3f; cameraZoom = 3.6f; activeFocus = RoomFocusTarget.GEAR_WALL
                                                }
                                                RoomObject.PINBOARD -> {
                                                    cameraYaw = -8f; cameraPitch = 6f; cameraZoom = 3.6f; activeFocus = RoomFocusTarget.PINBOARD
                                                }
                                                RoomObject.POSTER -> {
                                                    cameraYaw = 28f; cameraPitch = 6f; cameraZoom = 3.8f; activeFocus = RoomFocusTarget.POSTER
                                                }
                                                RoomObject.WINDOW -> {
                                                    cameraYaw = -56f; cameraPitch = 4f; cameraZoom = 2.8f; activeFocus = RoomFocusTarget.WINDOW
                                                }
                                                RoomObject.WALL_CLOCK -> {
                                                    cameraYaw = -4f; cameraPitch = 22f; cameraZoom = 3.6f; activeFocus = RoomFocusTarget.CLOCK
                                                }
                                                else -> {
                                                    cameraYaw = 0f; cameraPitch = -18f; cameraZoom = 3.2f; activeFocus = RoomFocusTarget.DESK
                                                }
                                            }
                                        }
                                    },
                                    onMoveObjectDelta = { obj, dx, dz ->
                                        when (obj) {
                                            RoomObject.DESK -> vm.updateProfileFields(
                                                mapOf(
                                                    "deskOffsetX" to (profile.deskOffsetX + dx).coerceIn(-0.8, 0.8),
                                                    "deskOffsetZ" to (profile.deskOffsetZ + dz).coerceIn(-0.5, 0.5)
                                                )
                                            )
                                            RoomObject.PLANT -> vm.updateProfileFields(
                                                mapOf(
                                                    "plantOffsetX" to (profile.plantOffsetX + dx).coerceIn(-0.6, 0.9),
                                                    "plantOffsetZ" to (profile.plantOffsetZ + dz).coerceIn(-0.8, 1.0)
                                                )
                                            )
                                            else -> Unit
                                        }
                                    },
                                    onObjectTapped = { obj ->
                                        when (obj) {
                                            RoomObject.PINBOARD -> {
                                                focusCamera(RoomFocusTarget.PINBOARD)
                                                currentTab = MainTab.PINBOARD
                                            }
                                            RoomObject.TASK_BOARD -> { tasksInitialTab = TaskStatus.PENDING; currentTab = MainTab.TASKS }
                                            RoomObject.DRAWER -> { notesInitialTab = NotesTab.DRAWER; currentTab = MainTab.NOTES }
                                            RoomObject.GEAR_WALL -> {
                                                focusCamera(RoomFocusTarget.GEAR_WALL)
                                                activeSheet = ActiveSheet.GearWall
                                            }
                                            RoomObject.BOOKSHELF -> {
                                                focusCamera(RoomFocusTarget.GEAR_WALL)
                                                activeSheet = ActiveSheet.Bookshelf
                                            }
                                            RoomObject.DESK -> {
                                                focusCamera(RoomFocusTarget.DESK)
                                                activeSheet = ActiveSheet.Desk
                                            }
                                            RoomObject.WALL_CLOCK -> {
                                                focusCamera(RoomFocusTarget.CLOCK)
                                                activeSheet = ActiveSheet.Clock
                                            }
                                            RoomObject.CALENDAR -> activeSheet = ActiveSheet.Calendar
                                            RoomObject.TRASH_BIN -> activeSheet = ActiveSheet.TrashBin
                                            RoomObject.WINDOW, RoomObject.POSTER, RoomObject.PLANT -> {
                                                if (obj == RoomObject.WINDOW) focusCamera(RoomFocusTarget.WINDOW)
                                                if (obj == RoomObject.POSTER) focusCamera(RoomFocusTarget.POSTER)
                                                activeSheet = ActiveSheet.Customizer
                                            }
                                        }
                                    }
                                )

                                // Floating Top Studio Bar
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                    tonalElevation = 4.dp,
                                    shadowElevation = 4.dp,
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .statusBarsPadding()
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                        .fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "MySpace • ${profile.displayName.ifBlank { "Room" }}",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = FrauncesFontFamily,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                            Text(
                                                text = if (isMoveMode) "Drag to move ${selectedMoveObj?.label ?: "object"}"
                                                else "${profile.resolveGearWallMode().label} • Pinch/drag to look & zoom",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(
                                            onClick = { isMoveMode = !isMoveMode },
                                            modifier = Modifier.testTag("toggle_move_mode_button")
                                        ) {
                                            Icon(
                                                Icons.Outlined.OpenWith,
                                                contentDescription = "Move furniture",
                                                tint = if (isMoveMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                focusCamera(RoomFocusTarget.CHAIR)
                                                vm.updateProfileFields(mapOf("cameraYaw" to 0.0, "cameraPitch" to -2.0, "cameraZoom" to 1.0))
                                            },
                                            modifier = Modifier.testTag("reset_camera_button")
                                        ) {
                                            Icon(Icons.Outlined.RestartAlt, contentDescription = "Reset chair view")
                                        }
                                        IconButton(
                                            onClick = { activeSheet = ActiveSheet.Customizer },
                                            modifier = Modifier.testTag("open_customizer_button")
                                        ) {
                                            Icon(Icons.Outlined.Palette, contentDescription = "Customize ambiance")
                                        }
                                    }
                                }

                                // Right-edge Game-Style Zoom HUD (+ / live magnification / -)
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                                    tonalElevation = 4.dp,
                                    shadowElevation = 4.dp,
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .padding(end = 12.dp)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                        modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp)
                                    ) {
                                        IconButton(
                                            onClick = {
                                                activeFocus = null
                                                cameraZoom = (cameraZoom + 0.55f).coerceIn(0.85f, 4.5f)
                                            },
                                            modifier = Modifier.testTag("zoom_in_button")
                                        ) {
                                            Icon(Icons.Outlined.ZoomIn, contentDescription = "Zoom in")
                                        }
                                        Text(
                                            text = String.format(java.util.Locale.US, "%.1fx", cameraZoom),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        IconButton(
                                            onClick = {
                                                activeFocus = null
                                                cameraZoom = (cameraZoom - 0.55f).coerceIn(0.85f, 4.5f)
                                            },
                                            modifier = Modifier.testTag("zoom_out_button")
                                        ) {
                                            Icon(Icons.Outlined.ZoomOut, contentDescription = "Zoom out")
                                        }
                                    }
                                }

                                // Bottom Look-Target Camera Focus Bar (or Move Mode chips)
                                if (isMoveMode) {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(bottom = 14.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            FilterChip(
                                                selected = selectedMoveObj == RoomObject.DESK,
                                                onClick = { selectedMoveObj = RoomObject.DESK },
                                                label = { Text("Desk") }
                                            )
                                            FilterChip(
                                                selected = selectedMoveObj == RoomObject.PLANT,
                                                onClick = { selectedMoveObj = RoomObject.PLANT },
                                                label = { Text("Plant") }
                                            )
                                        }
                                    }
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                                        tonalElevation = 4.dp,
                                        shadowElevation = 4.dp,
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(horizontal = 12.dp, vertical = 12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .horizontalScroll(rememberScrollState())
                                                .padding(horizontal = 10.dp, vertical = 4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            RoomFocusTarget.entries.forEach { target ->
                                                val selected = activeFocus == target
                                                val chipLabel = if (target == RoomFocusTarget.GEAR_WALL && profile.isGamingInterest()) {
                                                    "Gear Rack"
                                                } else {
                                                    target.label
                                                }
                                                FilterChip(
                                                    selected = selected,
                                                    onClick = { focusCamera(target) },
                                                    label = { Text(chipLabel, style = MaterialTheme.typography.labelMedium) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        MainTab.PINBOARD -> PinboardScreen(
                            notes = notes,
                            boardBackground = profile.pinboardEnum(),
                            onChangeBoardBackground = { bg -> vm.updateProfileFields(mapOf("pinboardBackground" to bg.name)) },
                            onMoveNote = { id, x, y, rot, scale -> vm.moveNoteOnPinboard(id, x, y, rot, scale) },
                            onChangePinStyle = { id, style, color -> vm.setNotePinStyle(id, style, color) },
                            onTogglePin = { note, pinNow -> vm.toggleNotePinned(note, pinNow) },
                            onEditNote = { note -> editingNote = note; defaultPinNewNote = note.pinned; showNoteEditor = true },
                            onCreateNoteOnBoard = { editingNote = null; defaultPinNewNote = true; showNoteEditor = true },
                            modifier = contentMod.statusBarsPadding()
                        )

                        MainTab.NOTES -> NotesCollectionScreen(
                            notes = notes,
                            initialTab = notesInitialTab,
                            onCreateNote = { editingNote = null; defaultPinNewNote = false; showNoteEditor = true },
                            onEditNote = { note -> editingNote = note; defaultPinNewNote = note.pinned; showNoteEditor = true },
                            onTogglePin = { note, pinNow -> vm.toggleNotePinned(note, pinNow) },
                            onArchive = { id, arch -> vm.archiveNote(id, arch) },
                            onTrash = { id, trash -> vm.trashNote(id, trash) },
                            onDeleteForever = { id -> vm.deleteNoteForever(id) },
                            modifier = contentMod.statusBarsPadding()
                        )

                        MainTab.TASKS -> TasksScreen(
                            tasks = tasks,
                            initialStatus = tasksInitialTab,
                            onSaveTask = { existingId, task -> vm.saveTask(existingId, task) },
                            onSetStatus = { id, status -> vm.setTaskStatus(id, status) },
                            onDeleteForever = { id -> vm.deleteTaskForever(id) },
                            modifier = contentMod.statusBarsPadding()
                        )

                        MainTab.STATS -> DashboardScreen(
                            profile = profile,
                            notes = notes,
                            tasks = tasks,
                            onOpenCustomizer = { activeSheet = ActiveSheet.Customizer },
                            onEditPreferences = { showOnboardingEditor = true },
                            onEditNote = { note -> editingNote = note; showNoteEditor = true },
                            onSignOut = { signOutUser(credentialManager, scope) },
                            modifier = contentMod.statusBarsPadding()
                        )
                    }
                }

                if (useRail) {
                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        contentWindowInsets = WindowInsets(0, 0, 0, 0)
                    ) { innerPadding ->
                        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                            NavigationRail(modifier = Modifier.fillMaxHeight().statusBarsPadding()) {
                                MainTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = { Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = tab.label) },
                                        label = { Text(tab.label) }
                                    )
                                }
                            }
                            mainContent(Modifier.weight(1f))
                        }
                    }
                } else {
                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        bottomBar = {
                            NavigationBar(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
                                MainTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = { Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = tab.label) },
                                        label = { Text(tab.label) },
                                        modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        mainContent(Modifier.padding(bottom = innerPadding.calculateBottomPadding()))
                    }
                }
            }

            // Room Object Interactive Bottom Sheets
            val sheet = activeSheet
            if (sheet != null) {
                ModalBottomSheet(
                    onDismissRequest = { activeSheet = null },
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ) {
                    when (sheet) {
                        ActiveSheet.Customizer -> RoomCustomizerContent(
                            profile = profile,
                            onApplyTheme = { vm.applyThemePreset(it) },
                            onUpdateFields = { vm.updateProfileFields(it) },
                            onOpenPreferences = { activeSheet = null; showOnboardingEditor = true },
                            onClose = { activeSheet = null }
                        )
                        ActiveSheet.GearWall -> GearWallInspectSheetContent(
                            currentMode = profile.resolveGearWallMode(),
                            onSelectMode = { mode ->
                                val updated = profile.decorations.toMutableList()
                                updated.remove(com.example.data.RoomDecorTags.GAMING_RACK)
                                updated.remove(com.example.data.RoomDecorTags.ANIME_DISPLAY)
                                updated.remove(com.example.data.RoomDecorTags.STUDIO_GEAR)
                                when (mode) {
                                    com.example.data.GearWallMode.GAMING_RACK -> updated.add(0, com.example.data.RoomDecorTags.GAMING_RACK)
                                    com.example.data.GearWallMode.ANIME_DISPLAY -> updated.add(0, com.example.data.RoomDecorTags.ANIME_DISPLAY)
                                    com.example.data.GearWallMode.CREATIVE_STUDIO -> updated.add(0, com.example.data.RoomDecorTags.STUDIO_GEAR)
                                    com.example.data.GearWallMode.BOOKSHELF -> {
                                        if (!updated.contains(com.example.data.RoomDecorTags.BOOKSHELF)) {
                                            updated.add(0, com.example.data.RoomDecorTags.BOOKSHELF)
                                        }
                                    }
                                }
                                vm.updateProfileFields(mapOf("decorations" to updated.distinct().take(10)))
                            },
                            onZoomClose = {
                                activeSheet = null
                                cameraYaw = 55f; cameraPitch = 3f; cameraZoom = 3.8f; activeFocus = RoomFocusTarget.GEAR_WALL
                            },
                            onOpenBookshelf = { activeSheet = ActiveSheet.Bookshelf },
                            onOpenCustomizer = { activeSheet = ActiveSheet.Customizer }
                        )
                        ActiveSheet.Bookshelf -> BookshelfSheetContent(
                            resources = resources,
                            onAddResource = { vm.addResource(it) },
                            onDeleteResource = { vm.removeResource(it) }
                        )
                        ActiveSheet.Clock -> ClockFocusSheetContent()
                        ActiveSheet.Desk -> DeskQuickSheetContent(
                            onCreateNote = { activeSheet = null; editingNote = null; defaultPinNewNote = false; showNoteEditor = true },
                            onOpenPinboard = { activeSheet = null; currentTab = MainTab.PINBOARD },
                            onOpenBookshelf = { activeSheet = ActiveSheet.Bookshelf },
                            onOpenFocusClock = { activeSheet = ActiveSheet.Clock }
                        )
                        ActiveSheet.Calendar -> CalendarScheduleSheetContent(tasks = tasks)
                        ActiveSheet.TrashBin -> TrashBinSheetContent(
                            trashedNotes = notes.filter { it.trashed },
                            trashedTasks = tasks.filter { it.statusEnum() == TaskStatus.TRASHED },
                            onRestoreNote = { vm.trashNote(it, false) },
                            onDeleteNoteForever = { vm.deleteNoteForever(it) },
                            onRestoreTask = { vm.setTaskStatus(it, TaskStatus.PENDING) },
                            onDeleteTaskForever = { vm.deleteTaskForever(it) }
                        )
                    }
                }
            }
        }
    }
}
