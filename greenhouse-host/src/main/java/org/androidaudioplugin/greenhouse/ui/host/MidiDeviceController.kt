package org.androidaudioplugin.greenhouse.ui.host

import android.content.Context
import android.media.midi.MidiDeviceInfo
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.androidaudioplugin.greenhouse.core.RackEngine
import org.androidaudioplugin.greenhouse.core.MidiControllerManager
import java.util.Locale

/**
 * Hardware MIDI input: device discovery / connection, and routing of incoming events to the
 * instrument slot. Events are forwarded on the MIDI thread; UI state is updated on Main.
 */
class MidiDeviceController(
    context: Context,
    private val scope: CoroutineScope,
    private val engine: RackEngine,
    private val keyboard: VirtualKeyboardController,
    private val postStatus: (String) -> Unit
) : AutoCloseable {
    companion object {
        const val MIDI_7BIT_MAX = 127f
        const val EVENT_TEXT_THROTTLE_MS = 50L
        const val TARGET_SLOT_INDEX = RackController.INSTRUMENT_SLOT_INDEX
        const val ALL_NOTES = -1
        /** MIDI controller 64, the sustain pedal. */
        const val SUSTAIN_CONTROLLER = 64
        /** The pedal is down from this value of 127 up. */
        const val SUSTAIN_DOWN_MIN_VALUE = 64
        const val SUSTAIN_DOWN_THRESHOLD = SUSTAIN_DOWN_MIN_VALUE / MIDI_7BIT_MAX
    }

    var availableDevices by mutableStateOf<List<MidiDeviceInfo>>(emptyList())
        private set

    var activeDevice by mutableStateOf<MidiDeviceInfo?>(null)
        private set

    var isDeviceConnected by mutableStateOf(false)
        private set

    var lastEventText by mutableStateOf<String?>(null)
        private set

    var showVirtualDevices by mutableStateOf(false)
        private set

    private val listener = object : MidiControllerManager.MidiEventListener {
        /** Throttles the event read-out for continuous controllers; touched only on the MIDI thread. */
        private var lastEventTextTimestamp = 0L

        /** The pedal's last state: set on the MIDI thread, reset when the controller goes away. */
        @Volatile
        private var isPedalDown = false

        /** A pedal that was down when its controller went away is not going to come back up. */
        private fun releasePedalOfLostController() {
            if (isPedalDown) {
                isPedalDown = false
                onMain {
                    keyboard.setSustainPedal(false)
                }
            }
        }

        override fun onMidiDevicesChanged(devices: List<MidiDeviceInfo>, activeDevice: MidiDeviceInfo?) {
            if (activeDevice == null) {
                releasePedalOfLostController()
            }

            onMain {
                availableDevices = devices
                this@MidiDeviceController.activeDevice = activeDevice
                isDeviceConnected = activeDevice != null
            }
        }

        override fun onMidiDeviceConnectionStateChanged(device: MidiDeviceInfo?, isConnected: Boolean, message: String) {
            if (!isConnected) {
                releasePedalOfLostController()
            }

            onMain {
                activeDevice = device
                isDeviceConnected = isConnected
                postStatus(message)
            }
        }

        override fun onNoteOn(note: Int, velocity: Float) {
            // With hold on, a new press of a latched note releases it, as on the on-screen keyboard
            if (keyboard.isLatched(note)) {
                onMain {
                    keyboard.releaseLatchedExternal(note)
                    lastEventText = "Note Off: ${MidiControllerManager.getNoteName(note)}"
                }

                engine.sendNoteOff(note, velocity)
                return
            }

            onMain {
                if (keyboard.showExternalNoteOn(note)) {
                    lastEventText = "Note On: ${MidiControllerManager.getNoteName(note)} (${(velocity * MIDI_7BIT_MAX).toInt()})"
                }
            }

            engine.sendNoteOn(note, velocity)
        }

        override fun onNoteOff(note: Int, velocity: Float) {
            // With hold on, releasing the key does not end the note
            if (keyboard.isHoldActive) {
                return
            }

            onMain {
                if (keyboard.showExternalNoteOff(note)) {
                    lastEventText = "Note Off: ${MidiControllerManager.getNoteName(note)}"
                }
            }

            engine.sendNoteOff(note, velocity)
        }

        override fun onPitchBend(value: Float) {
            engine.sendPitchBend(TARGET_SLOT_INDEX, ALL_NOTES, value)
            showThrottled { "Pitch Bend: ${format(value)}" }
        }

        override fun onPressure(note: Int, value: Float) {
            engine.sendPressure(TARGET_SLOT_INDEX, note, value)
            showThrottled {
                val target = if (note >= 0) {
                    MidiControllerManager.getNoteName(note)
                } else {
                    "Channel"
                }

                "Pressure ($target): ${format(value)}"
            }
        }

        override fun onControlChange(controller: Int, value: Float) {
            if (controller == SUSTAIN_CONTROLLER) {
                val isDown = value >= SUSTAIN_DOWN_THRESHOLD

                // Only a change of the pedal counts: a controller repeating its value must not undo the hold button
                if (isDown != isPedalDown) {
                    isPedalDown = isDown
                    onMain {
                        keyboard.setSustainPedal(isDown)
                    }
                }
            }

            engine.sendControlChange(TARGET_SLOT_INDEX, controller, value)
            showThrottled { "CC #$controller: ${(value * MIDI_7BIT_MAX).toInt()}" }
        }

        override fun onRawUmp(bytes: ByteArray) {
            // Direct UMP forwarding
        }

        private fun showThrottled(text: () -> String) {
            val now = System.currentTimeMillis()

            if (now - lastEventTextTimestamp <= EVENT_TEXT_THROTTLE_MS) {
                return
            }

            lastEventTextTimestamp = now
            onMain {
                lastEventText = text()
            }
        }

        private fun format(value: Float): String {
            return String.format(Locale.US, "%.2f", value)
        }
    }

    private val manager = MidiControllerManager(context, listener)

    fun updateShowVirtualDevices(show: Boolean) {
        showVirtualDevices = show
        manager.includeVirtualDevices = show
    }

    fun selectDevice(device: MidiDeviceInfo) {
        manager.openDevice(device)
    }

    fun disconnect() {
        manager.closeCurrentDevice()
        activeDevice = null
        isDeviceConnected = false
        postStatus("MIDI Controller Disconnected")
    }

    fun rescan() {
        manager.rescanDevices()
    }

    override fun close() {
        manager.close()
    }

    private fun onMain(block: () -> Unit) {
        scope.launch(Dispatchers.Main) {
            block()
        }
    }
}
