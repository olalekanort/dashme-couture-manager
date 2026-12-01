package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.local.entity.AttendanceEntity
import com.example.data.local.entity.AttendanceStatus
import com.example.data.local.entity.StaffEntity
import com.example.data.local.entity.StaffRole
import com.example.data.local.entity.StaffTaskEntity
import com.example.data.local.model.StaffWithDetails
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.CustomerAvatar
import com.example.ui.components.DashmeTopBar
import com.example.ui.components.DatePickerField
import com.example.ui.components.DropdownSelector
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.theme.CoutureGold
import com.example.ui.theme.CoutureGoldSoft
import com.example.ui.theme.DeepPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusCrimsonBg
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusEmeraldBg
import com.example.ui.viewmodel.DashmeViewModel
import com.example.util.Formatters
import java.util.Calendar

@Composable
fun StaffScreen(
    viewModel: DashmeViewModel,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val staffList by viewModel.allStaff.collectAsStateWithLifecycle()
    val allOrders by viewModel.allOrders.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val sym = settings.currencySymbol.ifBlank { "₦" }

    var selectedTab by remember { mutableIntStateOf(0) }
    var editingStaff by remember { mutableStateOf<StaffEntity?>(null) }
    var showStaffDialog by remember { mutableStateOf(false) }
    var attendanceTarget by remember { mutableStateOf<StaffWithDetails?>(null) }
    var taskTarget by remember { mutableStateOf<StaffWithDetails?>(null) }
    var pendingFineConfirm by remember { mutableStateOf<AttendanceEntity?>(null) }

    val todayStart = remember { Formatters.startOfDayMillis() }

    Scaffold(
        topBar = {
            DashmeTopBar(
                title = "Staff & Apprentices",
                subtitle = "${staffList.size} team members",
                onBack = onBack,
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Schedule, contentDescription = "Attendance Policy Settings")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingStaff = null
                    showStaffDialog = true
                },
                containerColor = DeepPurple,
                contentColor = CoutureGold,
                modifier = Modifier.testTag("add_staff_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Staff")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Policy Banner
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .clickable(onClick = onOpenSettings),
                colors = CardDefaults.cardColors(containerColor = CoutureGoldSoft.copy(alpha = 0.55f)),
                border = BorderStroke(1.dp, CoutureGold)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        "Shop Hours: ${Formatters.formatMinutesOfDay(settings.shopOpeningHour * 60 + settings.shopOpeningMinute)}  •  Grace Until: ${Formatters.formatMinutesOfDay(settings.latenessGraceHour * 60 + settings.latenessGraceMinute)}",
                        style = MaterialTheme.typography.labelLarge.copy(color = DeepPurple, fontWeight = FontWeight.Bold)
                    )
                    Text(
                        settings.latePolicyDescription.ifBlank { "Fines require explicit owner confirmation." },
                        style = MaterialTheme.typography.bodySmall,
                        color = DeepPurple.copy(alpha = 0.85f)
                    )
                }
            }

            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Team (${staffList.size})") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Attendance") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Tasks & Training") })
            }

            if (staffList.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Default.Badge,
                    title = "No Staff or Apprentices",
                    message = "Add tailors and apprentices to track attendance, training progress, and assigned orders.",
                    actionLabel = "Add Team Member",
                    onAction = {
                        editingStaff = null
                        showStaffDialog = true
                    }
                )
            } else {
                when (selectedTab) {
                    0 -> {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(staffList, key = { it.staff.id }) { item ->
                                val s = item.staff
                                Card(
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            CustomerAvatar(name = s.fullName, photoUri = s.photoUri, size = 48.dp)
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(s.fullName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                                Text(
                                                    "${StaffRole.displayLabel(s.role)} • ${s.status}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = RoyalPurple
                                                )
                                                if (s.phoneNumber.isNotBlank()) {
                                                    Text(s.phoneNumber, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                            IconButton(onClick = {
                                                editingStaff = s
                                                showStaffDialog = true
                                            }) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit Staff")
                                            }
                                        }
                                        if (s.role == StaffRole.APPRENTICE) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text("Apprentice Learning Progress: ${s.learningProgress}%", style = MaterialTheme.typography.labelSmall)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            LinearProgressIndicator(
                                                progress = { (s.learningProgress / 100f).coerceIn(0f, 1f) },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                        if (s.notes.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text("Notes: ${s.notes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(onClick = { attendanceTarget = item }, modifier = Modifier.weight(1f)) {
                                                Icon(Icons.Default.EventAvailable, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Attendance")
                                            }
                                            OutlinedButton(onClick = { taskTarget = item }, modifier = Modifier.weight(1f)) {
                                                Icon(Icons.Default.Assignment, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Assign Task")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        val allAttendance = staffList.flatMap { swd ->
                            swd.attendance.map { swd to it }
                        }.sortedByDescending { it.second.dateMillis }

                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                Text("Quick Mark Today (${Formatters.formatDate(todayStart)})", style = MaterialTheme.typography.titleSmall)
                            }
                            items(staffList, key = { "today_${it.staff.id}" }) { swd ->
                                val todayRecord = swd.attendance.firstOrNull { it.dateMillis == todayStart }
                                Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(swd.staff.fullName, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                todayRecord?.let {
                                                    "${AttendanceStatus.displayLabel(it.status)} • In: ${Formatters.formatMinutesOfDay(it.checkInTimeMinutes)}"
                                                } ?: "Not marked yet today",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Button(
                                            onClick = { attendanceTarget = swd },
                                            colors = ButtonDefaults.buttonColors(containerColor = DeepPurple)
                                        ) {
                                            Text(if (todayRecord == null) "Mark" else "Edit")
                                        }
                                    }
                                }
                            }

                            if (allAttendance.isNotEmpty()) {
                                item {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("Attendance Log", style = MaterialTheme.typography.titleSmall)
                                }
                                items(allAttendance, key = { "att_${it.second.id}" }) { (swd, att) ->
                                    Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("${swd.staff.fullName} • ${Formatters.formatDate(att.dateMillis)}", style = MaterialTheme.typography.titleSmall)
                                                val (bg, fg) = when (att.status) {
                                                    AttendanceStatus.PRESENT -> StatusEmeraldBg to StatusEmerald
                                                    AttendanceStatus.LATE -> StatusAmberBg to StatusAmber
                                                    AttendanceStatus.AUTHORISED_ABSENCE -> CoutureGoldSoft to DeepPurple
                                                    else -> StatusCrimsonBg to StatusCrimson
                                                }
                                                StatusPill(AttendanceStatus.displayLabel(att.status), bg, fg)
                                            }
                                            if (att.checkInTimeMinutes != null) {
                                                Text("Check-in: ${Formatters.formatMinutesOfDay(att.checkInTimeMinutes)}", style = MaterialTheme.typography.bodySmall)
                                            }
                                            if (att.permissionBeforeDeadline) {
                                                Text("Permission recorded before deadline", style = MaterialTheme.typography.labelSmall, color = StatusEmerald)
                                            }
                                            if (att.status == AttendanceStatus.LATE && att.lateActionType == "FINE_PENDING") {
                                                Spacer(modifier = Modifier.height(6.dp))
                                                OutlinedButton(
                                                    onClick = { pendingFineConfirm = att },
                                                    border = BorderStroke(1.dp, StatusCrimson)
                                                ) {
                                                    Text(
                                                        "Confirm Proposed Fine (${Formatters.currency(att.fineAmount, sym)})",
                                                        color = StatusCrimson
                                                    )
                                                }
                                            } else if (att.fineConfirmedByOwner && att.fineAmount > 0.0) {
                                                Text(
                                                    "Owner-confirmed fine: ${Formatters.currency(att.fineAmount, sym)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = StatusCrimson
                                                )
                                            }
                                            if (att.notes.isNotBlank()) {
                                                Text("Notes: ${att.notes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        val allTasks = staffList.flatMap { swd ->
                            swd.tasks.map { swd.staff to it }
                        }.sortedByDescending { it.second.createdAt }

                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (allTasks.isEmpty()) {
                                item {
                                    EmptyStateView(
                                        icon = Icons.Default.Assignment,
                                        title = "No Tasks Assigned",
                                        message = "Assign production or apprentice training tasks from the Team tab."
                                    )
                                }
                            } else {
                                items(allTasks, key = { "task_${it.second.id}" }) { (staff, task) ->
                                    Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(task.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                                Text(
                                                    "${staff.fullName} • ${task.taskType} • ${task.status}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = RoyalPurple
                                                )
                                                if (task.performanceNotes.isNotBlank()) {
                                                    Text(task.performanceNotes, style = MaterialTheme.typography.bodySmall)
                                                }
                                            }
                                            if (task.status != "COMPLETED") {
                                                IconButton(onClick = {
                                                    viewModel.saveStaffTask(
                                                        task.copy(status = "COMPLETED", completedAt = System.currentTimeMillis())
                                                    )
                                                }) {
                                                    Icon(Icons.Default.CheckCircle, contentDescription = "Mark Completed", tint = StatusEmerald)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showStaffDialog) {
        StaffFormDialog(
            existing = editingStaff,
            viewModel = viewModel,
            onDismiss = { showStaffDialog = false },
            onSave = { staff ->
                viewModel.saveStaff(staff) {
                    showStaffDialog = false
                    Toast.makeText(context, "Staff member saved", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    if (attendanceTarget != null) {
        val target = attendanceTarget!!
        RecordAttendanceDialog(
            staff = target.staff,
            graceMinutes = settings.latenessGraceHour * 60 + settings.latenessGraceMinute,
            defaultFineAmount = settings.defaultLateFineAmount,
            currencySymbol = sym,
            onDismiss = { attendanceTarget = null },
            onSave = { att ->
                viewModel.recordAttendance(att) {
                    attendanceTarget = null
                    Toast.makeText(context, "Attendance saved", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    if (taskTarget != null) {
        val target = taskTarget!!
        AssignTaskDialog(
            staff = target.staff,
            orders = allOrders.map { it.order.id to "${it.order.orderNumber} - ${it.order.garmentStyleName}" },
            onDismiss = { taskTarget = null },
            onSave = { task ->
                viewModel.saveStaffTask(task) {
                    taskTarget = null
                    Toast.makeText(context, "Task assigned", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    if (pendingFineConfirm != null) {
        val att = pendingFineConfirm!!
        ConfirmDialog(
            title = "Confirm Late Arrival Fine?",
            message = "Fines are never applied automatically. Confirm applying a ${Formatters.currency(att.fineAmount, sym)} late arrival fine to this attendance record?",
            confirmLabel = "Confirm Fine",
            isDestructive = true,
            onConfirm = {
                viewModel.confirmAttendanceFine(att.id, att.fineAmount)
                pendingFineConfirm = null
            },
            onDismiss = { pendingFineConfirm = null }
        )
    }
}

@Composable
private fun StaffFormDialog(
    existing: StaffEntity?,
    viewModel: DashmeViewModel,
    onDismiss: () -> Unit,
    onSave: (StaffEntity) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(existing?.fullName ?: "") }
    var phone by remember { mutableStateOf(existing?.phoneNumber ?: "") }
    var address by remember { mutableStateOf(existing?.address ?: "") }
    var photoUri by remember { mutableStateOf(existing?.photoUri ?: "") }
    var role by remember { mutableStateOf(existing?.role ?: StaffRole.APPRENTICE) }
    var status by remember { mutableStateOf(existing?.status ?: "ACTIVE") }
    var progress by remember { mutableFloatStateOf((existing?.learningProgress ?: 0).toFloat()) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            viewModel.importPickedPhoto(uri, "staff") { path ->
                if (path != null) photoUri = path
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Team Member" else "Edit Team Member") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CustomerAvatar(name = name.ifBlank { "S" }, photoUri = photoUri, size = 44.dp)
                    OutlinedButton(onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Photo")
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("staff_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                DropdownSelector(
                    label = "Role",
                    selectedLabel = StaffRole.displayLabel(role),
                    options = StaffRole.all.map { it to StaffRole.displayLabel(it) },
                    onSelected = { role = it }
                )
                DropdownSelector(
                    label = "Status",
                    selectedLabel = status,
                    options = listOf("ACTIVE" to "Active", "ON_LEAVE" to "On Leave", "INACTIVE" to "Inactive"),
                    onSelected = { status = it }
                )
                if (role == StaffRole.APPRENTICE) {
                    Text("Learning Progress: ${progress.toInt()}%", style = MaterialTheme.typography.labelSmall)
                    Slider(value = progress, onValueChange = { progress = it }, valueRange = 0f..100f)
                }
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Address") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Performance / Training Notes") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        Toast.makeText(context, "Staff name is required", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    onSave(
                        (existing ?: StaffEntity(fullName = name)).copy(
                            fullName = name.trim(),
                            phoneNumber = phone.trim(),
                            address = address.trim(),
                            photoUri = photoUri,
                            role = role,
                            status = status,
                            learningProgress = progress.toInt(),
                            notes = notes.trim()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = DeepPurple)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun RecordAttendanceDialog(
    staff: StaffEntity,
    graceMinutes: Int,
    defaultFineAmount: Double,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (AttendanceEntity) -> Unit
) {
    val nowCal = remember { Calendar.getInstance() }
    val defaultMins = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)
    var dateMillis by remember { mutableStateOf(Formatters.startOfDayMillis()) }
    var checkInHour by remember { mutableStateOf((defaultMins / 60).toString()) }
    var checkInMin by remember { mutableStateOf((defaultMins % 60).toString().padStart(2, '0')) }
    var status by remember {
        mutableStateOf(if (defaultMins > graceMinutes) AttendanceStatus.LATE else AttendanceStatus.PRESENT)
    }
    var permissionBeforeDeadline by remember { mutableStateOf(false) }
    var proposeFine by remember { mutableStateOf(false) }
    var fineAmountText by remember { mutableStateOf(Formatters.formatMeasurementValue(defaultFineAmount)) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Attendance • ${staff.fullName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DatePickerField(
                    label = "Date",
                    dateMillis = dateMillis,
                    onDateSelected = { dateMillis = Formatters.startOfDayMillis(it) }
                )
                DropdownSelector(
                    label = "Attendance Status",
                    selectedLabel = AttendanceStatus.displayLabel(status),
                    options = AttendanceStatus.all.map { it to AttendanceStatus.displayLabel(it) },
                    onSelected = { status = it }
                )
                if (status == AttendanceStatus.PRESENT || status == AttendanceStatus.LATE) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = checkInHour,
                            onValueChange = { checkInHour = it.filter { c -> c.isDigit() }.take(2) },
                            label = { Text("Hour (0-23)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = checkInMin,
                            onValueChange = { checkInMin = it.filter { c -> c.isDigit() }.take(2) },
                            label = { Text("Min (0-59)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (status == AttendanceStatus.AUTHORISED_ABSENCE || status == AttendanceStatus.LATE) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = permissionBeforeDeadline,
                            onCheckedChange = { permissionBeforeDeadline = it }
                        )
                        Text("Permission recorded before deadline", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (status == AttendanceStatus.LATE) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = proposeFine, onCheckedChange = { proposeFine = it })
                        Text("Propose fine (requires owner confirmation)", style = MaterialTheme.typography.bodySmall)
                    }
                    if (proposeFine) {
                        OutlinedTextField(
                            value = fineAmountText,
                            onValueChange = { fineAmountText = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Proposed Fine ($currencySymbol)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes / Reason") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val h = (checkInHour.toIntOrNull() ?: 9).coerceIn(0, 23)
                    val m = (checkInMin.toIntOrNull() ?: 0).coerceIn(0, 59)
                    val mins = if (status == AttendanceStatus.PRESENT || status == AttendanceStatus.LATE) h * 60 + m else null
                    onSave(
                        AttendanceEntity(
                            staffId = staff.id,
                            dateMillis = dateMillis,
                            checkInTimeMinutes = mins,
                            status = status,
                            permissionBeforeDeadline = permissionBeforeDeadline,
                            lateActionType = if (status == AttendanceStatus.LATE && proposeFine) "FINE_PENDING" else "NONE",
                            fineAmount = if (status == AttendanceStatus.LATE && proposeFine) (fineAmountText.toDoubleOrNull() ?: 0.0) else 0.0,
                            fineConfirmedByOwner = false,
                            notes = notes.trim()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = DeepPurple)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AssignTaskDialog(
    staff: StaffEntity,
    orders: List<Pair<Long, String>>,
    onDismiss: () -> Unit,
    onSave: (StaffTaskEntity) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var taskType by remember { mutableStateOf("PRODUCTION") }
    var orderId by remember { mutableStateOf<Long?>(null) }
    var perfNotes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Assign Task • ${staff.fullName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task / Training Activity *") },
                    singleLine = true
                )
                DropdownSelector(
                    label = "Task Type",
                    selectedLabel = if (taskType == "TRAINING") "Training Activity" else "Order Production",
                    options = listOf("PRODUCTION" to "Order Production", "TRAINING" to "Training Activity"),
                    onSelected = { taskType = it }
                )
                if (orders.isNotEmpty()) {
                    val orderOpts = listOf<Pair<Long?, String>>(null to "No linked order") + orders
                    val lbl = orderOpts.firstOrNull { it.first == orderId }?.second ?: "No linked order"
                    DropdownSelector(
                        label = "Related Order (Optional)",
                        selectedLabel = lbl,
                        options = orderOpts,
                        onSelected = { orderId = it }
                    )
                }
                OutlinedTextField(
                    value = perfNotes,
                    onValueChange = { perfNotes = it },
                    label = { Text("Performance / Training Notes") },
                    maxLines = 2
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) {
                        Toast.makeText(context, "Enter a task title", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    onSave(
                        StaffTaskEntity(
                            staffId = staff.id,
                            orderId = orderId,
                            title = title.trim(),
                            taskType = taskType,
                            performanceNotes = perfNotes.trim()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = DeepPurple)
            ) { Text("Assign") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
