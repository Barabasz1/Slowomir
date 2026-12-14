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

class SwipeCommand @AssistedInject constructor(
    private val touchExecutorProvider: Provider<TouchExecutor?>,
    private val uiNodeDescriber: UiNodeDescriber,
    @Assisted("startX") private val startX: Float,
    @Assisted("startY") private val startY: Float,
    @Assisted("destX") private val destX: Float,
    @Assisted("destY") private val destY: Float,
    @Assisted("target") savedTarget: UiNodeTarget? = null,
) : Command, ActionLoggable {
    override val arguments: Map<String, Any?>
        get() = mapOf("startX" to startX, "startY" to startY, "destX" to destX, "destY" to destY) + (target?.toArguments() ?: emptyMap())


    private var target: UiNodeTarget? = savedTarget

    override fun execute(): CommandResult {
        val executor = touchExecutorProvider.get()
            ?: return CommandResult.Failure(CommandResult.Failure.ACCESSIBILITY_UNAVAILABLE)

        val aim = uiNodeDescriber.aim(target, startX, startY)
        target = aim.target

        val success = executor.swipe(aim.x, aim.y, destX + (aim.x - startX), destY + (aim.y - startY))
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
            @Assisted("startX") startX: Float,
            @Assisted("startY") startY: Float,
            @Assisted("destX") destX: Float,
            @Assisted("destY") destY: Float,
            @Assisted("target") target: UiNodeTarget? = null,
        ): SwipeCommand
    }
}