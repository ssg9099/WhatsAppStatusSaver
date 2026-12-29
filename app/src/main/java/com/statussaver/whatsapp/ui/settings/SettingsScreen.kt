@file:OptIn(ExperimentalMaterial3Api::class)

package com.statussaver.whatsapp.ui.settings

import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.LocaleManagerCompat
import com.statussaver.whatsapp.ui.theme.LanguageListMaxHeight
import com.statussaver.whatsapp.ui.theme.LanguageOptionSpacing
import java.text.Normalizer
import java.util.Locale
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.statussaver.whatsapp.R
import com.statussaver.whatsapp.ui.theme.WhatsAppStatusSaverTheme

private val languageChoices = linkedMapOf(
    "" to R.string.system_default,
    "ar" to R.string.language_ar,
    "bn" to R.string.language_bn,
    "de" to R.string.language_de,
    "en" to R.string.language_english,
    "es" to R.string.language_es,
    "fr" to R.string.language_fr,
    "hi" to R.string.language_hindi,
    "id" to R.string.language_id,
    "mr" to R.string.language_marathi,
    "pt-BR" to R.string.language_pt_br,
    "ru" to R.string.language_ru,
    "tr" to R.string.language_tr,
    "ur" to R.string.language_ur
)

// Compare Locale objects' language codes to handle Android's legacy Indonesian code.
internal fun supportedLanguageTag(locale: Locale?): String =
    languageChoices.keys.firstOrNull {
        it.isNotEmpty() && Locale.forLanguageTag(it).language == locale?.language
    }.orEmpty()

private fun String.searchKey(): String =
    Normalizer.normalize(lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .filterNot { it in '\u0300'..'\u036f' }

@Composable
fun LanguagePickerDialog(
    language: String,
    onLanguageChanged: (String) -> Unit,
    onConfirm: () -> Unit,
    onBack: () -> Unit,
    canCancel: Boolean = false
) {
    var query by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    val displayLocale = LocalConfiguration.current.locales[0]
    val options = remember(context, displayLocale) {
        val suggested = supportedLanguageTag(LocaleManagerCompat.getSystemLocales(context)[0])
        languageChoices.entries.sortedBy { (tag, _) ->
            when (tag) {
                "" -> 0
                suggested -> 1
                else -> 2
            }
        }.map { (tag, resource) ->
            val locale = Locale.forLanguageTag(tag)
            val label = context.getString(resource)
            val keywords = if (tag.isEmpty()) label else listOf(
                label, locale.getDisplayName(Locale.ENGLISH), locale.getDisplayName(displayLocale)
            ).joinToString(" ")
            LanguageOption(tag, label, keywords.searchKey())
        }
    }
    val search = query.trim().searchKey()
    val matches = options.filter { search in it.keywords }

    AlertDialog(
        onDismissRequest = onBack,
        properties = DialogProperties(dismissOnClickOutside = canCancel),
        title = { Text(stringResource(R.string.choose_language)) },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(R.string.search_languages)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                key(search) {
                    Column(
                        Modifier
                            .heightIn(max = LanguageListMaxHeight)
                            .verticalScroll(rememberScrollState())
                            .selectableGroup()
                    ) {
                        if (matches.isEmpty()) {
                            Text(
                                stringResource(R.string.no_languages),
                                modifier = Modifier.padding(vertical = LanguageOptionSpacing)
                            )
                        }
                        for (option in matches) {
                            SettingsOption(
                                label = option.label,
                                selected = language == option.tag,
                                onClick = { onLanguageChanged(option.tag) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = matches.any { it.tag == language }) {
                Text(stringResource(R.string.continue_action))
            }
        },
        dismissButton = {
            if (canCancel) {
                TextButton(onClick = onBack) { Text(stringResource(R.string.cancel)) }
            }
        }
    )
}

private data class LanguageOption(val tag: String, val label: String, val keywords: String)

@Preview(showBackground = true, locale = "ar")
@Preview(showBackground = true)
@Composable
private fun LanguagePickerPreview() {
    WhatsAppStatusSaverTheme(isDarkTheme = false) {
        LanguagePickerDialog("hi", {}, {}, {})
    }
}

@Composable
fun SettingsScreen(
    language: String,
    onLanguageClick: () -> Unit,
    isDarkTheme: Boolean,
    onDarkThemeChanged: (Boolean) -> Unit,
    onBackClick: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                onClick = onLanguageClick,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.language)) },
                    supportingContent = { Text(stringResource(languageChoices.getValue(language))) },
                    leadingContent = { Icon(Icons.Default.Language, contentDescription = null) },
                    trailingContent = {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                    },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                )
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp).selectableGroup()) {
                    Text(
                        text = stringResource(R.string.appearance),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsOption(
                        label = stringResource(R.string.light_mode),
                        selected = !isDarkTheme,
                        onClick = { onDarkThemeChanged(false) }
                    )
                    SettingsOption(
                        label = stringResource(R.string.dark_mode),
                        selected = isDarkTheme,
                        onClick = { onDarkThemeChanged(true) }
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.about),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.about_version),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.developed_by),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.about_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.disclaimer),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    WhatsAppStatusSaverTheme(isDarkTheme = false) {
        SettingsScreen(
            language = "mr",
            onLanguageClick = {},
            isDarkTheme = false,
            onDarkThemeChanged = {},
            onBackClick = {}
        )
    }
}

@Composable
private fun SettingsOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(text = label, modifier = Modifier.padding(start = 8.dp))
    }
}
