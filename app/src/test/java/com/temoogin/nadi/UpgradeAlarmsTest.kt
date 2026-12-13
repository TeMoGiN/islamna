package com.temoogin.nadi

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Installing a new version stops the app and the system drops every alarm it had
 * booked. The settings are still on disk, but nothing fires until they are booked
 * again, so the app has to do it itself when it hears that it was replaced.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UpgradeAlarmsTest {

    private fun ctx(): Context = RuntimeEnvironment.getApplication()

    private fun booked(): Set<Int> {
        val am = ctx().getSystemService(AlarmManager::class.java)
        return shadowOf(am).scheduledAlarms.map { shadowOf(it.operation).requestCode }.toSet()
    }

    @After
    fun tearDown() {
        ScreenPolicy.allowedOverride = null
    }

    @Test
    fun anUpdateBooksTheAlarmsAgainWithoutOpeningTheApp() {
        assertTrue("nothing should be booked before the broadcast: ${booked()}", booked().isEmpty())
        BootReceiver().onReceive(ctx(), Intent(Intent.ACTION_MY_PACKAGE_REPLACED))
        val after = booked()
        assertTrue("no prayer alarm was booked after the update: $after", after.isNotEmpty())
        val adhkar = after.filter { it in 6100..6103 }
        assertEquals("the four adhkar reminders were not booked: $after", 4, adhkar.size)
    }

    @Test
    fun aRebootStillBooksThemToo() {
        BootReceiver().onReceive(ctx(), Intent(Intent.ACTION_BOOT_COMPLETED))
        assertTrue(booked().isNotEmpty())
    }

    @Test
    fun anUnrelatedBroadcastTouchesNothing() {
        BootReceiver().onReceive(ctx(), Intent(Intent.ACTION_TIME_CHANGED))
        assertTrue(booked().isEmpty())
    }

    /**
     * The full-screen grant is carried over only when he had already given it: the
     * installer writes what he chose, and never grants a permission he did not.
     */
    @Test
    fun theFullScreenGrantIsCarriedOnlyWhenItWasAlreadyGiven() {
        assertEquals(
            PackageInstaller.SessionParams.PERMISSION_STATE_GRANTED,
            UpdateCheck.permissionStateFor(true)
        )
        assertEquals(
            PackageInstaller.SessionParams.PERMISSION_STATE_DEFAULT,
            UpdateCheck.permissionStateFor(false)
        )
    }
}
