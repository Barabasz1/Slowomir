package com.zpi.slowomir.voice

import com.zpi.slowomir.overlay.commands.CommandArgument
import com.zpi.slowomir.overlay.commands.CommandIdentifier
import com.zpi.slowomir.overlay.commands.grid.*
import com.zpi.slowomir.overlay.commands.overlay.LabelsToggleCommand
import com.zpi.slowomir.overlay.commands.overlay.SelectLabelCommand
import com.zpi.slowomir.overlay.commands.macro.*
import com.zpi.slowomir.overlay.commands.overlay.SleepCommand
import com.zpi.slowomir.overlay.commands.media.NextTrackCommand
import com.zpi.slowomir.overlay.commands.media.PauseCommand
import com.zpi.slowomir.overlay.commands.media.PlayCommand
import com.zpi.slowomir.overlay.commands.media.PreviousTrackCommand
import com.zpi.slowomir.overlay.commands.media.SkipBackwardCommand
import com.zpi.slowomir.overlay.commands.media.SkipForwardCommand
import com.zpi.slowomir.overlay.commands.media.VolumeDownCommand
import com.zpi.slowomir.overlay.commands.media.VolumeUpCommand
import com.zpi.slowomir.overlay.commands.navigation.*
import com.zpi.slowomir.overlay.commands.phoneCalls.*
import com.zpi.slowomir.overlay.commands.textEdit.CancelCommand
import com.zpi.slowomir.overlay.commands.predictions.ConfirmCommand as PredictionConfirmCommand
import com.zpi.slowomir.overlay.commands.predictions.DismissCommand as PredictionDismissCommand
import com.zpi.slowomir.overlay.commands.textEdit.ConfirmCommand
import com.zpi.slowomir.overlay.commands.textEdit.CursorBackwardCommand
import com.zpi.slowomir.overlay.commands.textEdit.CursorForwardCommand
import com.zpi.slowomir.overlay.commands.textEdit.CursorWordNextCommand
import com.zpi.slowomir.overlay.commands.textEdit.CursorWordPreviousCommand
import com.zpi.slowomir.overlay.commands.textEdit.DeleteCharCommand
import com.zpi.slowomir.overlay.commands.textEdit.DeleteWordCommand
import com.zpi.slowomir.overlay.commands.textEdit.EnterCommand
import com.zpi.slowomir.overlay.commands.textEdit.KeyboardHideCommand
import com.zpi.slowomir.overlay.commands.textEdit.KeyboardShowCommand
import com.zpi.slowomir.overlay.commands.textEdit.KeyboardToggleCommand
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

class CommandResolverTest {

