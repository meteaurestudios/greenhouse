package org.androidaudioplugin.greenhouse.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.androidaudioplugin.greenhouse.device.aap.AapSlotDevice
import org.androidaudioplugin.greenhouse.ui.HostViewModel
import org.androidaudioplugin.greenhouse.ui.StudioRackViewMode
import org.androidaudioplugin.greenhouse.ui.components.gestureLineInset
import org.androidaudioplugin.greenhouse.ui.components.panelSurface
import org.androidaudioplugin.greenhouse.ui.screens.rack.*
import org.androidaudioplugin.greenhouse.ui.theme.StudioBackground

private val RACK_OUTER_PADDING = 12.dp
private val RACK_ELEMENT_SPACING = 10.dp
private val FOLDED_PANEL_PADDING = 12.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioRackScreen(
    viewModel: HostViewModel,
    onNavigateToBrowser: () -> Unit,
    onNavigateToSettings: () -> Unit,
    /** Reports the header banner's height, so the load-error snackbar can cover it exactly. */
    onBannerHeightChanged: (Dp) -> Unit = {}
) {
    val density = LocalDensity.current
    // The system bars' heights: the bands next to them run under them, so the bars take their colour
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    // None: the navigation bar is hidden (a dialog opening over the rack makes the system report it as shown)
    val bottomInset = 0.dp
    val currentSlotIndex = viewModel.rack.activeSlotIndex
    val activeSlot = viewModel.rack.slots[currentSlotIndex]
    val activeDevice = activeSlot.device
    var isRackFolded by remember { mutableStateOf(false) }
    var showSessionDialog by remember { mutableStateOf(false) }

    val importPresetLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.sessions.importSessionFromUri(uri)
        }
    }

    BackHandler(enabled = isRackFolded) {
        isRackFolded = false
    }

    // What the active slot's panel shows: its parameters, native GUI or presets, or a prompt
    val slotContent: @Composable BoxScope.() -> Unit = {
        key(activeSlot.index, activeDevice?.info?.key, activeSlot.parameters.size, activeSlot.isLoading) {

            if (activeSlot.isLoading) {
                PluginLoadingView(
                    slot = activeSlot,
                    pluginName = activeSlot.loadingPluginName
                )
            } else if (activeDevice == null) {
                NoPluginInSlotView(
                    slot = activeSlot,
                    isProcessing = viewModel.audio.isProcessing,
                    onOpenBrowser = {
                        viewModel.openBrowserForSlot(activeSlot.index)
                        onNavigateToBrowser()
                    }
                )
            } else {
                when (viewModel.rack.currentViewMode) {
                    StudioRackViewMode.PARAMETERS -> {
                        ParameterControlRack(
                            slotIndex = activeSlot.index,
                            pluginId = activeDevice.info.key,
                            parameters = activeDevice.parameters,
                            parameterValues = viewModel.rack.slotUi[activeSlot.index].parameterValues,
                            gridState = viewModel.rack.slotUi[activeSlot.index].parameterGridState,
                            onValueChange = { param, valDouble ->
                                viewModel.rack.setParameterValue(activeSlot.index, param, valDouble)
                            },
                            hostControl = { isCompact ->
                                HostControl(
                                    slot = activeSlot,
                                    onLevelChange = { levelDb ->
                                        viewModel.rack.setSlotLevel(activeSlot.index, levelDb)
                                    },
                                    onMixChange = { mix ->
                                        viewModel.rack.setSlotMix(activeSlot.index, mix)
                                    },
                                    isCompact = isCompact
                                )
                            }
                        )
                    }

                    StudioRackViewMode.NATIVE_SURFACE -> {
                        // Only AAP plugins have a UI to show here for now
                        if (activeDevice is AapSlotDevice) {
                            NativePluginSurfaceContainer(
                                viewModel = viewModel,
                                slot = activeSlot,
                                device = activeDevice,
                                isRackFolded = isRackFolded,
                                onToggleFoldRack = { isRackFolded = !isRackFolded }
                            )
                        }
                    }

                    StudioRackViewMode.PRESETS -> {
                        PluginPresetsView(
                            slot = activeSlot,
                            gridState = viewModel.rack.slotUi[activeSlot.index].presetGridState,
                            onPresetSelected = { idx ->
                                viewModel.rack.setPreset(activeSlot.index, idx)
                            }
                        )
                    }
                }
            }

        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackground)
    ) {
        if (isRackFolded) {
            // The plugin UI full screen, alone in a panel
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(
                        top = topInset + RACK_OUTER_PADDING,
                        start = RACK_OUTER_PADDING,
                        end = RACK_OUTER_PADDING,
                        // Clear of the gesture line, which stays under the hidden navigation bar
                        bottom = maxOf(RACK_OUTER_PADDING, gestureLineInset())
                    )
                    .panelSurface()
                    .padding(FOLDED_PANEL_PADDING),
                content = slotContent
            )
        } else {
            // The deck (the app bar and the slots' tabs) over the selected slot's body
            SlotRack(
                slots = viewModel.rack.slots,
                activeSlotIndex = currentSlotIndex,
                isProcessing = viewModel.audio.isProcessing,
                slotCpuLoadsProvider = { viewModel.meters.slotCpuLoads },
                slotInvalidOutputProvider = { viewModel.meters.slotHasInvalidOutput },
                slotLevelsProvider = { viewModel.meters.slotLevels },
                currentMode = viewModel.rack.currentViewMode,
                onModeSelected = { viewModel.rack.updateViewMode(it) },
                onSelectSlot = { slotIdx ->
                    viewModel.rack.selectActiveSlot(slotIdx)
                },
                onToggleBypass = { slotIdx ->
                    viewModel.rack.toggleSlotBypass(slotIdx)
                },
                onUnloadSlot = { slotIdx ->
                    viewModel.rack.unloadSlot(slotIdx)
                },
                onReloadSlot = { slotIdx ->
                    viewModel.rack.reloadCrashedSlot(slotIdx)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                topInset = topInset,
                header = {
                    MasterControlBanner(
                        viewModel = viewModel,
                        slots = viewModel.rack.slots,
                        isProcessing = viewModel.audio.isProcessing,
                        totalCpuLoadProvider = { viewModel.meters.totalCpuLoad },
                        onToggleProcessing = { viewModel.audio.togglePlayback() },
                        onOpenSettings = onNavigateToSettings,
                        onOpenSessionDialog = { showSessionDialog = true },
                        modifier = Modifier.onSizeChanged { size ->
                            onBannerHeightChanged(with(density) { size.height.toDp() })
                        }
                    )
                },
                content = slotContent
            )
        }

        // On-screen Live Interactive MIDI Keyboard (Routes to Slot 0: Instrument), a band across the
        // full width like the header and the body
        MidiKeyboardSection(viewModel = viewModel, bottomInset = bottomInset)
    }

    if (showSessionDialog) {
        RackSessionDialog(
            viewModel = viewModel,
            onDismissRequest = { showSessionDialog = false },
            onImportRequested = {
                showSessionDialog = false
                importPresetLauncher.launch(arrayOf("*/*", "application/json"))
            }
        )
    }
}
