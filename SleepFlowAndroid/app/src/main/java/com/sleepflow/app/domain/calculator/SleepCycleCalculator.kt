package com.sleepflow.app.domain.calculator

import com.sleepflow.app.domain.model.SleepCycleOption
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

object SleepCycleCalculator {

    val CYCLE_COUNTS = listOf(3, 4, 5, 6)
    const val DEFAULT_LATENCY_MINUTES = 15
    const val DEFAULT_CYCLE_MINUTES = 90

    fun calculateWakeUpOptions(
        bedtime: LocalDateTime,
        latencyMinutes: Int = DEFAULT_LATENCY_MINUTES,
        cycleDurationMinutes: Int = DEFAULT_CYCLE_MINUTES
    ): List<SleepCycleOption> {
        validateInputs(latencyMinutes, cycleDurationMinutes)
        val sleepOnset = bedtime.plusMinutes(latencyMinutes.toLong())

        return CYCLE_COUNTS.map { cycles ->
            val totalSleepMinutes = cycles * cycleDurationMinutes
            val wakeUpTime = sleepOnset.plusMinutes(totalSleepMinutes.toLong())
            SleepCycleOption(
                cycles = cycles,
                bedtime = bedtime,
                sleepOnset = sleepOnset,
                wakeUpTime = wakeUpTime,
                totalSleepMinutes = totalSleepMinutes,
                isRecommended = cycles == 5,
                recommendation = recommendationFor(cycles)
            )
        }
    }

    fun calculateBedtimeOptions(
        desiredWakeUpTime: LocalDateTime,
        latencyMinutes: Int = DEFAULT_LATENCY_MINUTES,
        cycleDurationMinutes: Int = DEFAULT_CYCLE_MINUTES
    ): List<SleepCycleOption> {
        validateInputs(latencyMinutes, cycleDurationMinutes)

        return CYCLE_COUNTS.map { cycles ->
            val totalSleepMinutes = cycles * cycleDurationMinutes
            val sleepOnset = desiredWakeUpTime.minusMinutes(totalSleepMinutes.toLong())
            val bedtime = sleepOnset.minusMinutes(latencyMinutes.toLong())
            SleepCycleOption(
                cycles = cycles,
                bedtime = bedtime,
                sleepOnset = sleepOnset,
                wakeUpTime = desiredWakeUpTime,
                totalSleepMinutes = totalSleepMinutes,
                isRecommended = cycles == 5,
                recommendation = recommendationFor(cycles)
            )
        }
    }

    fun formatTime(dateTime: LocalDateTime, use24Hour: Boolean): String {
        val pattern = if (use24Hour) "HH:mm" else "h:mm a"
        return dateTime.format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
    }

    fun formatDuration(totalMinutes: Int): String {
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return if (minutes == 0) "${hours}h" else "${hours}h ${minutes}m"
    }

    /**
     * Averages times of day (minutes after midnight) around the clock,
     * so 23:00 and 01:00 average to 00:00 and not to 12:00.
     */
    fun averageTimeOfDay(minutes: List<Int>): Int {
        if (minutes.isEmpty()) return 0
        val toAngle = 2 * PI / 1440
        val x = minutes.sumOf { cos(it * toAngle) }
        val y = minutes.sumOf { sin(it * toAngle) }

        // Times spread evenly around the clock have no direction: use the plain mean.
        if (hypot(x, y) < 1e-6) return minutes.average().roundToInt()
        return ((atan2(y, x) / toAngle).roundToInt() + 1440) % 1440
    }

    private fun validateInputs(latencyMinutes: Int, cycleDurationMinutes: Int) {
        require(latencyMinutes in 0..180) {
            "Sleep latency must be between 0 and 180 minutes."
        }
        require(cycleDurationMinutes in 30..180) {
            "Sleep cycle duration must be between 30 and 180 minutes."
        }
    }

    private fun recommendationFor(cycles: Int): String = when (cycles) {
        3 -> "Short rest estimate. Useful for brief recovery, though most adults need more."
        4 -> "Moderate rest estimate. May work for shorter nights."
        5 -> "Balanced estimate for many adults. Individual sleep needs vary."
        6 -> "Extended rest estimate. Helpful when catching up on rest."
        else -> "Estimated sleep duration based on ~90-minute cycles."
    }
}