    private val notificationsCommandFactory = mock<NotificationsCommand.Factory>()
    private val quickSettingsCommandFactory = mock<QuickSettingsCommand.Factory>()
    private val lockScreenCommandFactory = mock<LockScreenCommand.Factory>()
    private val screenshotCommandFactory = mock<ScreenshotCommand.Factory>()
    private val navigateHomeCommandFactory = mock<NavigateHomeCommand.Factory>()
    private val navigateRecentCommandFactory = mock<NavigateRecentCommand.Factory>()
    private val navigateAppLibraryCommandFactory = mock<NavigateAppLibraryCommand.Factory>()
    private val navigateBackCommandFactory = mock<NavigateBackCommand.Factory>()
    private val keyboardHideCommandFactory = mock<KeyboardHideCommand.Factory>()
    private val keyboardShowCommandFactory = mock<KeyboardShowCommand.Factory>()
    private val keyboardToggleCommandFactory = mock<KeyboardToggleCommand.Factory>()
    private val textCursorForwardCommandFactory = mock<CursorForwardCommand.Factory>()
    private val textCursorBackwardCommandFactory = mock<CursorBackwardCommand.Factory>()
    private val textCursorWordNextCommandFactory = mock<CursorWordNextCommand.Factory>()
    private val textCursorWordPreviousCommandFactory = mock<CursorWordPreviousCommand.Factory>()
    private val textDeleteCharCommandFactory = mock<DeleteCharCommand.Factory>()
    private val textDeleteWordCommandFactory = mock<DeleteWordCommand.Factory>()
    private val textEnterCommandFactory = mock<EnterCommand.Factory>()
    private val textConfirmCommandFactory = mock<ConfirmCommand.Factory>()
    private val textCancelCommandFactory = mock<CancelCommand.Factory>()
    private val textEditCommandFactory = mock<com.zpi.slowomir.overlay.commands.textEdit.EditCommand.Factory>()
    private val textPunctuationCommandFactory = mock<com.zpi.slowomir.overlay.commands.textEdit.PunctuationCommand.Factory>()
    private val pickUpCommandFactory = mock<PickUpCommand.Factory>()
    private val declineCommandFactory = mock<DeclineCommand.Factory>()
    private val endCommandFactory = mock<EndCommand.Factory>()
    private val speakerCommandFactory = mock<SpeakerCommand.Factory>()
    private val callCommandFactory = mock<CallCommand.Factory>()
    private val writeSMSCommandFactory = mock<WriteSMSCommand.Factory>()
    private val swipeUpNavCommandFactory = mock<SwipeUpNavCommand.Factory>()
    private val swipeDownNavCommandFactory = mock<SwipeDownNavCommand.Factory>()
    private val swipeLeftNavCommandFactory = mock<SwipeLeftNavCommand.Factory>()
    private val swipeRightNavCommandFactory = mock<SwipeRightNavCommand.Factory>()
    private val zoomInNavCommandFactory = mock<ZoomInNavCommand.Factory>()
    private val zoomOutNavCommandFactory = mock<ZoomOutNavCommand.Factory>()
    private val volumeUpCommandFactory = mock<VolumeUpCommand.Factory>()
    private val volumeDownCommandFactory = mock<VolumeDownCommand.Factory>()
    private val playCommandFactory = mock<PlayCommand.Factory>()
    private val pauseCommandFactory = mock<PauseCommand.Factory>()
    private val skipForwardCommandFactory = mock<SkipForwardCommand.Factory>()
    private val skipBackwardCommandFactory = mock<SkipBackwardCommand.Factory>()
    private val nextTrackCommandFactory = mock<NextTrackCommand.Factory>()
    private val previousTrackCommandFactory = mock<PreviousTrackCommand.Factory>()
    private val openAppCommandFactory = mock<OpenAppCommand.Factory>()
    private val openUrlCommandFactory = mock<OpenUrlCommand.Factory>()
    private val gridEnableCommandFactory = mock<GridEnableCommand.Factory>()
    private val disableGridCommandFactory = mock<GridDisableCommand.Factory>()
    private val gridToggleCommandFactory = mock<GridToggleCommand.Factory>()
    private val labelsToggleCommandFactory = mock<LabelsToggleCommand.Factory>()
    private val selectLabelCommandFactory = mock<SelectLabelCommand.Factory>()
    private val labelsExecutorProvider = mock<javax.inject.Provider<com.zpi.slowomir.overlay.executors.LabelsExecutor?>>()
    private val gridExecutorProvider = mock<javax.inject.Provider<com.zpi.slowomir.overlay.executors.GridExecutor?>>()
    private val gridResetCommandFactory = mock<GridResetCommand.Factory>()
    private val addColumnGridCommandFactory = mock<AddColumnGridCommand.Factory>()
    private val addRowGridCommandFactory = mock<AddRowGridCommand.Factory>()
    private val subtractColumnGridCommand = mock<SubtractColumnGridCommand.Factory>()
    private val subtractRowGridCommand = mock<SubtractRowGridCommand.Factory>()
    private val selectCellCommandFactory = mock<SelectCellCommand.Factory>()
    private val divideCellCommandFactory = mock<DivideCellCommand.Factory>()
    private val undivideCellCommandFactory = mock<UndivideCellCommand.Factory>()
    private val tapCellCommandFactory = mock<TapCellCommand.Factory>()
    private val longTapCellCommandFactory = mock<LongTapCellCommand.Factory>()
    private val showMacroOverlayCommandFactory = mock<ShowMacroOverlayCommand.Factory>()
    private val hideMacroOverlayCommandFactory = mock<HideMacroOverlayCommand.Factory>()
    private val toggleMacroOverlayCommandFactory = mock<ToggleMacroOverlayCommand.Factory>()
    private val playMacroCommandFactory = mock<PlayMacroCommand.Factory>()
    private val recordMacroCommandFactory = mock<RecordMacroCommand.Factory>()
    private val stopMacroCommandFactory = mock<com.zpi.slowomir.overlay.commands.macro.StopMacroCommand.Factory>()
    private val finishMacroCommandFactory = mock<FinishMacroCommand.Factory>()
    private val deleteMacroCommandFactory = mock<DeleteMacroCommand.Factory>()
    private val keepMacroCommandFactory = mock<KeepMacroCommand.Factory>()
    private val deleteLastRecordedActionCommandFactory = mock<DeleteLastRecordedActionCommand.Factory>()
    private val sleepCommandFactory = mock<SleepCommand.Factory>()
    private val predictionConfirmCommandFactory = mock<PredictionConfirmCommand.Factory>()
    private val predictionDismissCommandFactory = mock<PredictionDismissCommand.Factory>()

