import io

p = 'app/src/main/java/com/athaura/app/feature/tracking/DailyTrackingScreen.kt'
s = io.open(p, encoding='utf-8').read()

start = s.index('    ) {\n        item {', s.index('LazyColumn('))
end = s.index('\n    }\n}\n\n@Composable\nprivate fun TrackingHeader')

block = '''    ) {
        item {
            StaggerIn(0) {
                TrackingHeader(
                    date = uiState.date,
                    hasSavedEntry = uiState.hasSavedEntry,
                    onBack = onCancel
                )
            }
        }

        item {
            StaggerIn(1) {
                CompletionStrip(
                    filled = uiState.filledSections,
                    total = uiState.totalSections
                )
            }
        }

        if (uiState.error != null) {
            item {
                ErrorMessage(message = uiState.error.orEmpty())
            }
        }

        item {
            StaggerIn(2) {
                LogSection(
                    title = "How are you feeling?",
                    helper = uiState.selectedMood ?: "Pick one",
                    filled = uiState.selectedMood != null
                ) {
                    MoodChips(
                        selectedMood = uiState.selectedMood,
                        options = viewModel.moodOptions,
                        onSelect = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.setMood(it)
                        }
                    )
                }
            }
        }

        item {
            val count = uiState.selectedSymptoms.size
            StaggerIn(3) {
                LogSection(
                    title = "Any symptoms?",
                    helper = if (count > 0) "$count selected" else "Select any",
                    filled = count > 0
                ) {
                    SymptomChips(
                        selectedSymptoms = uiState.selectedSymptoms,
                        options = viewModel.symptomOptions,
                        onToggle = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.toggleSymptom(it)
                        }
                    )
                }
            }
        }

        item {
            StaggerIn(4) {
                LogSection(
                    title = "Menstrual flow",
                    helper = uiState.selectedFlow ?: "Pick one",
                    filled = uiState.selectedFlow != null
                ) {
                    FlowSelector(
                        selectedFlow = uiState.selectedFlow,
                        options = viewModel.flowOptions,
                        onSelect = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.setFlow(it)
                        }
                    )
                }
            }
        }

        item {
            StaggerIn(5) {
                LogSection(
                    title = "Pain level",
                    helper = if (uiState.painTouched) painWord(uiState.painIntensity) else "0 – 10",
                    filled = uiState.painTouched
                ) {
                    PainSlider(
                        intensity = uiState.painIntensity,
                        onChange = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.setPainIntensity(it)
                        }
                    )
                }
            }
        }

        item {
            StaggerIn(6) {
                LogSection(
                    title = "Energy level",
                    helper = if (uiState.energyTouched) "${uiState.energyLevel} / 5" else "1 – 5",
                    filled = uiState.energyTouched
                ) {
                    EnergySelector(
                        // Untouched energy would still draw three bars and read "Moderate",
                        // which looks like a value the user chose. Show an empty scale instead.
                        level = if (uiState.energyTouched) uiState.energyLevel else 0,
                        onChange = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.setEnergyLevel(it)
                        }
                    )
                }
            }
        }

        item {
            StaggerIn(7) {
                LogSection(
                    title = "Notes",
                    helper = "${uiState.notes.length} / 280",
                    filled = uiState.notes.isNotBlank()
                ) {
                    NotesField(notes = uiState.notes, onChange = { viewModel.setNotes(it) })
                }
            }
        }

        item {
            StaggerIn(8) {
                ActionButtons(
                    canSave = uiState.canSave,
                    saveLabel = if (uiState.hasSavedEntry) "Update log" else "Save log",
                    onSave = { viewModel.saveTracking() },
                    onCancel = onCancel
                )
            }
        }
    }'''

s = s[:start] + block + s[end:]
io.open(p, 'w', encoding='utf-8').write(s)
print('block rewritten')
