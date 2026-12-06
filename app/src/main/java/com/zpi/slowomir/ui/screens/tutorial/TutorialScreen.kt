package com.zpi.slowomir.ui.screens.tutorial

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zpi.slowomir.R
import com.zpi.slowomir.ui.theme.SlowomirBlue
import com.zpi.slowomir.ui.theme.SlowomirTeal
import com.zpi.slowomir.voice.mediator.MediatorState
import com.zpi.slowomir.voice.stt.VoiceState
import kotlinx.coroutines.launch

/**
 * Full-screen interactive tutorial teaching SłowoMIR voice commands through practice.
 */
@Composable
fun TutorialScreen(
    isServiceRunning: Boolean,
    voiceState: VoiceState,
    mediatorState: MediatorState,
    onStartVoiceService: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pages = tutorialPages
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val coroutineScope = rememberCoroutineScope()
    val isFirstPage = pagerState.currentPage == 0
    val isLastPage = pagerState.currentPage == pages.lastIndex
    val currentPageType = pages[pagerState.currentPage].id

    BackHandler(enabled = true) {
        if (pagerState.currentPage > 0) {
            coroutineScope.launch {
                pagerState.animateScrollToPage(pagerState.currentPage - 1)
            }
        } else {
            onClose()
        }
    }

    val progress by animateFloatAsState(
        targetValue = (pagerState.currentPage + 1).toFloat() / pages.size.toFloat(),
        animationSpec = tween(durationMillis = 250),
        label = "tutorialProgress",
    )

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding(),
        ) {
            TutorialTopBar(
                currentStep = pagerState.currentPage + 1,
                totalSteps = pages.size,
                progress = progress,
                onClose = onClose,
            )

            HorizontalPager(
                state = pagerState,
                userScrollEnabled = currentPageType != TutorialStepType.GESTURES,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { pageIndex ->
                TutorialPageContent(
                    page = pages[pageIndex],
                    isServiceRunning = isServiceRunning,
                    voiceState = voiceState,
                    mediatorState = mediatorState,
                    onStartVoiceService = onStartVoiceService,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            TutorialBottomBar(
                canGoBack = !isFirstPage,
                isLastPage = isLastPage,
                onBackClick = {
                    if (!isFirstPage) {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage - 1)
                        }
                    }
                },
                onNextOrFinishClick = {
                    if (isLastPage) {
                        onClose()
                    } else {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun TutorialTopBar(
    currentStep: Int,
    totalSteps: Int,
    progress: Float,
    onClose: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.tutorial_step_counter, currentStep, totalSteps),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = SlowomirTeal,
        )

        Spacer(Modifier.width(12.dp))

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
            color = SlowomirTeal,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            strokeCap = StrokeCap.Round,
        )

        Spacer(Modifier.width(8.dp))

        IconButton(onClick = onClose) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.tutorial_close),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TutorialPageContent(
    page: TutorialPageData,
    isServiceRunning: Boolean,
    voiceState: VoiceState,
    mediatorState: MediatorState,
    onStartVoiceService: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (page.id == TutorialStepType.GESTURES) {
        // Keep the scrollable practice list anchored all the way at the bottom
        // so upward swipe gestures starting near the bottom edge reliably scroll it.
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            TutorialHeaderAndCommands(page = page)

            Spacer(Modifier.height(14.dp))

            TutorialPlayground(
                step = page.id,
                isServiceRunning = isServiceRunning,
                voiceState = voiceState,
                mediatorState = mediatorState,
                onStartVoiceService = onStartVoiceService,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        }
    } else {
        Column(
            modifier = modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            TutorialHeaderAndCommands(page = page)

            Spacer(Modifier.height(18.dp))

            TutorialPlayground(
                step = page.id,
                isServiceRunning = isServiceRunning,
                voiceState = voiceState,
                mediatorState = mediatorState,
                onStartVoiceService = onStartVoiceService,
            )

            Spacer(Modifier.height(8.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TutorialHeaderAndCommands(page: TutorialPageData) {
    Text(
        text = stringResource(page.titleRes),
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = Color.White,
    )

    Spacer(Modifier.height(8.dp))

    Text(
        text = stringResource(page.hintRes),
        style = MaterialTheme.typography.bodyLarge.copy(
            fontSize = 17.sp,
            lineHeight = 24.sp,
        ),
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onBackground,
    )

    if (page.sequenceStepsRes.isNotEmpty()) {
        Spacer(Modifier.height(16.dp))
        CommandSequenceCard(stepsRes = page.sequenceStepsRes)
    }

    if (page.commandChipsRes.isNotEmpty()) {
        Spacer(Modifier.height(if (page.sequenceStepsRes.isNotEmpty()) 12.dp else 16.dp))
        if (page.sequenceStepsRes.isNotEmpty()) {
            Text(
                text = stringResource(R.string.tutorial_extra_commands_label),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            page.commandChipsRes.forEach { chipRes ->
                CommandChip(text = stringResource(chipRes))
            }
        }
    }
}

@Composable
private fun CommandSequenceCard(stepsRes: List<Int>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = SlowomirTeal.copy(alpha = 0.12f),
        ),
        border = BorderStroke(1.5.dp, SlowomirTeal.copy(alpha = 0.7f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            stepsRes.forEachIndexed { index, stepRes ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(SlowomirTeal),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = (index + 1).toString(),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF04101C),
                        )
                    }
                    Text(
                        text = stringResource(stepRes),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 16.sp,
                            lineHeight = 22.sp,
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun CommandChip(text: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SlowomirTeal.copy(alpha = 0.22f),
        border = BorderStroke(1.5.dp, SlowomirTeal),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 15.sp,
            ),
            fontWeight = FontWeight.Bold,
            color = Color(0xFFE0FFFC),
        )
    }
}

@Composable
private fun TutorialBottomBar(
    canGoBack: Boolean,
    isLastPage: Boolean,
    onBackClick: () -> Unit,
    onNextOrFinishClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedButton(
            onClick = onBackClick,
            enabled = canGoBack,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
            ),
            modifier = Modifier
                .height(52.dp)
                .alpha(if (canGoBack) 1f else 0f),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.tutorial_back),
                fontWeight = FontWeight.SemiBold,
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.horizontalGradient(listOf(SlowomirTeal, SlowomirBlue))
                )
                .clickable(
                    role = Role.Button,
                    onClick = onNextOrFinishClick,
                )
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = stringResource(
                        if (isLastPage) R.string.tutorial_finish else R.string.tutorial_next
                    ),
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = if (isLastPage) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
