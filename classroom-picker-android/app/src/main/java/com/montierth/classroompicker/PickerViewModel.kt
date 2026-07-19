package com.montierth.classroompicker

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.min

enum class Screen { HOME, RECORDING, LIST, GROUPS }
enum class RecPhase { GET_READY, RECORDING, PROCESSING }

class Participant(
    val id: Int,
    val number: Int,
    val samples: ShortArray,
    val durationSec: Float,
) {
    fun withNumber(n: Int) = Participant(id, n, samples, durationSec)
    fun withAudio(s: ShortArray, d: Float) = Participant(id, number, s, d)
}

class PickerViewModel : ViewModel() {

    private val audio = AudioEngine()
    private var nextId = 0

    var screen by mutableStateOf(Screen.HOME)
    var participants by mutableStateOf(listOf<Participant>())
    var recentlyPicked by mutableStateOf(listOf<Int>())
    var lastPickedNumber by mutableStateOf<Int?>(null)
    var isPlaying by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var confirmClear by mutableStateOf(false)
    var confirmDeleteId by mutableStateOf<Int?>(null)
    var groups by mutableStateOf<List<List<Int>>?>(null)
    var playingGroup by mutableStateOf<Int?>(null)

    var recPhase by mutableStateOf<RecPhase?>(null)
    var recordingFor by mutableStateOf<Int?>(null)
    var recProgress by mutableStateOf(0f)

    /** Scrolling loudness history — 9 bars, newest on the right. */
    val levels = mutableStateListOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)

    private var fromScreen = Screen.HOME
    private var recJob: Job? = null
    private var playJob: Job? = null
    private var groupJob: Job? = null

    // ── Recording ──────────────────────────────────────────────────────────

    fun startRecording(existingId: Int?, from: Screen) {
        stopAllPlayback()
        error = null
        recordingFor = existingId
        fromScreen = from
        recPhase = RecPhase.GET_READY
        recProgress = 0f
        for (i in levels.indices) levels[i] = 0f
        screen = Screen.RECORDING

        recJob = viewModelScope.launch {
            try {
                audio.playBeep()
                ensureActive()
                recPhase = RecPhase.RECORDING
                val raw = audio.record(RECORDING_MS) { level, progress ->
                    for (i in 0 until levels.size - 1) levels[i] = levels[i + 1]
                    levels[levels.size - 1] = level
                    recProgress = progress
                }
                ensureActive()
                recPhase = RecPhase.PROCESSING
                val trimmed = withContext(Dispatchers.Default) { audio.trimSilence(raw) }
                val durationSec = trimmed.size.toFloat() / SAMPLE_RATE
                if (existingId != null) {
                    participants = participants.map {
                        if (it.id == existingId) it.withAudio(trimmed, durationSec) else it
                    }
                } else {
                    participants = participants +
                        Participant(++nextId, participants.size + 1, trimmed, durationSec)
                    // Adding a new participant invalidates existing teams
                    groups = null
                }
                finishRecording()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = "Could not record audio. Please check that the microphone is available and try again."
                finishRecording()
            }
        }
    }

    fun cancelRecording() {
        recJob?.cancel()
        recJob = null
        audio.stopPlayback()
        finishRecording()
    }

    private fun finishRecording() {
        recPhase = null
        recordingFor = null
        screen = fromScreen
    }

    fun onMicDenied() {
        error = "Microphone access was blocked. Please allow microphone access and try again."
        recPhase = null
        screen = Screen.HOME
    }

    // ── Picking & playback ─────────────────────────────────────────────────

    fun pickRandom() {
        val list = participants
        if (list.isEmpty()) return
        val p = list.random()
        playParticipant(p, setLast = true)
        recentlyPicked = (listOf(p.id) + recentlyPicked).take(3)
    }

    fun pickNext() {
        val list = participants
        if (list.isEmpty()) return
        var avoidCount = min(recentlyPicked.size, 3)
        var pool = listOf<Participant>()
        while (avoidCount >= 0) {
            val avoid = recentlyPicked.take(avoidCount).toSet()
            pool = list.filter { it.id !in avoid }
            if (pool.isNotEmpty()) break
            avoidCount--
        }
        if (pool.isEmpty()) return
        val p = pool.random()
        playParticipant(p, setLast = true)
        recentlyPicked = (listOf(p.id) + recentlyPicked).take(3)
    }

    fun preview(id: Int) {
        participants.find { it.id == id }?.let { playParticipant(it, setLast = false) }
    }

    private fun playParticipant(p: Participant, setLast: Boolean) {
        groupJob?.cancel()
        playingGroup = null
        playJob?.cancel()
        if (setLast) lastPickedNumber = p.number
        var job: Job? = null
        job = viewModelScope.launch {
            isPlaying = true
            try {
                audio.play(p.samples)
            } finally {
                if (playJob === job) isPlaying = false
            }
        }
        playJob = job
    }

    // ── Participant management ─────────────────────────────────────────────

    fun deleteParticipant(id: Int) {
        participants = participants
            .filter { it.id != id }
            .mapIndexed { i, p -> p.withNumber(i + 1) }
        recentlyPicked = recentlyPicked.filter { it != id }
        confirmDeleteId = null
        // Any existing teams are now stale
        groups = null
    }

    fun clearAll() {
        stopAllPlayback()
        participants = emptyList()
        recentlyPicked = emptyList()
        lastPickedNumber = null
        confirmClear = false
        groups = null
    }

    // ── Teams ──────────────────────────────────────────────────────────────

    fun buildTeams() {
        if (participants.isEmpty()) return
        stopAllPlayback()
        val numGroups = min(3, participants.size)
        val shuffled = participants.shuffled()
        val built = List(numGroups) { mutableListOf<Int>() }
        shuffled.forEachIndexed { i, p -> built[i % numGroups].add(p.id) }
        groups = built.map { it.toList() }
        screen = Screen.GROUPS
    }

    fun playGroup(idx: Int) {
        playJob?.cancel()
        isPlaying = false
        groupJob?.cancel()
        val ids = groups?.getOrNull(idx) ?: return
        if (ids.isEmpty()) return
        var job: Job? = null
        job = viewModelScope.launch {
            playingGroup = idx
            try {
                for ((i, pid) in ids.withIndex()) {
                    val p = participants.find { it.id == pid } ?: continue
                    audio.play(p.samples)
                    if (i < ids.size - 1) delay(GROUP_GAP_MS)
                }
            } finally {
                if (groupJob === job) playingGroup = null
            }
        }
        groupJob = job
    }

    fun backFromGroups() {
        groupJob?.cancel()
        playingGroup = null
        audio.stopPlayback()
        screen = Screen.HOME
    }

    fun stopAllPlayback() {
        playJob?.cancel()
        groupJob?.cancel()
        isPlaying = false
        playingGroup = null
        audio.stopPlayback()
    }

    override fun onCleared() {
        stopAllPlayback()
    }
}
