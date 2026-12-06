package com.zpi.slowomir.overlay.commands.macro

import com.zpi.slowomir.overlay.OverlayContext
import com.zpi.slowomir.overlay.commands.Command
import com.zpi.slowomir.overlay.commands.CommandResult
import com.zpi.slowomir.overlay.executors.MacroExecutor
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import javax.inject.Provider


class DiscardRecordingMacroCommand @AssistedInject constructor(
    private val macroExecutorProvider: Provider<MacroExecutor?>,
) : Command {
    override fun execute(): CommandResult {
        val executor = macroExecutorProvider.get()
            ?: return CommandResult.Failure(CommandResult.Failure.ACCESSIBILITY_UNAVAILABLE)

        val success = executor.discardRecording()
        return if (success) CommandResult.Success() else CommandResult.Failure("Macro discard recording failed")
    }

    override fun canExecute(context: OverlayContext): Boolean {
        val executor = macroExecutorProvider.get() ?: return false
        return executor.isRecording() || executor.isAwaitingRecordingConfirmation()
    }

    @AssistedFactory
    interface Factory {
        fun create(): DiscardRecordingMacroCommand
    }
}