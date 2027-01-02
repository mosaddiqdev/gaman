package com.mosaddiqdev.gaman.ui

import com.mosaddiqdev.gaman.ui.app.Screen
import com.mosaddiqdev.gaman.ui.app.shownScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NavigationTest {

    @Test fun theKeyHolderScreenOpensWithAndWithoutASession() {
        assertEquals(Screen.Friends, shownScreen(Screen.Friends, running = false))
        assertEquals(Screen.Friends, shownScreen(Screen.Friends, running = true))
    }

    @Test fun sessionScreensNeedASession() {
        assertEquals(Screen.Home, shownScreen(Screen.Ask, running = false))
        assertEquals(Screen.Ask, shownScreen(Screen.Ask, running = true))
        assertNull(shownScreen(Screen.Home, running = true))
    }
}
