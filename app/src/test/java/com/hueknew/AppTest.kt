package com.hueknew

import androidx.activity.viewModels
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import androidx.work.WorkManager
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException
import java.util.concurrent.TimeUnit

private const val PHONE = "w411dp-h891dp-xhdpi"

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = PHONE)
class AppTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun shot(name: String) {
        rule.waitForIdle()
        rule.onNode(isRoot()).captureRoboImage("${System.getProperty("shots.dir")}/$name.png")
    }

    // Android's ViewModel factory keeps the first Application it sees. A phone only has one, but
    // Robolectric makes one per test, so always go through the store the screen is really using.
    private val store: QuestionStore
        get() {
            val game: GameViewModel by rule.activity.viewModels()
            return game.getApplication<HueKnewApp>().store
        }

    @After fun clearProgress() = store.resetProgress()

    private fun assertLeft(category: Category, used: Int) {
        val left = store.bank.value.count(category) - used
        rule.onNodeWithContentDescription("${category.colorName}, ${category.topic}, $left unseen questions").assertExists()
    }

    private fun wedge(color: String) = rule.onNodeWithContentDescription("$color,", substring = true)

    @Test fun everyColorAsksRevealsAndScores() {
        Category.entries.forEach { assertLeft(it, used = 0) }
        shot("wheel")
        Category.entries.forEach { category ->
            // performClick sends a real touch, so this also proves the wedge hit areas are right.
            wedge(category.colorName).performClick()
            rule.onNodeWithText(category.topic).assertIsDisplayed()
            shot("question-${category.key}")
            rule.onNodeWithText("Show answer").performClick()
            shot("answer-${category.key}")
            rule.onNodeWithText("Got it").performClick()
            rule.onNodeWithContentDescription("${category.colorName}: 1 right out of 1").assertExists()
            assertLeft(category, used = 1)
        }
        wedge("Blue").performClick()
        rule.onNodeWithText("Show answer").performClick()
        rule.onNodeWithText("Missed it").performClick()
        rule.onNodeWithContentDescription("Blue: 1 right out of 2").assertExists()
        assertLeft(Category.BLUE, used = 2)
        shot("wheel-scored")
    }

    @Test fun backingOutBeforeTheAnswerDoesNotUseUpTheQuestion() {
        wedge("Pink").performClick()
        rule.onNodeWithText("Show answer").assertIsDisplayed()
        rule.onNodeWithText("Back to wheel").performClick()
        assertLeft(Category.PINK, used = 0)
        assertTrue(store.seen.isEmpty())
    }

    @Test fun rollingGivesOneToSixAndClearsAfterTheQuestion() {
        val game: GameViewModel by rule.activity.viewModels()
        rule.onNodeWithText("Roll, move, then pick a color.").assertExists()
        repeat(12) {
            rule.onNodeWithText("Roll the die").performScrollTo().performClick()
            rule.mainClock.advanceTimeBy(1_000) // let the die settle
            assertTrue(game.state.roll in 1..6)
            rule.onNodeWithText("You rolled a ${game.state.roll}. Now pick a color.").assertExists()
        }
        shot("wheel-rolled")
        wedge("Green").performClick()
        rule.onNodeWithText("Show answer").performClick()
        rule.onNodeWithText("Got it").performClick()
        rule.onNodeWithText("Roll, move, then pick a color.").assertExists()
    }

    @Test fun weeklyCheckIsScheduledAtLaunch() {
        val work = WorkManager.getInstance(rule.activity).getWorkInfosForUniqueWork("refresh-questions").get()
        assertEquals(1, work.size)
        assertEquals(TimeUnit.DAYS.toMillis(7), work.single().periodicityInfo?.repeatIntervalMillis)
    }

    @Test fun badLinkIsExplained() {
        rule.onNodeWithText("Question bank").performScrollTo().performClick()
        shot("bank")
        rule.onNode(hasSetTextAction()).performScrollTo().performTextReplacement("http://example.com/q.txt")
        rule.onNodeWithText("Save and update now").performScrollTo().performClick()
        rule.waitUntil(5_000) {
            runCatching { rule.onNodeWithText("Update failed", substring = true).assertExists() }.isSuccess
        }
        shot("bank-error")
    }

    @Test @Config(qualifiers = "w891dp-h411dp-night-xhdpi") fun landscapeDark() = shot("wheel-landscape-dark")

    @Test @Config(qualifiers = "w320dp-h568dp-xhdpi", fontScale = 1.5f) fun smallPhoneLargeText() {
        shot("wheel-small-large-text")
        wedge("Green").performClick()
        rule.onNodeWithText("Show answer").performClick()
        shot("answer-small-large-text")
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuestionStoreTest {
    private val app = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test fun refreshAddsQuestionsThatSurviveARestart() = runBlocking {
        val store = QuestionStore(app) { "[blue]\nBrand new question? | Yep\n" }
        store.sourceUrl = "https://example.com/q.txt"
        val size = store.bank.value.size
        assertEquals(1, store.refresh())
        assertEquals(0, store.refresh())
        assertEquals(size + 1, store.bank.value.size)
        assertEquals(size + 1, QuestionStore(app).bank.value.size)
    }

    @Test fun aBadDownloadKeepsWhatWeHad() {
        var body = "[blue]\nBrand new question? | Yep\n"
        val store = QuestionStore(app) { body }
        store.sourceUrl = "https://example.com/q.txt"
        runBlocking { store.refresh() }
        val size = store.bank.value.size
        body = "<html>Not found</html>"
        assertThrows(IOException::class.java) { runBlocking { store.refresh() } }
        assertEquals(size, store.bank.value.size)
        assertEquals(size, QuestionStore(app).bank.value.size)
    }

    @Test fun aFinishedColorStartsOver() {
        val store = QuestionStore(app)
        val total = store.bank.value.count(Category.PINK)
        repeat(total) { store.markSeen(store.draw(Category.PINK)!!) }
        store.markSeen(store.draw(Category.BLUE)!!)
        assertEquals(0, store.bank.value.fresh(Category.PINK, store.seen))
        assertTrue(store.draw(Category.PINK) != null)
        assertEquals(total, store.bank.value.fresh(Category.PINK, store.seen))
        assertEquals(1, store.seen.size)
    }
}
