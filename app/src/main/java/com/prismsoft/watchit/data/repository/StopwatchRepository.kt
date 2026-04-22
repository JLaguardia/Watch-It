package com.prismsoft.watchit.data.repository

import com.prismsoft.watchit.data.local.SessionDao
import com.prismsoft.watchit.data.local.SessionEntity
import com.prismsoft.watchit.ui.feature.model.SessionItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Pause
import java.util.Locale

@Singleton
class StopwatchRepository @Inject constructor(
    private val sessionDao: SessionDao
) {
    val allSessions: Flow<List<SessionItem>> = sessionDao.getAllSessions().map { entities ->
        entities.map { it.toDomain() }
    }

    suspend fun saveSessions(sessions: List<SessionItem>) {
        sessionDao.updateAllSessions(sessions.mapIndexed { index, session ->
            session.toEntity(index)
        })
    }

    private fun SessionEntity.toDomain() = SessionItem(
        id = id,
        name = name,
        durationMillis = durationMillis,
        durationDisplay = durationMillis.toStopwatchTime(),
        icon = Icons.Default.Pause
    )

    private fun SessionItem.toEntity(index: Int) = SessionEntity(
        id = id,
        name = name,
        durationMillis = durationMillis,
        orderIndex = index
    )

    private fun Long.toStopwatchTime(): String {
        val totalSeconds = (this / 1000).coerceAtLeast(0)
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
    }
}
