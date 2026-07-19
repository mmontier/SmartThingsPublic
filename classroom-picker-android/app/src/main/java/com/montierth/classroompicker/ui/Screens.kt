package com.montierth.classroompicker.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import com.montierth.classroompicker.PickerViewModel
import com.montierth.classroompicker.R
import com.montierth.classroompicker.RecPhase
import com.montierth.classroompicker.Screen
import java.util.Locale

@Composable
fun PickerApp(vm: PickerViewModel, ensureMic: (onGranted: () -> Unit) -> Unit) {
    Box(Modifier.fillMaxSize().background(Bg)) {
        when (vm.screen) {
            Screen.HOME -> HomeScreen(vm, ensureMic)
            Screen.RECORDING -> RecordingScreen(vm)
            Screen.LIST -> ListScreen(vm, ensureMic)
            Screen.GROUPS -> GroupsScreen(vm)
        }
    }
}

// ─── HOME ──────────────────────────────────────────────────────────────────

@Composable
private fun HomeScreen(vm: PickerViewModel, ensureMic: (onGranted: () -> Unit) -> Unit) {
    val has = vm.participants.isNotEmpty()
    val n = vm.participants.size

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 20.dp)
    ) {
        Text("CLASSROOM · PICKER", style = LabelMonoStyle)
        Spacer(Modifier.height(6.dp))
        Text("Who's\nup next?", style = HLarge)
        Spacer(Modifier.height(28.dp))

        // Status strip
        val dotColor = when {
            vm.isPlaying -> GreenC
            has -> Accent
            else -> Muted
        }
        Row(
            Modifier
                .fillMaxWidth()
                .background(SurfaceC, RoundedCornerShape(12.dp))
                .border(2.dp, Ink, RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).background(dotColor, CircleShape))
                Spacer(Modifier.width(8.dp))
                Text(
                    "$n " + if (n == 1) "PERSON" else "PEOPLE",
                    fontFamily = Mono, fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold, color = Ink,
                )
            }
            vm.lastPickedNumber?.let {
                Text(
                    "LAST · #$it",
                    fontFamily = Mono, fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold, color = Muted,
                )
            }
        }
        Spacer(Modifier.height(20.dp))

        vm.error?.let { err ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(RedC, RoundedCornerShape(12.dp))
                    .border(2.dp, Ink, RoundedCornerShape(12.dp))
                    .plainClickable { vm.error = null }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text(
                    "$err · tap to dismiss",
                    fontFamily = Display, fontSize = 14.sp,
                    fontWeight = FontWeight.Medium, color = SurfaceC,
                )
            }
            Spacer(Modifier.height(16.dp))
        }

        BigButton(
            icon = "+", label = "Add participant", sub = "Record their name",
            bg = Accent, fg = SurfaceC, enabled = true,
        ) { ensureMic { vm.startRecording(null, Screen.HOME) } }
        Spacer(Modifier.height(16.dp))
        BigButton(
            icon = "◇", label = "Random", sub = "Pick anyone — repeats okay",
            bg = SurfaceC, fg = Ink, enabled = has,
        ) { vm.pickRandom() }
        Spacer(Modifier.height(16.dp))
        BigButton(
            icon = "→", label = "Next", sub = "Pick — skipping recent 3",
            bg = Ink, fg = SurfaceC, enabled = has,
        ) { vm.pickNext() }

        Spacer(Modifier.height(24.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .dashedBorder(if (has) Ink else Muted)
                .plainClickable(enabled = has) { vm.screen = Screen.LIST }
                .padding(vertical = 14.dp, horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "Manage participants ($n)",
                fontFamily = Display, fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (has) Ink else Muted,
            )
        }

        Spacer(Modifier.height(12.dp))
        HardCard(
            modifier = Modifier.fillMaxWidth(),
            background = if (has) SurfaceC else Soft,
            borderWidth = 2.dp, shadowOffset = if (has) 3.dp else 0.dp,
            cornerRadius = 12.dp, enabled = has,
            onClick = { vm.buildTeams() },
        ) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 16.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painterResource(R.drawable.ic_die),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    colorFilter = ColorFilter.tint(if (has) Ink else Muted),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Build Teams",
                    fontFamily = Display, fontSize = 14.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp,
                    color = if (has) Ink else Muted,
                )
            }
        }

        Spacer(Modifier.height(32.dp))
        Text(
            "FRESH START EVERY CLASS",
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            fontFamily = Mono, fontSize = 10.sp,
            letterSpacing = 1.5.sp, color = Muted,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun BigButton(
    icon: String,
    label: String,
    sub: String,
    bg: Color,
    fg: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val useBg = if (enabled) bg else Soft
    val useFg = if (enabled) fg else Muted
    HardCard(
        modifier = Modifier.fillMaxWidth(),
        background = useBg,
        enabled = enabled,
        onClick = onClick,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.width(44.dp), contentAlignment = Alignment.Center) {
                Text(icon, fontFamily = Display, fontSize = 36.sp, fontWeight = FontWeight.Bold, color = useFg)
            }
            Spacer(Modifier.width(18.dp))
            Column {
                Text(
                    label,
                    fontFamily = Display, fontSize = 24.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp, color = useFg,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    sub,
                    fontFamily = Display, fontSize = 13.sp,
                    fontWeight = FontWeight.Medium, color = useFg.copy(alpha = 0.75f),
                )
            }
        }
    }
}

