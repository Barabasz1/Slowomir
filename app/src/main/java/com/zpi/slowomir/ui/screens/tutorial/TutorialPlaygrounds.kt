package com.zpi.slowomir.ui.screens.tutorial

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.zpi.slowomir.R
import com.zpi.slowomir.overlay.commands.CommandIdentifier
import com.zpi.slowomir.ui.theme.SlowomirBlue
import com.zpi.slowomir.ui.theme.SlowomirTeal
import com.zpi.slowomir.voice.OverlayState
import com.zpi.slowomir.voice.mediator.MediatorState
import com.zpi.slowomir.voice.stt.VoiceState

private val SuccessGreen = Color(0xFF3DDC84)

@Composable
fun TutorialPlayground(
    step: TutorialStepType,
    isServiceRunning: Boolean,
    voiceState: VoiceState,
    mediatorState: MediatorState,
    onStartVoiceService: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (step == TutorialStepType.GESTURES) {
        GesturesPlayground(
            mediatorState = mediatorState,
            modifier = modifier,
        )
        return
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            when (step) {
                TutorialStepType.WAKE_WORD -> WakeWordPlayground(
                    isServiceRunning = isServiceRunning,
                    voiceState = voiceState,
                    mediatorState = mediatorState,
                    onStartVoiceService = onStartVoiceService,
                )

                TutorialStepType.GESTURES -> Unit
                TutorialStepType.NAVIGATION -> NavigationPlayground(mediatorState = mediatorState)
                TutorialStepType.LABELS -> LabelsPlayground()
                TutorialStepType.GRID -> GridPlayground()
                TutorialStepType.MEDIA -> MediaPlayground(mediatorState = mediatorState)
                TutorialStepType.PHONE -> PhonePlayground()
                TutorialStepType.TEXT_EDIT -> TextEditPlayground()
                TutorialStepType.MACROS -> MacrosPlayground()
                TutorialStepType.PREDICTION -> PredictionExample()
            }
        }
    }
}

