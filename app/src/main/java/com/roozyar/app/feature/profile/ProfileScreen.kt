package com.roozyar.app.feature.profile

import com.roozyar.app.core.locale.AppStrings

import androidx.compose.ui.res.stringResource
import com.roozyar.app.R

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.roozyar.app.core.common.toPersianDigits
import com.roozyar.app.core.design.RoozYarCard
import com.roozyar.app.core.design.RoozYarTopBar
import com.roozyar.app.feature.achievements.LevelSummaryCard
import com.roozyar.app.feature.backup.BackupSection

@Composable
fun ProfileScreen(onEdit: () -> Unit, onOpenAchievements: () -> Unit, viewModel: ProfileViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scheme = MaterialTheme.colorScheme

    Column(Modifier.fillMaxSize()) {
        RoozYarTopBar(stringResource(R.string.profile_screen_01))
        when {
            state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            state.error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(state.error!!, color = scheme.error) }
            else -> Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                val p = state.profile
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(88.dp).clip(CircleShape).background(scheme.primaryContainer), contentAlignment = Alignment.Center) {
                        Text(avatarInitial(p.displayName), style = MaterialTheme.typography.displaySmall, color = scheme.onPrimaryContainer)
                    }
                    Text(p.displayName.ifBlank { AppStrings.get(R.string.msg_173) }, style = MaterialTheme.typography.headlineSmall)
                    if (p.bio.isNotBlank()) {
                        Text(p.bio, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    }
                    if (p.showEmail && p.email.isNotBlank()) Text(p.email, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                    if (p.showPhone && p.phone.isNotBlank()) Text(p.phone.toPersianDigits(), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                    Button(
                        onClick = onEdit,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = scheme.primaryContainer, contentColor = scheme.onPrimaryContainer),
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(stringResource(R.string.profile_screen_02), style = MaterialTheme.typography.labelLarge)
                    }
                }

                LevelSummaryCard(onClick = onOpenAchievements)

                Text(stringResource(R.string.profile_screen_03), style = MaterialTheme.typography.titleMedium)
                val s = state.stats
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile(stringResource(R.string.profile_screen_04), s.tasksDone, scheme.primary, Modifier.weight(1f))
                    StatTile(stringResource(R.string.profile_screen_05), s.tasksOpen, scheme.secondary, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile(stringResource(R.string.profile_screen_06), s.habitCount, scheme.primary, Modifier.weight(1f))
                    StatTile(stringResource(R.string.profile_screen_07), s.bestStreak, scheme.secondary, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile(stringResource(R.string.profile_screen_08), s.activeGoals, scheme.tertiary, Modifier.weight(1f))
                    StatTile(stringResource(R.string.profile_screen_09), s.completedGoals, scheme.primary, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile(stringResource(R.string.profile_screen_10), s.journalEntries, scheme.tertiary, Modifier.weight(1f))
                    Box(Modifier.weight(1f))
                }

                Text(stringResource(R.string.profile_screen_11), style = MaterialTheme.typography.titleMedium)
                InfoCard(stringResource(R.string.profile_screen_12), stringResource(R.string.profile_screen_13))

                Text(stringResource(R.string.profile_screen_14), style = MaterialTheme.typography.titleMedium)
                BackupSection()

                Text(stringResource(R.string.privacy_ai_title), style = MaterialTheme.typography.titleMedium)
                val privacyContext = LocalContext.current
                var aiConsent by androidx.compose.runtime.remember {
                    androidx.compose.runtime.mutableStateOf(com.roozyar.app.core.privacy.CloudConsent.isGranted(privacyContext))
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.privacy_ai_switch), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    androidx.compose.material3.Switch(
                        checked = aiConsent,
                        onCheckedChange = {
                            aiConsent = it
                            com.roozyar.app.core.privacy.CloudConsent.set(privacyContext, it)
                        },
                    )
                }
                Text(
                    stringResource(R.string.privacy_ai_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Text(stringResource(R.string.language_title), style = MaterialTheme.typography.titleMedium)
                val langContext = LocalContext.current
                val currentLang = com.roozyar.app.core.locale.AppLocale.saved(langContext)
                com.roozyar.app.core.locale.AppLocale.available(langContext).forEach { lang ->
                    androidx.compose.material3.TextButton(onClick = {
                        if (lang.code != currentLang) {
                            com.roozyar.app.core.locale.AppLocale.save(langContext, lang.code)
                            (langContext as? android.app.Activity)?.recreate()
                        }
                    }) {
                        Text(lang.nativeName + if (lang.code == currentLang) "  ✓" else "")
                    }
                }

                var showLangPacks by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
                androidx.compose.material3.TextButton(onClick = { showLangPacks = true }) {
                    Text(stringResource(R.string.lang_more))
                }
                if (showLangPacks) LanguagePacksDialog(onDismiss = { showLangPacks = false })

                Text(stringResource(R.string.calendar_title), style = MaterialTheme.typography.titleMedium)
                val calChoice = com.roozyar.app.core.locale.AppLocale.calendarChoice
                listOf(
                    "auto" to R.string.calendar_auto,
                    "jalali" to R.string.calendar_jalali,
                    "gregorian" to R.string.calendar_gregorian,
                    "hijri" to R.string.calendar_hijri,
                ).forEach { (code, label) ->
                    androidx.compose.material3.TextButton(onClick = {
                        if (code != calChoice) {
                            com.roozyar.app.core.locale.AppLocale.saveCalendar(langContext, code)
                            (langContext as? android.app.Activity)?.recreate()
                        }
                    }) {
                        Text(stringResource(label) + if (code == calChoice) "  ✓" else "")
                    }
                }

                Text(stringResource(R.string.profile_screen_15), style = MaterialTheme.typography.titleMedium)
                val context = LocalContext.current
                InfoCard(stringResource(R.string.app_name), AppStrings.get(R.string.msg_174, appVersion(context).toPersianDigits()))
            }
        }
    }
}

private fun appVersion(context: Context): String = try {
    context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"
} catch (e: Exception) {
    "?"
}

@Composable
private fun StatTile(label: String, value: Int, color: Color, modifier: Modifier) {
    Surface(modifier = modifier, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(value.toPersianDigits(), style = MaterialTheme.typography.headlineSmall, color = color)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun InfoCard(title: String, text: String) {
    RoozYarCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
