package com.example.venue_booking_app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.venue_booking_app.RoomResponse
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
fun RoomsScreen(
    rooms: List<RoomResponse>,
    isLoading: Boolean,
    errorMessage: String? = null,
    onBackClick: () -> Unit,
    onOpenBooking: ((RoomResponse) -> Unit)? = null,
    onBookRoomClick: (
        room: RoomResponse,
        date: String,
        startTime: String,
        endTime: String
    ) -> Unit = { _, _, _, _ -> }
) {
    if(isLoading){
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AppColors.Background),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(
                color = AppColors.PrimaryLight
            )
        }
    }
    else{
        var search by remember {
            mutableStateOf("")
        }
        var roomTypeExpanded by remember {
            mutableStateOf(false)
        }
        var filterDialogVisible by remember {
            mutableStateOf(false)
        }
        var selectedRoomType by remember {
            mutableStateOf("All Room Types")
        }
        var minCapacity by remember {
            mutableStateOf("")
        }
        var selectedFeatures by remember {
            mutableStateOf(setOf<String>())
        }
        var selectedRoom by remember {
            mutableStateOf<RoomResponse?>(null)
        }
        var bookingDate by remember {
            mutableStateOf(LocalDate.now())
        }
        var startTime by remember {
            mutableStateOf("09:00")
        }
        var endTime by remember {
            mutableStateOf("10:00")
        }
        var formError by remember {
            mutableStateOf<String?>(null)
        }
        var errorDialogMessage by remember {
            mutableStateOf<String?>(null)
        }
        var activeTimeField by remember {
            mutableStateOf<BookingTimeField?>(null)
        }

        val roomTypes = roomTypeOptions(rooms)
        val featureOptions = featureOptions(rooms)
        val minimumCapacity =
            minCapacity.toIntOrNull()

        val filteredRooms = filterRooms(
            rooms = rooms,
            search = search,
            selectedRoomType = selectedRoomType,
            minimumCapacity = minimumCapacity,
            selectedFeatures = selectedFeatures
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AppColors.Background)
                .padding(16.dp)
        ) {
            ScreenHeader(
            title = "Explore Rooms",
                onBackClick = onBackClick
            )

            Spacer(
                modifier = Modifier.height(16.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.spacedBy(12.dp)
            ) {
                FilterTextField(
                    value = search,
                    onValueChange = {
                        search = it
                    },
                    placeholder =
                        "Room name, code, or location...",
                    modifier = Modifier.weight(1f)
                )

                Button(
                    onClick = {
                        filterDialogVisible = true
                    },
                    modifier = Modifier.height(56.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.Primary
                    )
                ) {
                    Text("Filter")
                }
            }

            Spacer(
                modifier = Modifier.height(18.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.SpaceBetween
            ) {
                Text(
                    text =
                        "${filteredRooms.size} of ${rooms.size} rooms",
                    color = AppColors.Muted,
                    fontWeight = FontWeight.SemiBold
                )

                if (
                    search.isNotBlank() ||
                    selectedRoomType != "All Room Types" ||
                    minCapacity.isNotBlank() ||
                    selectedFeatures.isNotEmpty()
                ) {
                    TextButton(
                        onClick = {
                            search = ""
                            selectedRoomType = "All Room Types"
                            minCapacity = ""
                            selectedFeatures = emptySet()
                        }
                    ) {
                        Text("Clear filters")
                    }
                }
            }

            Spacer(
                modifier = Modifier.height(10.dp)
            )

            if (filteredRooms.isEmpty()) {
                Text(
                    text = errorMessage ?: "No rooms were returned.",
                    color = if (errorMessage == null) {
                        AppColors.Muted
                    } else {
                        AppColors.DangerText
                    }
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement =
                    Arrangement.spacedBy(14.dp)
            ) {
                items(filteredRooms) { room ->
                    RoomCard(
                        room = room,
                        onBookRoomClick = {
                            if (onOpenBooking != null) onOpenBooking(it) else selectedRoom = it
                            formError = null
                        }
                    )
                }
            }
        }

        if (filterDialogVisible) {
            AlertDialog(
                onDismissRequest = {
                    filterDialogVisible = false
                    roomTypeExpanded = false
                },
                containerColor = AppColors.Surface,
                titleContentColor = AppColors.Text,
                textContentColor = AppColors.Text,
                title = {
                    Text("Filter Rooms")
                },
                text = {
                    Column(
                        verticalArrangement =
                            Arrangement.spacedBy(16.dp)
                    ) {
                        Column {
                            FilterLabel("Room Type")
                            ExposedDropdownMenuBox(
                                expanded = roomTypeExpanded,
                                onExpandedChange = {
                                    roomTypeExpanded =
                                        !roomTypeExpanded
                                }
                            ) {
                                OutlinedTextField(
                                    value = selectedRoomType,
                                    onValueChange = {},
                                    readOnly = true,
                                    modifier = Modifier
                                        .menuAnchor(
                                            ExposedDropdownMenuAnchorType
                                                .PrimaryNotEditable,
                                            true
                                        )
                                        .fillMaxWidth(),
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults
                                            .TrailingIcon(
                                                expanded =
                                                    roomTypeExpanded
                                            )
                                    },
                                    singleLine = true,
                                    colors = filterTextFieldColors()
                                )

                                ExposedDropdownMenu(
                                    expanded = roomTypeExpanded,
                                    onDismissRequest = {
                                        roomTypeExpanded = false
                                    }
                                ) {
                                    roomTypes.forEach { type ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(type)
                                            },
                                            onClick = {
                                                selectedRoomType = type
                                                roomTypeExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Column {
                            FilterLabel("Min Capacity")
                            FilterTextField(
                                value = minCapacity,
                                onValueChange = {
                                    minCapacity =
                                        it.filter { char ->
                                            char.isDigit()
                                        }
                                },
                                placeholder = "e.g. 30",
                                keyboardType = KeyboardType.Number
                            )
                        }

                        if (featureOptions.isNotEmpty()) {
                            Column(
                                verticalArrangement =
                                    Arrangement.spacedBy(10.dp)
                            ) {
                                FilterLabel(
                                    "Required Equipment / Features"
                                )

                                FlowRow(
                                    horizontalArrangement =
                                        Arrangement.spacedBy(10.dp),
                                    verticalArrangement =
                                        Arrangement.spacedBy(10.dp)
                                ) {
                                    featureOptions.forEach { feature ->
                                        FeatureChip(
                                            text = feature,
                                            selected =
                                                feature in
                                                    selectedFeatures,
                                            onClick = {
                                                selectedFeatures =
                                                    if (
                                                        feature in
                                                            selectedFeatures
                                                    ) {
                                                        selectedFeatures -
                                                            feature
                                                    } else {
                                                        selectedFeatures +
                                                            feature
                                                    }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            filterDialogVisible = false
                        }
                    ) {
                        Text(
                            text = "Apply",
                            color = AppColors.PrimaryLight
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            selectedRoomType = "All Room Types"
                            minCapacity = ""
                            selectedFeatures = emptySet()
                        }
                    ) {
                        Text(
                            text = "Clear",
                            color = AppColors.Muted
                        )
                    }
                }
            )
        }

        selectedRoom?.let { room ->
            AlertDialog(
                onDismissRequest = {
                    selectedRoom = null
                    formError = null
                },
                containerColor = AppColors.Surface,
                titleContentColor = AppColors.Text,
                textContentColor = AppColors.Text,
                title = {
                    Text("Book ${room.roomName}")
                },
                text = {
                    Column(
                        verticalArrangement =
                            Arrangement.spacedBy(12.dp)
                    ) {
                        BookingDateDropdownField(
                            selectedDate = bookingDate,
                            onDateSelected = {
                                bookingDate = it
                            }
                        )

                        PickerValueField(
                            value = formatBookingSlotForDisplay(
                                parseBookingSlot(startTime)
                                    ?: LocalTime.of(9, 0)
                            ),
                            label = "Start time",
                            onClick = {
                                activeTimeField = BookingTimeField.Start
                            }
                        )

                        PickerValueField(
                            value = formatBookingSlotForDisplay(
                                parseBookingSlot(endTime)
                                    ?: LocalTime.of(10, 0)
                            ),
                            label = "End time",
                            onClick = {
                                activeTimeField = BookingTimeField.End
                            }
                        )

                        formError?.let {
                            Text(
                                text = it,
                                color = AppColors.DangerText
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val validationError =
                                validateBookingSelection(
                                    date = bookingDate,
                                    startTime = startTime,
                                    endTime = endTime
                                )

                            if (validationError == null) {
                                val startValue =
                                    parseBookingSlot(startTime)!!
                                val endValue =
                                    parseBookingSlot(endTime)!!

                                onBookRoomClick(
                                    room,
                                    formatBookingDateForApi(bookingDate),
                                    formatBookingSlot(startValue),
                                    formatBookingSlot(endValue)
                                )
                                selectedRoom = null
                                formError = null
                            } else {
                                formError = validationError
                                errorDialogMessage = validationError
                            }
                        }
                    ) {
                        Text(
                            text = "Book",
                            color = AppColors.PrimaryLight
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            selectedRoom = null
                            formError = null
                        }
                    ) {
                        Text(
                            text = "Cancel",
                            color = AppColors.Muted
                        )
                    }
                }
            )
        }

        activeTimeField?.let { timeField ->
            val currentValue = if (timeField == BookingTimeField.Start) {
                startTime
            } else {
                endTime
            }

            BookingTimePickerDialog(
                title = if (timeField == BookingTimeField.Start) {
                    "Select start time"
                } else {
                    "Select end time"
                },
                selectedTime = parseBookingSlot(currentValue)
                    ?: LocalTime.of(9, 0),
                onTimeSelected = {
                    val formatted = formatBookingSlot(it)
                    if (timeField == BookingTimeField.Start) {
                        startTime = formatted
                    } else {
                        endTime = formatted
                    }
                    activeTimeField = null
                },
                onDismiss = {
                    activeTimeField = null
                }
            )
        }

        AppErrorDialog(
            title = "Booking error",
            message = errorDialogMessage,
            onDismiss = {
                errorDialogMessage = null
            }
        )
    }

}

fun roomTypeOptions(
    rooms: List<RoomResponse>
): List<String> =
    listOf("All Room Types") +
        rooms.mapNotNull { it.roomType }
            .distinct()
            .sorted()

fun featureOptions(
    rooms: List<RoomResponse>
): List<String> =
    rooms.flatMap { room ->
        room.features.orEmpty()
            .mapNotNull { feature -> feature.name }
    }
        .distinct()
        .sorted()

fun filterRooms(
    rooms: List<RoomResponse>,
    search: String,
    selectedRoomType: String,
    minimumCapacity: Int?,
    selectedFeatures: Set<String>
): List<RoomResponse> =
    rooms.filter { room ->
        val matchesSearch =
            search.isBlank() ||
                room.roomName.contains(
                    search,
                    ignoreCase = true
                ) ||
                room.roomCode.orEmpty().contains(
                    search,
                    ignoreCase = true
                ) ||
                room.location.orEmpty().contains(
                    search,
                    ignoreCase = true
                )

        val matchesType =
            selectedRoomType == "All Room Types" ||
                room.roomType == selectedRoomType

        val matchesCapacity =
            minimumCapacity == null ||
                room.capacity >= minimumCapacity

        val roomFeatureNames =
            room.features.orEmpty()
                .mapNotNull { it.name }
                .toSet()

        val matchesFeatures =
            selectedFeatures.isEmpty() ||
                selectedFeatures.all { it in roomFeatureNames }

        matchesSearch &&
            matchesType &&
            matchesCapacity &&
            matchesFeatures
    }

fun bookingDateOptions(
    startDate: LocalDate = LocalDate.now(),
    days: Int = 60
): List<LocalDate> =
    (0 until days).map {
        startDate.plusDays(it.toLong())
    }

fun bookingTimeOptions(): List<String> =
    generateSequence(LocalTime.of(8, 0)) {
        it.plusMinutes(30)
    }
        .takeWhile {
            !it.isAfter(LocalTime.of(18, 0))
        }
        .map {
            formatBookingSlotForDisplay(it)
        }
        .toList()

fun formatBookingDateForDisplay(
    value: LocalDate
): String =
    value.format(bookingDateDisplayFormatter())

fun parseBookingDateDisplay(
    value: String
): LocalDate? =
    runCatching {
        LocalDate.parse(
            value.trim(),
            bookingDateDisplayFormatter()
        )
    }.getOrNull()

fun formatBookingDateForApi(
    value: LocalDate
): String =
    value.format(DateTimeFormatter.ISO_LOCAL_DATE)

private fun bookingDateDisplayFormatter(): DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd-MM-uuuu", Locale.US)
        .withResolverStyle(ResolverStyle.STRICT)

fun parseBookingSlot(
    value: String
): LocalTime? {
    val time = runCatching {
        LocalTime.parse(
            value.trim(),
            DateTimeFormatter.ofPattern("H:mm")
        )
    }.getOrNull() ?: runCatching {
        LocalTime.parse(
            value.trim().uppercase(),
            DateTimeFormatter.ofPattern("h:mm a", Locale.US)
        )
    }.getOrNull() ?: runCatching {
        LocalTime.parse(
            value.trim().uppercase(),
            DateTimeFormatter.ofPattern("h:mma", Locale.US)
        )
    }.getOrNull() ?: return null

    val opensAt = LocalTime.of(BookingOpeningHour, 0)
    val closesAt = LocalTime.of(BookingClosingHour, 0)
    val isHalfHourSlot = time.minute == 0 || time.minute == 30
    val isInBookingHours =
        !time.isBefore(opensAt) && !time.isAfter(closesAt)

    return if (isHalfHourSlot && isInBookingHours) {
        time
    } else {
        null
    }
}

fun formatBookingSlot(
    value: LocalTime
): String =
    value.format(DateTimeFormatter.ofPattern("HH:mm"))

fun formatBookingSlotForDisplay(
    value: LocalTime
): String =
    value.format(DateTimeFormatter.ofPattern("hh:mm a", Locale.US))

fun isValidBookingTimeRange(
    startTime: LocalTime,
    endTime: LocalTime
): Boolean =
    endTime.isAfter(startTime)

fun isValidBookingDateTimeRange(
    date: LocalDate,
    startTime: LocalTime,
    endTime: LocalTime,
    now: LocalDateTime = LocalDateTime.now()
): Boolean {
    val startsAt = LocalDateTime.of(date, startTime)
    return !date.isBefore(now.toLocalDate()) &&
        startsAt.isAfter(now) &&
        isValidBookingTimeRange(startTime, endTime)
}

fun validateBookingSelection(
    date: LocalDate,
    startTime: String,
    endTime: String,
    now: LocalDateTime = LocalDateTime.now()
): String? {
    if (date.isBefore(now.toLocalDate())) {
        return "Choose today or a future date."
    }

    val startValue = parseBookingSlot(startTime)
        ?: return "Choose a start time using 30-minute slots from 08:00 AM to 06:00 PM."
    val endValue = parseBookingSlot(endTime)
        ?: return "Choose an end time using 30-minute slots from 08:00 AM to 06:00 PM."

    if (!isValidBookingTimeRange(startValue, endValue)) {
        return "End time must be after start time."
    }

    if (LocalDateTime.of(date, startValue).isBefore(now) ||
        LocalDateTime.of(date, startValue) == now
    ) {
        return "Choose a future booking start time."
    }

    return null
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun PickerValueField(
    value: String,
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            enabled = enabled,
            readOnly = true,
            label = { Text(label) },
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(
                    expanded = false
                )
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            colors = filterTextFieldColors()
        )

        Box(
            modifier = Modifier
                .matchParentSize()
                .semantics { contentDescription = "$label, $value" }
                .clickable(enabled = enabled, onClick = onClick)
        )
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun BookingDateDropdownField(
    selectedDate: LocalDate,
    label: String = "Date",
    enabled: Boolean = true,
    onDateSelected: (LocalDate) -> Unit,
) {
    var expanded by remember {
        mutableStateOf(false)
    }
    val density = LocalDensity.current
    val dropdownOffset = with(density) {
        IntOffset(0, 64.dp.roundToPx())
    }
    val datePickerState =
        rememberDatePickerState(
            initialSelectedDateMillis =
                selectedDate.toStartOfDayMillis(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(
                    utcTimeMillis: Long
                ): Boolean =
                    localDateFromMillis(utcTimeMillis)
                        .let { !it.isBefore(LocalDate.now()) }
            },
            yearRange = LocalDate.now().year..LocalDate.now().plusYears(2).year
        )

    Box(
        modifier = Modifier.fillMaxWidth()
    ) {
        PickerValueField(
            value = formatBookingDateForDisplay(selectedDate),
            label = label,
            enabled = enabled,
            onClick = {
                datePickerState.selectedDateMillis = selectedDate.toStartOfDayMillis()
                datePickerState.displayedMonthMillis = selectedDate.withDayOfMonth(1).toStartOfDayMillis()
                expanded = true
            }
        )

        if (expanded) {
            Popup(
                alignment = Alignment.TopStart,
                offset = dropdownOffset,
                onDismissRequest = {
                    expanded = false
                },
                properties = PopupProperties(
                    focusable = true
                )
            ) {
                Surface(
                    modifier = Modifier
                        .width(360.dp)
                        .heightIn(max = 560.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = AppColors.Surface,
                    tonalElevation = 8.dp,
                    shadowElevation = 8.dp
                ) {
                    Column {
                        DatePicker(
                            state = datePickerState,
                            modifier = Modifier.height(460.dp),
                            colors = bookingDatePickerColors()
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = 14.dp,
                                    vertical = 10.dp
                                ),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = {
                                    expanded = false
                                }
                            ) {
                                Text(
                                    text = "Cancel",
                                    color = AppColors.Muted
                                )
                            }

                            TextButton(
                                onClick = {
                                    datePickerState.selectedDateMillis
                                        ?.let {
                                            onDateSelected(
                                                localDateFromMillis(it)
                                            )
                                        }
                                    expanded = false
                                }
                            ) {
                                Text(
                                    text = "Select",
                                    color = AppColors.PrimaryLight,
                                    fontWeight = FontWeight.Bold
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
@OptIn(ExperimentalMaterial3Api::class)
private fun bookingDatePickerColors(): DatePickerColors =
    DatePickerDefaults.colors(
        containerColor = AppColors.Surface,
        titleContentColor = AppColors.Text,
        headlineContentColor = AppColors.Text,
        weekdayContentColor = AppColors.Muted,
        subheadContentColor = AppColors.Muted,
        yearContentColor = AppColors.Text,
        currentYearContentColor = AppColors.PrimaryLight,
        selectedYearContainerColor = AppColors.Primary,
        selectedDayContainerColor = AppColors.Primary,
        selectedDayContentColor = AppColors.Text,
        todayContentColor = AppColors.PrimaryLight,
        todayDateBorderColor = AppColors.PrimaryLight,
        dayContentColor = AppColors.Text,
        disabledDayContentColor = AppColors.Disabled,
        navigationContentColor = AppColors.Text
    )

@Composable
internal fun BookingTimePickerDialog(
    title: String,
    selectedTime: LocalTime,
    onTimeSelected: (LocalTime) -> Unit,
    onDismiss: () -> Unit
) {
    var slot by remember(selectedTime) {
        mutableIntStateOf((selectedTime.hour - BookingOpeningHour) * 2 + selectedTime.minute / 30)
    }
    val time = LocalTime.of(BookingOpeningHour, 0).plusMinutes(slot * 30L)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.Surface,
        titleContentColor = AppColors.Text,
        title = { Text(title) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = formatBookingSlotForDisplay(time),
                    color = AppColors.Text,
                    style = MaterialTheme.typography.headlineMedium
                )
                BookingTimeDial(slot = slot, onSlotChange = { slot = it })
                Text(
                    text = "Drag the hand or tap to choose a 30-minute slot.",
                    color = AppColors.Muted,
                    fontSize = 13.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onTimeSelected(time) }) {
                Text("Select", color = AppColors.PrimaryLight)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = AppColors.Muted)
            }
        }
    )
}

private const val BookingOpeningHour = 8
private const val BookingClosingHour = 18
private const val LastBookingSlot = (BookingClosingHour - BookingOpeningHour) * 2
private const val DialStartAngle = -225f
private const val DialSweep = 270f

@Composable
private fun BookingTimeDial(slot: Int, onSlotChange: (Int) -> Unit) {
    val labelMeasurer = rememberTextMeasurer()
    val updateSlot by rememberUpdatedState(onSlotChange)

    Canvas(
        Modifier
            .widthIn(max = 280.dp)
            .fillMaxWidth()
            .aspectRatio(1f)
            .semantics {
                contentDescription = "Booking time dial"
                stateDescription = formatBookingSlotForDisplay(
                    LocalTime.of(BookingOpeningHour, 0).plusMinutes(slot * 30L)
                )
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = slot.toFloat(),
                    range = 0f..LastBookingSlot.toFloat(),
                    steps = LastBookingSlot - 1
                )
                setProgress {
                    updateSlot(it.roundToInt().coerceIn(0, LastBookingSlot))
                    true
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val midpoint = Offset(size.width / 2f, size.height / 2f)
                    fun selectAt(position: Offset) {
                        val offset = position - midpoint
                        if (offset.getDistance() < 16.dp.toPx()) return
                        val angle = Math.toDegrees(atan2(offset.y, offset.x).toDouble()).toFloat()
                        val fromStart = (angle - DialStartAngle + 360f) % 360f
                        val onArc = if (fromStart > (360f + DialSweep) / 2f) 0f else fromStart
                        updateSlot((onArc / DialSweep * LastBookingSlot).roundToInt().coerceIn(0, LastBookingSlot))
                    }

                    selectAt(down.position)
                    down.consume()
                    do {
                        val pointer = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                            ?: break
                        if (pointer.pressed) selectAt(pointer.position)
                        pointer.consume()
                    } while (pointer.pressed)
                }
            }
    ) {
        val radius = size.minDimension / 2f

        fun pointAt(index: Int, distance: Float): Offset {
            val angle = Math.toRadians((DialStartAngle + DialSweep * index / LastBookingSlot).toDouble())
            return center + Offset(cos(angle).toFloat(), sin(angle).toFloat()) * distance
        }

        drawCircle(AppColors.Input, radius)
        val handTip = pointAt(slot, radius * 0.64f)
        drawLine(AppColors.PrimaryLight, center, handTip, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(AppColors.PrimaryLight, radius = 4.dp.toPx(), center = center)
        drawCircle(AppColors.PrimaryLight, radius = 6.dp.toPx(), center = handTip)

        for (index in 0..LastBookingSlot) {
            val isHour = index % 2 == 0
            val color = if (index == slot) AppColors.PrimaryLight else AppColors.Muted
            drawLine(
                color = color,
                start = pointAt(index, radius * if (isHour) 0.70f else 0.73f),
                end = pointAt(index, radius * 0.77f),
                strokeWidth = if (isHour) 2.dp.toPx() else 1.dp.toPx()
            )
            if (isHour) {
                val hour = BookingOpeningHour + index / 2
                val label = labelMeasurer.measure(
                    text = (if (hour > 12) hour - 12 else hour).toString(),
                    style = TextStyle(color = color, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                )
                val position = pointAt(index, radius * 0.87f)
                drawText(label, topLeft = position - Offset(label.size.width / 2f, label.size.height / 2f))
            }
        }
    }
}

internal enum class BookingTimeField {
    Start,
    End
}

private fun LocalDate.toStartOfDayMillis(): Long =
    atStartOfDay(ZoneOffset.UTC)
        .toInstant()
        .toEpochMilli()

private fun localDateFromMillis(
    millis: Long
): LocalDate =
    java.time.Instant.ofEpochMilli(millis)
        .atZone(ZoneOffset.UTC)
        .toLocalDate()

@Composable
private fun FilterLabel(
    text: String
) {
    Text(
        text = text,
        color = AppColors.Muted,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun FilterTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = {
            Text(
                text = placeholder,
                color = AppColors.Muted
            )
        },
        singleLine = true,
        keyboardOptions =
            KeyboardOptions(keyboardType = keyboardType),
        colors = filterTextFieldColors()
    )
}

@Composable
private fun filterTextFieldColors() =
    OutlinedTextFieldDefaults.colors(
        focusedContainerColor = AppColors.Input,
        unfocusedContainerColor = AppColors.Input,
        focusedBorderColor = AppColors.Primary,
        unfocusedBorderColor = AppColors.Outline,
        focusedTextColor = AppColors.Text,
        unfocusedTextColor = AppColors.Text,
        cursorColor = AppColors.Text
    )

@Composable
private fun FeatureChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = if (selected) {
            AppColors.Primary
        } else {
            AppColors.Input
        },
        modifier = Modifier.border(
            width = 1.dp,
            color = if (selected) {
                AppColors.PrimaryLight
            } else {
                AppColors.Outline
            },
            shape = RoundedCornerShape(24.dp)
        )
    ) {
        Text(
            text = text,
            color = AppColors.Text,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(
                horizontal = 16.dp,
                vertical = 9.dp
            )
        )
    }
}

@Composable
private fun RoomCard(
    room: RoomResponse,
    onBookRoomClick: (RoomResponse) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.Surface
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.SpaceBetween
            ) {
                Text(
                    text = room.roomName,
                    color = AppColors.Text,
                    fontSize = 20.sp
                )

                Text(
                    text = if (room.isAvailable) {
                        "Available"
                    } else {
                        "Unavailable"
                    },
                    color = if (room.isAvailable) {
                        AppColors.SuccessText
                    } else {
                        AppColors.DangerText
                    }
                )
            }

            Spacer(
                modifier = Modifier.height(8.dp)
            )

            Text(
                text = "Location: ${room.location ?: "Location unavailable"}",
                color = AppColors.Muted
            )

            Text(
                text = "Capacity: ${room.capacity}",
                color = AppColors.Muted
            )

            Text(
                text = "Type: ${
                    room.roomType ?: "Room"
                }",
                color = AppColors.Muted
            )

            room.features
                ?.takeIf { it.isNotEmpty() }
                ?.let {
                    val featureNames = it.mapNotNull { feature ->
                        feature.name
                    }

                    Spacer(
                        modifier = Modifier.height(8.dp)
                    )

                    Text(
                        text = featureNames.joinToString(", "),
                        color = AppColors.PrimaryLight
                    )
                }

            Spacer(
                modifier = Modifier.height(14.dp)
            )

            Button(
                onClick = {
                    onBookRoomClick(room)
                },
                enabled = room.isAvailable,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.Primary
                )
            ) {
                Text("Book Room")
            }
        }
    }
}
