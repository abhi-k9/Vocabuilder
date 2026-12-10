package io.github.abhik9.vocabuilder.feature.study

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.abhik9.vocabuilder.core.designsystem.theme.VocabuilderTheme
import io.github.abhik9.vocabuilder.core.domain.study.SessionSummary
import io.github.abhik9.vocabuilder.core.model.StudyMode
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class StudySummaryTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun theSummaryOffersUndoAfterTheLastCard() {
        var undone = false
        compose.setContent {
            VocabuilderTheme {
                StudyScreen(
                    uiState = StudyUiState.Finished(SessionSummary(1, 1, 0, 0), nextDeck = null),
                    title = StudyTitle(StudyMode.DAILY_REVIEW, deck = null, isPractice = false),
                    canPronounce = false,
                    relatedWord = null,
                    onPronounce = {},
                    onLookUp = {},
                    onPronounceRelatedWord = {},
                    onDismissRelatedWord = {},
                    onClose = {},
                    onFlip = {},
                    onAnswer = {},
                    onChoose = {},
                    onContinueQuiz = {},
                    onUndo = { undone = true },
                    onToggleStar = {},
                    onMarkKnown = {},
                    onPractice = {},
                    onNextDeck = {},
                )
            }
        }

        compose.onNodeWithText("Undo last answer").performClick()
        compose.runOnIdle { assertTrue(undone) }
    }
}
