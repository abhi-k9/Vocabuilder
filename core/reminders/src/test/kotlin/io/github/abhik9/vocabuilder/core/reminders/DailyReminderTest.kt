package io.github.abhik9.vocabuilder.core.reminders

import io.github.abhik9.vocabuilder.core.common.diagnostics.EventLog
import io.github.abhik9.vocabuilder.core.domain.reminder.ReminderScheduler
import io.github.abhik9.vocabuilder.core.domain.study.BuildStudyPlanUseCase
import io.github.abhik9.vocabuilder.core.model.UserSettings
import io.github.abhik9.vocabuilder.core.testing.TestData
import io.github.abhik9.vocabuilder.core.testing.repository.FakeUserSettingsRepository
import io.github.abhik9.vocabuilder.core.testing.repository.FakeWordRepository
import java.time.LocalTime
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.runTest
import org.junit.Test

class DailyReminderTest {
    private val settings = FakeUserSettingsRepository(UserSettings(reminderEnabled = true, newWordsPerDay = 2))
    private val alarms = mutableListOf<LocalTime>()
    private val notifications = mutableListOf<Int>()
    private var postingFails = false
    private val reminder = DailyReminder(
        settings,
        BuildStudyPlanUseCase(FakeWordRepository.withProgress(), settings, TestData.clock),
        object : ReminderScheduler {
            override fun schedule(time: LocalTime) {
                alarms.add(time)
            }

            override fun cancel() = Unit
        },
        ReminderNotifier {
            check(!postingFails)
            notifications.add(it)
        },
        EventLog.NONE,
    )

    @Test
    fun onlyAlarmsWithCardsLeftNotify() = runTest {
        reminder.run(remind = false)
        reminder.run(remind = true)
        settings.setNewWordsPerDay(0)
        reminder.run(remind = true)
        settings.setReminderEnabled(false)
        reminder.run(remind = true)

        assertEquals(listOf(2), notifications)
        assertEquals(List(3) { UserSettings.DEFAULT_REMINDER_TIME }, alarms)
    }

    @Test
    fun aFailedNotificationDoesNotBreakTheNextAlarm() = runTest {
        postingFails = true
        assertFailsWith<IllegalStateException> { reminder.run(remind = true) }
        assertEquals(listOf(UserSettings.DEFAULT_REMINDER_TIME), alarms)
    }
}