    private val resolver = CommandResolver(
        notificationsCommandFactory = notificationsCommandFactory,
        quickSettingsCommandFactory = quickSettingsCommandFactory,
        lockScreenCommandFactory = lockScreenCommandFactory,
        screenshotCommandFactory = screenshotCommandFactory,
        navigateHomeCommandFactory = navigateHomeCommandFactory,
        navigateRecentCommandFactory = navigateRecentCommandFactory,
        navigateAppLibraryCommandFactory = navigateAppLibraryCommandFactory,
        navigateBackCommandFactory = navigateBackCommandFactory,
        keyboardHideCommandFactory = keyboardHideCommandFactory,
        keyboardShowCommandFactory = keyboardShowCommandFactory,
        keyboardToggleCommandFactory = keyboardToggleCommandFactory,
        textCursorForwardCommandFactory = textCursorForwardCommandFactory,
        textCursorBackwardCommandFactory = textCursorBackwardCommandFactory,
        textCursorWordNextCommandFactory = textCursorWordNextCommandFactory,
        textCursorWordPreviousCommandFactory = textCursorWordPreviousCommandFactory,
        textDeleteCharCommandFactory = textDeleteCharCommandFactory,
        textDeleteWordCommandFactory = textDeleteWordCommandFactory,
        textEnterCommandFactory = textEnterCommandFactory,
        textConfirmCommandFactory = textConfirmCommandFactory,
        textCancelCommandFactory = textCancelCommandFactory,
        textEditCommandFactory = textEditCommandFactory,
        textPunctuationCommandFactory = textPunctuationCommandFactory,
        pickUpCommandFactory = pickUpCommandFactory,
        declineCommandFactory = declineCommandFactory,
        endCommandFactory = endCommandFactory,
        speakerCommandFactory = speakerCommandFactory,
        callCommandFactory = callCommandFactory,
        writeSMSCommandFactory = writeSMSCommandFactory,
        swipeUpNavCommandFactory = swipeUpNavCommandFactory,
        swipeDownNavCommandFactory = swipeDownNavCommandFactory,
        swipeLeftNavCommandFactory = swipeLeftNavCommandFactory,
        swipeRightNavCommandFactory = swipeRightNavCommandFactory,
        zoomInNavCommandFactory = zoomInNavCommandFactory,
        zoomOutNavCommandFactory = zoomOutNavCommandFactory,
        volumeUpCommandFactory = volumeUpCommandFactory,
        volumeDownCommandFactory = volumeDownCommandFactory,
        playCommandFactory = playCommandFactory,
        pauseCommandFactory = pauseCommandFactory,
        skipForwardCommandFactory = skipForwardCommandFactory,
        skipBackwardCommandFactory = skipBackwardCommandFactory,
        nextTrackCommandFactory = nextTrackCommandFactory,
        previousTrackCommandFactory = previousTrackCommandFactory,
        openAppCommandFactory = openAppCommandFactory,
        openUrlCommandFactory = openUrlCommandFactory,
        gridEnableCommandFactory = gridEnableCommandFactory,
        disableGridCommandFactory = disableGridCommandFactory,
        gridToggleCommandFactory = gridToggleCommandFactory,
        labelsToggleCommandFactory = labelsToggleCommandFactory,
        selectLabelCommandFactory = selectLabelCommandFactory,
        labelsExecutorProvider = labelsExecutorProvider,
        gridExecutorProvider = gridExecutorProvider,
        gridResetCommandFactory = gridResetCommandFactory,
        selectCellCommandFactory = selectCellCommandFactory,
        divideCellCommandFactory = divideCellCommandFactory,
        undivideCellCommandFactory = undivideCellCommandFactory,
        tapCellCommandFactory = tapCellCommandFactory,
        longTapCellCommandFactory = longTapCellCommandFactory,
        showMacroOverlayCommandFactory = showMacroOverlayCommandFactory,
        hideMacroOverlayCommandFactory = hideMacroOverlayCommandFactory,
        toggleMacroOverlayCommandFactory = toggleMacroOverlayCommandFactory,
        playMacroCommandFactory = playMacroCommandFactory,
        recordMacroCommandFactory = recordMacroCommandFactory,
        stopMacroCommandFactory = stopMacroCommandFactory,
        finishMacroCommandFactory = finishMacroCommandFactory,
        deleteMacroCommandFactory = deleteMacroCommandFactory,
        keepMacroCommandFactory = keepMacroCommandFactory,
        deleteLastRecordedActionCommandFactory = deleteLastRecordedActionCommandFactory,
        sleepCommandFactory = sleepCommandFactory,
        addColumnGridCommandFactory = addColumnGridCommandFactory,
        addRowGridCommandFactory = addRowGridCommandFactory,
        subtractColumnGridCommandFactory = subtractColumnGridCommand,
        subtractRowGridCommandFactory = subtractRowGridCommand,
        predictionConfirmCommandFactory = predictionConfirmCommandFactory,
        predictionDismissCommandFactory = predictionDismissCommandFactory,
    )

