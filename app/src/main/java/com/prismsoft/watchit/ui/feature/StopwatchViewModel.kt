package com.prismsoft.watchit.ui.feature

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Pause
import androidx.lifecycle.viewModelScope
import com.prismsoft.watchit.data.repository.StopwatchRepository
import com.prismsoft.watchit.ui.common.BaseViewModel
import com.prismsoft.watchit.data.ble.BleManager
import com.prismsoft.watchit.ui.feature.model.ActiveSessionStatus
import com.prismsoft.watchit.ui.feature.model.SessionItem
import com.prismsoft.watchit.ui.feature.model.StopwatchDialog
import com.prismsoft.watchit.ui.feature.model.StopwatchEvent
import com.prismsoft.watchit.ui.feature.model.StopwatchIntent
import com.prismsoft.watchit.ui.feature.model.StopwatchState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class StopwatchViewModel @Inject constructor(
    private val repository: StopwatchRepository,
    private val bleManager: BleManager
) : BaseViewModel<StopwatchState, StopwatchIntent, StopwatchEvent>(StopwatchState()) {

    private var timerJob: Job? = null
    private var currentSessionIndex = 0
    private var remainingTimeMillis = 0L
    private var isRunning = false

    init {
        viewModelScope.launch {
            repository.allSessions.collect { sessions ->
                updateState {
                    if (activeSession == null && sessions.isNotEmpty()) {
                        remainingTimeMillis = sessions[0].durationMillis
                        copy(
                            activeSession = sessions[0],
                            allSessions = sessions,
                            timeLeft = remainingTimeMillis.toStopwatchTime()
                        )
                    } else {
                        copy(allSessions = sessions)
                    }
                }
            }
        }

        viewModelScope.launch {
            bleManager.isScanning
                .combine(
                    bleManager.discoveredDevices,
                    ::Pair
                )
                .combine(bleManager.heartRate) { (scanning, devices), hr ->
                    scanning to devices to hr
                }
                .collect { (scanning, devices, hr) ->
                    updateState { copy(isScanning = scanning) }
                }

        }
    }

    override fun onCleared() {
        super.onCleared()
        bleManager.close()
    }

    infix fun <A, B, C> Pair<A, B>.to(third: C) = Triple(
        first,
        second,
        third
    )


    override fun handleIntent(intent: StopwatchIntent) {
        when (intent) {
            is StopwatchIntent.TogglePlay -> toggleTimer()
            is StopwatchIntent.Cancel -> resetSession()
            is StopwatchIntent.AddTimer -> addNewTimer(intent)
            is StopwatchIntent.EditTimer -> editTimer(intent)
            is StopwatchIntent.DeleteSession -> deleteSession(intent.id)
            is StopwatchIntent.MoveSession -> moveSession(
                intent.fromIndex,
                intent.toIndex
            )

            is StopwatchIntent.OpenAddTimer -> updateState {
                copy(activeDialog = StopwatchDialog.AddTimer)
            }

            is StopwatchIntent.OpenEditTimer -> updateState {
                copy(activeDialog = StopwatchDialog.EditTimer(intent.session))
            }

            is StopwatchIntent.OpenDeleteConfirmation -> updateState {
                copy(activeDialog = StopwatchDialog.DeleteConfirmation(intent.session))
            }

            is StopwatchIntent.DismissDialog -> {
                bleManager.stopScan()
                updateState {
                    copy(
                        activeDialog = null,
                        isScanning = false
                    )
                }
            }

            is StopwatchIntent.ConnectWhoop -> {
                bleManager.stopScan()
                bleManager.connect(intent.address)
                updateState {
                    copy(
                        activeDialog = null,
                        isScanning = false
                    )
                }
            }

            is StopwatchIntent.StartBleScan -> {
                updateState { copy(activeDialog = StopwatchDialog.BleDevicePicker) }
                bleManager.startScan()
                viewModelScope.launch {
                    delay(10000)
                    if (state.value.activeDialog == StopwatchDialog.BleDevicePicker) {
                        bleManager.stopScan()
                    }
                }
            }

            is StopwatchIntent.RequestBlePermissions -> {
                // This intent is used to signal that permissions are needed, 
                // but the actual request is handled in the UI layer.
            }
        }
    }

    private fun toggleTimer() {
        if (getCurrentState().activeSessionStatus == ActiveSessionStatus.RUNNING) {
            pauseTimer()
        } else {
            startTimer()
        }
    }

    private fun deleteSession(id: String) {
        val indexToDelete = state.value.allSessions.indexOfFirst { it.id == id }
        if (indexToDelete == -1) return

        val updatedList = state.value.allSessions.filter { it.id != id }

        viewModelScope.launch {
            repository.saveSessions(updatedList)
        }

        // If we deleted the active session, reset or move to next
        if (state.value.activeSession?.id == id) {
            resetSession()
        } else {
            if (indexToDelete < currentSessionIndex) {
                currentSessionIndex--
            }
            updateState {
                copy(
                    allSessions = updatedList,
                    activeDialog = null
                )
            }
        }
    }

    private fun editTimer(intent: StopwatchIntent.EditTimer) {
        val duration = intent.minutes * 60_000L + intent.seconds * 1000L
        val updatedList = state.value.allSessions.map { session ->
            if (session.id == intent.id) {
                session.copy(
                    name = intent.name,
                    durationMillis = duration,
                    durationDisplay = duration.toStopwatchTime()
                )
            } else {
                session
            }
        }

        updateState {
            copy(
                allSessions = updatedList,
                activeDialog = null
            )
        }
        viewModelScope.launch {
            repository.saveSessions(updatedList)
        }

        // If active session was edited, update display and remaining time
        if (state.value.activeSession?.id == intent.id) {
            if (!isRunning) {
                remainingTimeMillis = duration
            }
            updateState {
                val updatedActive = updatedList.find { it.id == intent.id }
                copy(
                    activeSession = updatedActive,
                    timeLeft = if (!isRunning) duration.toStopwatchTime() else timeLeft
                )
            }
        }
    }

    private fun moveSession(fromIndex: Int, toIndex: Int) {
        val currentList = getCurrentState().allSessions.toMutableList()
        if (fromIndex !in currentList.indices || toIndex !in currentList.indices) return

        val item = currentList.removeAt(fromIndex)
        currentList.add(
            toIndex,
            item
        )

        // 1. Optimistic Update (Immediate UI response)
        updateState { copy(allSessions = currentList) }

        // 2. Persist in background
        viewModelScope.launch {
            repository.saveSessions(currentList)
        }

        // Adjust currentSessionIndex if needed
        when (currentSessionIndex) {
            fromIndex -> {
                currentSessionIndex = toIndex
            }

            in (fromIndex + 1)..toIndex -> {
                currentSessionIndex--
            }

            in toIndex..<fromIndex -> {
                currentSessionIndex++
            }
        }
    }

    private fun addNewTimer(intent: StopwatchIntent.AddTimer) {
        val duration = intent.minutes * 60_000L + intent.seconds * 1000L
        val baseName = intent.name.ifBlank { "Iteration" }

        val newSessions = List(intent.count) { i ->
            val finalName = if (intent.count > 1) "$baseName ${i + 1}" else baseName
            SessionItem(
                name = finalName,
                durationMillis = duration,
                durationDisplay = duration.toStopwatchTime(),
                icon = Icons.Default.Pause
            )
        }

        viewModelScope.launch {
            val updatedList = state.value.allSessions + newSessions
            repository.saveSessions(updatedList)
            updateState { copy(activeDialog = null) }
        }
    }

    private fun startTimer() {
        if (isRunning || state.value.allSessions.isEmpty()) return

        // If we were at the end, reset before starting
        if (currentSessionIndex >= state.value.allSessions.size) {
            resetSession()
        }

        isRunning = true
        updateState {
            val sessions = allSessions.mapIndexed { index, item ->
                if (index == currentSessionIndex) {
                    item.copy(icon = Icons.Default.FastForward)
                } else if (index < currentSessionIndex) {
                    item.copy(icon = Icons.Default.Done)
                } else {
                    item.copy(icon = Icons.Default.Pause)
                }
            }
            copy(
                allSessions = sessions,
                activeSession = sessions.getOrNull(currentSessionIndex),
                activeSessionStatus = ActiveSessionStatus.RUNNING,
                activeDialog = null
            )
        }
        timerJob = viewModelScope.launch {
            while (isRunning && currentSessionIndex < state.value.allSessions.size) {
                if (remainingTimeMillis <= 0) {
                    moveToNextSegment()
                    if (!isRunning) break
                }

                delay(100)
                remainingTimeMillis -= 100
                updateState { copy(timeLeft = remainingTimeMillis.toStopwatchTime()) }
            }
        }
    }

    private fun pauseTimer() {
        isRunning = false
        updateState { copy(activeSessionStatus = ActiveSessionStatus.PAUSED) }
        timerJob?.cancel()
    }

    private fun resetSession() {
        pauseTimer()
        currentSessionIndex = 0
        updateState {
            if (allSessions.isNotEmpty()) {
                val firstSession = allSessions[0]
                remainingTimeMillis = firstSession.durationMillis
                copy(
                    activeSession = firstSession,
                    timeLeft = remainingTimeMillis.toStopwatchTime(),
                    allSessions = allSessions.map { it.copy(icon = Icons.Default.Pause) },
                    activeSessionStatus = ActiveSessionStatus.STOPPED,
                )
            } else {
                remainingTimeMillis = 0
                copy(
                    activeSession = null,
                    timeLeft = "00:00",
                    activeSessionStatus = ActiveSessionStatus.STOPPED,
                )
            }
        }
    }

    private fun moveToNextSegment() {
        val sessions = state.value.allSessions
        val prevSessionIndex = currentSessionIndex
        val nextSession = if (++currentSessionIndex < sessions.size) {
            sessions[currentSessionIndex]
        } else {
            null
        }
        // Mark current session as done
        updateState {
            val updatedSessions = allSessions.mapIndexed { index, session ->
                when (index) {
                    prevSessionIndex -> session.copy(icon = Icons.Default.Done)
                    currentSessionIndex -> session.copy(icon = Icons.Default.FastForward)
                    else -> session
                }
            }
            copy(allSessions = updatedSessions)
        }

        viewModelScope.launch {
            sendEvent(StopwatchEvent.TimerFinish)
        }

        nextSession?.let { nextSession ->
            remainingTimeMillis = nextSession.durationMillis
            updateState {
                copy(
                    activeSession = nextSession,
                    timeLeft = remainingTimeMillis.toStopwatchTime()
                )
            }
        } ?: run {
            isRunning = false
            updateState {
                copy(
                    timeLeft = "DONE",
                    activeSessionStatus = ActiveSessionStatus.STOPPED,
                    activeDialog = StopwatchDialog.SessionFinished
                )
            }
            viewModelScope.launch {
                sendEvent(StopwatchEvent.AllSessionsFinished)
            }
        }
    }

    private fun Long.toStopwatchTime(): String {
        val totalSeconds = (this / 1000).coerceAtLeast(0)
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format(
            Locale.getDefault(),
            "%02d:%02d",
            minutes,
            seconds
        )
    }
}
