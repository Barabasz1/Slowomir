package com.zpi.slowomir.overlay.commands.phoneCalls

import com.zpi.slowomir.overlay.OverlayContext
import com.zpi.slowomir.overlay.commands.Command
import com.zpi.slowomir.overlay.commands.CommandResult
import com.zpi.slowomir.overlay.executors.PhoneCallExecutor
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import javax.inject.Provider

/**
 * A command that declines an incoming phone call.
 *
 * @param phoneCallExecutorProvider A provider for the [PhoneCallExecutor].
 */
class DeclineCommand @AssistedInject constructor(
    private val phoneCallExecutorProvider: Provider<PhoneCallExecutor?>,
) : Command {
    override fun execute(): CommandResult {
        val executor = phoneCallExecutorProvider.get()
            ?: return CommandResult.Failure(CommandResult.Failure.ACCESSIBILITY_UNAVAILABLE)

        val success = executor.decline()
        return if (success) CommandResult.Success() else CommandResult.Failure("Phone call decline failed")
    }

    override fun canExecute(context: OverlayContext): Boolean {
        return phoneCallExecutorProvider.get()?.isCallInProgress() ?: false
    }

    @AssistedFactory
    interface Factory {
        fun create(): DeclineCommand
    }
}