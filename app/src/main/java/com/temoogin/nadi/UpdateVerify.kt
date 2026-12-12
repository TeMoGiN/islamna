package com.temoogin.nadi

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import java.io.File

/**
 * Whether a downloaded file really is the next version of this app.
 *
 * GitHub answers a release download with a redirect, and a download that lands on
 * an HTML page, or stops half way, still arrives with the .apk name. Handing that
 * to the installer only produces a refusal, so every check happens here first and
 * every value it read is written to the log: the length, the first bytes, the
 * package name, the version code and the signing certificate.
 */
object UpdateVerify {

    private const val TAG = "IslamnaUpdate"

    /** No real build of this app is smaller than this; an error page always is. */
    private const val MIN_BYTES = 1L * 1024L * 1024L

    data class Result(val ok: Boolean, val detail: String)

    fun check(context: Context, file: File, expectedVersion: String? = null): Result {
        val pm = context.packageManager
        if (!file.exists()) return fail("the file is not there: ${file.absolutePath}")
        val length = file.length()
        if (length < MIN_BYTES) return fail("only $length bytes at ${file.absolutePath}")

        val head = ByteArray(4)
        runCatching { file.inputStream().use { it.read(head) } }
        val zip = head.size == 4 && head[0] == 0x50.toByte() && head[1] == 0x4B.toByte()
        if (!zip) {
            return fail("not a zip: first bytes " + head.joinToString(",") { (it.toInt() and 0xFF).toString() })
        }

        val flags = PackageManager.GET_ACTIVITIES or signingFlag()
        val archive = pm.getPackageArchiveInfo(file.absolutePath, flags)
            ?: return fail("$length bytes, but it does not parse as an app")

        if (archive.packageName != context.packageName) {
            return fail("package is ${archive.packageName}, this app is ${context.packageName}")
        }

        val installed = runCatching { pm.getPackageInfo(context.packageName, flags) }.getOrNull()
            ?: return fail("this app's own package info could not be read")

        val newCode = codeOf(archive)
        val oldCode = codeOf(installed)
        if (newCode <= oldCode) return fail("versionCode $newCode is not newer than the installed $oldCode")
        if (!expectedVersion.isNullOrEmpty()) {
            val name = archive.versionName ?: "?"
            if (name != expectedVersion) {
                return fail("the file is version $name, the feed offered $expectedVersion")
            }
        }

        val mine = signatures(installed)
        val theirs = signatures(archive)
        if (mine.isEmpty()) return fail("the installed app reports no signature")
        if (theirs.isEmpty()) return fail("the downloaded file reports no signature")
        if (mine.toSet() != theirs.toSet()) {
            return fail("signature differs: installed ${mine.first().take(16)}…, file ${theirs.first().take(16)}…")
        }

        val ok = "$length bytes, versionCode $newCode (installed $oldCode), same signature"
        Log.i(TAG, "update file OK: $ok, ${file.absolutePath}")
        return Result(true, ok)
    }

    private fun fail(detail: String): Result {
        Log.i(TAG, "update file rejected: $detail")
        return Result(false, detail)
    }

    @Suppress("DEPRECATION")
    private fun signingFlag(): Int =
        if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES
        else PackageManager.GET_SIGNATURES

    private fun codeOf(info: PackageInfo): Long =
        if (Build.VERSION.SDK_INT >= 28) info.longVersionCode
        else @Suppress("DEPRECATION") info.versionCode.toLong()

    @Suppress("DEPRECATION")
    private fun signatures(info: PackageInfo): List<String> {
        val out = ArrayList<String>()
        if (Build.VERSION.SDK_INT >= 28) {
            val signing = info.signingInfo ?: return out
            val signers = if (signing.hasMultipleSigners()) signing.apkContentsSigners
            else signing.signingCertificateHistory ?: signing.apkContentsSigners
            signers?.forEach { out.add(it.toCharsString()) }
        } else {
            info.signatures?.forEach { out.add(it.toCharsString()) }
        }
        return out
    }
}
