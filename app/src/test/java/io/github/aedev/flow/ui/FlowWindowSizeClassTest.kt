package io.github.aedev.flow.ui

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class FlowWindowSizeClassTest {
    @Test
    fun `width breakpoints match compact medium and expanded classes`() {
        assertEquals(FlowWindowWidthSizeClass.Compact, flowWindowWidthSizeClass(599.dp))
        assertEquals(FlowWindowWidthSizeClass.Medium, flowWindowWidthSizeClass(600.dp))
        assertEquals(FlowWindowWidthSizeClass.Medium, flowWindowWidthSizeClass(839.dp))
        assertEquals(FlowWindowWidthSizeClass.Expanded, flowWindowWidthSizeClass(840.dp))
    }

    @Test
    fun `only compact non-foldable windows auto fullscreen on rotation`() {
        assertEquals(true, shouldAutoFullscreenOnRotation(411, isAdaptiveLargeScreen = false))
        assertEquals(false, shouldAutoFullscreenOnRotation(800, isAdaptiveLargeScreen = true))
        assertEquals(false, shouldAutoFullscreenOnRotation(411, isAdaptiveLargeScreen = true))
    }
}
