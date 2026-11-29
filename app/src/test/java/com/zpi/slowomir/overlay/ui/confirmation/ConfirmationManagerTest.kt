package com.zpi.slowomir.overlay.ui.confirmation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfirmationManagerTest {

    private val manager = ConfirmationManager()
    private val responses = mutableListOf<String>()

    private fun request(title: String) = ConfirmationRequest(
        title = title,
        onYes = { responses += "yes:$title" },
        onNo = { responses += "no:$title" },
        content = {},
    )

    @Test
    fun `recognized answer consumes request and invokes one callback exactly once`() {
        manager.ask(request("save"))
        assertTrue(manager.isActive)
        assertEquals(ConfirmationSpeechResult.Yes, manager.handleSpeech("  zgoda "))
        assertFalse(manager.isActive)
        assertFalse(manager.answer(true))
        assertEquals(listOf("yes:save"), responses)
    }

    @Test
    fun `unrelated speech keeps request pending and explicit cancellation invokes the negative callback`() {
        val pending = request("save")
        manager.ask(pending)

        assertEquals(ConfirmationSpeechResult.Ignored, manager.handleSpeech("tak proszę"))
        assertSame(pending, manager.request.value)
        assertTrue(responses.isEmpty())
        assertEquals(ConfirmationSpeechResult.No, manager.handleSpeech("anuluj"))
        assertFalse(manager.isActive)
        assertEquals(listOf("no:save"), responses)
    }

    @Test
    fun `dismissing an old request does not remove the replacement`() {
        val first = request("first")
        val newer = request("newer")
        manager.ask(first)
        manager.ask(newer)

        manager.dismiss(first)
        assertSame(newer, manager.request.value)
        manager.dismiss(newer)
        assertFalse(manager.answer(true))
        assertTrue(responses.isEmpty())
    }

    @Test
    fun `callback can publish the next request without that request being cleared`() {
        val next = request("follow-up")
        manager.ask(ConfirmationRequest("first", onYes = { manager.ask(next) }, onNo = {}, content = {}))

        assertTrue(manager.answer(true))
        assertSame(next, manager.request.value)
        assertTrue(manager.answer(false))
        assertEquals(listOf("no:follow-up"), responses)
    }
}
