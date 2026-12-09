package com.zpi.slowomir.overlay.commands.touch

import com.zpi.slowomir.overlay.OverlayContext
import com.zpi.slowomir.overlay.commands.Command
import com.zpi.slowomir.overlay.commands.CommandResult
import com.zpi.slowomir.utils.SwipeDirection
import com.zpi.slowomir.overlay.executors.TouchExecutor
import com.zpi.slowomir.overlay.log.ActionDescriptor
import com.zpi.slowomir.overlay.log.ActionLoggable
import com.zpi.slowomir.overlay.log.ActionType
import com.zpi.slowomir.overlay.log.UiNodeTarget
import com.zpi.slowomir.overlay.log.UiNodeDescriber
import com.zpi.slowomir.overlay.executors.TouchExecutor.Companion.DEFAULT_SWIPE_FORCE
import com.zpi.slowomir.utils.ScreenPoint
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import javax.inject.Provider

class SwipeRightCommand @AssistedInject constructor(
    private val touchExecutorProvider: Provider<TouchExecutor?>,
    private val uiNodeDescriber: UiNodeDescriber,
    @Assisted("x") private val x: Float,
    @Assisted("y") private val y: Float,
    @Assisted("force") private val force: Int = DEFAULT_SWIPE_FORCE,
    @Assisted("target") savedTarget: UiNodeTarget? = null,
) : Command, ActionLoggable {
    override val arguments: Map<String, Any?>
        get() = mapOf("x" to x, "y" to y, "force" to force) + (target?.toArguments() ?: emptyMap())

    private var target: UiNodeTarget? = savedTarget

    override fun execute(): CommandResult {
        val executor = touchExecutorProvider.get()
            ?: return CommandResult.Failure(CommandResult.Failure.ACCESSIBILITY_UNAVAILABLE)

        val aim = uiNodeDescriber.aim(target, x, y)
        target = aim.target

        val success = executor.swipe(ScreenPoint(aim.x, aim.y), SwipeDirection.RIGHT, force)
        if (!success) return CommandResult.Failure("Swipe failed")

        return CommandResult.Success()
    }

    override fun consumeLoggedAction(): ActionDescriptor? {
        return target?.toDescriptor(ActionType.COMMAND)
    }

    override fun canExecute(context: OverlayContext): Boolean {
        return true
    }

    @AssistedFactory
    interface Factory {
        fun create(
            @Assisted("x") x: Float,
            @Assisted("y") y: Float,
            @Assisted("force") force: Int = DEFAULT_SWIPE_FORCE,
            @Assisted("target") target: UiNodeTarget? = null,
        ): SwipeRightCommand
    }
}
