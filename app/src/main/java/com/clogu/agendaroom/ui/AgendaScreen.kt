package com.clogu.agendaroom.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.clogu.agendaroom.R
import com.clogu.agendaroom.data.Delivery

private enum class DeliveryFilter(@StringRes val label: Int, @StringRes val emptyLabel: Int) {
    All(R.string.all, R.string.empty_all),
    Pending(R.string.pending, R.string.empty_pending),
    Completed(R.string.completed, R.string.empty_completed),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AgendaScreen(model: AgendaViewModel = viewModel()) {
    val deliveries by model.deliveries.collectAsStateWithLifecycle()
    var filter by rememberSaveable { mutableStateOf(DeliveryFilter.All) }
    var deletionId by rememberSaveable { mutableStateOf<Long?>(null) }
    var detailId by rememberSaveable { mutableStateOf<Long?>(null) }

    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.app_name)) }) }) { insets ->
        Box(
            modifier = Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets),
            contentAlignment = Alignment.TopCenter,
        ) {
            val loadedDeliveries = deliveries
            if (loadedDeliveries == null) {
                CircularProgressIndicator(Modifier.align(Alignment.Center))
            } else {
                val visibleDeliveries = when (filter) {
                    DeliveryFilter.All -> loadedDeliveries
                    DeliveryFilter.Pending -> loadedDeliveries.filterNot { it.completed }
                    DeliveryFilter.Completed -> loadedDeliveries.filter { it.completed }
                }
                LazyColumn(
                    modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        ProgressCard(loadedDeliveries.count { it.completed }, loadedDeliveries.size)
                    }
                    item {
                        Button(
                            onClick = { model.openEditor() },
                            enabled = !model.writing,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(stringResource(R.string.new_delivery)) }
                    }
                    if (model.writeFailed && model.editor == null) item { WriteError() }
                    item {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DeliveryFilter.entries.forEach { option ->
                                FilterChip(
                                    selected = filter == option,
                                    onClick = { filter = option },
                                    label = { Text(stringResource(option.label)) },
                                )
                            }
                        }
                    }
                    if (visibleDeliveries.isEmpty()) {
                        item {
                            Text(
                                text = stringResource(filter.emptyLabel),
                                modifier = Modifier.padding(vertical = 12.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    items(visibleDeliveries, key = { it.id }) { delivery ->
                        DeliveryCard(
                            delivery = delivery,
                            enabled = !model.writing,
                            onChecked = { model.setCompleted(delivery, it) },
                            onOpen = { detailId = delivery.id },
                            onEdit = { model.openEditor(delivery) },
                            onDelete = { deletionId = delivery.id },
                        )
                    }
                }
            }
        }
    }

    detailId?.let { id ->
        key(id) {
            val flow = remember(model, id) { model.observeDelivery(id) }
            val details: DeliveryDetails? by flow.collectAsStateWithLifecycle(initialValue = null)
            if (model.editor == null) {
                DeliveryDetailsDialog(
                    details = details,
                    enabled = !model.writing,
                    writeFailed = model.writeFailed,
                    onEdit = { model.openEditor(it) },
                    onChecked = model::setCompleted,
                    onDismiss = { detailId = null },
                )
            }
        }
    }

    model.editor?.let { editor ->
        EditorDialog(
            editor = editor,
            writing = model.writing,
            writeFailed = model.writeFailed,
            onChange = model::updateEditor,
            onDismiss = model::closeEditor,
            onSave = model::save,
        )
    }

    deliveries?.firstOrNull { it.id == deletionId }?.let { delivery ->
        AlertDialog(
            onDismissRequest = { deletionId = null },
            title = { Text(stringResource(R.string.delete_title)) },
            text = { Text(delivery.title) },
            confirmButton = {
                TextButton(onClick = {
                    deletionId = null
                    model.delete(delivery)
                }) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deletionId = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun ProgressCard(completed: Int, total: Int) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = MaterialTheme.shapes.large, color = colors.primaryContainer) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.progress_title),
                style = MaterialTheme.typography.labelLarge,
            )
            Text(
                text = stringResource(R.string.progress_count, completed, total),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            LinearProgressIndicator(
                progress = { completed.toFloat() / total.coerceAtLeast(1) },
                modifier = Modifier.fillMaxWidth(),
                trackColor = colors.onPrimaryContainer.copy(alpha = 0.18f),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeliveryCard(
    delivery: Delivery,
    enabled: Boolean,
    onChecked: (Boolean) -> Unit,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainerLowest,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 8.dp, end = 12.dp, top = 10.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                val checkLabel = stringResource(R.string.completion_description, delivery.title)
                Checkbox(
                    checked = delivery.completed,
                    onCheckedChange = onChecked,
                    enabled = enabled,
                    modifier = Modifier.semantics { contentDescription = checkLabel },
                )
                Column(
                    modifier = Modifier.weight(1f).padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = delivery.subject,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primary,
                    )
                    Text(
                        text = delivery.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (delivery.completed) TextDecoration.LineThrough else null,
                    )
                    if (delivery.notes.isNotEmpty()) {
                        Text(delivery.notes, color = colors.onSurfaceVariant)
                    }
                }
            }
            FlowRow(
                modifier = Modifier.align(Alignment.End),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onOpen, enabled = enabled) {
                    Text(stringResource(R.string.view_details))
                }
                TextButton(onClick = onEdit, enabled = enabled) { Text(stringResource(R.string.edit)) }
                TextButton(onClick = onDelete, enabled = enabled) {
                    Text(stringResource(R.string.delete))
                }
            }
        }
    }
}

