package io.github.abhik9.vocabuilder

import android.os.Build
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Exercise the real application graph, including the packaged vocabulary, Room, DataStore and navigation. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.O, Build.VERSION_CODES.BAKLAVA])
class AppFlowTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun reviewUndoAndStarThroughTheWordBrowser() {
        await(hasText("Start")).performClick()
        await(hasText("Show meaning")).performClick()
        await(hasText("Knew it")).performClick()
        await(hasText("1 of 10"))
        await(hasContentDescription("Undo last answer")).performClick()
        await(hasText("0 of 10"))
        await(hasContentDescription("Close")).performClick()

        await(hasText("Words")).performClick()
        await(hasSetTextAction()).performTextInput("abate")
        await(hasText("abate") and !hasSetTextAction()).performClick()
        await(hasContentDescription("Star this word")).performClick()
        await(hasContentDescription("Remove the star"))
        await(hasContentDescription("Back")).performClick()
        await(hasContentDescription("Starred"))
        await(hasText("Starred")).performClick()
        await(hasText("abate") and !hasSetTextAction())
    }

    private fun await(matcher: SemanticsMatcher) = compose.onNode(matcher).also {
        compose.waitUntil(timeoutMillis = 20_000) {
            compose.onAllNodes(matcher).fetchSemanticsNodes().size == 1
        }
    }
}
