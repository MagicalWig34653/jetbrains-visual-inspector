package io.github.magicalwig34653.visualinspector.preview

import org.junit.Assert.assertEquals
import org.junit.Test

class TrustPromptTest {
    @Test fun theSafeChoiceIsTheDefault() {
        assertEquals("Cancel", TrustPrompt.OPTIONS[TrustPrompt.DEFAULT])
        assertEquals("Trust", TrustPrompt.OPTIONS[TrustPrompt.TRUST])
    }
}