    @Test
    fun `resolve PHONE_CALL delegates to callCommandFactory with recipient text argument`() {
        val mockCommand = mock<CallCommand>()
        whenever(callCommandFactory.create(recipient = "Jan Kowalski")).thenReturn(mockCommand)

        val intent = VoiceIntent(
            identifier = CommandIdentifier.PHONE_CALL,
            argument = CommandArgument.Text("Jan Kowalski"),
            rawText = "Zadzwoń do Jan Kowalski",
        )

        val result = resolver.resolve(intent)

        assertEquals(mockCommand, result)
        verify(callCommandFactory).create(recipient = "Jan Kowalski")
    }

    @Test
    fun `resolve SMS_WRITE delegates to writeSMSCommandFactory with recipient text argument`() {
        val mockCommand = mock<WriteSMSCommand>()
        whenever(writeSMSCommandFactory.create(recipient = "Mama")).thenReturn(mockCommand)

        val intent = VoiceIntent(
            identifier = CommandIdentifier.SMS_WRITE,
            argument = CommandArgument.Text("Mama"),
            rawText = "Napisz do Mama",
        )

        val result = resolver.resolve(intent)

        assertEquals(mockCommand, result)
        verify(writeSMSCommandFactory).create(recipient = "Mama")
    }

    @Test
    fun `resolve PHONE_PICK_UP delegates to pickUpCommandFactory`() {
        val mockCommand = mock<PickUpCommand>()
        whenever(pickUpCommandFactory.create()).thenReturn(mockCommand)

        val intent = VoiceIntent(identifier = CommandIdentifier.PHONE_PICK_UP, rawText = "odbierz")
        val result = resolver.resolve(intent)

        assertEquals(mockCommand, result)
        verify(pickUpCommandFactory).create()
    }

    @Test
    fun `resolve PHONE_DECLINE delegates to declineCommandFactory`() {
        val mockCommand = mock<DeclineCommand>()
        whenever(declineCommandFactory.create()).thenReturn(mockCommand)

        val intent = VoiceIntent(identifier = CommandIdentifier.PHONE_DECLINE, rawText = "odrzuć")
        val result = resolver.resolve(intent)

        assertEquals(mockCommand, result)
        verify(declineCommandFactory).create()
    }

    @Test
    fun `resolve PHONE_END_CALL delegates to endCommandFactory`() {
        val mockCommand = mock<EndCommand>()
        whenever(endCommandFactory.create()).thenReturn(mockCommand)

        val intent = VoiceIntent(identifier = CommandIdentifier.PHONE_END_CALL, rawText = "rozłącz")
        val result = resolver.resolve(intent)

        assertEquals(mockCommand, result)
        verify(endCommandFactory).create()
    }

    @Test
    fun `resolve PHONE_SPEAKER delegates to speakerCommandFactory`() {
        val mockCommand = mock<SpeakerCommand>()
        whenever(speakerCommandFactory.create()).thenReturn(mockCommand)

        val intent = VoiceIntent(identifier = CommandIdentifier.PHONE_SPEAKER, rawText = "głośnik")
        val result = resolver.resolve(intent)

        assertEquals(mockCommand, result)
        verify(speakerCommandFactory).create()
    }

    @Test
    fun `resolve CELL_PRESS calls tapCellCommandFactory`() {
        val mockCommand = mock<TapCellCommand>()
        whenever(tapCellCommandFactory.create()).thenReturn(mockCommand)

        val intent = VoiceIntent(
            identifier = CommandIdentifier.CELL_PRESS,
            rawText = "Kliknij"
        )

        val result = resolver.resolve(intent)

        assertEquals(mockCommand, result)
        verify(tapCellCommandFactory).create()
    }

