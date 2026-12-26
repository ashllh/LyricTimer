/*
 * Copyright 2026 LyricTimer contributors
 * SPDX-License-Identifier: Apache-2.0
 */
package example.integration

import android.app.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Minimal caller-side example for the LyricTimer external audio interface.
 * The audio URI should come from a FileProvider, MediaStore or SAF.
 */
object LyricTimerExternalAudioExample {
    private const val LYRICTIMER_PACKAGE = "com.lyrictimer.app"

    fun openInLyricTimer(context: Context, audioUri: Uri) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setPackage(LYRICTIMER_PACKAGE)
            setDataAndType(audioUri, "audio/*")
            clipData = ClipData.newRawUri("audio", audioUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            // For embedding lyrics into the source audio:
            // addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            // If the provider supports persistable grants:
            // addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            // Prompt the user to install or update LyricTimer.
        }
    }
}
