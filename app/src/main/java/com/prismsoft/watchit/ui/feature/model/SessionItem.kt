package com.prismsoft.watchit.ui.feature.model

import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.vector.ImageVector
import java.util.UUID

@Stable
data class SessionItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val durationMillis: Long,
    val durationDisplay: String,
    val icon: ImageVector,
)