@Composable
private fun DeliveryDetailsDialog(
    details: DeliveryDetails?,
    enabled: Boolean,
    writeFailed: Boolean,
    onEdit: (Delivery) -> Unit,
    onChecked: (Delivery, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val delivery = details?.delivery
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delivery_details)) },
        text = {
            when {
                details == null -> CircularProgressIndicator()
                details.readFailed -> Text(stringResource(R.string.detail_read_error))
                delivery == null -> Text(stringResource(R.string.delivery_missing))
                else -> Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(delivery.title, style = MaterialTheme.typography.titleMedium)
                    Text(delivery.subject, color = MaterialTheme.colorScheme.primary)
                    Text(delivery.notes.ifBlank { stringResource(R.string.no_notes) })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val label = stringResource(R.string.completion_description, delivery.title)
                        Checkbox(
                            checked = delivery.completed,
                            onCheckedChange = { onChecked(delivery, it) },
                            enabled = enabled,
                            modifier = Modifier.semantics { contentDescription = label },
                        )
                        val status = if (delivery.completed) R.string.status_completed else R.string.status_pending
                        Text(stringResource(status))
                    }
                    if (writeFailed) WriteError()
                }
            }
        },
        confirmButton = {
            if (delivery != null) {
                TextButton(onClick = { onEdit(delivery) }, enabled = enabled) {
                    Text(stringResource(R.string.edit))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
        },
    )
}

@Composable
private fun EditorDialog(
    editor: DeliveryEditor,
    writing: Boolean,
    writeFailed: Boolean,
    onChange: (DeliveryEditor) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            val title = if (editor.id == null) R.string.new_delivery else R.string.edit_delivery
            Text(stringResource(title))
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = editor.title,
                    onValueChange = { onChange(editor.copy(title = it)) },
                    label = { Text(stringResource(R.string.title_field)) },
                    enabled = !writing,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = editor.subject,
                    onValueChange = { onChange(editor.copy(subject = it)) },
                    label = { Text(stringResource(R.string.subject_field)) },
                    enabled = !writing,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = editor.notes,
                    onValueChange = { onChange(editor.copy(notes = it)) },
                    label = { Text(stringResource(R.string.notes_field)) },
                    enabled = !writing,
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (writeFailed) WriteError()
            }
        },
        confirmButton = {
            TextButton(
                onClick = onSave,
                enabled = !writing && editor.title.isNotBlank() && editor.subject.isNotBlank(),
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !writing) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun WriteError() {
    Text(
        text = stringResource(R.string.write_error),
        color = MaterialTheme.colorScheme.error,
    )
}
