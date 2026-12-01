package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.MeasurementFieldEntity
import com.example.data.local.model.MeasurementTemplates
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.DashmeTopBar
import com.example.ui.components.DatePickerField
import com.example.ui.components.DropdownSelector
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.CoutureGold
import com.example.ui.theme.CoutureGoldSoft
import com.example.ui.theme.DeepPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusVioletBg
import com.example.ui.viewmodel.DashmeViewModel
import com.example.util.Formatters

@Composable
fun MeasurementsHubScreen(
    viewModel: DashmeViewModel,
    onBack: () -> Unit,
    onAddMeasurement: (Long) -> Unit,
    onEditMeasurement: (Long, Long) -> Unit,
    onCopyMeasurement: (Long, Long) -> Unit
) {
    val allMeasurements by viewModel.allMeasurements.collectAsStateWithLifecycle()
    val allCustomers by viewModel.allCustomers.collectAsStateWithLifecycle()

    val customerMap = remember(allCustomers) { allCustomers.associateBy { it.id } }
    var search by remember { mutableStateOf("") }
    var genderFilter by remember { mutableStateOf("ALL") }

    val filtered = remember(allMeasurements, customerMap, search, genderFilter) {
        allMeasurements.filter { m ->
            val custName = customerMap[m.measurement.customerId]?.fullName.orEmpty()
            val matchesSearch = search.isBlank() ||
                custName.contains(search, ignoreCase = true) ||
                m.measurement.garmentCategoryName.contains(search, ignoreCase = true)
            val matchesGender = genderFilter == "ALL" ||
                m.measurement.profileGender.equals(genderFilter, ignoreCase = true)
            matchesSearch && matchesGender
        }
    }

    Scaffold(
        topBar = {
            DashmeTopBar(
                title = "Measurement Book",
                subtitle = "${allMeasurements.size} saved profiles",
                onBack = onBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onAddMeasurement(0L) },
                containerColor = DeepPurple,
                contentColor = CoutureGold,
                modifier = Modifier.testTag("add_measurement_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "New Measurement")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search customer or garment category...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("ALL" to "All", "FEMALE" to "Female", "MALE" to "Male").forEach { (k, label) ->
                    FilterChip(
                        selected = genderFilter == k,
                        onClick = { genderFilter = k },
                        label = { Text(label) }
                    )
                }
            }

            if (filtered.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Default.Straighten,
                    title = "Digital Measurement Book",
                    message = "Record traditional female & male tailoring measurements in inches or centimetres.",
                    actionLabel = "Add Measurement",
                    onAction = { onAddMeasurement(0L) }
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.measurement.id }) { m ->
                        val cust = customerMap[m.measurement.customerId]
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEditMeasurement(m.measurement.customerId, m.measurement.id) },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            cust?.fullName ?: "Customer #${m.measurement.customerId}",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            "${m.measurement.garmentCategoryName} • ${Formatters.formatDate(m.measurement.recordedAt)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        StatusPill(
                                            "${m.measurement.profileGender} (${m.measurement.unit})",
                                            StatusVioletBg,
                                            RoyalPurple
                                        )
                                        IconButton(onClick = { onCopyMeasurement(m.measurement.customerId, m.measurement.id) }) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy to New", tint = RoyalPurple)
                                        }
                                    }
                                }
                                val preview = m.fields.filter { it.value > 0.0 }.take(6)
                                if (preview.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    val u = if (m.measurement.unit == "CM") "cm" else "in"
                                    Text(
                                        preview.joinToString("  •  ") { "${it.fieldName}: ${Formatters.formatMeasurementValue(it.value)}$u" },
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class EditableMeasurementRow(
    val fieldName: String,
    val sectionName: String,
    val valueText: String,
    val isCustom: Boolean
)

@Composable
fun MeasurementFormScreen(
    initialCustomerId: Long,
    measurementId: Long,
    copyFromId: Long,
    viewModel: DashmeViewModel,
    onBack: () -> Unit,
    onSaved: (Long) -> Unit
) {
    val context = LocalContext.current
    val customers by viewModel.activeCustomers.collectAsStateWithLifecycle()
    val categories by viewModel.garmentCategories.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var selectedCustomerId by remember { mutableStateOf(initialCustomerId) }
    var profileGender by remember { mutableStateOf("FEMALE") }
    var garmentCategory by remember { mutableStateOf("BLOUSE / TOP") }
    var unit by remember { mutableStateOf(settings.defaultMeasurementUnit.ifBlank { "INCHES" }) }
    var recordedAt by remember { mutableStateOf(System.currentTimeMillis()) }
    var fittingNotes by remember { mutableStateOf("") }
    var loaded by remember { mutableStateOf(false) }

    val fieldRows = remember { mutableStateListOf<EditableMeasurementRow>() }
    var showAddFieldDialog by remember { mutableStateOf(false) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showConvertPrompt by remember { mutableStateOf<String?>(null) }

    fun loadTemplateFields(gender: String, category: String) {
        val template = MeasurementTemplates.fieldsFor(gender, category)
        fieldRows.clear()
        template.forEach { t ->
            fieldRows.add(
                EditableMeasurementRow(
                    fieldName = t.fieldName,
                    sectionName = t.sectionName,
                    valueText = "",
                    isCustom = false
                )
            )
        }
    }

    LaunchedEffect(measurementId, copyFromId) {
        if (loaded) return@LaunchedEffect
        val targetId = if (measurementId > 0L) measurementId else copyFromId
        if (targetId > 0L) {
            val existing = viewModel.repository.getMeasurementWithFieldsSync(targetId)
            if (existing != null) {
                selectedCustomerId = existing.measurement.customerId
                profileGender = existing.measurement.profileGender
                garmentCategory = existing.measurement.garmentCategoryName
                unit = existing.measurement.unit
                recordedAt = if (measurementId > 0L) existing.measurement.recordedAt else System.currentTimeMillis()
                fittingNotes = existing.measurement.fittingNotes
                fieldRows.clear()
                existing.fields.sortedBy { it.sortOrder }.forEach { f ->
                    fieldRows.add(
                        EditableMeasurementRow(
                            fieldName = f.fieldName,
                            sectionName = f.sectionName,
                            valueText = if (f.value == 0.0) "" else Formatters.formatMeasurementValue(f.value),
                            isCustom = f.isCustom
                        )
                    )
                }
                loaded = true
                return@LaunchedEffect
            }
        }
        // Fresh measurement record
        val cust = customers.firstOrNull { it.id == selectedCustomerId }
        if (cust?.gender.equals("Male", ignoreCase = true)) {
            profileGender = "MALE"
            garmentCategory = "TOP / SHIRT / SENATOR"
        }
        loadTemplateFields(profileGender, garmentCategory)
        loaded = true
    }

    val availableCategories = remember(categories, profileGender) {
        categories.filter {
            it.genderProfile.equals(profileGender, ignoreCase = true) ||
                it.genderProfile.equals("UNISEX", ignoreCase = true)
        }.map { it.name }.distinct()
    }

    val sections = remember(fieldRows.toList()) {
        fieldRows.groupBy { it.sectionName }
    }

    Scaffold(
        topBar = {
            DashmeTopBar(
                title = when {
                    measurementId > 0L -> "Edit Measurements"
                    copyFromId > 0L -> "Copy to New Record"
                    else -> "New Measurement"
                },
                subtitle = if (copyFromId > 0L) "Copied from previous record" else null,
                onBack = onBack,
                actions = {
                    if (measurementId > 0L) {
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Measurement")
                        }
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                val custLabel = customers.firstOrNull { it.id == selectedCustomerId }
                    ?.let { "${it.fullName} (${it.customerNumber})" } ?: "Select Customer *"
                DropdownSelector(
                    label = "Customer *",
                    selectedLabel = custLabel,
                    options = customers.map { it.id to "${it.fullName} (${it.customerNumber})" },
                    onSelected = { selectedCustomerId = it },
                    enabled = customers.isNotEmpty()
                )
            }

            item {
                Text("Measurement Profile", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(6.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("FEMALE" to "Female", "MALE" to "Male").forEachIndexed { idx, (key, label) ->
                        SegmentedButton(
                            selected = profileGender == key,
                            onClick = {
                                if (profileGender != key) {
                                    profileGender = key
                                    val defaultCat = if (key == "MALE") "TOP / SHIRT / SENATOR" else "BLOUSE / TOP"
                                    garmentCategory = defaultCat
                                    loadTemplateFields(key, defaultCat)
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2)
                        ) {
                            Text(label)
                        }
                    }
                }
            }

            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DropdownSelector(
                        label = "Garment Category",
                        selectedLabel = garmentCategory,
                        options = availableCategories.map { it to it },
                        onSelected = { chosen ->
                            garmentCategory = chosen
                            loadTemplateFields(profileGender, chosen)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = { showAddCategoryDialog = true },
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Custom Category", modifier = Modifier.size(18.dp))
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DatePickerField(
                        label = "Measurement Date",
                        dateMillis = recordedAt,
                        onDateSelected = { recordedAt = it },
                        modifier = Modifier.weight(1f)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Unit", style = MaterialTheme.typography.labelSmall)
                        Spacer(modifier = Modifier.height(4.dp))
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            listOf("INCHES" to "in", "CM" to "cm").forEachIndexed { idx, (u, lbl) ->
                                SegmentedButton(
                                    selected = unit == u,
                                    onClick = {
                                        if (unit != u) {
                                            val hasValues = fieldRows.any { (it.valueText.toDoubleOrNull() ?: 0.0) > 0.0 }
                                            if (hasValues) showConvertPrompt = u else unit = u
                                        }
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2)
                                ) { Text(lbl) }
                            }
                        }
                    }
                }
            }

            sections.forEach { (sectionName, rows) ->
                item {
                    SectionHeader(sectionName)
                }
                val chunked = rows.chunked(2)
                items(chunked) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { row ->
                            val rowIdx = fieldRows.indexOfFirst {
                                it.fieldName == row.fieldName && it.sectionName == row.sectionName
                            }
                            OutlinedTextField(
                                value = row.valueText,
                                onValueChange = { input ->
                                    val filtered = input.filter { it.isDigit() || it == '.' }
                                    if (rowIdx >= 0) {
                                        fieldRows[rowIdx] = fieldRows[rowIdx].copy(valueText = filtered)
                                    }
                                },
                                label = {
                                    val unitShort = if (unit == "CM") "cm" else "in"
                                    Text("${row.fieldName} ($unitShort)", maxLines = 1)
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("measure_field_${row.fieldName}")
                            )
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = { showAddFieldDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Custom Measurement Field")
                }
            }

            item {
                OutlinedTextField(
                    value = fittingNotes,
                    onValueChange = { fittingNotes = it },
                    label = { Text("Special Fitting Instructions") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Button(
                    onClick = {
                        if (selectedCustomerId <= 0L) {
                            Toast.makeText(context, "Please select a customer", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val entities = fieldRows.mapIndexed { idx, row ->
                            MeasurementFieldEntity(
                                measurementId = measurementId,
                                fieldName = row.fieldName,
                                value = row.valueText.toDoubleOrNull() ?: 0.0,
                                sectionName = row.sectionName,
                                isCustom = row.isCustom,
                                sortOrder = idx
                            )
                        }
                        viewModel.saveMeasurementRecord(
                            measurementId = if (measurementId > 0L) measurementId else 0L,
                            customerId = selectedCustomerId,
                            profileGender = profileGender,
                            garmentCategoryName = garmentCategory,
                            unit = unit,
                            recordedAt = recordedAt,
                            fittingNotes = fittingNotes,
                            fields = entities,
                            onSaved = { savedId ->
                                Toast.makeText(context, "Measurements saved", Toast.LENGTH_SHORT).show()
                                onSaved(savedId)
                            }
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurple, contentColor = PureWhite),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_measurement_button")
                ) {
                    Text(if (measurementId > 0L) "Update Measurements" else "Save Measurement Record")
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showAddFieldDialog) {
        var newFieldName by remember { mutableStateOf("") }
        var newFieldValue by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddFieldDialog = false },
            title = { Text("Add Custom Field") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newFieldName,
                        onValueChange = { newFieldName = it },
                        label = { Text("Field Name (e.g. Agbada Width)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newFieldValue,
                        onValueChange = { newFieldValue = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Value (${if (unit == "CM") "cm" else "in"})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newFieldName.isNotBlank()) {
                            fieldRows.add(
                                EditableMeasurementRow(
                                    fieldName = newFieldName.trim(),
                                    sectionName = "Custom Fields",
                                    valueText = newFieldValue,
                                    isCustom = true
                                )
                            )
                            showAddFieldDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurple)
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showAddFieldDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showAddCategoryDialog) {
        var newCatName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false },
            title = { Text("New Garment Category") },
            text = {
                OutlinedTextField(
                    value = newCatName,
                    onValueChange = { newCatName = it },
                    label = { Text("Category Name (e.g. AGBADA / BUBA)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newCatName.isNotBlank()) {
                            viewModel.addCustomGarmentCategory(newCatName, profileGender) { createdName ->
                                garmentCategory = createdName
                                loadTemplateFields(profileGender, createdName)
                            }
                            showAddCategoryDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurple)
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showAddCategoryDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showConvertPrompt != null) {
        val targetUnit = showConvertPrompt!!
        AlertDialog(
            onDismissRequest = { showConvertPrompt = null },
            title = { Text("Switch Unit to ${if (targetUnit == "CM") "Centimetres" else "Inches"}") },
            text = { Text("Do you want to automatically convert the existing numbers to $targetUnit?") },
            confirmButton = {
                Button(
                    onClick = {
                        for (i in fieldRows.indices) {
                            val v = fieldRows[i].valueText.toDoubleOrNull()
                            if (v != null && v > 0.0) {
                                val converted = if (targetUnit == "CM") {
                                    Formatters.convertInchesToCm(v)
                                } else {
                                    Formatters.convertCmToInches(v)
                                }
                                fieldRows[i] = fieldRows[i].copy(valueText = Formatters.formatMeasurementValue(converted))
                            }
                        }
                        unit = targetUnit
                        showConvertPrompt = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurple)
                ) { Text("Convert Values") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        unit = targetUnit
                        showConvertPrompt = null
                    }
                ) { Text("Keep Numbers") }
            }
        )
    }

    if (showDeleteConfirm) {
        ConfirmDialog(
            title = "Delete Measurement Record?",
            message = "Remove this measurement record permanently?",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                showDeleteConfirm = false
                viewModel.deleteMeasurementRecord(measurementId)
                onBack()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}
