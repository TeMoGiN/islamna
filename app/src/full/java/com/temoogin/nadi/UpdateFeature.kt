package com.temoogin.nadi

import androidx.appcompat.app.AppCompatActivity

/**
 * The update check, present in the full app.
 *
 * Every screen reaches the update code through here, so a build that must not
 * follow releases carries no update code at all: the memorial edition compiles
 * its own version of this object, and none of the update classes exist there.
 */
object UpdateFeature {

    const val available = true

    /** The download's live state, read by the screen that shows its percentage. */
    val progressPercent: Int get() = UpdateService.progressPercent
    val handedOff: Boolean get() = UpdateService.handedOff
    val running: Boolean get() = UpdateService.running

    fun run(activity: AppCompatActivity) = UpdateCheck.run(activity)

    fun quiet(activity: AppCompatActivity, found: (String) -> Unit) = UpdateCheck.quiet(activity, found)

    fun resume(activity: AppCompatActivity) = UpdateCheck.resume(activity)

    fun resumeFound(activity: AppCompatActivity) = UpdateCheck.resumeFound(activity)

    fun offerInstall(activity: AppCompatActivity) = UpdateCheck.offerInstall(activity)
}
