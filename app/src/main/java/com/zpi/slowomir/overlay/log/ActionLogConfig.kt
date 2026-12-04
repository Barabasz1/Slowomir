package com.zpi.slowomir.overlay.log

import com.zpi.slowomir.overlay.commands.Command
import com.zpi.slowomir.overlay.commands.LogCommand
import com.zpi.slowomir.overlay.commands.grid.AddColumnGridCommand
import com.zpi.slowomir.overlay.commands.grid.AddRowGridCommand
import com.zpi.slowomir.overlay.commands.grid.DivideCellCommand
import com.zpi.slowomir.overlay.commands.grid.GridDisableCommand
import com.zpi.slowomir.overlay.commands.grid.GridEnableCommand
import com.zpi.slowomir.overlay.commands.grid.GridResetCommand
import com.zpi.slowomir.overlay.commands.grid.GridToggleCommand
import com.zpi.slowomir.overlay.commands.grid.LongTapCellCommand
import com.zpi.slowomir.overlay.commands.grid.SelectCellCommand
import com.zpi.slowomir.overlay.commands.grid.SubtractColumnGridCommand
import com.zpi.slowomir.overlay.commands.grid.SubtractRowGridCommand
import com.zpi.slowomir.overlay.commands.grid.UndivideCellCommand
import com.zpi.slowomir.overlay.commands.grid.SwipeDownCellCommand
import com.zpi.slowomir.overlay.commands.grid.SwipeLeftCellCommand
import com.zpi.slowomir.overlay.commands.grid.SwipeRightCellCommand
import com.zpi.slowomir.overlay.commands.grid.SwipeUpCellCommand
import com.zpi.slowomir.overlay.commands.grid.TapCellCommand
import com.zpi.slowomir.overlay.commands.grid.ZoomInCellCommand
import com.zpi.slowomir.overlay.commands.grid.ZoomOutCellCommand
import com.zpi.slowomir.overlay.commands.overlay.LabelsToggleCommand
import com.zpi.slowomir.overlay.commands.overlay.SelectLabelCommand
import com.zpi.slowomir.overlay.commands.macro.AcceptRecordingMacroCommand
import com.zpi.slowomir.overlay.commands.macro.DiscardRecordingMacroCommand
import com.zpi.slowomir.overlay.commands.macro.DeleteLastRecordedActionCommand
import com.zpi.slowomir.overlay.commands.macro.DeleteMacroCommand
import com.zpi.slowomir.overlay.commands.macro.KeepMacroCommand
import com.zpi.slowomir.overlay.commands.macro.FinishMacroCommand
import com.zpi.slowomir.overlay.commands.macro.HideMacroOverlayCommand
import com.zpi.slowomir.overlay.commands.macro.PlayMacroCommand
import com.zpi.slowomir.overlay.commands.macro.RecordMacroCommand
import com.zpi.slowomir.overlay.commands.macro.ShowMacroOverlayCommand
import com.zpi.slowomir.overlay.commands.macro.StopMacroCommand
import com.zpi.slowomir.overlay.commands.macro.ToggleMacroOverlayCommand
import com.zpi.slowomir.overlay.commands.predictions.ConfirmCommand
import com.zpi.slowomir.overlay.commands.predictions.DismissCommand

object ActionLogConfig {
    val isEnabled: Boolean = true
    const val RETENTION_DAYS = 90L
    const val PRUNE_INTERVAL_HOURS = 24L
    val clearOnStart: Boolean = false
    val logRowsToConsole: Boolean = true
    const val CONSOLE_TAG = "ActionLog"

    /** Commands that are never logged, so they never end up in recorded or generated macros. */
    val excludedCommands: Set<Class<out Command>> = setOf(
        RecordMacroCommand::class.java,
        FinishMacroCommand::class.java,
        AcceptRecordingMacroCommand::class.java,
        DiscardRecordingMacroCommand::class.java,
        ShowMacroOverlayCommand::class.java,
        HideMacroOverlayCommand::class.java,
        ToggleMacroOverlayCommand::class.java,
        PlayMacroCommand::class.java,
        DeleteMacroCommand::class.java,
        KeepMacroCommand::class.java,
        DeleteLastRecordedActionCommand::class.java,
        StopMacroCommand::class.java,
        ConfirmCommand::class.java,
        DismissCommand::class.java,
        LogCommand::class.java,

        // Aiming aids: showing the grid or labels and moving through them only prepares a gesture and does
        // nothing by itself, so it has no place in a macro.
        GridEnableCommand::class.java,
        GridDisableCommand::class.java,
        GridToggleCommand::class.java,
        GridResetCommand::class.java,
        SelectCellCommand::class.java,
        DivideCellCommand::class.java,
        UndivideCellCommand::class.java,
        AddRowGridCommand::class.java,
        AddColumnGridCommand::class.java,
        SubtractRowGridCommand::class.java,
        SubtractColumnGridCommand::class.java,
        LabelsToggleCommand::class.java,

        // Gestures aimed at a grid cell or a label only forward to a plain coordinate gesture (tap, swipe, pinch),
        // which is what gets logged, so logging them as well would record every such action twice.
        TapCellCommand::class.java,
        LongTapCellCommand::class.java,
        SwipeUpCellCommand::class.java,
        SwipeDownCellCommand::class.java,
        SwipeLeftCellCommand::class.java,
        SwipeRightCellCommand::class.java,
        ZoomInCellCommand::class.java,
        ZoomOutCellCommand::class.java,
        SelectLabelCommand::class.java,
    )

    fun shouldLog(command: Command): Boolean {
        return isEnabled && command::class.java !in excludedCommands
    }
}