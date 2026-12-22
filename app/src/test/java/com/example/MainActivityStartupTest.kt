package com.example

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Launch-level smoke test. Unlike the existing unit tests, this creates the
 * real launcher Activity and runs Application.onCreate() under Robolectric.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = PersianCalendarApp::class)
class MainActivityStartupTest {

    @Test
    fun launcherActivityStartsWithoutCrashing() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        try {
            assertNotNull(controller.get())
            assertFalse(controller.get().isFinishing)
        } finally {
            controller.pause().stop().destroy()
        }
    }
}
