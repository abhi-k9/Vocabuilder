package io.github.abhik9.vocabuilder.core.reminders

import io.github.abhik9.vocabuilder.core.common.diagnostics.EventLog
import io.github.abhik9.vocabuilder.core.domain.reminder.ReminderScheduler
import io.github.abhik9.vocabuilder.core.domain.repository.UserSettingsRepository
import io.github.abhik9.vocabuilder.core.domain.study.BuildStudyPlanUseCase
import io.github.abhik9.vocabuilder.core.domain.study.StudyRequest
import io.github.abhik9.vocabuilder.core.model.StudyMode
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/** What the reminder does when its alarm goes off, or when the system cleared or moved the alarm. */
class DailyReminder @Inject constructor(
    private val settingsRepository: UserSettingsRepository,
    private val buildPlan: BuildStudyPlanUseCase,
    private val scheduler: ReminderScheduler,
    private val notifier: ReminderNotifier,
    private val log: EventLog,
) {
    suspend fun run(remind: Boolean) {
        val settings = settingsRepository.settings.first()
        if (!settings.reminderEnabled) return
        // Set the next one before querying Room or posting a notification. Either can fail.
        scheduler.schedule(settings.reminderTime)
        if (!remind) return

        val cards = buildPlan(StudyRequest(StudyMode.DAILY_REVIEW)).wordIds.size
        when {
            cards == 0 -> log.record { "reminder: nothing to study today" }
            notifier.show(cards) -> log.record { "reminder: shown, $cards cards" }
            else -> log.record { "reminder: notifications aren't allowed" }
        }
    }
}
