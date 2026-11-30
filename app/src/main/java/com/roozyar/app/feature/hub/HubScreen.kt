package com.roozyar.app.feature.hub

import androidx.compose.ui.res.stringResource
import com.roozyar.app.R

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.roozyar.app.core.design.RoozYarCard
import com.roozyar.app.core.design.RoozYarTopBar

private data class HubItem(val title: String, val icon: ImageVector, val available: Boolean, val onClick: () -> Unit = {})

/** Entry point to every feature. Features that are not built yet are shown disabled with «به‌زودی». */
@Composable
fun HubScreen(onOpenTasks: () -> Unit, onOpenHabits: () -> Unit, onOpenJournal: () -> Unit, onOpenFocus: () -> Unit, onOpenAchievements: () -> Unit, onOpenTimeline: () -> Unit, onOpenReport: () -> Unit, onOpenPlanner: () -> Unit, onOpenAssistant: () -> Unit) {
    val items = listOf(
        HubItem(stringResource(R.string.tasks_screen_01), Icons.Outlined.TaskAlt, available = true, onClick = onOpenTasks),
        HubItem(stringResource(R.string.hub_screen_01), Icons.Outlined.Repeat, available = true, onClick = onOpenHabits),
        HubItem(stringResource(R.string.journal_screen_01), Icons.Outlined.Book, available = true, onClick = onOpenJournal),
        HubItem(stringResource(R.string.hub_screen_02), Icons.Outlined.Timeline, available = true, onClick = onOpenTimeline),
        HubItem(stringResource(R.string.hub_screen_03), Icons.Outlined.EditCalendar, available = true, onClick = onOpenPlanner),
        HubItem(stringResource(R.string.hub_screen_04), Icons.Outlined.Insights, available = true, onClick = onOpenReport),
        HubItem(stringResource(R.string.hub_screen_05), Icons.Outlined.EmojiEvents, available = true, onClick = onOpenAchievements),
        HubItem(stringResource(R.string.focus_screen_01), Icons.Outlined.Timer, available = true, onClick = onOpenFocus),
        HubItem(stringResource(R.string.hub_screen_06), Icons.Outlined.Widgets, available = false),
        HubItem(stringResource(R.string.hub_screen_07), Icons.Outlined.AutoAwesome, available = true, onClick = onOpenAssistant),
    )
    Column(Modifier.fillMaxSize()) {
        RoozYarTopBar(stringResource(R.string.hub_screen_08))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(items) { index, item ->
                val scheme = MaterialTheme.colorScheme
                HubCard(item, listOf(scheme.primary, scheme.secondary, scheme.tertiary)[index % 3])
            }
        }
    }
}

@Composable
private fun HubCard(item: HubItem, accent: Color) {
    val scheme = MaterialTheme.colorScheme
    val tint = if (item.available) accent else scheme.onSurfaceVariant.copy(alpha = 0.6f)
    RoozYarCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = if (item.available) item.onClick else null,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(shape = CircleShape, color = tint.copy(alpha = 0.15f)) {
                Icon(item.icon, contentDescription = null, tint = tint, modifier = Modifier.padding(10.dp))
            }
            Text(
                item.title,
                style = MaterialTheme.typography.titleSmall,
                color = if (item.available) scheme.onSurface else scheme.onSurfaceVariant,
            )
            Text(
                if (item.available) stringResource(R.string.hub_screen_09) else stringResource(R.string.hub_screen_10),
                style = MaterialTheme.typography.labelSmall,
                color = tint,
            )
        }
    }
}
