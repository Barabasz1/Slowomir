package com.zpi.slowomir.ui.screens.viewmodel

import androidx.lifecycle.viewModelScope
import com.zpi.slowomir.overlay.commands.CommandResult
import com.zpi.slowomir.overlay.commands.touch.TapCommand
import com.zpi.slowomir.overlay.macro.MacroRepository
import com.zpi.slowomir.overlay.ui.voice.VoiceOverlayManager
import com.zpi.slowomir.utils.PreferencesManager
import com.zpi.slowomir.overlay.ui.grid.GridType
import com.zpi.slowomir.voice.VoiceSessionManager
import com.zpi.slowomir.voice.mediator.CommandMediator
import com.zpi.slowomir.voice.mediator.MediatorState
import com.zpi.slowomir.voice.stt.VoiceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private val main = StandardTestDispatcher()
    private val voiceState = MutableStateFlow<VoiceState>(VoiceState.Stopped)
    private val overlay = mock<VoiceOverlayManager>()
    private val mediator = mock<CommandMediator> {
        on { mediatorState }.thenReturn(MutableStateFlow(MediatorState()))
    }
    private val taps = mock<TapCommand.Factory>()
    private val preferences = mock<PreferencesManager> {
        on { isOverlayEnabled }.thenReturn(MutableStateFlow(false))
        on { isActionPredictionEnabled }.thenReturn(MutableStateFlow(true))
        on { isMacroHistoryEnabled }.thenReturn(MutableStateFlow(true))
        on { isOnboardingCompleted }.thenReturn(MutableStateFlow(false))
        on { shouldShowInitialTutorial }.thenReturn(MutableStateFlow(false))
        on { gridRows }.thenReturn(MutableStateFlow(3))
        on { gridCols }.thenReturn(MutableStateFlow(4))
        on { gridType }.thenReturn(MutableStateFlow(GridType.SINGLE))
        on { invertedControls }.thenReturn(MutableStateFlow(false))
    }
    private lateinit var viewModel: MainViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(main)
        val session = mock<VoiceSessionManager> {
            on { state }.thenReturn(voiceState)
        }
        val macros = mock<MacroRepository> {
            on { recordedMacros }.thenReturn(MutableStateFlow(emptyList()))
            on { generatedMacros }.thenReturn(MutableStateFlow(emptyList()))
        }
        viewModel = MainViewModel(
            context = mock(),
            preferencesManager = preferences,
            mediator = mediator,
            tapCommandFactory = taps,
            gridToggleCommandFactory = mock(),
            labelsToggleCommandFactory = mock(),
            nodesDebugExecutor = mock(),
            voiceSessionManager = session,
            voiceOverlayManager = overlay,
            pickerOverlayManager = mock(),
            macroRecordingOverlayManager = mock(),
            confirmationOverlayManager = mock(),
            macroRepository = macros,
            macroSupplier = mock(),
            macroScreenState = mock(),
            actionRecorder = mock(),
        )
    }

    @After
    fun tearDown() {
        viewModel.viewModelScope.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun `voice running reflects startup and shutdown while observed`() = runTest(main) {
        backgroundScope.launch { viewModel.isVoiceRunning.collect {} }
        runCurrent()
        assertFalse(viewModel.isVoiceRunning.value)

        voiceState.value = VoiceState.KeywordSpotting
        runCurrent()
        assertTrue(viewModel.isVoiceRunning.value)
        voiceState.value = VoiceState.Listening()
        runCurrent()
        assertTrue(viewModel.isVoiceRunning.value)
        voiceState.value = VoiceState.Stopped
        runCurrent()
        assertFalse(viewModel.isVoiceRunning.value)
    }

    @Test
    fun `enabling voice overlay shows it only if voice is running and disabling hides it`() = runTest(main) {
        viewModel.setOverlayEnabled(true)
        runCurrent()
        verify(overlay, never()).showOverlay()
        verify(overlay).hideOverlay()

        voiceState.value = VoiceState.KeywordSpotting
        viewModel.setOverlayEnabled(true)
        runCurrent()
        verify(overlay).showOverlay()
        viewModel.setOverlayEnabled(false)
        runCurrent()
        verify(preferences).setOverlayEnabled(false)
        verify(overlay, org.mockito.kotlin.times(2)).hideOverlay()
    }

    @Test
    fun `tap result is published with the failure reason returned by the mediator`() = runTest(main) {
        val tap = mock<TapCommand>()
        whenever(taps.create(10f, 25f)).thenReturn(tap)
        whenever(mediator.dispatch(tap)).thenReturn(CommandResult.Failure("gesture cancelled"))

        viewModel.executeTapAt(10f, 25f)
        runCurrent()
        assertEquals(CommandResult.Failure("gesture cancelled"), viewModel.uiState.value)
        verify(mediator).dispatch(tap)
    }

    @Test
    fun `completing initial tutorial updates preferences flag`() {
        viewModel.completeInitialTutorial()
        verify(preferences).setShouldShowInitialTutorial(false)
    }
}
