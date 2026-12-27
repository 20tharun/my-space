package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MySpaceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing MySpace.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun notesCol(uid: String) = userDoc(uid).collection("notes")
    private fun tasksCol(uid: String) = userDoc(uid).collection("tasks")
    private fun resourcesCol(uid: String) = userDoc(uid).collection("resources")

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            userDoc(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    fun observeNotes(userId: String): Flow<List<PaperNote>> = flow {
        val path = "users/$userId/notes"
        emitAll(
            notesCol(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PaperNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeTasks(userId: String): Flow<List<StudyTask>> = flow {
        val path = "users/$userId/tasks"
        emitAll(
            tasksCol(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(StudyTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeResources(userId: String): Flow<List<StudyResource>> = flow {
        val path = "users/$userId/resources"
        emitAll(
            resourcesCol(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(StudyResource::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    private fun logStreamError(error: Throwable, op: OperationType, path: String, expectedUid: String) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) return
        if (auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(fsError ?: error, op, path)
        }
    }

    suspend fun createInitialProfile(profile: UserProfile): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val payload = mapOf(
                "userId" to uid,
                "displayName" to profile.displayName.take(80).ifBlank { "Scholar" },
                "email" to profile.email.take(120),
                "onboardingDone" to profile.onboardingDone,
                "favoriteHero" to profile.favoriteHero.take(100),
                "favoriteCharacter" to profile.favoriteCharacter.take(100),
                "favoriteColorHex" to profile.favoriteColorHex.take(12),
                "favoriteMovieOrSeries" to profile.favoriteMovieOrSeries.take(120),
                "hobbies" to profile.hobbies.take(240),
                "musicGenre" to profile.musicGenre.take(80),
                "studyEnvironment" to profile.studyEnvironment.take(80),
                "roomTheme" to profile.roomTheme,
                "mainPurpose" to profile.mainPurpose.take(120),
                "notePreference" to profile.notePreference.take(120),
                "decorations" to profile.decorations.take(10),
                "lightingPreference" to profile.lightingPreference,
                "wallColorHex" to profile.wallColorHex.take(12),
                "wallTexture" to profile.wallTexture,
                "floorStyle" to profile.floorStyle,
                "deskStyle" to profile.deskStyle,
                "chairStyle" to profile.chairStyle,
                "bookshelfStyle" to profile.bookshelfStyle,
                "curtainStyle" to profile.curtainStyle,
                "ledColorHex" to profile.ledColorHex.take(12),
                "ledEnabled" to profile.ledEnabled,
                "ceilingLightEnabled" to profile.ceilingLightEnabled,
                "pinboardBackground" to profile.pinboardBackground,
                "posterStyle" to profile.posterStyle,
                "customPosterData" to sanitizeBase64Image(profile.customPosterData),
                "customRefImageData" to sanitizeBase64Image(profile.customRefImageData),
                "deskOffsetX" to profile.deskOffsetX.coerceIn(-1.5, 1.5),
                "deskOffsetZ" to profile.deskOffsetZ.coerceIn(-1.5, 1.5),
                "chairOffsetX" to profile.chairOffsetX.coerceIn(-1.5, 1.5),
                "plantOffsetX" to profile.plantOffsetX.coerceIn(-1.5, 1.5),
                "plantOffsetZ" to profile.plantOffsetZ.coerceIn(-1.5, 1.5),
                "bookshelfScale" to profile.bookshelfScale.coerceIn(0.7, 1.3),
                "plantScale" to profile.plantScale.coerceIn(0.7, 1.3),
                "deskScale" to profile.deskScale.coerceIn(0.8, 1.25),
                "cameraYaw" to profile.cameraYaw.coerceIn(-120.0, 120.0),
                "cameraPitch" to profile.cameraPitch.coerceIn(-30.0, 45.0),
                "cameraZoom" to profile.cameraZoom.coerceIn(0.65, 4.5),
                "studyStreakDays" to profile.studyStreakDays.coerceIn(0L, 10000L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userDoc(uid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(fields: Map<String, Any>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val safe = fields.toMutableMap().apply {
                remove("userId")
                remove("createdAt")
                remove("id")
                put("updatedAt", FieldValue.serverTimestamp())
            }
            userDoc(uid).update(safe).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun sanitizeBase64Image(raw: String, maxChars: Int = 390_000): String {
        val cleaned = raw.trim()
        return if (cleaned.length <= maxChars) cleaned else ""
    }

    suspend fun saveProfileExistsOrUpdate(
        profile: UserProfile,
        knownExists: Boolean? = null
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val exists = knownExists ?: try {
            userDoc(uid).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "users/$uid")
            return Result.failure(e)
        }
        return if (!exists) {
            createInitialProfile(profile)
        } else {
            val updateResult = updateProfile(
                mapOf(
                    "displayName" to profile.displayName.take(80).ifBlank { "Scholar" },
                    "email" to profile.email.take(120),
                    "onboardingDone" to profile.onboardingDone,
                    "favoriteHero" to profile.favoriteHero.take(100),
                    "favoriteCharacter" to profile.favoriteCharacter.take(100),
                    "favoriteColorHex" to profile.favoriteColorHex.take(12),
                    "favoriteMovieOrSeries" to profile.favoriteMovieOrSeries.take(120),
                    "hobbies" to profile.hobbies.take(240),
                    "musicGenre" to profile.musicGenre.take(80),
                    "studyEnvironment" to profile.studyEnvironment.take(80),
                    "roomTheme" to profile.roomTheme,
                    "mainPurpose" to profile.mainPurpose.take(120),
                    "notePreference" to profile.notePreference.take(120),
                    "decorations" to profile.decorations.take(10),
                    "lightingPreference" to profile.lightingPreference,
                    "wallColorHex" to profile.wallColorHex.take(12),
                    "wallTexture" to profile.wallTexture,
                    "floorStyle" to profile.floorStyle,
                    "deskStyle" to profile.deskStyle,
                    "chairStyle" to profile.chairStyle,
                    "bookshelfStyle" to profile.bookshelfStyle,
                    "curtainStyle" to profile.curtainStyle,
                    "ledColorHex" to profile.ledColorHex.take(12),
                    "ledEnabled" to profile.ledEnabled,
                    "ceilingLightEnabled" to profile.ceilingLightEnabled,
                    "pinboardBackground" to profile.pinboardBackground,
                    "posterStyle" to profile.posterStyle,
                    "customPosterData" to sanitizeBase64Image(profile.customPosterData),
                    "customRefImageData" to sanitizeBase64Image(profile.customRefImageData)
                )
            )
            val err = updateResult.exceptionOrNull()
            if (err is FirebaseFirestoreException && err.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                createInitialProfile(profile)
            } else {
                updateResult
            }
        }
    }

    suspend fun createNote(note: PaperNote): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = notesCol(uid).document()
        return try {
            val payload = mapOf(
                "userId" to uid,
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
                "pinX" to note.pinX.coerceIn(0.0, 1.0),
                "pinY" to note.pinY.coerceIn(0.0, 1.0),
                "pinScale" to note.pinScale.coerceIn(0.65, 1.6),
                "pinRotation" to note.pinRotation.coerceIn(-18.0, 18.0),
                "pinStyle" to note.pinStyle,
                "pinColorHex" to note.pinColorHex.take(12),
                "imageScale" to note.imageScale.coerceIn(0.5, 1.0),
                "imagesBase64" to note.imagesBase64.map { sanitizeBase64Image(it, 260_000) }.filter { it.isNotBlank() }.take(3),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateNote(noteId: String, fields: Map<String, Any>): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        require(noteId.isNotBlank()) { "Note ID must not be blank" }
        val docRef = notesCol(uid).document(noteId)
        return try {
            val safe = fields.toMutableMap().apply {
                remove("userId")
                remove("createdAt")
                remove("id")
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.update(safe).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteNotePermanently(noteId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = notesCol(uid).document(noteId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun createTask(task: StudyTask): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanTitle = task.title.trim().take(180)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Task title cannot be empty"))
        val docRef = tasksCol(uid).document()
        return try {
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "description" to task.description.take(1000),
                "dueDateMillis" to task.dueDateMillis.coerceIn(0L, 4102444800000L),
                "priority" to task.priority,
                "category" to task.category.take(60),
                "status" to task.status,
                "completedAtMillis" to task.completedAtMillis.coerceIn(0L, 4102444800000L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateTask(taskId: String, fields: Map<String, Any>): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        require(taskId.isNotBlank()) { "Task ID must not be blank" }
        val docRef = tasksCol(uid).document(taskId)
        return try {
            val safe = fields.toMutableMap().apply {
                remove("userId")
                remove("createdAt")
                remove("id")
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.update(safe).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteTaskPermanently(taskId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = tasksCol(uid).document(taskId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun createResource(resource: StudyResource): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanTitle = resource.title.trim().take(160)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Resource title cannot be empty"))
        val docRef = resourcesCol(uid).document()
        return try {
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "subject" to resource.subject.take(80),
                "notes" to resource.notes.take(2000),
                "resourceType" to resource.resourceType,
                "url" to resource.url.take(500),
                "colorHex" to resource.colorHex.take(12),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteResource(resourceId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = resourcesCol(uid).document(resourceId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }
}
