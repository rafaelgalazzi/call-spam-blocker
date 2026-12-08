package com.callspamblocker.app.ui

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.widget.Button
import android.widget.ListView
import android.widget.TextView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.callspamblocker.app.R
import com.callspamblocker.app.screening.ContactScreeningService
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityTest {
    @Test fun launchesSimpleInterfaceWithoutRuntimePermissionPrompts() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val activity = instrumentation.startActivitySync(
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        try {
            instrumentation.waitForIdleSync()
            instrumentation.runOnMainSync {
                assertNotNull(activity.findViewById<TextView>(R.id.filter_status))
                assertNotNull(activity.findViewById<Button>(R.id.filter_toggle))
                assertNotNull(activity.findViewById<ListView>(R.id.history_list))
            }
        } finally {
            instrumentation.runOnMainSync { activity.finish() }
        }
    }

    @Suppress("DEPRECATION")
    @Test fun manifestProtectsServiceAndDoesNotRequestContactsOrInternet() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val info = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        val permissions = info.requestedPermissions?.toSet().orEmpty()
        assertFalse(Manifest.permission.READ_CONTACTS in permissions)
        assertFalse(Manifest.permission.READ_CALL_LOG in permissions)
        assertFalse(Manifest.permission.INTERNET in permissions)
        val service = context.packageManager.getServiceInfo(
            ComponentName(context, ContactScreeningService::class.java), 0
        )
        assertTrue(service.exported)
        assertEquals(Manifest.permission.BIND_SCREENING_SERVICE, service.permission)
    }
}
