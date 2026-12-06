package com.zpi.slowomir.ui.screens.tutorial

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TutorialModelTest {

    @Test
    fun `tutorial pages cover all step types in expected order with sequences or command sets`() {
        val expectedOrder = listOf(
            TutorialStepType.WAKE_WORD,
            TutorialStepType.GESTURES,
            TutorialStepType.NAVIGATION,
            TutorialStepType.LABELS,
            TutorialStepType.GRID,
            TutorialStepType.MEDIA,
            TutorialStepType.PHONE,
            TutorialStepType.TEXT_EDIT,
            TutorialStepType.MACROS,
            TutorialStepType.PREDICTION,
        )

        val sequentialSteps = setOf(
            TutorialStepType.LABELS,
            TutorialStepType.GRID,
            TutorialStepType.TEXT_EDIT,
            TutorialStepType.MACROS,
        )

        assertEquals(expectedOrder, tutorialPages.map { it.id })
        assertEquals(10, tutorialPages.size)
        tutorialPages.forEach { page ->
            val hasCommands = page.sequenceStepsRes.isNotEmpty() || page.commandChipsRes.isNotEmpty()
            assertTrue("Expected commands or sequence on page ${page.id}", hasCommands)
            if (page.id in sequentialSteps) {
                assertTrue("Expected ordered sequence on page ${page.id}", page.sequenceStepsRes.isNotEmpty())
            }
        }
    }
}
