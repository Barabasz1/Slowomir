package com.zpi.slowomir.voice.intent

import com.zpi.slowomir.overlay.commands.CommandIdentifier
import com.zpi.slowomir.overlay.commands.CommandIdentifier.MEDIA_SKIP_BACKWARD
import com.zpi.slowomir.overlay.commands.CommandIdentifier.MEDIA_SKIP_FORWARD
import com.zpi.slowomir.overlay.commands.CommandIdentifier.TEXT_CURSOR_BACKWARD
import com.zpi.slowomir.overlay.commands.CommandIdentifier.TEXT_CURSOR_FORWARD
import com.zpi.slowomir.overlay.commands.CommandIdentifier.VOLUME_UP
import com.zpi.slowomir.voice.intent.CommandIntentParser.Context
import java.io.File
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class CommandIntentLabelsTest {

    @Test
    fun `intent and BIO tag indices match the model asset in order`() {
        val relativePath = "src/main/assets/sdadas-polish-distilroberta-cmd/labels.json"
        val asset = listOf(File(relativePath), File("app/$relativePath")).firstOrNull { it.isFile }
            ?: error("Missing model labels at $relativePath")
        val json = asset.readText()
        val aliases = mapOf("HIDE_KEYBOARD" to "KEYBOARD_HIDE", "SHOW_KEYBOARD" to "KEYBOARD_SHOW")

        fun labels(key: String): List<String> {
            // These arrays in the model manifest contain only unescaped ASCII labels.
            val array = requireNotNull(Regex(""""$key"\s*:\s*\[([^]]*)]""").find(json)).groupValues[1]
            return Regex(""""([^"]+)"""").findAll(array).map { it.groupValues[1] }.toList()
        }

        assertEquals(labels("intents").map { aliases[it] ?: it }, CommandIntentLabels.INTENTS.map { it.name })
        assertEquals(labels("tags"), CommandIntentLabels.TAGS)
    }

    @Test
    fun `edit and media contexts pool the forward and backward probabilities independently`() {
        val source = scores(
            MEDIA_SKIP_FORWARD to 0.50f, TEXT_CURSOR_FORWARD to 0.20f,
            MEDIA_SKIP_BACKWARD to 0.10f, TEXT_CURSOR_BACKWARD to 0.05f,
            VOLUME_UP to 0.15f,
        )
        val original = source.copyOf()

        assertArrayEquals(
            scores(TEXT_CURSOR_FORWARD to 0.70f, TEXT_CURSOR_BACKWARD to 0.15f, VOLUME_UP to 0.15f),
            CommandIntentLabels.applyContext(source, Context.TEXT_EDIT), 0.0001f,
        )
        assertArrayEquals(
            scores(MEDIA_SKIP_FORWARD to 0.70f, MEDIA_SKIP_BACKWARD to 0.15f, VOLUME_UP to 0.15f),
            CommandIntentLabels.applyContext(source, Context.MEDIA), 0.0001f,
        )
        assertArrayEquals(original, CommandIntentLabels.applyContext(source, Context.DEFAULT), 0f)
        assertArrayEquals(original, source, 0f)
    }

    private fun scores(vararg probabilities: Pair<CommandIdentifier, Float>): FloatArray =
        FloatArray(CommandIntentLabels.INTENTS.size).also { scores ->
            probabilities.forEach { (id, score) -> scores[CommandIntentLabels.INTENTS.indexOf(id)] = score }
        }
}
