package com.zpi.slowomir.overlay.commands.textEdit

import com.zpi.slowomir.overlay.OverlayContext
import com.zpi.slowomir.overlay.commands.Command
import com.zpi.slowomir.overlay.commands.CommandResult
import com.zpi.slowomir.overlay.executors.TextEditExecutor
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import javax.inject.Provider

/**
 * A command that deletes the character preceding the text editing cursor.
 *
 * @param textEditExecutorProvider A provider for the [TextEditExecutor].
 */
class DeleteCharCommand @AssistedInject constructor(
    private val textEditExecutorProvider: Provider<TextEditExecutor?>,
) : Command {
    override val requiresBackgroundExecution: Boolean = true

    override fun execute(): CommandResult {
        val executor = textEditExecutorProvider.get()
            ?: return CommandResult.Failure(CommandResult.Failure.ACCESSIBILITY_UNAVAILABLE)

        val success = executor.deleteChar()
        return if (success) CommandResult.Success() else CommandResult.Failure("Text character delete failed")
    }

    override fun canExecute(context: OverlayContext): Boolean {
        return textEditExecutorProvider.get()?.hasTextTarget() ?: false
    }

    @AssistedFactory
    interface Factory {
        fun create(): DeleteCharCommand
    }
}