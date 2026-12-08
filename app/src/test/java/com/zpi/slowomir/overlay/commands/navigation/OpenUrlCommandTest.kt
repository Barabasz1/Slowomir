package com.zpi.slowomir.overlay.commands.navigation

import android.accessibilityservice.AccessibilityService
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import com.zpi.slowomir.overlay.commands.CommandResult
import com.zpi.slowomir.overlay.executors.NavigationExecutor
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.Mockito.mockConstruction
import org.mockito.Mockito.mockStatic
import org.mockito.kotlin.any
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.inOrder
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class OpenUrlCommandTest {
    private val service = mock<AccessibilityService>()
    private val executor = NavigationExecutor(service, mock())
    private val url = "https://example.org/help"
    private val command = OpenUrlCommand({ executor }, url)

    @Test
    fun `opens the requested URI with Android view action in a new task`() {
        val (result, intent) = executeWithCapturedIntent()
        assertEquals(CommandResult.Success(), result)
        assertEquals(mapOf("url" to url), command.arguments)
        val ordered = inOrder(intent, service)
        ordered.verify(intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ordered.verify(service).startActivity(intent)
    }

    @Test
    fun `reports failure when Android cannot open the URI`() {
        doThrow(ActivityNotFoundException("No handler")).whenever(service).startActivity(any())
        val (result, _) = executeWithCapturedIntent()
        assertEquals(CommandResult.Failure("Failed to open URL"), result)
    }

    @Test
    fun `reports that accessibility is unavailable when there is no executor`() {
        assertEquals(
            CommandResult.Failure(CommandResult.Failure.ACCESSIBILITY_UNAVAILABLE),
            OpenUrlCommand({ null }, url).execute(),
        )
    }

    private fun executeWithCapturedIntent(): Pair<CommandResult, Intent> {
        val uri = mock<Uri>()
        var payload: List<*>? = null
        mockStatic(Uri::class.java).use { androidUri ->
            androidUri.`when`<Uri> { Uri.parse(url) }.thenReturn(uri)
            mockConstruction(Intent::class.java) { intent, constructor ->
                payload = constructor.arguments().toList()
                whenever(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)).thenReturn(intent)
            }.use { intents ->
                val result = command.execute()
                assertEquals(listOf(Intent.ACTION_VIEW, uri), payload)
                return result to intents.constructed().single()
            }
        }
    }
}
