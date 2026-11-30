package com.example.sortit.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sortit.core.model.WasteCategory
import com.example.sortit.ui.components.SortItTopBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showCampusDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var showFeedbackSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val activeCampus = state.campusZones.firstOrNull { it.id == state.preferences.selectedCampusId }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            SortItTopBar(
                title = "Settings & feedback",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionLabel("CAMPUS")
                Surface(shape = RoundedCornerShape(16.dp), tonalElevation = 1.dp) {
                    ListItem(
                        headlineContent = { Text("Choose campus rules") },
                        supportingContent = { Text(activeCampus?.name ?: "Select campus zone") },
                        leadingContent = { Icon(Icons.Outlined.LocationCity, contentDescription = null) },
                        trailingContent = { Icon(Icons.Outlined.ChevronRight, contentDescription = null) },
                        modifier = Modifier.clickable { showCampusDialog = true }
                    )
                }
            }

            item {
                SectionLabel("APP PREFERENCES")
                Surface(shape = RoundedCornerShape(16.dp), tonalElevation = 1.dp) {
                    Column {
                        ListItem(
                            headlineContent = { Text("Language") },
                            supportingContent = { Text(state.preferences.language) },
                            leadingContent = { Icon(Icons.Outlined.Language, contentDescription = null) },
                            trailingContent = { Icon(Icons.Outlined.ChevronRight, contentDescription = null) },
                            modifier = Modifier.clickable { showLanguageDialog = true }
                        )
                        HorizontalDivider()
                        ListItem(
                            headlineContent = { Text("Photo privacy") },
                            supportingContent = { Text("How images are used") },
                            leadingContent = { Icon(Icons.Outlined.PrivacyTip, contentDescription = null) },
                            trailingContent = { Icon(Icons.Outlined.ChevronRight, contentDescription = null) },
                            modifier = Modifier.clickable { showPrivacyDialog = true }
                        )
                        HorizontalDivider()
                        ListItem(
                            headlineContent = { Text("On-device classification only") },
                            supportingContent = { Text("Do not send photos over network") },
                            trailingContent = {
                                Switch(
                                    checked = state.preferences.onDeviceOnlyMode,
                                    onCheckedChange = viewModel::toggleOnDeviceOnly
                                )
                            }
                        )
                        HorizontalDivider()
                        ListItem(
                            headlineContent = { Text("Save local scan history") },
                            supportingContent = { Text("Store recent checks offline on device") },
                            trailingContent = {
                                Switch(
                                    checked = state.preferences.keepLocalHistory,
                                    onCheckedChange = viewModel::toggleKeepLocalHistory
                                )
                            }
                        )
                    }
                }
            }

            item {
                SectionLabel("HELP")
                Surface(shape = RoundedCornerShape(16.dp), tonalElevation = 1.dp) {
                    Column {
                        ListItem(
                            headlineContent = { Text("Report wrong guidance") },
                            supportingContent = {
                                Text("${state.feedbackReports.size} local feedback reports saved")
                            },
                            leadingContent = { Icon(Icons.Outlined.Flag, contentDescription = null) },
                            trailingContent = { Icon(Icons.Outlined.ChevronRight, contentDescription = null) },
                            modifier = Modifier.clickable { showFeedbackSheet = true }
                        )
                        HorizontalDivider()
                        ListItem(
                            headlineContent = { Text("Clear scan history") },
                            supportingContent = { Text("Remove all saved checks from this phone") },
                            leadingContent = { Icon(Icons.Outlined.DeleteSweep, contentDescription = null) },
                            modifier = Modifier.clickable { showClearDialog = true }
                        )
                    }
                }
            }
        }
    }

    if (showCampusDialog) {
        AlertDialog(
            onDismissRequest = { showCampusDialog = false },
            title = { Text("Select campus zone") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.campusZones.forEach { zone ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.selectCampus(zone.id)
                                    showCampusDialog = false
                                }
                                .padding(vertical = 4.dp)
                        ) {
                            RadioButton(
                                selected = zone.id == state.preferences.selectedCampusId,
                                onClick = {
                                    viewModel.selectCampus(zone.id)
                                    showCampusDialog = false
                                }
                            )
                            Column {
                                Text(zone.name, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    zone.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCampusDialog = false }) { Text("Close") }
            }
        )
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text("App language") },
            text = {
                Column {
                    listOf("English", "Hindi", "Punjabi").forEach { lang ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.selectLanguage(lang)
                                    showLanguageDialog = false
                                }
                        ) {
                            RadioButton(
                                selected = lang == state.preferences.language,
                                onClick = {
                                    viewModel.selectLanguage(lang)
                                    showLanguageDialog = false
                                }
                            )
                            Text(lang)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) { Text("Close") }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("How images are used") },
            text = {
                Text(
                    "SortIt requests camera access only when you start a scan. " +
                        "Images are analyzed on-device to suggest a waste category and are not retained or uploaded by default."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Got it") }
            }
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear scan history?") },
            text = { Text("All saved checks on this device will be permanently removed.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearScanHistory()
                        showClearDialog = false
                    }
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showFeedbackSheet) {
        var itemName by remember { mutableStateOf("") }
        var suggestedCategory by remember { mutableStateOf<WasteCategory?>(null) }
        var comment by remember { mutableStateOf("") }

        ModalBottomSheet(onDismissRequest = { showFeedbackSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Report wrong guidance", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = itemName,
                    onValueChange = { itemName = it },
                    label = { Text("Item or rule name") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WasteCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = suggestedCategory == cat,
                            onClick = { suggestedCategory = cat },
                            label = { Text(cat.shortLabel.substringBefore(" ")) }
                        )
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("Describe the correct campus rule") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = {
                        viewModel.submitWrongGuidanceReport(itemName, suggestedCategory, comment)
                        showFeedbackSheet = false
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save feedback")
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 4.dp)
    )
}
