package com.example.ui.components

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.core.content.ContextCompat
import com.example.domain.model.AppLang
import com.example.ui.theme.BrandBluePrimary

/**
 * Launches Android's built-in Speech-to-Text recognizer (hi-IN / en-IN) with clean RECORD_AUDIO permission handling.
 */
@Composable
fun rememberVoiceInputLauncher(
    lang: AppLang,
    promptText: String? = null,
    onResult: (String) -> Unit,
): () -> Unit {
    val context = LocalContext.current

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                onResult(spoken)
            }
        }
    }

    fun startSpeechIntent() {
        val localeTag = if (lang == AppLang.HINDI) "hi-IN" else "en-IN"
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                promptText ?: if (lang == AppLang.HINDI) "अब बोलिए..." else "Speak now...",
            )
        }
        runCatching {
            speechLauncher.launch(intent)
        }.onFailure {
            Toast.makeText(
                context,
                if (lang == AppLang.HINDI) "इस फ़ोन पर वॉइस इनपुट उपलब्ध नहीं है।" else "Voice input is not available on this device.",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            startSpeechIntent()
        } else {
            Toast.makeText(
                context,
                if (lang == AppLang.HINDI) "बोलकर लिखने के लिए माइक की अनुमति दें।" else "Microphone permission is needed for voice input.",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    return {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            startSpeechIntent()
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
}

@Composable
fun VoiceMicIconButton(
    lang: AppLang,
    promptText: String? = null,
    tint: Color = BrandBluePrimary,
    testTag: String = "voice_mic_button",
    onResult: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val launchVoice = rememberVoiceInputLauncher(
        lang = lang,
        promptText = promptText,
        onResult = onResult,
    )
    IconButton(
        onClick = launchVoice,
        modifier = modifier.testTag(testTag),
    ) {
        Icon(
            imageVector = Icons.Filled.Mic,
            contentDescription = if (lang == AppLang.HINDI) "बोलकर लिखें" else "Voice input",
            tint = tint,
        )
    }
}

@Composable
fun SpeakTextIconButton(
    onClick: () -> Unit,
    contentDescription: String = "Read aloud",
    tint: Color = MaterialTheme.colorScheme.primary,
    testTag: String = "tts_speak_button",
    modifier: Modifier = Modifier,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.testTag(testTag),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
            contentDescription = contentDescription,
            tint = tint,
        )
    }
}
