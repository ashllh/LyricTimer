/*
 * Copyright 2026 LyricTimer contributors
 * SPDX-License-Identifier: Apache-2.0
 */

package com.lyrictimer.app

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lyrictimer.ui.LyricTimerApp

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()
    private var externalAudioUri by mutableStateOf<Uri?>(null)
    private var externalAudioRequestId by mutableStateOf(0L)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState != null) {
            externalAudioUri = savedInstanceState.getString(KEY_EXTERNAL_AUDIO_URI)?.let(Uri::parse)
            externalAudioRequestId = savedInstanceState.getLong(KEY_EXTERNAL_AUDIO_REQUEST_ID, 0L)
        } else {
            handleIncomingIntent(intent)
        }
        setContent {
            LyricTimerApp(
                controller = viewModel,
                externalAudioUri = externalAudioUri,
                externalAudioRequestId = externalAudioRequestId,
                onExternalAudioConsumed = {
                    externalAudioUri = null
                    externalAudioRequestId = 0L
                },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(KEY_EXTERNAL_AUDIO_URI, externalAudioUri?.toString())
        outState.putLong(KEY_EXTERNAL_AUDIO_REQUEST_ID, externalAudioRequestId)
        super.onSaveInstanceState(outState)
    }

    /**
     * Other apps can hand us a single audio via "Open with" (VIEW) or the share
     * sheet (SEND). The URI is consumed once by LyricTimerApp, which switches to
     * the main workspace and reuses the normal pickAudio/import path.
     */
    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val uri = when (intent.action) {
            Intent.ACTION_VIEW -> intent.data ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
            Intent.ACTION_SEND -> streamUri(intent)
            else -> null
        } ?: return
        externalAudioRequestId += 1
        externalAudioUri = uri
    }

    @Suppress("DEPRECATION")
    private fun streamUri(intent: Intent): Uri? {
        val stream = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
        return stream ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
    }

    /**
     * Hardware keyboard / Bluetooth pedal input is handled entirely in-process.
     * No accessibility service, Shizuku or TapAnchor is involved. Returning true
     * here consumes mapped volume/media keys before the system reacts to them.
     */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (viewModel.handleKeyEvent(event)) return true
        return super.dispatchKeyEvent(event)
    }

    override fun onStop() {
        super.onStop()
        viewModel.onHostStop()
    }

    private companion object {
        const val KEY_EXTERNAL_AUDIO_URI = "external_audio_uri"
        const val KEY_EXTERNAL_AUDIO_REQUEST_ID = "external_audio_request_id"
    }
}
