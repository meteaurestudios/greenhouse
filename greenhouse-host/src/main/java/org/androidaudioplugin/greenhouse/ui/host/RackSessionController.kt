package org.androidaudioplugin.greenhouse.ui.host

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.androidaudioplugin.greenhouse.data.RackPreset
import org.androidaudioplugin.greenhouse.data.RackPresetHeader
import org.androidaudioplugin.greenhouse.data.RackSessionManager
import org.androidaudioplugin.greenhouse.data.SlotPlacement
import java.io.File

/** Saved sessions on disk, the currently open session, autosave, and restoring a session into the rack. */
class RackSessionController(
    context: Context,
    private val rack: RackController,
    private val audio: AudioEngineController,
    private val browser: PluginBrowserController,
    private val sequencer: SequencerController,
    private val scope: CoroutineScope,
    private val postStatus: (String) -> Unit
) {
    companion object {
        private const val TAG = "RackSessionController"
        const val AUTOSAVE_SESSION_NAME = "Autosave Session"
        const val DEFAULT_CAPTURE_NAME = "Current Session"
        const val IMPORTED_SESSION_NAME = "Imported Session"
        /** Matches no rack revision: the session has unsaved changes. */
        private const val UNSAVED_REVISION = -1
        /** Autosave property: the autosaved rack differs from its saved session, so it is still unsaved after a relaunch. */
        private const val HAS_UNSAVED_CHANGES_PROPERTY = "hasUnsavedChanges"
    }

    private val sessionManager = RackSessionManager(context)

    var savedSessions by mutableStateOf<List<RackPresetHeader>>(emptyList())
        private set

    var currentSessionName by mutableStateOf<String?>(null)
        private set

    var currentSessionFile by mutableStateOf<File?>(null)
        private set

    var isOperationInProgress by mutableStateOf(false)
        private set

    /** [currentRevision] when the session was last saved or loaded. */
    private var savedRevision by mutableIntStateOf(currentRevision())

    /** The rack or the sequence changed since the session was last saved or loaded. */
    val isModified: Boolean
        get() = rack.revision + sequencer.status.revision != savedRevision

    fun refreshSavedSessions() {
        scope.launch(Dispatchers.IO) {
            val list = sessionManager.listPresets()

            withContext(Dispatchers.Main) {
                savedSessions = list
            }
        }
    }

    /**
     * True when saving under [name] would land on another saved session.
     * Names are compared case-insensitively, and target files are compared too, because names
     * are sanitized into file names and two different names can map to the same file.
     * [ignoreFile] excludes the session being saved in place.
     */
    fun isSessionNameTaken(name: String, ignoreFile: File? = null): Boolean {
        val trimmed = name.trim()

        if (trimmed.isBlank()) {
            return false
        }

        val targetPath = sessionManager.getPresetFile(trimmed).absolutePath
        val ignoredPath = ignoreFile?.absolutePath

        return savedSessions.any { saved ->
            val savedPath = saved.file.absolutePath
            savedPath != ignoredPath &&
                (saved.name.equals(trimmed, ignoreCase = true) || savedPath == targetPath)
        }
    }

    /** True when the one-tap Save can write the current session without clobbering a different one. */
    fun canSaveActiveSessionInPlace(): Boolean {
        val activeName = currentSessionName

        if (activeName.isNullOrBlank()) {
            return false
        }

        return !isSessionNameTaken(activeName, ignoreFile = currentSessionFile)
    }

    fun saveSession(
        name: String,
        onComplete: ((Boolean) -> Unit)? = null,
        overwrite: Boolean = false
    ) {
        val trimmed = name.trim()

        if (trimmed.isBlank()) {
            return
        }

        if (!overwrite && isSessionNameTaken(trimmed)) {
            postStatus("'$trimmed' already exists.")
            onComplete?.invoke(false)
            return
        }

        val revision = currentRevision()

        scope.launch(Dispatchers.IO) {
            val file = sessionManager.savePreset(trimmed, capture(trimmed))

            withContext(Dispatchers.Main) {
                refreshSavedSessions()

                if (file != null) {
                    currentSessionName = trimmed
                    currentSessionFile = file
                    savedRevision = revision
                    postStatus("Saved '$trimmed'.")
                    onComplete?.invoke(true)
                } else {
                    postStatus("Couldn't save '$trimmed'.")
                    onComplete?.invoke(false)
                }
            }
        }
    }

    fun saveActiveSession(onComplete: ((Boolean) -> Unit)? = null) {
        val activeName = currentSessionName

        if (activeName.isNullOrBlank() || !canSaveActiveSessionInPlace()) {
            onComplete?.invoke(false)
            return
        }

        saveSession(activeName, onComplete, overwrite = true)
    }

    fun loadSessionFromFile(file: File, onComplete: ((Boolean) -> Unit)? = null) {
        scope.launch(Dispatchers.IO) {
            val preset = sessionManager.loadPreset(file)

            withContext(Dispatchers.Main) {
                if (preset == null) {
                    postStatus("Couldn't open ${file.name}.")
                    onComplete?.invoke(false)
                    return@withContext
                }

                // Before the session is renamed: a Save would otherwise write the rack still loaded into this file
                if (rejectIfBusy()) {
                    return@withContext
                }

                currentSessionName = preset.name.ifBlank { file.nameWithoutExtension }
                currentSessionFile = file
                restore(preset, onComplete = onComplete)
            }
        }
    }

    fun importSessionFromUri(uri: Uri, onComplete: ((Boolean) -> Unit)? = null) {
        scope.launch(Dispatchers.IO) {
            val preset = sessionManager.loadPresetFromUri(uri)

            withContext(Dispatchers.Main) {
                if (preset == null) {
                    postStatus("Couldn't import that file.")
                    onComplete?.invoke(false)
                    return@withContext
                }

                if (rejectIfBusy()) {
                    return@withContext
                }

                currentSessionName = preset.name.ifBlank { IMPORTED_SESSION_NAME }
                currentSessionFile = null
                restore(preset, onComplete = onComplete)
            }
        }
    }

    /** Gives the saved session that is open a new name: its file is rewritten under that name and the old one removed. */
    fun renameActiveSession(newName: String, onComplete: ((Boolean) -> Unit)? = null) {
        val trimmed = newName.trim()
        val file = currentSessionFile

        if (file == null || trimmed.isBlank() || isSessionNameTaken(trimmed, ignoreFile = file)) {
            onComplete?.invoke(false)
            return
        }

        scope.launch(Dispatchers.IO) {
            val preset = sessionManager.loadPreset(file)
            val renamedFile = preset?.let { sessionManager.savePreset(trimmed, it) }

            // The same file when only the case changed: nothing to remove
            if (renamedFile != null && renamedFile.absolutePath != file.absolutePath) {
                sessionManager.deletePreset(file)
            }

            withContext(Dispatchers.Main) {
                refreshSavedSessions()

                if (renamedFile != null) {
                    // Another session may have been opened while the file was rewritten: leave it as it is
                    if (currentSessionFile == file) {
                        currentSessionName = trimmed
                        currentSessionFile = renamedFile
                    }

                    postStatus("Renamed to '$trimmed'.")
                } else {
                    postStatus("Couldn't rename '${file.nameWithoutExtension}'.")
                }

                onComplete?.invoke(renamedFile != null)
            }
        }
    }

    fun deleteSession(header: RackPresetHeader) {
        scope.launch(Dispatchers.IO) {
            val deleted = sessionManager.deletePreset(header.file)

            withContext(Dispatchers.Main) {
                if (currentSessionFile == header.file || currentSessionName.equals(header.name, ignoreCase = true)) {
                    currentSessionName = null
                    currentSessionFile = null
                }

                refreshSavedSessions()

                if (deleted) {
                    postStatus("Deleted '${header.name}'.")
                }
            }
        }
    }

    /** Empties the rack and the sequence, and detaches from any saved session. */
    fun startNewSession() {
        // A restore in progress would fill the rack again
        if (rejectIfBusy()) {
            return
        }

        rack.unloadAll()
        currentSessionName = null
        currentSessionFile = null
        sequencer.restore(null)
        savedRevision = currentRevision()
        sessionManager.clearAutosession()
        postStatus("New session started.")
    }

    fun autosave() {
        // A rack that is still loading is partly empty: keep the last autosave instead
        if (isBusy) {
            return
        }

        try {
            val preset = capture(currentSessionName ?: AUTOSAVE_SESSION_NAME)
            val properties = if (isModified) {
                mapOf(HAS_UNSAVED_CHANGES_PROPERTY to true.toString())
            } else {
                emptyMap()
            }

            sessionManager.saveAutosession(preset.copy(customProperties = properties))
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to autosave session", e)
        }
    }

    /** Brings back the last autosave on launch, but never over a rack the user already filled. */
    fun restoreAutosaveIfRackEmpty() {
        if (!sessionManager.hasAutosavedSession() || !rack.isEmpty) {
            return
        }

        scope.launch(Dispatchers.IO) {
            val preset = sessionManager.loadAutosession()

            if (preset == null || preset.loadedSlotCount == 0) {
                return@launch
            }

            withContext(Dispatchers.Main) {
                if (isBusy || !rack.isEmpty) {
                    return@withContext
                }

                if (preset.name.isNotBlank() && preset.name != AUTOSAVE_SESSION_NAME && preset.name != DEFAULT_CAPTURE_NAME) {
                    currentSessionName = preset.name
                    currentSessionFile = sessionManager.findPresetFile(preset.name)
                }

                restore(preset, modifiedWhenLoaded = preset.customProperties[HAS_UNSAVED_CHANGES_PROPERTY].toBoolean())
            }
        }
    }

    /** Re-creates every loaded plugin at [sampleRate] with its current state, e.g. after switching to Bluetooth headphones. */
    fun reloadAtSampleRate(sampleRate: Int) {
        // Checked before capturing, which queries every plugin: the caller retries later
        if (isBusy) {
            return
        }

        // The rack is reloaded as it is, not from its saved session: unsaved changes stay unsaved
        restore(capture(currentSessionName ?: DEFAULT_CAPTURE_NAME), playWhenLoaded = false, modifiedWhenLoaded = isModified) {
            postStatus("Output device changed: plugins reloaded at $sampleRate Hz.")
        }
    }

    private fun capture(name: String): RackPreset {
        return RackPreset(name = name, slots = rack.captureSlotStates(), sequence = sequencer.captureState())
    }

    /** Changes whenever the rack or the sequence changes: both revisions only grow. Reads the sequencer's current one. */
    private fun currentRevision(): Int {
        return rack.revision + sequencer.currentRevision()
    }

    /**
     * [playWhenLoaded]: start audio once a non-empty rack is loaded, even if it was paused.
     * [modifiedWhenLoaded]: [preset] differs from the session saved on disk, so the session starts with unsaved changes.
     */
    private fun restore(
        preset: RackPreset,
        playWhenLoaded: Boolean = true,
        modifiedWhenLoaded: Boolean = false,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        if (rejectIfBusy()) {
            return
        }

        isOperationInProgress = true
        // Keeps plugin loads out of the rack while the session fills it: a device loaded meanwhile would be leaked
        rack.isInstantiating = true
        postStatus("Loading '${preset.name}'…")

        scope.launch(Dispatchers.Main) {
            var anyError = false

            try {
                anyError = !restoreContent(preset, playWhenLoaded)

                savedRevision = if (modifiedWhenLoaded) {
                    UNSAVED_REVISION
                } else {
                    currentRevision()
                }
            } finally {
                rack.isInstantiating = false
                isOperationInProgress = false
            }

            autosave()

            val status = if (anyError) {
                "Loaded '${preset.name}' with warnings (some plugins may be missing)."
            } else {
                "Session '${preset.name}' loaded successfully."
            }

            postStatus(status)
            onComplete?.invoke(!anyError)
        }
    }

    /** Fills the rack and the sequencer with [preset]. Returns false if a plugin could not be restored. */
    private suspend fun restoreContent(preset: RackPreset, playWhenLoaded: Boolean): Boolean {
        val wasAudioActive = audio.isProcessing

        if (wasAudioActive) {
            audio.pause()
        }

        rack.unloadAll()
        val savedSlots = SlotPlacement.place(preset.slots, rack.slotTypes)
        rack.restoreHostSettings(savedSlots)

        sequencer.restore(preset.sequence)

        var anyError = false

        for (slotState in savedSlots) {
            if (!rack.isValidSlot(slotState.slotIndex) || !slotState.isLoaded || slotState.pluginId.isNullOrBlank()) {
                continue
            }

            val device = browser.findDevice(slotState.source, slotState.pluginId, slotState.packageName, slotState.displayName)

            if (device == null) {
                val missingName = slotState.displayName ?: slotState.pluginId
                Log.w(TAG, "$missingName (${slotState.source}) not available")
                postStatus("$missingName is not available on this device")
                anyError = true
                continue
            }

            if (!rack.restoreSlot(slotState, device)) {
                anyError = true
            }
        }

        // A session with plugins in it should be playable right away, including the autosave restored at launch.
        if (wasAudioActive || (playWhenLoaded && !rack.isEmpty)) {
            audio.requestRunning()
        }

        return !anyError
    }

    /** A session load, a plugin load or a crashed plugin reload is under way. */
    private val isBusy: Boolean
        get() = isOperationInProgress || rack.isInstantiating

    /**
     * Tells the user the rack is busy and returns true if it is; false lets the session operation go on.
     * The operation's onComplete is not called: nothing was started, and the session dialog stays open to retry.
     */
    private fun rejectIfBusy(): Boolean {
        if (!isBusy) {
            return false
        }

        postStatus("The rack is still loading: try again in a moment.")
        return true
    }
}