// ─── RECORDING ─────────────────────────────────────────────────────────────

@Composable
private fun RecordingScreen(vm: PickerViewModel) {
    val phase = vm.recPhase ?: RecPhase.GET_READY
    val number = vm.recordingFor?.let { id -> vm.participants.find { it.id == id }?.number }
        ?: (vm.participants.size + 1)
    val headerLabel = if (vm.recordingFor != null) "RE-RECORD · #$number" else "NEW · #$number"

    val (phaseLabel, titleLabel, subLabel) = when (phase) {
        RecPhase.PROCESSING -> Triple("PROCESSING", "Trimming silence…", "Almost done.")
        RecPhase.RECORDING -> Triple("RECORDING", "Speak now!", "Recording exactly 1.5 seconds.")
        RecPhase.GET_READY -> Triple("GET READY", "Listen for the beep", "Speak your name right after the beep.")
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 20.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HardCard(
                borderWidth = 2.dp, shadowOffset = 3.dp, cornerRadius = 14.dp,
                onClick = { vm.cancelRecording() },
            ) {
                Text(
                    "← Cancel",
                    Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    fontFamily = Display, fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold, color = Ink,
                )
            }
            Text(headerLabel, style = LabelMonoStyle)
        }

        Spacer(Modifier.height(24.dp))
        Text(phaseLabel, style = LabelMonoStyle)
        Spacer(Modifier.height(4.dp))
        Text(titleLabel, style = HSmall)
        Spacer(Modifier.height(8.dp))
        Text(subLabel, fontFamily = Display, fontSize = 14.sp, color = Muted)

        // Visualizer — 9 bars, scrolling loudness history
        Spacer(Modifier.height(20.dp))
        Row(
            Modifier.fillMaxWidth().height(100.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.Bottom,
        ) {
            for (i in 0 until 9) {
                val target = if (phase == RecPhase.PROCESSING) 18f
                else 8f + (vm.levels.getOrElse(i) { 0f } * 92f)
                val h by animateFloatAsState(target, tween(80), label = "bar$i")
                Box(
                    Modifier
                        .width(14.dp)
                        .height(h.dp)
                        .background(
                            if (phase == RecPhase.PROCESSING) Muted.copy(alpha = 0.4f) else Ink,
                            RoundedCornerShape(4.dp),
                        )
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        val timerText = if (phase == RecPhase.RECORDING)
            String.format(Locale.US, "%.1fS LEFT", (1f - vm.recProgress) * 1.5f)
        else "— · —"
        Text(
            timerText,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            fontFamily = Mono, fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold, color = Muted, letterSpacing = 1.sp,
        )

        // Stage — progress ring + phase circle
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            Box(Modifier.size(260.dp), contentAlignment = Alignment.Center) {
                if (phase == RecPhase.RECORDING) {
                    val progress by animateFloatAsState(vm.recProgress, tween(80), label = "ring")
                    Canvas(Modifier.size(260.dp)) {
                        val stroke = 6.dp.toPx()
                        val radius = 110.dp.toPx()
                        val center = Offset(size.width / 2, size.height / 2)
                        drawCircle(Soft, radius, center, style = Stroke(stroke))
                        drawArc(
                            color = Ink,
                            startAngle = -90f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            topLeft = Offset(center.x - radius, center.y - radius),
                            size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2),
                            style = Stroke(stroke, cap = StrokeCap.Round),
                        )
                    }
                }
                PhaseCircle(phase)
            }
        }

        Text(
            "Beeps, then records 1.5s · silence will be trimmed",
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            fontFamily = Display, fontSize = 12.sp, color = Muted,
        )
    }
}

@Composable
private fun PhaseCircle(phase: RecPhase) {
    val pulse = rememberInfiniteTransition(label = "pulse")
    val scale by pulse.animateFloat(
        1f, if (phase == RecPhase.RECORDING) 1.04f else 1f,
        infiniteRepeatable(tween(550), RepeatMode.Reverse), label = "scale",
    )
    val spin by pulse.animateFloat(
        0f, 360f,
        infiniteRepeatable(tween(900, easing = LinearEasing)), label = "spin",
    )

    val bg = when (phase) {
        RecPhase.GET_READY -> Accent
        RecPhase.RECORDING -> RedC
        RecPhase.PROCESSING -> Soft
    }
    Box(Modifier.scale(if (phase == RecPhase.RECORDING) scale else 1f)) {
        HardCard(
            modifier = Modifier.size(200.dp),
            background = bg,
            borderWidth = 4.dp,
            shadowOffset = if (phase == RecPhase.PROCESSING) 0.dp else 6.dp,
            cornerRadius = 100.dp,
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                when (phase) {
                    RecPhase.GET_READY -> Text(
                        "○", fontSize = 56.sp, color = SurfaceC,
                        fontFamily = Display, fontWeight = FontWeight.ExtraBold,
                    )
                    RecPhase.RECORDING -> Text(
                        "REC", fontSize = 38.sp, color = SurfaceC,
                        fontFamily = Display, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp,
                    )
                    RecPhase.PROCESSING -> Text(
                        "◐", fontSize = 30.sp, color = Muted,
                        modifier = Modifier.rotate(spin),
                    )
                }
            }
        }
    }
}

