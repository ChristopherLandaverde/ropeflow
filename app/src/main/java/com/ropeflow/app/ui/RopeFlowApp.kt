package com.ropeflow.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ropeflow.app.audio.WorkoutAudioController
import com.ropeflow.app.model.AccentOption
import com.ropeflow.app.model.SessionScreen
import com.ropeflow.app.model.SkillFocus
import com.ropeflow.app.model.WorkoutCatalog
import kotlinx.coroutines.delay

private val OledBlack = Color(0xFF070709)
private val TextPrimary = Color(0xFFFAFAFA)
private val TextSecondary = Color(0xFFA8A8B3) // ~66% WCAG AA legible on OLED black
private val RecoveryCyan = Color(0xFF38BDF8)
private val SpotifyGreen = Color(0xFF1DB954)
private val GlassFill = Color(0x14FFFFFF)
private val GlassBorder = Color(0x1FFFFFFF)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RopeFlowApp(
    audio: WorkoutAudioController,
    onKeepScreenOnChanged: (Boolean) -> Unit
) {
    var screen by remember { mutableStateOf(SessionScreen.LAUNCH) }
    var selectedPresetIdx by remember { mutableIntStateOf(0) }
    var selectedFocus by remember { mutableStateOf(SkillFocus.FOOTWORK) }
    var selectedAccent by remember { mutableStateOf(AccentOption.ELECTRIC_LIME) }

    var round by remember { mutableIntStateOf(1) }
    var secondsLeft by remember { mutableIntStateOf(WorkoutCatalog.presets[0].workSeconds) }
    var isPaused by remember { mutableStateOf(false) }
    var moveIndex by remember { mutableIntStateOf(0) }
    var showExitSheet by remember { mutableStateOf(false) }
    var liveAlertText by remember { mutableStateOf<String?>(null) }
    var spotifyPlaying by remember { mutableStateOf(audio.isMusicActive()) }

    val preset = WorkoutCatalog.presets[selectedPresetIdx]
    val moves = WorkoutCatalog.moves
    val currentMove = moves[moveIndex % moves.size]
    val isRest = screen == SessionScreen.REST

    val activeAccent by animateColorAsState(
        targetValue = if (isRest) RecoveryCyan else selectedAccent.color,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "accent"
    )

    // Keep screen awake during live sessions
    LaunchedEffect(screen) {
        onKeepScreenOnChanged(screen != SessionScreen.LAUNCH)
    }

    // Auto-dismiss live alert pill
    LaunchedEffect(liveAlertText) {
        if (liveAlertText != null) {
            delay(2800)
            liveAlertText = null
        }
    }

    fun triggerVoiceCue(msg: String) {
        liveAlertText = msg
        audio.speakWithDucking(msg)
    }

    fun advancePhase() {
        audio.hapticPhaseChange()
        if (screen == SessionScreen.WORK) {
            moveIndex = (moveIndex + 1) % moves.size
            secondsLeft = preset.restSeconds
            screen = SessionScreen.REST
            triggerVoiceCue("Rest ${preset.restSeconds} seconds. Up next, ${moves[moveIndex].name}")
        } else {
            if (round >= preset.rounds) {
                round = 1
                screen = SessionScreen.LAUNCH
                triggerVoiceCue("Session complete. Great work!")
            } else {
                round += 1
                secondsLeft = preset.workSeconds
                screen = SessionScreen.WORK
                triggerVoiceCue("Round $round, ${currentMove.name}. Go!")
            }
        }
    }

    // 1-second interval timer loop
    LaunchedEffect(screen, isPaused, round) {
        while (screen != SessionScreen.LAUNCH && !isPaused) {
            delay(1000)
            secondsLeft -= 1
            if (secondsLeft in 1..3) {
                audio.hapticTick()
                if (secondsLeft == 3 && screen == SessionScreen.REST) {
                    triggerVoiceCue("${currentMove.name} in 3, 2, 1")
                }
            }
            if (secondsLeft <= 0) {
                advancePhase()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        activeAccent.copy(alpha = if (screen == SessionScreen.LAUNCH) 0.12f else 0.16f),
                        Color.Transparent
                    ),
                    radius = 900f
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        if (screen == SessionScreen.LAUNCH) {
            LaunchScreen(
                selectedPresetIdx = selectedPresetIdx,
                onSelectPreset = {
                    selectedPresetIdx = it
                    audio.hapticTick()
                },
                selectedFocus = selectedFocus,
                onSelectFocus = {
                    selectedFocus = it
                    audio.hapticTick()
                },
                selectedAccent = selectedAccent,
                onSelectAccent = {
                    selectedAccent = it
                    audio.hapticTick()
                },
                onOpenSpotify = { audio.openSpotifyApp() },
                onStartSession = {
                    round = 1
                    isPaused = false
                    secondsLeft = preset.workSeconds
                    // Pick first move matching focus
                    val matchIdx = moves.indexOfFirst { it.focus == selectedFocus }
                    moveIndex = if (matchIdx >= 0) matchIdx else 0
                    screen = SessionScreen.WORK
                    audio.hapticPhaseChange()
                    triggerVoiceCue("Round 1, ${moves[moveIndex].name}. Go!")
                }
            )
        } else {
            val totalSeconds = if (isRest) preset.restSeconds else preset.workSeconds
            val progress by animateFloatAsState(
                targetValue = (secondsLeft.toFloat() / totalSeconds.coerceAtLeast(1)).coerceIn(0f, 1f),
                animationSpec = spring(stiffness = Spring.StiffnessLow),
                label = "progress"
            )

            // Edge-to-edge top progress hairline
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Color.White.copy(alpha = 0.08f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(3.dp)
                        .background(activeAccent)
                )
            }

            LiveWorkoutScreen(
                isRest = isRest,
                round = round,
                totalRounds = preset.rounds,
                secondsLeft = secondsLeft,
                move = currentMove,
                accentColor = activeAccent,
                isPaused = isPaused,
                spotifyPlaying = spotifyPlaying,
                onTogglePause = {
                    isPaused = !isPaused
                    audio.hapticTick()
                },
                onRequestExit = {
                    isPaused = true
                    showExitSheet = true
                    audio.hapticTick()
                },
                onSkipPhase = { advancePhase() },
                onSwapMove = { delta ->
                    moveIndex = (moveIndex + delta + moves.size) % moves.size
                    audio.hapticTick()
                },
                onMarkTooHard = {
                    moveIndex = (moveIndex + 1) % moves.size
                    audio.hapticTick()
                    liveAlertText = "Swapped → ${moves[moveIndex].name}"
                },
                onMarkMastered = {
                    audio.hapticTick()
                    liveAlertText = "${currentMove.name} mastered ✓"
                },
                onSpotifyPlayPause = {
                    audio.toggleSpotifyPlayPause()
                    spotifyPlaying = !spotifyPlaying
                },
                onSpotifyNext = {
                    audio.nextSpotifyTrack()
                    spotifyPlaying = true
                },
                onOpenSpotify = { audio.openSpotifyApp() }
            )
        }

        // Dynamic Top Live Alert Pill (Voice Cue / Ducking indicator)
        AnimatedVisibility(
            visible = liveAlertText != null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xE6101014))
                    .border(1.dp, activeAccent.copy(alpha = 0.5f), CircleShape)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(activeAccent)
                )
                Text(
                    text = liveAlertText.orEmpty(),
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    // Apple HIG Safe Exit Sheet
    if (showExitSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                showExitSheet = false
                isPaused = false
            },
            sheetState = sheetState,
            containerColor = Color(0xFF141418),
            contentColor = TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "End workout?",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "You're on Round $round of ${preset.rounds}. You can jump right back in or return to Launch.",
                    fontSize = 14.sp,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(CircleShape)
                        .background(activeAccent)
                        .clickable {
                            showExitSheet = false
                            isPaused = false
                            audio.hapticTick()
                        }
                ) {
                    Text(
                        text = "RESUME WORKOUT",
                        color = OledBlack,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        letterSpacing = 1.sp
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(CircleShape)
                        .background(GlassFill)
                        .border(1.dp, GlassBorder, CircleShape)
                        .clickable {
                            showExitSheet = false
                            isPaused = false
                            screen = SessionScreen.LAUNCH
                            audio.hapticTick()
                        }
                ) {
                    Text(
                        text = "End Session",
                        color = Color(0xFFFF6B6B),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun LaunchScreen(
    selectedPresetIdx: Int,
    onSelectPreset: (Int) -> Unit,
    selectedFocus: SkillFocus,
    onSelectFocus: (SkillFocus) -> Unit,
    selectedAccent: AccentOption,
    onSelectAccent: (AccentOption) -> Unit,
    onOpenSpotify: () -> Unit,
    onStartSession: () -> Unit
) {
    val accent = selectedAccent.color

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "ROPEFLOW",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 3.sp
                    )
                    Text(
                        text = "JUMP.",
                        color = TextPrimary,
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-1.5).sp
                    )
                }

                // Spotify Ready Pill (48dp touch height)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(GlassFill)
                        .border(1.dp, GlassBorder, CircleShape)
                        .clickable { onOpenSpotify() }
                        .padding(horizontal = 16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(SpotifyGreen)
                    )
                    Text(
                        text = "Open Spotify",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Horizontal Snap Carousel of Workout Presets
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "PICK FORMAT",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 2.sp
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(end = 16.dp)
                ) {
                    itemsIndexed(WorkoutCatalog.presets) { idx, preset ->
                        val active = idx == selectedPresetIdx
                        Column(
                            modifier = Modifier
                                .width(224.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(if (active) accent.copy(alpha = 0.14f) else GlassFill)
                                .border(
                                    width = 1.dp,
                                    color = if (active) accent.copy(alpha = 0.65f) else GlassBorder,
                                    shape = RoundedCornerShape(24.dp)
                                )
                                .clickable { onSelectPreset(idx) }
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = preset.totalLabel,
                                    color = if (active) accent else TextSecondary,
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${preset.rounds} RDS",
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = preset.name,
                                color = TextPrimary,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-0.5).sp
                            )
                            Text(
                                text = preset.splitLabel,
                                color = TextSecondary,
                                fontSize = 13.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }

            // Skill Focus Pills (48dp touch height)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "MOVE ROULETTE FOCUS",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 2.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SkillFocus.entries.forEach { focus ->
                        val active = focus == selectedFocus
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(CircleShape)
                                .background(if (active) TextPrimary else GlassFill)
                                .clickable { onSelectFocus(focus) }
                        ) {
                            Text(
                                text = focus.label,
                                color = if (active) OledBlack else TextSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Accent Color Selector
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "ACCENT",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 2.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AccentOption.entries.forEach { opt ->
                        val active = opt == selectedAccent
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(CircleShape)
                                .background(GlassFill)
                                .border(
                                    1.dp,
                                    if (active) opt.color.copy(alpha = 0.7f) else GlassBorder,
                                    CircleShape
                                )
                                .clickable { onSelectAccent(opt) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(opt.color)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = opt.label,
                                color = if (active) TextPrimary else TextSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Bold Full-Width Kinetic CTA
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .clip(CircleShape)
                .background(accent)
                .clickable { onStartSession() }
        ) {
            Text(
                text = "START SESSION",
                color = OledBlack,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.5.sp
            )
        }
    }
}

@Composable
private fun LiveWorkoutScreen(
    isRest: Boolean,
    round: Int,
    totalRounds: Int,
    secondsLeft: Int,
    move: com.ropeflow.app.model.JumpMove,
    accentColor: Color,
    isPaused: Boolean,
    spotifyPlaying: Boolean,
    onTogglePause: () -> Unit,
    onRequestExit: () -> Unit,
    onSkipPhase: () -> Unit,
    onSwapMove: (Int) -> Unit,
    onMarkTooHard: () -> Unit,
    onMarkMastered: () -> Unit,
    onSpotifyPlayPause: () -> Unit,
    onSpotifyNext: () -> Unit,
    onOpenSpotify: () -> Unit
) {
    val timerFontSize by animateFloatAsState(
        targetValue = if (isRest) 54f else 84f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "timerSize"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Bar: 48dp minimum touch targets for sweaty hands
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(GlassFill)
                    .border(1.dp, GlassBorder, CircleShape)
                    .clickable { onRequestExit() }
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "End session", tint = TextPrimary)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (isRest) "REST • RECOVER" else "WORK • R$round",
                    color = accentColor,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.5.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    for (r in 1..totalRounds) {
                        val dotW by animateDpAsState(
                            targetValue = if (r == round) 18.dp else 6.dp,
                            label = "dot"
                        )
                        Box(
                            modifier = Modifier
                                .width(dotW)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        r < round -> accentColor
                                        r == round -> TextPrimary
                                        else -> Color.White.copy(alpha = 0.2f)
                                    }
                                )
                        )
                    }
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(GlassFill)
                    .border(1.dp, GlassBorder, CircleShape)
                    .clickable { onSkipPhase() }
            ) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next phase", tint = TextPrimary)
            }
        }

        // Massive Kinetic Timer + Move Headline
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val mins = secondsLeft / 60
            val secs = secondsLeft % 60
            Text(
                text = String.format("%02d:%02d", mins, secs),
                style = TextStyle(
                    color = if (isRest) TextPrimary.copy(alpha = 0.9f) else TextPrimary,
                    fontSize = timerFontSize.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-3).sp,
                    fontFeatureSettings = "tnum"
                )
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isRest) "UP NEXT" else "NOW",
                    color = accentColor,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
                Text(
                    text = move.name,
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = move.cue,
                color = TextSecondary,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Borderless 3/4 Vector Stage (Tap to Pause, Swipe in Rest to Swap Move)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .pointerInput(isRest) {
                    var totalDrag = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { totalDrag = 0f },
                        onDragEnd = {
                            if (isRest && totalDrag > 60f) onSwapMove(-1)
                            else if (isRest && totalDrag < -60f) onSwapMove(1)
                        },
                        onHorizontalDrag = { _, dragAmount -> totalDrag += dragAmount }
                    )
                }
                .clickable { onTogglePause() }
        ) {
            KineticVectorStage(
                move = move,
                accentColor = accentColor,
                bpm = 136,
                isPaused = isPaused,
                isRestPreview = isRest
            )

            if (isRest && !isPaused) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(GlassFill)
                        .clickable { onSwapMove(-1) }
                ) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous move", tint = TextPrimary)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(GlassFill)
                        .clickable { onSwapMove(1) }
                ) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Next move", tint = TextPrimary)
                }
            }

            // Frosted Pause Veil
            if (isPaused) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(28.dp))
                        .background(Color(0xCC0B0B0F))
                        .border(1.dp, GlassBorder, RoundedCornerShape(28.dp))
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "PAUSED",
                            color = TextPrimary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 3.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap anywhere to resume",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        // Rest-only Move Roulette Floating Pills (48dp touch height)
        if (isRest) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(GlassFill)
                        .border(1.dp, GlassBorder, CircleShape)
                        .clickable { onMarkTooHard() }
                ) {
                    Text("Too hard", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1.25f)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                        .clickable { onSwapMove(1) }
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = OledBlack, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Swap Move", color = OledBlack, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(GlassFill)
                        .border(1.dp, GlassBorder, CircleShape)
                        .clickable { onMarkMastered() }
                ) {
                    Text("Got it ✓", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
        }

        // Concentric Glass Spotify Dock (24dp outer radius, 10dp padding -> 14dp inner art radius, 48dp controls)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(GlassFill)
                .border(1.dp, GlassBorder, RoundedCornerShape(24.dp))
                .padding(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .clickable { onOpenSpotify() }
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(SpotifyGreen, Color(0xFF0F766E))
                            )
                        )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "Spotify",
                        tint = TextPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Spotify Connected",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Auto-ducking active • Tap to open",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .clickable { onSpotifyPlayPause() }
                ) {
                    Icon(
                        imageVector = if (spotifyPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play or pause Spotify",
                        tint = TextPrimary
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.06f))
                        .clickable { onSpotifyNext() }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next Spotify track",
                        tint = TextPrimary
                    )
                }
            }
        }
    }
}
