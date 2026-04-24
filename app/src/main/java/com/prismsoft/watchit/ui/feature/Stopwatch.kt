package com.prismsoft.watchit.ui.feature

import android.Manifest
import android.content.res.Configuration
import android.media.RingtoneManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.style.TextDecoration
import com.prismsoft.watchit.ui.feature.StopwatchViewModel
import com.prismsoft.watchit.ui.feature.model.BleDevice
import com.prismsoft.watchit.ui.feature.model.StopwatchDialog
import com.prismsoft.watchit.ui.feature.model.StopwatchEvent
import com.prismsoft.watchit.ui.feature.model.StopwatchIntent
import com.prismsoft.watchit.ui.feature.model.StopwatchState
import com.prismsoft.watchit.ui.feature.model.ActiveSessionStatus
import com.prismsoft.watchit.ui.feature.model.SessionItem
import com.prismsoft.watchit.ui.theme.WatchItTheme
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.roundToInt

@Composable
fun Stopwatch(
    modifier: Modifier = Modifier,
    viewModel: StopwatchViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.entries.all { it.value }
        if (allGranted) {
            viewModel.handleIntent(StopwatchIntent.StartBleScan)
        }
    }

    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = false
        }
    }

    LaunchedEffect(Unit) {
        viewModel.event.collectLatest { event ->
            when (event) {
                is StopwatchEvent.TimerFinish -> {
                    try {
                        val notification =
                            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                        val r = RingtoneManager.getRingtone(
                            context,
                            notification
                        )
                        r.play()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                is StopwatchEvent.AllSessionsFinished -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            }
        }
    }

    when (val dialog = state.activeDialog) {
        is StopwatchDialog.AddTimer -> {
            TimerForm(
                onSave = { minute, second, name, quantity ->
                    viewModel.handleIntent(
                        StopwatchIntent.AddTimer(
                            minute,
                            second,
                            name,
                            quantity
                        )
                    )
                },
                onCancel = { viewModel.handleIntent(StopwatchIntent.DismissDialog) },
                modifier = modifier
            )
        }

        is StopwatchDialog.EditTimer -> {
            TimerForm(
                initialSession = dialog.session,
                onSave = { minute, second, name, _ ->
                    viewModel.handleIntent(
                        StopwatchIntent.EditTimer(
                            dialog.session.id,
                            minute,
                            second,
                            name
                        )
                    )
                },
                onCancel = { viewModel.handleIntent(StopwatchIntent.DismissDialog) },
                modifier = modifier
            )
        }

        is StopwatchDialog.DeleteConfirmation -> {
            AlertDialog(
                onDismissRequest = { viewModel.handleIntent(StopwatchIntent.DismissDialog) },
                title = { Text("Delete Timer") },
                text = { Text("Are you sure you want to delete \"${dialog.session.name}\"?") },
                confirmButton = {
                    TextButton(
                        onClick = { viewModel.handleIntent(StopwatchIntent.DeleteSession(dialog.session.id)) }
                    ) {
                        Text(
                            "Delete",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.handleIntent(StopwatchIntent.DismissDialog) }) {
                        Text("Cancel")
                    }
                }
            )
        }

        is StopwatchDialog.SessionFinished -> {
            AlertDialog(
                onDismissRequest = { viewModel.handleIntent(StopwatchIntent.DismissDialog) },
                title = { Text("Session Complete!") },
                text = { Text("All timers have finished.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.handleIntent(StopwatchIntent.Cancel) // Resets the list
                            viewModel.handleIntent(StopwatchIntent.DismissDialog)
                        }
                    ) {
                        Text("Restart")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.handleIntent(StopwatchIntent.DismissDialog) }) {
                        Text("Close")
                    }
                }
            )
        }

        is StopwatchDialog.BleDevicePicker -> {
            BleDevicePickerDialog(
                devices = state.discoveredDevices,
                isScanning = state.isScanning,
                onDeviceSelected = { device -> viewModel.handleIntent(StopwatchIntent.ConnectWhoop(device.address)) },
                onDismiss = { viewModel.handleIntent(StopwatchIntent.DismissDialog) }
            )
        }

        null -> {
            if (state.allSessions.isEmpty()) {
                TimerForm(
                    onSave = { minute, second, name, quantity ->
                        viewModel.handleIntent(
                            StopwatchIntent.AddTimer(
                                minutes = minute,
                                seconds = second,
                                name = name,
                                count = quantity
                            )
                        )
                    },
                    onCancel = { /* No-op if empty */ },
                    showCancel = false,
                    modifier = modifier
                )
            } else {
                Scaffold(
                    floatingActionButton = {
                        if (state.activeSessionStatus == ActiveSessionStatus.STOPPED) {
                            FloatingActionButton(
                                onClick = { viewModel.handleIntent(StopwatchIntent.OpenAddTimer) }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add"
                                )
                            }
                        }
                    }
                ) { padding ->
                    StopwatchContent(
                        state = state,
                        onToggle = { viewModel.handleIntent(StopwatchIntent.TogglePlay) },
                        onReset = { viewModel.handleIntent(StopwatchIntent.Cancel) },
                        onMove = { from, to ->
                            viewModel.handleIntent(
                                StopwatchIntent.MoveSession(
                                    from,
                                    to
                                )
                            )
                        },
                        onEdit = { viewModel.handleIntent(StopwatchIntent.OpenEditTimer(it)) },
                        onDelete = { viewModel.handleIntent(StopwatchIntent.OpenDeleteConfirmation(it)) },
                        onIntent = { viewModel.handleIntent(it) },
                        onRequestPermissions = {
                            val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                arrayOf(
                                    Manifest.permission.BLUETOOTH_SCAN,
                                    Manifest.permission.BLUETOOTH_CONNECT
                                )
                            } else {
                                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
                            }
                            permissionLauncher.launch(permissions)
                        },
                        modifier = modifier.padding(padding)
                    )
                }
            }
        }
    }
}

