package com.zpi.slowomir.overlay.commands.grid

import com.zpi.slowomir.overlay.OverlayContext
import com.zpi.slowomir.overlay.commands.Command
import com.zpi.slowomir.overlay.commands.CommandResult
import com.zpi.slowomir.overlay.executors.GridExecutor
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import javax.inject.Provider


class DivideCellCommand @AssistedInject constructor(
    private val gridExecutorProvider: Provider<GridExecutor?>,
    @Assisted("divisionPower") private val divisionPower: Int = 2
    ) : Command {
    override val arguments: Map<String, Any?>
        get() = mapOf("divisionPower" to divisionPower)


    override fun execute(): CommandResult {
        val gridExecutor = gridExecutorProvider.get()
            ?: return CommandResult.Failure("Grid executor is null")

        val success = gridExecutor.divide(divisionPower)
        return if (success) {
            CommandResult.Success()
        } else {
            CommandResult.Failure("Can not divide further")
        }
    }

    override fun canExecute(context: OverlayContext): Boolean {
        return gridExecutorProvider.get()?.canExecuteActionOnCell() ?: false
    }

    @AssistedFactory
    interface Factory {
        fun create(
            @Assisted("divisionPower") divisionPower: Int = 2
        ): DivideCellCommand
    }
}