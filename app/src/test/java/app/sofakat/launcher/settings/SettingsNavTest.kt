package app.sofakat.launcher.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsNavTest {
    @Test fun backFromAPageGoesToTheMainPage() {
        val nav = SettingsNav().apply { open(SettingsPage.STYLE) }
        assertTrue(nav.back())
        assertEquals(SettingsPage.MAIN, nav.page)
    }

    @Test fun backFromPickingGoesToStyle() {
        val nav = SettingsNav().apply { open(SettingsPage.PICK_WALLPAPER) }
        nav.back()
        assertEquals(SettingsPage.STYLE, nav.page)
    }

    @Test fun backFromTheMainPageCloses() {
        val nav = SettingsNav().apply { open() }
        assertTrue(nav.back())
        assertNull(nav.page)
    }

    @Test fun backWhenClosedIsLeftToTheHost() = assertFalse(SettingsNav().back())
}
