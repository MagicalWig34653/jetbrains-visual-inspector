package io.github.magicalwig34653.visualinspector.preview

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InspectToggleTest {
    @Test fun theButtonSaysWhetherInspectModeIsOnHoweverItWasSwitched() {
        val toggle = inspectToggleButton()
        assertTrue(toggle.toolTipText, toggle.toolTipText.contains("Alt+arrow keys"))
        assertEquals("Inspect: on", toggle.text)
        toggle.isSelected = false // the page's Alt+click path: no ActionListener fires
        assertEquals("Inspect: off", toggle.text)
        toggle.doClick()
        assertEquals("Inspect: on", toggle.text)
    }
}
