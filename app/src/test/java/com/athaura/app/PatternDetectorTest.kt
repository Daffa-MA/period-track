package com.athaura.app

import com.athaura.app.domain.insights.CycleDayEntry
import com.athaura.app.domain.insights.CycleDayMapper
import com.athaura.app.domain.insights.PatternDetector
import com.athaura.app.domain.insights.PmsWindowDetector
import com.athaura.app.domain.insights.TrendDetector
import com.athaura.app.domain.model.DailyTracking
import com.athaura.app.domain.usecase.CyclePhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.random.Random

/**
 * A pattern engine that finds patterns in noise is worse than no engine at all: it would make a paid
 * feature actively misleading. These tests plant a known pattern, then feed the detector random data
 * and insist it stays quiet.
 */
class PatternDetectorTest {

    private val epoch = LocalDate.of(2026, 10, 1)
    private val cycleLength = 28
    private val periodDuration = 5

    private fun episodeStarts(count: Int): List<LocalDate> =
        (0 until count).map { epoch.plusDays(it * cycleLength.toLong()) }

    private fun makeEntries(
        cycles: Int,
        symptomDays: IntRange,
        symptom: String
    ): List<CycleDayEntry> {
        val starts = episodeStarts(cycles)
        val entries = mutableListOf<CycleDayEntry>()
        starts.forEachIndexed { index, start ->
            // Log the same window of days in every cycle: day 3..12 logging, symptoms on 20..26.
            (1..28).forEach { day ->
                val date = start.plusDays(day - 1L)
                val symptoms = if (day in symptomDays) listOf(symptom) else emptyList()
                entries += CycleDayEntry(
                    date = date,
                    cycleDay = day,
                    cycleIndex = index,
                    entry = DailyTracking(
                        date = date,
                        mood = null,
                        symptoms = symptoms,
                        menstrualFlow = if (day <= 5) "Medium" else null,
                        painIntensity = null,
                        energyLevel = null,
                        notes = null
                    )
                )
            }
        }
        return entries
    }

    @Test
    fun `a planted luteal symptom is found with its evidence`() {
        val entries = makeEntries(cycles = 3, symptomDays = 20..26, symptom = "Cramps")

        val patterns = PatternDetector.detect(entries, cycleLength, periodDuration)

        val cramps = patterns.firstOrNull { it.symptom == "Cramps" }
        assertNotNull("the planted pattern was missed", cramps)
        assertEquals(CyclePhase.Luteal, cramps!!.phase)
        assertEquals(21, cramps.insideOccurrences)
        assertEquals(0, cramps.outsideOccurrences)
        assertTrue("p value must clear the threshold: ${cramps.pValue}", cramps.pValue <= 0.05)
        // 7 of 13 luteal days against 0 outside: a large but not perfect difference.
        assertTrue("effect must be reported: ${cramps.effect}", cramps.effect > 0.5)
    }

    @Test
    fun `random data produces almost no patterns`() {
        val random = Random(7)
        val symptomPool = listOf("Cramps", "Headache", "Bloating", "Acne", "Fatigue")
        var falsePositives = 0

        repeat(20) { dataset ->
            val starts = episodeStarts(3)
            val entries = mutableListOf<CycleDayEntry>()
            starts.forEachIndexed { index, start ->
                (1..28).forEach { day ->
                    val date = start.plusDays(day - 1L)
                    val symptoms = if (random.nextInt(100) < 25) {
                        listOf(symptomPool[random.nextInt(symptomPool.size)])
                    } else {
                        emptyList()
                    }
                    entries += CycleDayEntry(
                        date = date,
                        cycleDay = day,
                        cycleIndex = index,
                        entry = DailyTracking(
                            date = date,
                            mood = null,
                            symptoms = symptoms,
                            menstrualFlow = null,
                            painIntensity = null,
                            energyLevel = null,
                            notes = null
                        )
                    )
                }
            }
            falsePositives += PatternDetector.detect(entries, cycleLength, periodDuration).size
        }

        // 20 random datasets, 5 symptoms, 4 phases: chance will occasionally squeak through, so the
        // bar is "rare", not "never". Anything above this means the guards stopped working.
        assertTrue("too many patterns invented from noise: $falsePositives", falsePositives <= 2)
    }

