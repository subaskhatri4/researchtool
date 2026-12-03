package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.DeviceTelemetryRepository
import com.example.model.AppPreferences
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("SysPulse", appName)
    }

    @Test
    fun `collect device telemetry builds valid readiness report`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = DeviceTelemetryRepository(context)
        val os = repo.collectOsEnvironment()
        val storage = repo.collectStorageAndMemory(minFreeStorageGb = 2)
        val power = repo.collectPowerAndThermal()
        val network = repo.collectNetworkAndSecurity()
        val hardware = repo.collectDisplayAndHardware()
        val core = repo.collectCoreComponents()

        val report = repo.buildEnvironmentReport(
            osInfo = os,
            storageMemory = storage,
            powerThermal = power,
            networkSecurity = network,
            hardwareInfo = hardware,
            coreComponents = core,
            preferences = AppPreferences()
        )

        assertTrue(report.overallScore in 15..100)
        assertEquals(7, report.readinessChecklist.size)
        assertTrue(report.coreComponents.isNotEmpty())
    }
}