// ─── LIST ──────────────────────────────────────────────────────────────────

@Composable
private fun ListScreen(vm: PickerViewModel, ensureMic: (onGranted: () -> Unit) -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                // Tap anywhere outside a button dismisses a pending delete-confirm
                detectTapGestures { vm.confirmDeleteId = null }
            }
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 20.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HardCard(
                    borderWidth = 2.dp, shadowOffset = 3.dp, cornerRadius = 14.dp,
                    onClick = {
                        vm.screen = Screen.HOME
                        vm.confirmDeleteId = null
                        vm.confirmClear = false
                    },
                ) {
                    Text(
                        "← Back",
                        Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        fontFamily = Display, fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold, color = Ink,
                    )
                }
                Text("${vm.participants.size} TOTAL", style = LabelMonoStyle)
            }

            Spacer(Modifier.height(24.dp))
            Text("Participants", style = HMed)
            Spacer(Modifier.height(24.dp))

            if (vm.participants.isEmpty()) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .background(SurfaceC, RoundedCornerShape(18.dp))
                        .border(3.dp, Ink, RoundedCornerShape(18.dp))
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("○", fontSize = 36.sp, color = Muted)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "No one added yet",
                            fontFamily = Display, fontSize = 16.sp,
                            fontWeight = FontWeight.Medium, color = Muted,
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    vm.participants.forEach { p ->
                        HardCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    Modifier.size(44.dp).background(Ink, RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        "#${p.number}",
                                        fontFamily = Mono, fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold, color = SurfaceC,
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "Participant ${p.number}",
                                        fontFamily = Display, fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold, color = Ink,
                                    )
                                    Text(
                                        String.format(Locale.US, "%.1fS CLIP", p.durationSec),
                                        fontFamily = Mono, fontSize = 11.sp,
                                        color = Muted, letterSpacing = 0.5.sp,
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                IconBtn("▶", Ink) { vm.preview(p.id) }
                                Spacer(Modifier.width(8.dp))
                                IconBtn("↻", Ink) { ensureMic { vm.startRecording(p.id, Screen.LIST) } }
                                Spacer(Modifier.width(8.dp))
                                if (vm.confirmDeleteId == p.id) {
                                    HardCard(
                                        borderWidth = 2.dp, shadowOffset = 3.dp, cornerRadius = 12.dp,
                                        background = RedC,
                                        onClick = { vm.deleteParticipant(p.id) },
                                    ) {
                                        Box(
                                            Modifier.height(40.dp).padding(horizontal = 12.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                "SURE?",
                                                fontFamily = Display, fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.5.sp, color = SurfaceC,
                                            )
                                        }
                                    }
                                } else {
                                    IconBtn("✕", RedC) { vm.confirmDeleteId = p.id }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(28.dp))
                if (vm.confirmClear) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.weight(1f)) {
                            HardCard(
                                modifier = Modifier.fillMaxWidth(),
                                background = RedC, cornerRadius = 14.dp,
                                onClick = { vm.clearAll() },
                            ) {
                                Text(
                                    "YES, CLEAR ALL",
                                    Modifier.fillMaxWidth().padding(vertical = 14.dp),
                                    textAlign = TextAlign.Center,
                                    fontFamily = Display, fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp, color = SurfaceC,
                                )
                            }
                        }
                        Box(Modifier.weight(1f)) {
                            HardCard(
                                modifier = Modifier.fillMaxWidth(),
                                background = SurfaceC, cornerRadius = 14.dp,
                                onClick = { vm.confirmClear = false },
                            ) {
                                Text(
                                    "Cancel",
                                    Modifier.fillMaxWidth().padding(vertical = 14.dp),
                                    textAlign = TextAlign.Center,
                                    fontFamily = Display, fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold, color = Ink,
                                )
                            }
                        }
                    }
                } else {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .dashedBorder(RedC)
                            .plainClickable { vm.confirmClear = true }
                            .padding(vertical = 12.dp, horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "Clear all participants",
                            fontFamily = Display, fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold, color = RedC,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IconBtn(glyph: String, tint: Color, onClick: () -> Unit) {
    HardCard(
        modifier = Modifier.size(40.dp),
        borderWidth = 2.dp, shadowOffset = 3.dp, cornerRadius = 12.dp,
        onClick = onClick,
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(glyph, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = tint)
        }
    }
}

// ─── GROUPS ────────────────────────────────────────────────────────────────

@Composable
private fun GroupsScreen(vm: PickerViewModel) {
    val groups = vm.groups ?: emptyList()
    val groupColors = listOf(Accent, GreenC, Ink)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 20.dp)
    ) {
        Text("RANDOM · TEAMS", style = LabelMonoStyle)
        Spacer(Modifier.height(6.dp))
        Text("Teams", style = HLarge)
        Spacer(Modifier.height(20.dp))
        Text(
            "Tap a group to hear its members. Tap again to replay.",
            fontFamily = Display, fontSize = 13.sp, color = Muted,
        )
        Spacer(Modifier.height(20.dp))

        groups.forEachIndexed { idx, group ->
            val playing = vm.playingGroup == idx
            val pulse = rememberInfiniteTransition(label = "group$idx")
            val scale by pulse.animateFloat(
                1f, if (playing) 1.02f else 1f,
                infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "gscale$idx",
            )
            Box(Modifier.scale(if (playing) scale else 1f)) {
                BigButton(
                    icon = "${idx + 1}",
                    label = "Group ${idx + 1}",
                    sub = "${group.size} " + (if (group.size == 1) "member" else "members") + " · tap to hear names",
                    bg = groupColors[idx % groupColors.size],
                    fg = SurfaceC,
                    enabled = true,
                ) { vm.playGroup(idx) }
            }
            Spacer(Modifier.height(16.dp))
        }

        Spacer(Modifier.height(16.dp))
        HardCard(
            modifier = Modifier.fillMaxWidth(),
            borderWidth = 2.dp, shadowOffset = 3.dp, cornerRadius = 12.dp,
            onClick = { vm.backFromGroups() },
        ) {
            Text(
                "← Back",
                Modifier.fillMaxWidth().padding(vertical = 14.dp),
                textAlign = TextAlign.Center,
                fontFamily = Display, fontSize = 14.sp,
                fontWeight = FontWeight.Bold, color = Ink,
            )
        }
    }
}
