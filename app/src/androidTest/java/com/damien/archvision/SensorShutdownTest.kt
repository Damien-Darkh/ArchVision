package com.damien.archvision

import android.Manifest
import android.widget.Button
import android.widget.TextView
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SensorShutdownTest {

    @get:Rule
    val permissionRule: GrantPermissionRule =
        GrantPermissionRule.grant(Manifest.permission.CAMERA)

    @get:Rule
    val activityScenarioRule =
        ActivityScenarioRule(MainActivity::class.java)

    @Test
    fun measurementsAreRetainedAfterStop() {
        val scenario = activityScenarioRule.scenario
        var beforeStop = ""
        var afterStop = ""
        var status = ""

        scenario.onActivity {
            it.findViewById<Button>(R.id.startSessionButton).performClick()
        }

        // Give the sensors time to deliver readings
        Thread.sleep(1500)

        // Read and stop in one main-thread block so no update slips between
        scenario.onActivity {
            beforeStop = it.findViewById<TextView>(R.id.orientationText).text.toString()
            it.findViewById<Button>(R.id.startSessionButton).performClick()
        }

        Thread.sleep(500)

        scenario.onActivity {
            afterStop = it.findViewById<TextView>(R.id.orientationText).text.toString()
            status = it.findViewById<TextView>(R.id.trackingStatus).text.toString()
        }

        // The placeholder has no degree sign, so this proves data arrived
        assertTrue("No sensor data received", beforeStop.contains("°"))
        assertEquals(beforeStop, afterStop)
        assertEquals("CAPTURE STOPPED", status)
    }
}