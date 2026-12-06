package com.zpi.slowomir.overlay.commands.macro

import com.zpi.slowomir.overlay.OverlayContext
import com.zpi.slowomir.overlay.commands.Command
import com.zpi.slowomir.overlay.commands.CommandResult
import com.zpi.slowomir.overlay.executors.MacroExecutor
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import javax.inject.Provider

/**
 * A command that finishes recording a new macro.
 *
 * @param macroExecutorProvider A provider for the macro executor.
 */
class HideMacroOverlayCommand @AssistedInject constructor(
    private val macroExecutorProvider: Provider<MacroExecutor?>,
) : Command {
    override fun execute(): CommandResult {
        val executor = macroExecutorProvider.get()
            ?: return CommandResult.Failure(CommandResult.Failure.ACCESSIBILITY_UNAVAILABLE)

        val success = executor.hideMacroOverlay()
        return if (success) CommandResult.Success() else CommandResult.Failure("Macro overlay hide failed")
    }

    override fun canExecute(context: OverlayContext): Boolean {
        return macroExecutorProvider.get()?.isOverlayShown() ?: false
    }

    @AssistedFactory
    interface Factory {
        fun create(): HideMacroOverlayCommand
    }
}