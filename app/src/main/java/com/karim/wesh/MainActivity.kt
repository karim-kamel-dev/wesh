package com.karim.wesh

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle

class MainActivity : ComponentActivity() {

    private val viewModel: WeshViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                WeshTheme {
                    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF0A0C12)) {
                        val state by viewModel.state.collectAsStateWithLifecycle()
                        val context = LocalContext.current
                        var showSettings by remember { mutableStateOf(false) }

                        val speech = remember {
                            SpeechInput(
                                context = context,
                                onResult = { viewModel.onUserText(it) },
                                onError = { viewModel.onSpeechError(it) },
                                onFinished = { viewModel.onSpeechFinished() }
                            )
                        }

                        DisposableEffect(Unit) {
                            onDispose { speech.destroy() }
                        }

                        val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                            ActivityResultContracts.RequestPermission()
                        ) { granted ->
                            if (granted) {
                                viewModel.onListeningStarted()
                                speech.start()
                            } else {
                                viewModel.onMicDenied()
                            }
                        }

                        WeshScreen(
                            state = state,
                            onMicClick = {
                                if (state.status == Status.LISTENING) {
                                    speech.stop()
                                    viewModel.onSpeechFinished()
                                } else if (state.status == Status.SPEAKING) {
                                    viewModel.stopSpeaking()
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        viewModel.onListeningStarted()
                                        speech.start()
                                    } else {
                                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            onSettingsClick = { showSettings = true }
                        )

                        if (showSettings) {
                            SettingsDialog(
                                gemini = viewModel.geminiKey,
                                groq = viewModel.groqKey,
                                voiceId = viewModel.voiceId,
                                ratePercent = viewModel.ratePercent,
                                edgeEnabled = viewModel.edgeEnabled,
                                onSave = { gemini, groq, voice, rate, edge ->
                                    viewModel.saveKeys(gemini, groq, voice, rate, edge)
                                    showSettings = false
                                },
                                onDismiss = { showSettings = false }
                            )
                        }
                    }
                }
            }
        }
    }
}
