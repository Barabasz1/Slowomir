package com.zpi.slowomir.overlay.commands.textEdit

import com.zpi.slowomir.overlay.OverlayContext
import com.zpi.slowomir.overlay.commands.Command
import com.zpi.slowomir.overlay.commands.CommandResult
import com.zpi.slowomir.overlay.executors.TextEditExecutor
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import javax.inject.Provider

/**
 * A command that shows the soft keyboard.
 *
 * @param textEditExecutorProvider A provider for the [TextEditExecutor].
 */
class KeyboardShowCommand @AssistedInject constructor(
    private val textEditExecutorProvider: Provider<TextEditExecutor?>,
) : Command {
    override fun execute(): CommandResult {
        val executor = textEditExecutorProvider.get()
            ?: return CommandResult.Failure(CommandResult.Failure.ACCESSIBILITY_UNAVAILABLE)

        val success = executor.keyboardShow()
        return if (success) CommandResult.Success() else CommandResult.Failure("Show keyboard failed")
    }

    override fun canExecute(context: OverlayContext): Boolean {
        return textEditExecutorProvider.get()?.hasTextTarget() ?: false
    }

    @AssistedFactory
    interface Factory {
        fun create(): KeyboardShowCommand
    }
}