    @Test
    fun `resolve KEYBOARD_TOGGLE delegates to keyboardToggleCommandFactory`() {
        val mockCommand = mock<KeyboardToggleCommand>()
        whenever(keyboardToggleCommandFactory.create()).thenReturn(mockCommand)

        val intent = VoiceIntent(identifier = CommandIdentifier.KEYBOARD_TOGGLE, rawText = "klawiatura")
        val result = resolver.resolve(intent)

        assertEquals(mockCommand, result)
        verify(keyboardToggleCommandFactory).create()
    }

    @Test
    fun `resolve KEYBOARD_HIDE delegates to keyboardHideCommandFactory`() {
        val mockCommand = mock<KeyboardHideCommand>()
        whenever(keyboardHideCommandFactory.create()).thenReturn(mockCommand)

        val intent = VoiceIntent(identifier = CommandIdentifier.KEYBOARD_HIDE, rawText = "schowaj klawiaturę")
        val result = resolver.resolve(intent)

        assertEquals(mockCommand, result)
        verify(keyboardHideCommandFactory).create()
    }

    @Test
    fun `resolve KEYBOARD_SHOW delegates to keyboardShowCommandFactory`() {
        val mockCommand = mock<KeyboardShowCommand>()
        whenever(keyboardShowCommandFactory.create()).thenReturn(mockCommand)

        val intent = VoiceIntent(identifier = CommandIdentifier.KEYBOARD_SHOW, rawText = "pokaż klawiaturę")
        val result = resolver.resolve(intent)

        assertEquals(mockCommand, result)
        verify(keyboardShowCommandFactory).create()
    }

    @Test
    fun `resolve GRID_TOGGLE delegates to gridToggleCommandFactory`() {
        val mockCommand = mock<GridToggleCommand>()
        whenever(gridToggleCommandFactory.create()).thenReturn(mockCommand)

        val intent = VoiceIntent(identifier = CommandIdentifier.GRID_TOGGLE, rawText = "siatka")
        val result = resolver.resolve(intent)

        assertEquals(mockCommand, result)
        verify(gridToggleCommandFactory).create()
    }

    @Test
    fun `resolve GRID_SHOW delegates to gridEnableCommandFactory`() {
        val mockCommand = mock<GridEnableCommand>()
        whenever(gridEnableCommandFactory.create()).thenReturn(mockCommand)

        val intent = VoiceIntent(identifier = CommandIdentifier.GRID_SHOW, rawText = "pokaż siatkę")
        val result = resolver.resolve(intent)

        assertEquals(mockCommand, result)
        verify(gridEnableCommandFactory).create()
    }

    @Test
    fun `resolve GRID_RESET delegates to gridResetCommandFactory`() {
        val mockCommand = mock<GridResetCommand>()
        whenever(gridResetCommandFactory.create()).thenReturn(mockCommand)

        val intent = VoiceIntent(identifier = CommandIdentifier.GRID_RESET, rawText = "zresetuj siatkę")
        val result = resolver.resolve(intent)

        assertEquals(mockCommand, result)
        verify(gridResetCommandFactory).create()
    }

    @Test
    fun `resolve PREDICTION_CONFIRM delegates to predictionConfirmCommandFactory`() {
        val mockCommand = mock<PredictionConfirmCommand>()
        whenever(predictionConfirmCommandFactory.create()).thenReturn(mockCommand)

        val intent = VoiceIntent(identifier = CommandIdentifier.PREDICTION_CONFIRM, rawText = "tak")
        val result = resolver.resolve(intent)

        assertEquals(mockCommand, result)
        verify(predictionConfirmCommandFactory).create()
    }

    @Test
    fun `resolve PREDICTION_DISMISS delegates to predictionDismissCommandFactory`() {
        val mockCommand = mock<PredictionDismissCommand>()
        whenever(predictionDismissCommandFactory.create()).thenReturn(mockCommand)

        val intent = VoiceIntent(identifier = CommandIdentifier.PREDICTION_DISMISS, rawText = "odrzuć propozycję")
        val result = resolver.resolve(intent)

        assertEquals(mockCommand, result)
        verify(predictionDismissCommandFactory).create()
    }

