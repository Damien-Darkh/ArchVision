
package com.damien.archvision

import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.ext.junit.rules.ActivityScenarioRule

import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SensorShutdownTest {

    @get:Rule
    val activityScenarioRule =
        ActivityScenarioRule(MainActivity::class.java)

    @Test
    fun testSensorShutdownBehavior() {

        // Start capture session
        onView(withId(R.id.startSessionButton))
            .perform(click())

        // Verify session started
        onView(withId(R.id.trackingStatus))
            .check(matches(withText("ARCHVISION SESSION ACTIVE")))

        // Verify sensor data is displayed
        onView(withId(R.id.orientationText))
            .check(matches(withText(
                org.hamcrest.Matchers.containsString("P:")
            )))

        // Stop capture session
        onView(withId(R.id.startSessionButton))
            .perform(click())

        // Verify orientation is reset
        onView(withId(R.id.orientationText))
            .check(matches(withText(
                "P: 0.0° Y: 0.0° R: 0.0°"
            )))

        // Verify tracking status
        onView(withId(R.id.trackingStatus))
            .check(matches(withText("CAPTURE STOPPED")))
    }
}
