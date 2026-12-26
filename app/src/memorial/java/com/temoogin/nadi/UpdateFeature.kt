package com.temoogin.nadi

import androidx.appcompat.app.AppCompatActivity

/**
 * The memorial edition never follows releases.
 *
 * This file is the whole of it: no update check, no feed address, no download,
 * no installer hand-off and no release link is compiled into this build, so
 * nothing here can phone home for a version or prompt for an update.
 */
object UpdateFeature {

    const val available = false

    /** Nothing is ever downloading here, so the screen never shows a percentage. */
    val progressPercent: Int get() = -1
    val handedOff: Boolean get() = false
    val running: Boolean get() = false

    fun run(activity: AppCompatActivity) {}

    fun quiet(activity: AppCompatActivity, found: (String) -> Unit) {}

    fun resume(activity: AppCompatActivity) {}

    fun resumeFound(activity: AppCompatActivity) {}

    fun offerInstall(activity: AppCompatActivity) {}
}
