package io.github.pocketkitapps.minimal.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import io.github.pocketkitapps.minimal.R
import io.github.pocketkitapps.minimal.data.CountdownTimer
import io.github.pocketkitapps.minimal.data.HomeTileId
import io.github.pocketkitapps.minimal.data.PomodoroPhase
import io.github.pocketkitapps.minimal.data.TodayTask

private val TileBlack = Color(0xFF000000)
private val TileWhite = Color(0xFFFFFFFF)
private val TileGray = Color(0xFF888888)
private val TileLine = Color(0xFF888888)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeTilesCard(
    state: LauncherUiState,
    actions: HomeTileActions,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val tiles = state.homeTiles
    if (tiles.isEmpty()) return
    val pagerState = rememberPagerState(pageCount = { tiles.size })
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (compact) 184.dp else 196.dp)
            .border(1.dp, TileLine.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            .background(TileBlack, RoundedCornerShape(10.dp))
            .padding(start = 14.dp, top = 12.dp, end = 10.dp, bottom = 12.dp),
    ) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(end = 14.dp),
        ) { page ->
            when (tiles.getOrNull(page)) {
                HomeTileId.POMODORO -> PomodoroTile(state, actions)
                HomeTileId.QUICK_TIMER -> QuickTimerTile(state, actions)
                HomeTileId.TODAY_TASKS -> TodayTasksTile(state, actions)
                HomeTileId.SCRATCHPAD -> ScratchpadTile(state, actions)
                null -> Unit
            }
        }
        Column(
            modifier = Modifier.align(Alignment.CenterEnd),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            tiles.indices.forEach { index ->
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .background(
                            if (pagerState.currentPage == index) TileWhite else TileGray.copy(alpha = 0.45f),
                            CircleShape,
                        ),
                )
            }
        }
    }
}

@Composable
private fun PomodoroTile(state: LauncherUiState, actions: HomeTileActions) {
    val remaining = state.pomodoro.remainingAt(state.nowMs)
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = stringResource(
                if (state.pomodoro.phase == PomodoroPhase.FOCUS) R.string.tile_focus else R.string.tile_break,
            ),
            color = TileGray,
            fontSize = 13.sp,
        )
        Text(
            text = CountdownTimer.format(remaining),
            color = TileWhite,
            fontSize = 32.sp,
            fontWeight = FontWeight.Light,
            style = TextStyle(fontFeatureSettings = "tnum"),
            modifier = Modifier.padding(top = 2.dp),
        )
        Row(
            modifier = Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MinuteField(
                label = stringResource(R.string.tile_work_minutes),
                value = state.pomodoro.workMinutes,
                onValue = actions.onPomodoroWorkMinutes,
            )
            MinuteField(
                label = stringResource(R.string.tile_break_minutes),
                value = state.pomodoro.breakMinutes,
                onValue = actions.onPomodoroBreakMinutes,
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        TimerControls(
            running = state.pomodoro.timer.running,
            onStart = actions.onPomodoroStart,
            onPause = actions.onPomodoroPause,
            onReset = actions.onPomodoroReset,
        )
    }
}

@Composable
private fun QuickTimerTile(state: LauncherUiState, actions: HomeTileActions) {
    val remaining = state.quickTimer.remainingAt(state.nowMs)
    Column(modifier = Modifier.fillMaxSize()) {
        Text(text = stringResource(R.string.tile_quick_timer), color = TileGray, fontSize = 13.sp)
        Text(
            text = CountdownTimer.format(remaining),
            color = TileWhite,
            fontSize = 32.sp,
            fontWeight = FontWeight.Light,
            style = TextStyle(fontFeatureSettings = "tnum"),
            modifier = Modifier.padding(top = 2.dp),
        )
        Row(
            modifier = Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(5, 10, 15, 30).forEach { minutes ->
                Text(
                    text = stringResource(R.string.tile_minutes_short, minutes),
                    color = if (state.quickTimerMinutes == minutes) TileBlack else TileWhite,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .background(
                            if (state.quickTimerMinutes == minutes) TileWhite else TileBlack,
                            RoundedCornerShape(4.dp),
                        )
                        .border(1.dp, TileGray, RoundedCornerShape(4.dp))
                        .clickable { actions.onQuickTimerMinutes(minutes) }
                        .padding(horizontal = 7.dp, vertical = 4.dp),
                )
            }
            MinuteField(
                label = stringResource(R.string.tile_custom),
                value = state.quickTimerMinutes,
                onValue = actions.onQuickTimerMinutes,
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        TimerControls(
            running = state.quickTimer.running,
            onStart = actions.onQuickTimerStart,
            onPause = actions.onQuickTimerPause,
            onReset = actions.onQuickTimerReset,
        )
    }
}

@Composable
private fun TodayTasksTile(state: LauncherUiState, actions: HomeTileActions) {
    var draft by remember { mutableStateOf("") }
    var editingIndex by remember { mutableStateOf<Int?>(null) }
    var editingText by remember { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.tile_today_tasks),
                color = TileGray,
                fontSize = 13.sp,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.tile_clear),
                color = TileGray,
                fontSize = 12.sp,
                modifier = Modifier
                    .clickable(onClick = actions.onTodayTasksClear)
                    .padding(4.dp),
            )
        }
        state.todayTasks.forEachIndexed { index, task ->
            TaskRow(
                task = task,
                onToggle = { actions.onTodayTaskToggle(index) },
                onEdit = {
                    editingIndex = index
                    editingText = task.text
                },
            )
        }
        if (state.todayTasks.size < 3) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicTextField(
                    value = draft,
                    onValueChange = { draft = it.take(48) },
                    singleLine = true,
                    cursorBrush = SolidColor(TileWhite),
                    textStyle = TextStyle(color = TileWhite, fontSize = 14.sp),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        Box {
                            if (draft.isEmpty()) {
                                Text(text = stringResource(R.string.tile_add_task), color = TileGray, fontSize = 14.sp)
                            }
                            inner()
                        }
                    },
                )
                Text(
                    text = stringResource(R.string.tile_add),
                    color = TileWhite,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .clickable {
                            actions.onTodayTaskAdd(draft)
                            draft = ""
                        }
                        .padding(start = 8.dp, top = 4.dp, bottom = 4.dp),
                )
            }
        }
    }
    val index = editingIndex
    if (index != null) {
        EditDialog(
            title = stringResource(R.string.tile_edit_task),
            value = editingText,
            onValueChange = { editingText = it.take(48) },
            onSave = {
                actions.onTodayTaskEdit(index, editingText)
                editingIndex = null
            },
            onDismiss = { editingIndex = null },
        )
    }
}

