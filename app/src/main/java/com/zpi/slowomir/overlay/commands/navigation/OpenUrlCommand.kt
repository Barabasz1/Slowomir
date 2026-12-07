package com.zpi.slowomir.overlay.commands.navigation

import com.zpi.slowomir.overlay.OverlayContext
import com.zpi.slowomir.overlay.commands.Command
import com.zpi.slowomir.overlay.commands.CommandResult
import com.zpi.slowomir.overlay.executors.NavigationExecutor
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import javax.inject.Provider

class OpenUrlCommand @AssistedInject constructor(
    private val navigationExecutorProvider: Provider<NavigationExecutor?>,
    @Assisted("url") private val url: String,
) : Command {
    override val arguments: Map<String, Any?>
        get() = mapOf("url" to url)

    override fun execute(): CommandResult {
        val executor = navigationExecutorProvider.get()
            ?: return CommandResult.Failure(CommandResult.Failure.ACCESSIBILITY_UNAVAILABLE)

        val success = executor.openUrl(url)
        return if (success) CommandResult.Success() else CommandResult.Failure("Failed to open URL")
    }

    override fun canExecute(context: OverlayContext): Boolean = true

    @AssistedFactory
    interface Factory {
        fun create(
            @Assisted("url") url: String,
        ): OpenUrlCommand
    }
}
