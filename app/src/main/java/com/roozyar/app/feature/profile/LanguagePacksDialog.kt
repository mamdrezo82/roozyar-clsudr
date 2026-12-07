package com.roozyar.app.feature.profile

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.roozyar.app.R
import com.roozyar.app.core.locale.AppLocale
import com.roozyar.app.core.locale.LangPacks
import kotlinx.coroutines.launch

/** Lists languages that can be downloaded on demand and lets the user install or remove them. */
@Composable
fun LanguagePacksDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var remote by remember { mutableStateOf<List<LangPacks.Remote>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var refresh by remember { mutableStateOf(0) }
    val busy = remember { mutableStateListOf<String>() }

    LaunchedEffect(Unit) {
        LangPacks.fetchIndex().onSuccess { remote = it }.onFailure { failed = true }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.lang_download_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.lang_note), style = MaterialTheme.typography.bodySmall)
                val list = remote
                when {
                    failed && list == null -> Text(stringResource(R.string.lang_failed), color = MaterialTheme.colorScheme.error)
                    list == null -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text(stringResource(R.string.lang_loading))
                    }
                    list.isEmpty() -> Text(stringResource(R.string.lang_none))
                    else -> list.forEach { lang ->
                        @Suppress("UNUSED_EXPRESSION") refresh
                        val installed = LangPacks.isInstalled(context, lang.code)
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(lang.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                            when {
                                lang.code in busy -> CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                                installed -> {
                                    Text(stringResource(R.string.lang_installed), style = MaterialTheme.typography.labelMedium)
                                    TextButton(onClick = {
                                        val wasCurrent = AppLocale.saved(context) == lang.code
                                        LangPacks.delete(context, lang.code)
                                        if (wasCurrent) {
                                            AppLocale.save(context, AppLocale.DEFAULT)
                                            (context as? Activity)?.recreate()
                                        }
                                        refresh++
                                    }) { Text(stringResource(R.string.lang_delete)) }
                                }
                                else -> TextButton(onClick = {
                                    busy.add(lang.code); failed = false
                                    scope.launch {
                                        LangPacks.download(context, lang.code).onFailure { failed = true }
                                        busy.remove(lang.code); refresh++
                                    }
                                }) { Text(stringResource(R.string.lang_download)) }
                            }
                        }
                    }
                }
                if (failed && remote != null) {
                    Text(stringResource(R.string.lang_failed), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.lang_close)) } },
    )
}
