package com.zpi.slowomir.overlay.commands.touch

import com.zpi.slowomir.overlay.OverlayContext
import com.zpi.slowomir.overlay.commands.Command
import com.zpi.slowomir.overlay.commands.CommandResult
import com.zpi.slowomir.overlay.executors.TouchExecutor
import com.zpi.slowomir.overlay.log.ActionDescriptor
import com.zpi.slowomir.overlay.log.ActionLoggable
import com.zpi.slowomir.overlay.log.ActionType
import com.zpi.slowomir.overlay.log.UiNodeTarget
import com.zpi.slowomir.overlay.log.UiNodeDescriber
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import javax.inject.Provider

/**
 * A command that simulates a tap gesture at the specified screen coordinates.
 * A successful tap is stored in the action log as `UI_CLICK`.
 *
 * @param touchExecutorProvider A provider for the touch executor.
 * @param uiNodeDescriber Describes the UI element located under the tapped point.
 * @param x The x-coordinate of the tap location.
 * @param y The y-coordinate of the tap location.
 */
class TapCommand @AssistedInject constructor(
    private val touchExecutorProvider: Provider<TouchExecutor?>,
    private val uiNodeDescriber: UiNodeDescriber,
    @Assisted("x") private val x: Float,
    @Assisted("y") private val y: Float,
    @Assisted("target") savedTarget: UiNodeTarget? = null,
) : Command, ActionLoggable {

    override val arguments: Map<String, Any?>
        get() = mapOf("x" to x, "y" to y) + (target?.toArguments() ?: emptyMap())

    private var target: UiNodeTarget? = savedTarget

    override fun execute(): CommandResult {
        val executor = touchExecutorProvider.get()
            ?: return CommandResult.Failure(CommandResult.Failure.ACCESSIBILITY_UNAVAILABLE)

        val aim = uiNodeDescriber.aim(target, x, y)
        target = aim.target

        val success = executor.shortTap(aim.x, aim.y)
        if (!success) return CommandResult.Failure("Tap failed")

        return CommandResult.Success()
    }

    override fun consumeLoggedAction(): ActionDescriptor? {
        return target?.toDescriptor(ActionType.UI_CLICK)
    }

    override fun canExecute(context: OverlayContext): Boolean {
        return true
    }

    @AssistedFactory
    interface Factory {
        fun create(
            @Assisted("x") x: Float,
            @Assisted("y") y: Float,
            @Assisted("target") target: UiNodeTarget? = null,
        ): TapCommand
    }
}