    @Test
    fun `the permutation test is reproducible`() {
        val entries = makeEntries(cycles = 3, symptomDays = 20..26, symptom = "Cramps")
        val first = PatternDetector.detect(entries, cycleLength, periodDuration).first()
        val second = PatternDetector.detect(entries, cycleLength, periodDuration).first()
        assertEquals(first.pValue, second.pValue, 0.0)
    }

    @Test
    fun `two cycles are not enough to claim a pattern`() {
        val entries = makeEntries(cycles = 2, symptomDays = 20..26, symptom = "Cramps")
        assertTrue(PatternDetector.detect(entries, cycleLength, periodDuration).isEmpty())
    }

    @Test
    fun `logged days are placed in the right cycle day`() {
        val dates = (0 until 3).flatMap { start ->
            listOf(
                epoch.plusDays(start * 28L),
                epoch.plusDays(start * 28L + 27)
            )
        }
        val entries = dates.map { date ->
            DailyTracking(date, null, emptyList(), null, null, null, null)
        }

        val mapped = CycleDayMapper.map(entries, listOf(epoch, epoch.plusDays(28), epoch.plusDays(56)))
        assertEquals(1, mapped[0].cycleDay)
        assertEquals(28, mapped[1].cycleDay)
    }

    @Test
    fun `a symptom window before the period is located`() {
        val entries = makeEntries(cycles = 3, symptomDays = 24..26, symptom = "Bloating")

        val window = PmsWindowDetector.detect(entries, cycleLength)

        assertNotNull(window)
        assertEquals("Bloating", window!!.symptom)
        // Days 24..26 of a 28-day cycle sit four, three and two days before the next period.
        assertTrue(
            "window ${window.fromOffset}..${window.toOffset} should sit inside -4..-2",
            window.fromOffset >= -4 && window.toOffset <= -2
        )
        assertEquals(3, window.cyclesUsed)
        assertTrue(window.rateInsideWindow > window.rateOutsideWindow)
    }

    @Test
    fun `no pms window without enough cycles`() {
        val entries = makeEntries(cycles = 2, symptomDays = 24..26, symptom = "Bloating")
        assertNull(PmsWindowDetector.detect(entries, cycleLength))
    }

    @Test
    fun `an energy trend across the cycle is found`() {
        val starts = episodeStarts(3)
        val entries = mutableListOf<CycleDayEntry>()
        starts.forEachIndexed { index, start ->
            (1..20).forEach { day ->
                val date = start.plusDays(day - 1L)
                entries += CycleDayEntry(
                    date = date,
                    cycleDay = day,
                    cycleIndex = index,
                    entry = DailyTracking(
                        date = date,
                        mood = null,
                        symptoms = emptyList(),
                        menstrualFlow = null,
                        painIntensity = null,
                        energyLevel = (6 - day / 4).coerceIn(1, 5),
                        notes = null
                    )
                )
            }
        }

        val trends = TrendDetector.detect(entries)
        val energy = trends.firstOrNull { it.metric == "energy" }
        assertNotNull("the declining energy trend was missed", energy)
        assertTrue("slope should be negative: ${energy!!.slopePerDay}", energy.slopePerDay < 0)
        assertTrue(energy.daysUsed >= TrendDetector.MIN_DAYS)
    }

    @Test
    fun `too few days means no trend is claimed`() {
        val start = episodeStarts(1).first()
        val entries = (1..10).map { day ->
            CycleDayEntry(
                date = start.plusDays(day - 1L),
                cycleDay = day,
                cycleIndex = 0,
                entry = DailyTracking(
                    date = start.plusDays(day - 1L),
                    mood = null,
                    symptoms = emptyList(),
                    menstrualFlow = null,
                    painIntensity = null,
                    energyLevel = 5 - day / 3,
                    notes = null
                )
            )
        }
        assertTrue(TrendDetector.detect(entries).isEmpty())
    }
}