@Composable
private fun TaskRow(task: TodayTask, onToggle: () -> Unit, onEdit: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (task.done) "✓" else "○",
            color = if (task.done) TileGray else TileWhite,
            fontSize = 14.sp,
            modifier = Modifier
                .clickable(onClick = onToggle)
                .padding(end = 8.dp),
        )
        Text(
            text = task.text,
            color = if (task.done) TileGray else TileWhite,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None,
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onEdit),
        )
    }
}

@Composable
private fun ScratchpadTile(state: LauncherUiState, actions: HomeTileActions) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.tile_scratchpad),
                color = TileGray,
                fontSize = 13.sp,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.tile_clear),
                color = TileGray,
                fontSize = 12.sp,
                modifier = Modifier
                    .clickable(onClick = actions.onScratchpadClear)
                    .padding(4.dp),
            )
        }
        Text(
            text = state.scratchpad.ifBlank { stringResource(R.string.tile_scratchpad_hint) },
            color = if (state.scratchpad.isBlank()) TileGray else TileWhite,
            fontSize = 14.sp,
            maxLines = 6,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 8.dp)
                .clickable { expanded = true },
        )
    }
    if (expanded) {
        EditDialog(
            title = stringResource(R.string.tile_scratchpad),
            value = state.scratchpad,
            onValueChange = actions.onScratchpadChanged,
            onSave = { expanded = false },
            onDismiss = { expanded = false },
            singleLine = false,
        )
    }
}

@Composable
private fun MinuteField(label: String, value: Int, onValue: (Int) -> Unit) {
    var text by remember(value) { mutableStateOf(value.toString()) }
    Column {
        Text(text = label, color = TileGray, fontSize = 11.sp)
        BasicTextField(
            value = text,
            onValueChange = { raw ->
                val digits = raw.filter { it.isDigit() }.take(3)
                text = digits
                digits.toIntOrNull()?.let(onValue)
            },
            singleLine = true,
            cursorBrush = SolidColor(TileWhite),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = TextStyle(color = TileWhite, fontSize = 14.sp, fontFeatureSettings = "tnum"),
            modifier = Modifier.width(42.dp),
        )
    }
}

@Composable
private fun TimerControls(
    running: Boolean,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = stringResource(if (running) R.string.tile_pause else R.string.tile_start),
            color = TileWhite,
            fontSize = 14.sp,
            modifier = Modifier
                .clickable(onClick = if (running) onPause else onStart)
                .padding(vertical = 4.dp),
        )
        Text(
            text = stringResource(R.string.tile_reset),
            color = TileGray,
            fontSize = 14.sp,
            modifier = Modifier
                .clickable(onClick = onReset)
                .padding(vertical = 4.dp),
        )
    }
}

@Composable
private fun EditDialog(
    title: String,
    value: String,
    onValueChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    singleLine: Boolean = true,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(TileBlack, RoundedCornerShape(8.dp))
                .border(1.dp, TileLine, RoundedCornerShape(8.dp))
                .padding(16.dp),
        ) {
            Text(text = title, color = TileWhite, fontSize = 16.sp)
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                cursorBrush = SolidColor(TileWhite),
                textStyle = TextStyle(color = TileWhite, fontSize = 16.sp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .height(if (singleLine) 28.dp else 160.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                Text(
                    text = stringResource(R.string.close),
                    color = TileGray,
                    modifier = Modifier
                        .clickable(onClick = onSave)
                        .padding(8.dp),
                )
            }
        }
    }
}
