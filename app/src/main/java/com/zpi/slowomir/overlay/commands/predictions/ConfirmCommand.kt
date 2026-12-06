package com.zpi.slowomir.overlay.commands.predictions

import com.zpi.slowomir.overlay.OverlayContext
import com.zpi.slowomir.overlay.commands.Command
import com.zpi.slowomir.overlay.commands.CommandResult
import com.zpi.slowomir.overlay.executors.PredictionExecutor
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import javax.inject.Provider

/**
 * A command that confirms a predicted or suggested system action.
 *
 * @param predictionExecutorProvider A provider for the [PredictionExecutor].
 */
class ConfirmCommand @AssistedInject constructor(
    private val predictionExecutorProvider: Provider<PredictionExecutor?>,
) : Command {
    override val requiresBackgroundExecution: Boolean = true

    override fun execute(): CommandResult {
        val executor = predictionExecutorProvider.get()
            ?: return CommandResult.Failure(CommandResult.Failure.ACCESSIBILITY_UNAVAILABLE)

        val success = executor.confirm()
        return if (success) CommandResult.Success() else CommandResult.Failure("Predicted action confirmation failed")
    }

    override fun canExecute(context: OverlayContext): Boolean {
        return predictionExecutorProvider.get()?.hasActiveSuggestion() == true
    }

    @AssistedFactory
    interface Factory {
        fun create(): ConfirmCommand
    }
}