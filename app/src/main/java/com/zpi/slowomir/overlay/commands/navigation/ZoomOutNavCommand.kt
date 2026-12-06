package com.zpi.slowomir.overlay.commands.navigation


import com.zpi.slowomir.overlay.OverlayContext
import com.zpi.slowomir.overlay.commands.Command
import com.zpi.slowomir.overlay.commands.CommandResult
import com.zpi.slowomir.overlay.executors.GridExecutor
import com.zpi.slowomir.overlay.executors.NavigationExecutor
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import javax.inject.Provider


class ZoomOutNavCommand @AssistedInject constructor(
    private val navigationExecutorProvider: Provider<NavigationExecutor?>,
    private val gridExecutorProvider: Provider<GridExecutor?>,
) : Command {
    override fun execute(): CommandResult {
        val navExecutor = navigationExecutorProvider.get()
            ?: return CommandResult.Failure(CommandResult.Failure.ACCESSIBILITY_UNAVAILABLE)
        val gridExecutor: GridExecutor? = gridExecutorProvider.get()

        val success = if (gridExecutor != null && gridExecutor.canExecuteActionOnCell())
            gridExecutor.pinchInCell()
        else
            navExecutor.zoomOut()

        return if (success) CommandResult.Success() else CommandResult.Failure("Navigation swipe down failed")
    }

    override fun canExecute(context: OverlayContext): Boolean {
        return true
    }

    @AssistedFactory
    interface Factory {
        fun create(
        ): ZoomOutNavCommand
    }
}
