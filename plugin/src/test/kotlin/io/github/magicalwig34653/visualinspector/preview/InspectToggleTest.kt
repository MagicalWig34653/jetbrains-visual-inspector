package io.github.magicalwig34653.visualinspector.preview

import io.github.magicalwig34653.visualinspector.server.InspectorBundle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    @Test fun aPageLoadedAfterSwitchingOffStartsWithInspectOff() {
        val toggle = inspectToggleButton()
        toggle.isSelected = false // Alt+click in the page; the button does the same through its own model
        val script = InspectorBundle.bootstrap("", inspect = toggle.isSelected)
        assertTrue(script, script.contains("h.setInspectMode(false);"))
        assertFalse(script, script.contains("h.setInspectMode(true);"))
        assertEquals("Inspect: off", toggle.text)
    }
}