@Composable
private fun WakeWordPlayground(
    isServiceRunning: Boolean,
    voiceState: VoiceState,
    mediatorState: MediatorState,
    onStartVoiceService: () -> Unit,
) {
    val context = LocalContext.current
    var wokeUp by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) onStartVoiceService()
    }

    LaunchedEffect(isServiceRunning, voiceState, mediatorState.overlayState) {
        if (!isServiceRunning) {
            wokeUp = false
        } else if (
            voiceState is VoiceState.Listening ||
            mediatorState.overlayState is OverlayState.ListeningForCommand ||
            mediatorState.overlayState is OverlayState.ListeningToSpeech
        ) {
            wokeUp = true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        val circleColor = when {
            wokeUp -> SuccessGreen
            isServiceRunning -> SlowomirTeal
            else -> MaterialTheme.colorScheme.outline
        }

        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(circleColor.copy(alpha = 0.16f))
                .border(2.dp, circleColor, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Mic,
                contentDescription = null,
                tint = circleColor,
                modifier = Modifier.size(34.dp),
            )
        }

        if (!isServiceRunning) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.horizontalGradient(listOf(SlowomirTeal, SlowomirBlue)))
                    .clickable(role = Role.Button) {
                        val hasAudio = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO,
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasAudio) {
                            onStartVoiceService()
                        } else {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.tutorial_wake_enable_btn),
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        } else if (wokeUp) {
            SuccessBadge(text = stringResource(R.string.tutorial_wake_success))
        } else {
            Text(
                text = stringResource(R.string.tutorial_wake_waiting),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SlowomirTeal,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun GesturesPlayground(
    mediatorState: MediatorState,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val hasScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 50 }
    }
    var commandTriggered by remember { mutableStateOf(false) }

    LaunchedEffect(mediatorState.overlayState) {
        val executed = mediatorState.overlayState as? OverlayState.CommandExecuted ?: return@LaunchedEffect
        val id = executed.intent?.identifier ?: return@LaunchedEffect
        if (id in GESTURE_COMMAND_IDS) {
            commandTriggered = true
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AnimatedVisibility(visible = hasScrolled || commandTriggered) {
            SuccessBadge(text = stringResource(R.string.tutorial_gestures_success))
        }

        Text(
            text = stringResource(R.string.tutorial_gestures_settings_note),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Card(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
            ),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(9) { index ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.tutorial_gestures_item, index + 1),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SlowomirTeal.copy(alpha = 0.18f))
                            .border(1.5.dp, SlowomirTeal, RoundedCornerShape(12.dp))
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = SlowomirTeal,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(R.string.tutorial_gestures_target),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = SlowomirTeal,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NavigationPlayground(mediatorState: MediatorState) {
    var executed by remember { mutableStateOf(false) }

    LaunchedEffect(mediatorState.overlayState) {
        val cmd = mediatorState.overlayState as? OverlayState.CommandExecuted ?: return@LaunchedEffect
        if (cmd.intent?.identifier in NAVIGATION_COMMAND_IDS) {
            executed = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (executed) {
            SuccessBadge(text = stringResource(R.string.tutorial_nav_success))
        } else {
            Text(
                text = stringResource(R.string.tutorial_nav_prompt),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun LabelsPlayground() {
    var startClicked by remember { mutableStateOf(false) }
    var activeOption by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = { startClicked = true },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (startClicked) SuccessGreen else SlowomirTeal,
                    contentColor = Color(0xFF04101C),
                ),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(
                    text = stringResource(R.string.tutorial_labels_start),
                    fontWeight = FontWeight.Bold,
                )
            }

            OutlinedButton(
                onClick = { activeOption = "A" },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    1.dp,
                    if (activeOption == "A") SlowomirTeal else MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Text(text = stringResource(R.string.tutorial_labels_option_a))
            }

            OutlinedButton(
                onClick = { activeOption = "B" },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    1.dp,
                    if (activeOption == "B") SlowomirTeal else MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Text(text = stringResource(R.string.tutorial_labels_option_b))
            }
        }

        AnimatedVisibility(visible = startClicked) {
            SuccessBadge(text = stringResource(R.string.tutorial_labels_success))
        }
    }
}

@Composable
private fun GridPlayground() {
    var cornerIndex by remember { mutableIntStateOf(0) }
    var hit by remember { mutableStateOf(false) }

    val targetAlignment = when (cornerIndex % 3) {
        0 -> Alignment.TopEnd
        1 -> Alignment.BottomStart
        else -> Alignment.Center
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.tutorial_grid_prompt),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(116.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                .padding(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(targetAlignment)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (hit) SuccessGreen else SlowomirTeal)
                    .clickable(role = Role.Button) { hit = true },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = null,
                    tint = Color(0xFF04101C),
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (hit) {
                SuccessBadge(
                    text = stringResource(R.string.tutorial_grid_success),
                    modifier = Modifier.weight(1f),
                )
            } else {
                Spacer(Modifier.weight(1f))
            }

            TextButton(
                onClick = {
                    cornerIndex = (cornerIndex + 1) % 3
                    hit = false
                },
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(text = stringResource(R.string.tutorial_grid_move_target))
            }
        }
    }
}

@Composable
private fun MediaPlayground(mediatorState: MediatorState) {
    val context = LocalContext.current
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    val maxVolume = remember(audioManager) {
        audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    }
    val initialVolume = remember(audioManager) {
        audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
    }
    var currentVolume by remember { mutableIntStateOf(initialVolume) }
    var mediaCommandExecuted by remember { mutableStateOf(false) }

    LaunchedEffect(mediatorState.overlayState) {
        val latest = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        if (latest != currentVolume) {
            currentVolume = latest
            mediaCommandExecuted = true
        }
        val executed = mediatorState.overlayState as? OverlayState.CommandExecuted
        val id = executed?.intent?.identifier
        if (id in MEDIA_COMMAND_IDS) {
            mediaCommandExecuted = true
        }
    }

    val percent = ((currentVolume.toFloat() / maxVolume.toFloat()) * 100f).toInt()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = null,
                tint = SlowomirTeal,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.tutorial_media_volume_label, percent),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                LinearProgressIndicator(
                    progress = { (currentVolume.toFloat() / maxVolume.toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape),
                    color = SlowomirTeal,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    strokeCap = StrokeCap.Round,
                )
            }
        }

        if (mediaCommandExecuted) {
            SuccessBadge(text = stringResource(R.string.tutorial_media_success))
        } else {
            Text(
                text = stringResource(R.string.tutorial_media_prompt),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PhonePlayground() {
    Text(
        text = stringResource(R.string.tutorial_phone_sample_note),
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun TextEditPlayground() {
    var text by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(text = stringResource(R.string.tutorial_text_placeholder))
            },
            minLines = 3,
            maxLines = 4,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = SlowomirTeal,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (text.isNotBlank()) {
                SuccessBadge(
                    text = stringResource(R.string.tutorial_text_success),
                    modifier = Modifier.weight(1f),
                )
            } else {
                Spacer(Modifier.weight(1f))
            }

            if (text.isNotEmpty()) {
                TextButton(onClick = { text = "" }) {
                    Text(text = stringResource(R.string.tutorial_text_clear))
                }
            }
        }
    }
}

@Composable
private fun MacrosPlayground() {
    var stepASelected by remember { mutableStateOf(false) }
    var stepBSelected by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(
                onClick = { stepASelected = !stepASelected },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    width = if (stepASelected) 2.dp else 1.dp,
                    color = if (stepASelected) SlowomirTeal else MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Text(
                    text = stringResource(R.string.tutorial_macros_step_a),
                    color = if (stepASelected) SlowomirTeal else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            OutlinedButton(
                onClick = { stepBSelected = !stepBSelected },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    width = if (stepBSelected) 2.dp else 1.dp,
                    color = if (stepBSelected) SlowomirTeal else MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Text(
                    text = stringResource(R.string.tutorial_macros_step_b),
                    color = if (stepBSelected) SlowomirTeal else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        Text(
            text = stringResource(R.string.tutorial_macros_note),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PredictionExample() {
    val transition = rememberInfiniteTransition(label = "predictionPulse")
    val pulse by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseAlpha",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .border(
                    width = 3.dp,
                    brush = Brush.horizontalGradient(
                        listOf(
                            SlowomirBlue.copy(alpha = pulse),
                            SlowomirTeal.copy(alpha = pulse),
                        )
                    ),
                    shape = RoundedCornerShape(14.dp),
                )
                .background(SlowomirTeal.copy(alpha = 0.16f))
                .padding(horizontal = 28.dp, vertical = 14.dp),
        ) {
            Text(
                text = stringResource(R.string.tutorial_prediction_btn),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
        }
    }
}

@Composable
private fun SuccessBadge(
    text: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = SuccessGreen.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.6f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = SuccessGreen,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = SuccessGreen,
            )
        }
    }
}

private val GESTURE_COMMAND_IDS = setOf(
    CommandIdentifier.SWIPE_UP,
    CommandIdentifier.SWIPE_DOWN,
    CommandIdentifier.SWIPE_LEFT,
    CommandIdentifier.SWIPE_RIGHT,
    CommandIdentifier.ZOOM_IN,
    CommandIdentifier.ZOOM_OUT,
)

private val NAVIGATION_COMMAND_IDS = setOf(
    CommandIdentifier.NOTIFICATIONS,
    CommandIdentifier.QUICK_SETTINGS,
    CommandIdentifier.NAVIGATE_BACK,
    CommandIdentifier.NAVIGATE_HOME,
    CommandIdentifier.NAVIGATE_RECENT,
    CommandIdentifier.NAVIGATE_APP_LIBRARY,
    CommandIdentifier.NAVIGATE_APP_OPEN,
    CommandIdentifier.SCREENSHOT,
    CommandIdentifier.LOCK_SCREEN,
)

private val MEDIA_COMMAND_IDS = setOf(
    CommandIdentifier.VOLUME_UP,
    CommandIdentifier.VOLUME_DOWN,
    CommandIdentifier.MEDIA_PLAY,
    CommandIdentifier.MEDIA_PAUSE,
    CommandIdentifier.MEDIA_NEXT_TRACK,
    CommandIdentifier.MEDIA_PREVIOUS_TRACK,
    CommandIdentifier.MEDIA_SKIP_FORWARD,
    CommandIdentifier.MEDIA_SKIP_BACKWARD,
)
