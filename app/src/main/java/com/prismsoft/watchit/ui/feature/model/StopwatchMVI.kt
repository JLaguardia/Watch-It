package com.prismsoft.watchit.ui.feature.model

import com.prismsoft.watchit.ui.common.ActiveDialog
import com.prismsoft.watchit.ui.common.Event
import com.prismsoft.watchit.ui.common.Intent
import com.prismsoft.watchit.ui.common.State

sealed class StopwatchIntent : Intent {
    data object TogglePlay : StopwatchIntent()
    data object Cancel : StopwatchIntent()
    data object OpenAddTimer : StopwatchIntent()
    data object DismissDialog : StopwatchIntent()
    data class AddTimer(
        val minutes: Int,
        val seconds: Int,
        val name: String,
        val count: Int = 1
    ) : StopwatchIntent()

    data class EditTimer(
        val id: String,
        val minutes: Int,
        val seconds: Int,
        val name: String
    ) : StopwatchIntent()

    data class DeleteSession(val id: String) : StopwatchIntent()
    data class OpenEditTimer(val session: SessionItem) : StopwatchIntent()
    data class OpenDeleteConfirmation(val session: SessionItem) : StopwatchIntent()
    data class MoveSession(val fromIndex: Int, val toIndex: Int) : StopwatchIntent()
    data class ConnectWhoop(val address: String) : StopwatchIntent()
    data object StartBleScan : StopwatchIntent()
    data object RequestBlePermissions : StopwatchIntent()
}

sealed class StopwatchEvent : Event {
    data object TimerFinish : StopwatchEvent()
    data object AllSessionsFinished : StopwatchEvent()
}

sealed class StopwatchDialog : ActiveDialog {
    data object AddTimer : StopwatchDialog()
    data class EditTimer(val session: SessionItem) : StopwatchDialog()
    data class DeleteConfirmation(val session: SessionItem) : StopwatchDialog()
    data object SessionFinished : StopwatchDialog()
    data object BleDevicePicker : StopwatchDialog()
}

data class StopwatchState(
    val activeSession: SessionItem? = null,
    val timeLeft: String = "---",
    val allSessions: List<SessionItem> = emptyList(),
    val activeSessionStatus: ActiveSessionStatus = ActiveSessionStatus.STOPPED,
    val activeDialog: StopwatchDialog? = null,
    val heartRate: Int? = null,
    val discoveredDevices: List<BleDevice> = emptyList(),
    val isScanning: Boolean = false
) : State

data class BleDevice(
    val name: String,
    val address: String
)

enum class ActiveSessionStatus {
    STOPPED, RUNNING, PAUSED
}