    @Test
    fun `numeric commands target labels only while labels are visible and the grid is off`() {
        val labels = mock<com.zpi.slowomir.overlay.executors.LabelsExecutor>()
        val grid = mock<com.zpi.slowomir.overlay.executors.GridExecutor>()
        whenever(labelsExecutorProvider.get()).thenReturn(labels)
        whenever(gridExecutorProvider.get()).thenReturn(grid)
        val labelTap = mock<SelectLabelCommand>()
        val labelLongTap = mock<SelectLabelCommand>()
        val cellSelection = mock<SelectCellCommand>()
        whenever(selectLabelCommandFactory.create(4, null, false)).thenReturn(labelTap)
        whenever(selectLabelCommandFactory.create(4, null, true)).thenReturn(labelLongTap)
        whenever(selectCellCommandFactory.create(4)).thenReturn(cellSelection)
        val select = VoiceIntent(CommandIdentifier.CELL_SELECT, CommandArgument.Number(4), "pole 4")
        val press = VoiceIntent(CommandIdentifier.CELL_PRESS, CommandArgument.Number(4), "kliknij 4")
        val hold = VoiceIntent(CommandIdentifier.CELL_LONG_PRESS, CommandArgument.Number(4), "przytrzymaj 4")

        whenever(labels.isShowing).thenReturn(true)
        whenever(grid.isEnabled()).thenReturn(false)
        assertSame(labelTap, resolver.resolve(select))
        assertSame(labelTap, resolver.resolve(press))
        assertSame(labelLongTap, resolver.resolve(hold))

        whenever(grid.isEnabled()).thenReturn(true)
        assertSame(cellSelection, resolver.resolve(select))
        whenever(grid.isEnabled()).thenReturn(false)
        whenever(labels.isShowing).thenReturn(false)
        assertSame(cellSelection, resolver.resolve(select))
    }

    @Test
    fun `parser to resolver passes macro positions as zero based indices and preserves record general`() {
        val parser = com.zpi.slowomir.voice.intent.CommandIntentParser(PolishTextNormalizer())
        val play = mock<PlayMacroCommand>()
        val delete = mock<DeleteMacroCommand>()
        val keep = mock<KeepMacroCommand>()
        val recordGeneral = mock<RecordMacroCommand>()
        val record = mock<RecordMacroCommand>()
        whenever(playMacroCommandFactory.create(0)).thenReturn(play)
        whenever(deleteMacroCommandFactory.create(1)).thenReturn(delete)
        whenever(keepMacroCommandFactory.create(2)).thenReturn(keep)
        whenever(recordMacroCommandFactory.create(true)).thenReturn(recordGeneral)
        whenever(recordMacroCommandFactory.create(false)).thenReturn(record)

        assertSame(play, resolver.resolve(requireNotNull(parser.parse("Odtwórz makro jeden"))))
        assertSame(delete, resolver.resolve(requireNotNull(parser.parse("Usuń makro dwa"))))
        assertSame(keep, resolver.resolve(requireNotNull(parser.parse("Zachowaj makro trzy"))))
        assertSame(recordGeneral, resolver.resolve(requireNotNull(parser.parse("Nagraj makro ogólne"))))
        assertSame(record, resolver.resolve(requireNotNull(parser.parse("Nagraj makro"))))
    }

    @Test
    fun `spoken shortcut creates the browser command for its configured destination`() {
        val parser = com.zpi.slowomir.voice.intent.CommandIntentParser(PolishTextNormalizer())
        val openUrl = OpenUrlCommand({ null }, "https://bigrat.monster/")
        whenever(openUrlCommandFactory.create("https://bigrat.monster/")).thenReturn(openUrl)

        val intent = requireNotNull(parser.parse("Wielki szczur potwór"))
        assertEquals(CommandIdentifier.NAVIGATE_OPEN_URL, intent.identifier)
        assertSame(openUrl, resolver.resolve(intent))
        verify(openUrlCommandFactory).create("https://bigrat.monster/")
    }

    @Test
    fun `swipe force has defaults and clamps model output to the supported range`() {
        val low = mock<SwipeUpNavCommand>()
        val high = mock<SwipeUpNavCommand>()
        whenever(swipeUpNavCommandFactory.create(1)).thenReturn(low)
        whenever(swipeUpNavCommandFactory.create(5)).thenReturn(high)
        val intent = VoiceIntent(CommandIdentifier.SWIPE_UP, rawText = "w górę")

        assertSame(high, resolver.resolve(intent))
        assertSame(low, resolver.resolve(intent.copy(argument = CommandArgument.Number(Int.MIN_VALUE))))
        assertSame(high, resolver.resolve(intent.copy(argument = CommandArgument.Number(Int.MAX_VALUE))))
    }
}
