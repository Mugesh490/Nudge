package com.calmtodo.app.presentation.voice

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import java.util.Locale

class VoiceCaptureController(
    private val onLaunch: () -> Unit
) {
    fun launch() = onLaunch()
}

@Composable
fun rememberVoiceCaptureController(
    prompt: String = "Speak a task or say \"Mark ... as done\"",
    languageTag: String? = null,
    onResult: (String) -> Unit,
    onPermissionDenied: () -> Unit = {},
    onUnavailable: (String) -> Unit = {}
): VoiceCaptureController {
    val context = LocalContext.current

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { activityResult ->
        if (activityResult.resultCode == Activity.RESULT_OK) {
            val transcript = activityResult.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!transcript.isNullOrEmpty()) {
                onResult(transcript)
            }
        }
    }

    val startSpeechRecognition: () -> Unit = remember(prompt, languageTag, onUnavailable) {
        {
            val effectiveTag = languageTag?.takeIf { it.isNotBlank() } ?: Locale.getDefault().toLanguageTag()
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, effectiveTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, effectiveTag)
                putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
            }
            runCatching {
                speechLauncher.launch(intent)
            }.onFailure {
                onUnavailable("No speech recognition service available on this device.")
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startSpeechRecognition()
        } else {
            onPermissionDenied()
        }
    }

    return remember(context, startSpeechRecognition, permissionLauncher) {
        VoiceCaptureController {
            val hasMicPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasMicPermission) {
                startSpeechRecognition()
            } else {
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }
}