@Composable
fun BleDevicePickerDialog(
    devices: List<BleDevice>,
    isScanning: Boolean,
    onDeviceSelected: (BleDevice) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isScanning) "Searching for WHOOP..." else "Select Device") },
        text = {
            if (devices.isEmpty()) {
                Text(if (isScanning) "Scanning..." else "No devices found.")
            } else {
                LazyColumn {
                    items(devices) { device ->
                        TextButton(
                            onClick = { onDeviceSelected(device) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.fillMaxWidth()) {
                                Text(device.name, style = MaterialTheme.typography.bodyLarge)
                                Text(device.address, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun StopwatchContent(
    state: StopwatchState,
    onToggle: () -> Unit,
    onReset: () -> Unit,
    onMove: (Int, Int) -> Unit,
    onEdit: (SessionItem) -> Unit,
    onDelete: (SessionItem) -> Unit,
    onIntent: (StopwatchIntent) -> Unit = {},
    onRequestPermissions: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    if (isLandscape) {
        LandscapeStopwatchContent(
            state = state,
            onToggle = onToggle,
            onReset = onReset,
            onMove = onMove,
            onEdit = onEdit,
            onDelete = onDelete,
            onIntent = onIntent,
            onRequestPermissions = onRequestPermissions,
            modifier = modifier
        )
    } else {
        PortraitStopwatchContent(
            state = state,
            onToggle = onToggle,
            onReset = onReset,
            onMove = onMove,
            onEdit = onEdit,
            onDelete = onDelete,
            onIntent = onIntent,
            onRequestPermissions = onRequestPermissions,
            modifier = modifier
        )
    }
}

@Composable
fun PortraitStopwatchContent(
    state: StopwatchState,
    onToggle: () -> Unit,
    onReset: () -> Unit,
    onMove: (Int, Int) -> Unit,
    onEdit: (SessionItem) -> Unit,
    onDelete: (SessionItem) -> Unit,
    onIntent: (StopwatchIntent) -> Unit = {},
    onRequestPermissions: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (state.heartRate != null) {
                HeartRateHeader(heartRate = state.heartRate)
            } else {
                TextButton(onClick = onRequestPermissions) {
                    Text(
                        text = "Heartbeat Bluetooth",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.titleLarge,
                        textDecoration = TextDecoration.Underline
                    )
                }
                Text(
                    text = state.activeSession?.name ?: "---",
                    style = MaterialTheme.typography.displayMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                )
            }
            TimerDisplay(
                state = state,
                onToggle = onToggle,
                onReset = onReset
            )
        }

        HorizontalDivider()

        SessionList(
            state = state,
            onMove = onMove,
            onEdit = onEdit,
            onDelete = onDelete,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun LandscapeStopwatchContent(
    state: StopwatchState,
    onToggle: () -> Unit,
    onReset: () -> Unit,
    onMove: (Int, Int) -> Unit,
    onEdit: (SessionItem) -> Unit,
    onDelete: (SessionItem) -> Unit,
    onIntent: (StopwatchIntent) -> Unit = {},
    onRequestPermissions: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (state.heartRate != null) {
                HeartRateHeader(heartRate = state.heartRate, isLandscape = true)
            } else {
                TextButton(onClick = onRequestPermissions) {
                    Text("CONNECT WHOOP", color = MaterialTheme.colorScheme.primary)
                }
                Text(
                    text = state.activeSession?.name ?: "---",
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            TimerDisplay(
                state = state,
                onToggle = onToggle,
                onReset = onReset
            )
        }

        VerticalDivider()

        SessionList(
            state = state,
            onMove = onMove,
            onEdit = onEdit,
            onDelete = onDelete,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun HeartRateHeader(
    heartRate: Int,
    isLandscape: Boolean = false
) {
    val infiniteTransition = rememberInfiniteTransition(label = "heartBeat")
    val beatDuration = (60000 / heartRate) / 2
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = beatDuration, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (isLandscape) 8.dp else 24.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Favorite,
            contentDescription = "Heart Rate",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .size(if (isLandscape) 24.dp else 32.dp)
                .graphicsLayer(scaleX = scale, scaleY = scale)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "$heartRate BPM",
            style = if (isLandscape) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun TimerDisplay(
    state: StopwatchState,
    onToggle: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .size(
                width = 250.dp,
                height = 150.dp
            )
            .background(MaterialTheme.colorScheme.surfaceVariant),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {

        Text(
            modifier = Modifier
                .weight(1f)
                .padding(top = 25.dp)
                .wrapContentHeight(),
            text = state.timeLeft,
            style = MaterialTheme.typography.displayLarge.copy(
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.primary
        )

        Row(
            modifier = Modifier.padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggle,
            ) {
                Icon(
                    imageVector =
                    if (state.activeSessionStatus != ActiveSessionStatus.STOPPED)
                        Icons.Default.Pause
                    else Icons.Default.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            IconButton(
                onClick = onReset,
            ) {
                Icon(
                    Icons.Default.Restore,
                    contentDescription = "Reset",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun SessionList(
    state: StopwatchState,
    onMove: (Int, Int) -> Unit,
    onEdit: (SessionItem) -> Unit,
    onDelete: (SessionItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current

    LazyColumn(modifier = modifier) {
        itemsIndexed(
            state.allSessions,
            key = { _, item -> item.id }) { index, item ->
            var dragOffsetY by remember { mutableFloatStateOf(0f) }
            val isDragging = dragOffsetY != 0f

            val currentIndex by rememberUpdatedState(index)
            val currentOnMove by rememberUpdatedState(onMove)
            val currentTotalSessions by rememberUpdatedState(state.allSessions.size)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem()
                    .graphicsLayer { alpha = if (isDragging) 0.5f else 1f }
                    .padding(
                        horizontal = 16.dp,
                        vertical = 8.dp
                    ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.activeSessionStatus != ActiveSessionStatus.STOPPED) {
                    Box(
                        modifier = Modifier.size(40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = "Status",
                            tint = when (item.icon) {
                                Icons.Default.Done -> MaterialTheme.colorScheme.secondary
                                Icons.Default.FastForward -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.outline
                            }
                        )
                    }
                } else {
                    IconButton(
                        onClick = { onDelete(item) },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete"
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 4.dp)
                        .pointerInput(item.id) {
                            detectTapGestures(
                                onTap = {
                                    if (state.activeSessionStatus == ActiveSessionStatus.STOPPED) {
                                        onEdit(item)
                                    }
                                }
                            )
                        }
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = item.durationDisplay,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                if (state.activeSessionStatus == ActiveSessionStatus.STOPPED) {
                    Icon(
                        imageVector = Icons.Default.DragHandle,
                        contentDescription = "Reorder",
                        modifier = Modifier
                            .size(48.dp)
                            .padding(12.dp)
                            .pointerInput(item.id) {
                                detectDragGestures(
                                    onDragStart = { dragOffsetY = 0.1f },
                                    onDragEnd = { dragOffsetY = 0f },
                                    onDragCancel = { dragOffsetY = 0f },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffsetY += dragAmount.y
                                        val threshold = 40f

                                        if (dragOffsetY > threshold) {
                                            val nextIndex =
                                                (currentIndex + 1) % currentTotalSessions
                                            currentOnMove(
                                                currentIndex,
                                                nextIndex
                                            )
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            dragOffsetY = 0.1f
                                        } else if (dragOffsetY < -threshold) {
                                            val prevIndex =
                                                if (currentIndex > 0) currentIndex - 1 else currentTotalSessions - 1
                                            currentOnMove(
                                                currentIndex,
                                                prevIndex
                                            )
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            dragOffsetY = 0.1f
                                        }
                                    }
                                )
                            }
                    )
                }
            }
            HorizontalDivider(Modifier.padding(horizontal = 8.dp))
        }
    }
}

@Composable
fun TimerForm(
    onSave: (Int, Int, String, Int) -> Unit,
    onCancel: () -> Unit,
    showCancel: Boolean = true,
    modifier: Modifier = Modifier,
    initialSession: SessionItem? = null
) {
    val isEditing = initialSession != null

    var minute by remember {
        mutableIntStateOf(if (isEditing) (initialSession.durationMillis / 60_000).toInt() else 0)
    }
    var second by remember {
        mutableIntStateOf(if (isEditing) ((initialSession.durationMillis % 60_000) / 1000).toInt() else 0)
    }
    var quantity by remember { mutableIntStateOf(1) }
    var name by remember { mutableStateOf(initialSession?.name ?: "") }

    val canSave by remember {
        derivedStateOf { (minute > 0 || second > 0) }
    }

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    Scaffold(
        floatingActionButton = {
            if (canSave) {
                FloatingActionButton(
                    onClick = {
                        onSave(
                            minute,
                            second,
                            name,
                            quantity
                        )
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Save"
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            if (showCancel) {
                IconButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(16.dp)
                ) {
                    Icon(
                        Icons.Default.Close,
                        "Cancel"
                    )
                }
            }

            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 64.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(32.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        TextField(
                            value = name,
                            onValueChange = { name = it },
                            keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Done),
                            label = { Text("Session Name") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (!isEditing) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Text(
                                    text = "Copies:",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                IconButton(onClick = { quantity = (quantity - 1).coerceAtLeast(1) }) {
                                    Icon(
                                        Icons.Default.KeyboardArrowDown,
                                        null
                                    )
                                }
                                Text(
                                    text = quantity.toString(),
                                    style = MaterialTheme.typography.displaySmall
                                )
                                IconButton(onClick = {
                                    quantity = (quantity + 1).coerceIn(1, 99)
                                }) {
                                    Icon(
                                        Icons.Default.KeyboardArrowUp,
                                        null
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NumberMutator(
                            label = "Min",
                            value = minute,
                            onValueChange = {
                                minute = it.coerceIn(0, 99)
                            }
                        )

                        Text(
                            text = ":",
                            style = MaterialTheme.typography.displaySmall,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )

                        NumberMutator(
                            label = "Sec",
                            value = second,
                            onValueChange = { valNew ->
                                when {
                                    valNew > 59 -> {
                                        if (minute < 99) {
                                            minute++
                                            second = 0
                                        } else {
                                            second = 59
                                        }
                                    }

                                    valNew < 0 -> {
                                        if (minute > 0) {
                                            minute--
                                            second = 59
                                        } else {
                                            second = 0
                                        }
                                    }

                                    else -> second = valNew
                                }
                            }
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    TextField(
                        value = name,
                        onValueChange = { name = it },
                        keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Done),
                        label = { Text("Session Name") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NumberMutator(
                            label = "Min",
                            value = minute,
                            onValueChange = {
                                minute = it.coerceIn(
                                    0,
                                    99
                                )
                            }
                        )

                        Text(
                            text = ":",
                            style = MaterialTheme.typography.displaySmall,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )

                        NumberMutator(
                            label = "Sec",
                            value = second,
                            onValueChange = { valNew ->
                                when {
                                    valNew > 59 -> {
                                        if (minute < 99) {
                                            minute++
                                            second = 0
                                        } else {
                                            second = 59
                                        }
                                    }

                                    valNew < 0 -> {
                                        if (minute > 0) {
                                            minute--
                                            second = 59
                                        } else {
                                            second = 0
                                        }
                                    }

                                    else -> second = valNew
                                }
                            }
                        )
                    }

                    if (!isEditing) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.padding(top = 16.dp)
                        ) {
                            Text(
                                text = "Copies:",
                                style = MaterialTheme.typography.titleMedium
                            )
                            IconButton(onClick = { quantity = (quantity - 1).coerceAtLeast(1) }) {
                                Icon(
                                    Icons.Default.KeyboardArrowDown,
                                    null
                                )
                            }
                            Text(
                                text = quantity.toString(),
                                style = MaterialTheme.typography.displaySmall
                            )
                            IconButton(onClick = {
                                quantity = (quantity + 1).coerceIn(
                                    1,
                                    99
                                )
                            }) {
                                Icon(
                                    Icons.Default.KeyboardArrowUp,
                                    null
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NumberMutator(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentValue by rememberUpdatedState(value)

    var startValue by remember { mutableIntStateOf(0) }
    var dragValue by remember { mutableIntStateOf(0) }
    var totalDragY by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    // Sync state if an external wrap-around occurs (e.g. seconds -> minutes)
    if (isDragging && value != dragValue) {
        val adjustment = value - dragValue
        startValue += adjustment
        dragValue = value
    }

    Box(contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .pointerInput(Unit) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            isDragging = true
                            startValue = currentValue
                            dragValue = currentValue
                            totalDragY = 0f
                        },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            // Sensitivity: 1 unit per 30 pixels for much better control
                            totalDragY -= dragAmount.y
                            val delta = (totalDragY / 30f).roundToInt()
                            val newValue = startValue + delta
                            if (newValue != dragValue) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                currentOnValueChange(newValue)
                                dragValue = newValue
                            }
                        }
                    )
                }
                .padding(8.dp)
                .graphicsLayer {
                    scaleX = if (isDragging) 1.2f else 1f
                    scaleY = if (isDragging) 1.2f else 1f
                    alpha = if (isDragging) 0.6f else 1f
                }
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall
            )
            IconButton(onClick = { onValueChange(value + 1) }) {
                Icon(
                    Icons.Default.KeyboardArrowUp,
                    null
                )
            }
            Text(
                text = value
                    .toString()
                    .padStart(
                        2,
                        '0'
                    ),
                style = MaterialTheme.typography.displaySmall
            )
            IconButton(onClick = { onValueChange(value - 1) }) {
                Icon(
                    Icons.Default.KeyboardArrowDown,
                    null
                )
            }
        }

        if (isDragging) {
            Popup(
                popupPositionProvider = object : PopupPositionProvider {
                    override fun calculatePosition(
                        anchorBounds: IntRect,
                        windowSize: IntSize,
                        layoutDirection: LayoutDirection,
                        popupContentSize: IntSize
                    ): IntOffset {
                        return IntOffset(
                            (windowSize.width - popupContentSize.width) / 2,
                            (windowSize.height - popupContentSize.height) / 2
                        )
                    }
                },
                properties = PopupProperties(focusable = false)
            ) {
                Box(
                    modifier = Modifier
                        .size(140.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = value
                            .toString()
                            .padStart(
                                2,
                                '0'
                            ),
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true
)
@Composable
private fun StopwatchPreview() {
    WatchItTheme {
        StopwatchContent(
            state = StopwatchState(
                allSessions = listOf(
                    SessionItem(
                        id = "",
                        name = "Session 1",
                        durationMillis = 1000L,
                        durationDisplay = "01:00",
                        icon = Icons.Default.Pause
                    )
                )
            ),
            {},
            {},
            { _, _ -> },
            {},
            {}
        )
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true
)
@Composable
private fun AddPreview() {
    WatchItTheme {
        TimerForm({ _, _, _, _ -> }, { /* Cancel */ })
    }
}