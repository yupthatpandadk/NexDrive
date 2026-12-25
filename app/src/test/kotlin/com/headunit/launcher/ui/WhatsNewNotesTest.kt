package com.headunit.launcher.ui

import org.junit.Assert.*
import org.junit.Test

class WhatsNewNotesTest {
    @Test fun removedIsFourthCategory() {
        val notes = parseNotes("### New\n- A feature\n### Improved\n- Better routes\n### Fixed\n- Crash\n### Removed\n- Old setting")
        assertEquals(listOf(0, 1, 2, 3), notes.map { it.kind })
        assertEquals("Old setting", notes.last().title)
    }

    @Test fun danishAndImplicitRemoved() {
        assertEquals(3, parseNotes("### Fjernet\n- En gammel indstilling").single().kind)
        assertEquals(3, parseNotes("- Removed old installer guidance").single().kind)
        assertEquals(2, parseNotes("- Fixed a bug").single().kind)
    }
}
