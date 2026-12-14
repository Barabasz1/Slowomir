package com.zpi.slowomir.overlay.commands.macro

import com.zpi.slowomir.overlay.OverlayContext
import com.zpi.slowomir.overlay.commands.Command
import com.zpi.slowomir.overlay.commands.CommandResult
import com.zpi.slowomir.overlay.executors.MacroExecutor
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import javax.inject.Provider

/**
 * A command that records a new macro.
 *
 * @param macroExecutorProvider A provider for the macro executor.
 * @param general Do not tie the macro to the current app and screen; by default they become its starting point.
 */
class RecordMacroCommand @AssistedInject constructor(
    private val macroExecutorProvider: Provider<MacroExecutor?>,
    @Assisted("general") private val general: Boolean = false,
) : Command {
    override val arguments: Map<String, Any?>
        get() = mapOf("general" to general)

    override fun execute(): CommandResult {
        val executor = macroExecutorProvider.get()
            ?: return CommandResult.Failure(CommandResult.Failure.ACCESSIBILITY_UNAVAILABLE)

        val success = executor.record(general)
        return if (success) CommandResult.Success() else CommandResult.Failure("Macro record failed")
    }

    override fun canExecute(context: OverlayContext): Boolean {
        return true
    }

    @AssistedFactory
    interface Factory {
        fun create(@Assisted("general") general: Boolean = false): RecordMacroCommand
    }
}