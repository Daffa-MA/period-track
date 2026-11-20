import io

# ---- ViewModel: expose last period ----
p = 'app/src/main/java/com/athaura/app/feature/profile/ProfileViewModel.kt'
s = io.open(p, encoding='utf-8').read()
s = s.replace('''    val periodDuration: Int = 5,''', '''    val periodDuration: Int = 5,
    val lastPeriodStart: LocalDate? = null,''', 1)
s = s.replace('''                    cycleLength = profile.cycleLength,
                    periodDuration = profile.periodDuration
                )''', '''                    cycleLength = profile.cycleLength,
                    periodDuration = profile.periodDuration,
                    lastPeriodStart = profile.lastPeriodStart
                )''', 1)
s = s.replace('''    fun setDarkMode(enabled: Boolean) {''', '''    fun setLastPeriodStart(date: LocalDate) {
        LocalProfileStore.setLastPeriodStart(date)
    }

    fun setDarkMode(enabled: Boolean) {''', 1)
io.open(p, 'w', encoding='utf-8').write(s)

# ---- Screen: date row + picker dialog ----
p = 'app/src/main/java/com/athaura/app/feature/profile/ProfileScreen.kt'
s = io.open(p, encoding='utf-8').read()

s = s.replace('''    var showCycleDialog by remember { mutableStateOf(false) }''',
              '''    var showCycleDialog by remember { mutableStateOf(false) }
    var showLastPeriodDialog by remember { mutableStateOf(false) }''', 1)

s = s.replace('''    if (showCycleDialog) {''', '''    if (showLastPeriodDialog) {
        LastPeriodDialog(
            initial = uiState.lastPeriodStart,
            onDismiss = { showLastPeriodDialog = false },
            onConfirm = { date ->
                viewModel.setLastPeriodStart(date)
                showLastPeriodDialog = false
                scope.launch { AppSnackbar.hostState.showSnackbar("Cycle dates recalculated") }
            }
        )
    }

    if (showCycleDialog) {''', 1)

s = s.replace('''            CycleSettingsCard(
                cycleLength = uiState.cycleLength,
                periodDuration = uiState.periodDuration,
                onEdit = { showCycleDialog = true }
            )''', '''            CycleSettingsCard(
                cycleLength = uiState.cycleLength,
                periodDuration = uiState.periodDuration,
                lastPeriodStart = uiState.lastPeriodStart,
                onEdit = { showCycleDialog = true },
                onEditLastPeriod = { showLastPeriodDialog = true }
            )''', 1)

s = s.replace('''private fun CycleSettingsCard(
    cycleLength: Int,
    periodDuration: Int,
    onEdit: () -> Unit
) {
    AnimatedAthauraCard(delayMs = 200) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            InfoItem("Cycle length", "$cycleLength days")
            InfoItem("Period length", "$periodDuration days")
''', '''private fun CycleSettingsCard(
    cycleLength: Int,
    periodDuration: Int,
    lastPeriodStart: LocalDate?,
    onEdit: () -> Unit,
    onEditLastPeriod: () -> Unit
) {
    AnimatedAthauraCard(delayMs = 200) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onEditLastPeriod),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Last period started",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = lastPeriodStart?.format(ProfileDate) ?: "Not set",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (lastPeriodStart == null) Palette.roseInk() else Palette.ink()
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        painter = painterResource(R.drawable.ic_calendar),
                        contentDescription = "Change last period date",
                        tint = Palette.inkMuted(),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            if (lastPeriodStart == null) {
                Text(
                    text = "Add it so cycle day, phase and predictions stop using a placeholder.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Palette.inkMuted()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Palette.hairline())
            )
            InfoItem("Cycle length", "$cycleLength days")
            InfoItem("Period length", "$periodDuration days")
''', 1)

# date picker dialog + formatter, appended before the file's end
s = s.rstrip('\n') + '''

private val ProfileDate = DateTimeFormatter.ofPattern("d MMM yyyy")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LastPeriodDialog(
    initial: LocalDate?,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit
) {
    val today = LocalDate.now()
    val state = rememberDatePickerState(
        initialSelectedDateMillis = (initial ?: today)
            .atStartOfDay(java.time.ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli(),
        selectableDates = object : SelectableDates {
            // A future start date would make the cycle maths lie, so it is not selectable.
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                utcTimeMillis <= today.atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
        }
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = state.selectedDateMillis
                    if (millis != null) {
                        onConfirm(LocalDate.ofEpochDay(millis / 86_400_000L))
                    } else {
                        onDismiss()
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    ) {
        DatePicker(
            state = state,
            title = {
                Text(
                    text = "First day of your last period",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)
                )
            }
        )
    }
}
'''

io.open(p, 'w', encoding='utf-8').write(s)
print('profile ui patched')