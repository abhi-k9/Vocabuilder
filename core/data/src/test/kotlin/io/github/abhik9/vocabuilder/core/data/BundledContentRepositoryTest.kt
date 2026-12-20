package io.github.abhik9.vocabuilder.core.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.abhik9.vocabuilder.core.content.ContentLoader
import io.github.abhik9.vocabuilder.core.data.repository.BundledContentRepository
import io.github.abhik9.vocabuilder.core.data.repository.RoomProgressRepository
import io.github.abhik9.vocabuilder.core.data.repository.RoomWordRepository
import io.github.abhik9.vocabuilder.core.database.VocabuilderDatabase
import io.github.abhik9.vocabuilder.core.model.Answer
import io.github.abhik9.vocabuilder.core.model.Review
import io.github.abhik9.vocabuilder.core.model.StudyMode
import io.github.abhik9.vocabuilder.core.model.WordProgress
import io.github.abhik9.vocabuilder.core.testing.TestData
import io.github.abhik9.vocabuilder.core.testing.diagnostics.RecordingEventLog
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BundledContentRepositoryTest {
    private lateinit var database: VocabuilderDatabase
    private val log = RecordingEventLog()

    private val files = mutableMapOf(
        "index.json" to """{ "packs": ["gre"] }""",
        "gre/pack.json" to """{ "id": "gre", "name": "GRE", "decks": ["common-01"] }""",
        "gre/common-01.json" to deck("abate", "wane"),
    )

    private fun deck(vararg words: String) = """
        {
          "level": "common",
          "number": 1,
          "words": [${words.joinToString(",") { word(it) }}]
        }
    """.trimIndent()

    private fun word(headword: String) = """
        {
          "word": "$headword",
          "senses": [{ "pos": "verb", "definition": "to $headword", "example": "It will $headword." }]
        }
    """.trimIndent()

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            VocabuilderDatabase::class.java,
        ).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun copiesTheBundledPacksAndBecomesReady() = runTest {
        val content = repository(StandardTestDispatcher(testScheduler))
        assertFalse(content.isReady.value)

        content.syncBundledContent()

        assertTrue(content.isReady.value)
        val words = RoomWordRepository(database.contentDao())
        assertEquals(listOf("abate", "wane"), words.observeWordSummaries().first().map { it.headword }.sorted())
        assertEquals(listOf("gre/common-01"), words.observeDecks().first().map { it.id })
        assertEquals(mapOf("abate" to "gre:abate", "wane" to "gre:wane"), words.observeHeadwordIds().first())
        assertTrue(log.messages.single().startsWith("content: copied gre, 2 words in "), log.messages.single())
    }

    @Test
    fun updatesChangedPacksAndKeepsProgress() = runTest {
        val content = repository(StandardTestDispatcher(testScheduler))
        content.syncBundledContent()
        RoomProgressRepository(database.progressDao(), log).setStarred("gre:abate", true)

        files["gre/common-01.json"] = deck("abate", "laud")
        content.syncBundledContent()

        val words = RoomWordRepository(database.contentDao()).observeWordSummaries().first().associateBy { it.headword }
        assertEquals(setOf("abate", "laud"), words.keys)
        assertEquals(WordProgress("gre:abate", starred = true), words.getValue("abate").progress)
    }

    @Test
    fun addingADeckKeepsReviewHistoryAndAllExistingProgress() = runTest {
        val content = repository(StandardTestDispatcher(testScheduler))
        content.syncBundledContent()
        val progress = RoomProgressRepository(database.progressDao(), log)
        val saved = WordProgress(
            wordId = "gre:abate",
            stage = 4,
            dueDay = TestData.TODAY.plusDays(35),
            introducedDay = TestData.TODAY.minusDays(10),
            lastReviewed = TestData.NOW,
            reviewCount = 8,
            lapseCount = 2,
            starred = true,
            alreadyKnown = true,
        )
        progress.recordAnswer(
            saved,
            Review("gre:abate", TestData.NOW, knew = true, StudyMode.DECK, stageBefore = 3, stageAfter = 4),
        )

        files["gre/pack.json"] =
            """{ "id": "gre", "name": "GRE", "decks": ["common-01", "common-02"] }"""
        files["gre/common-02.json"] = deck("laud").replace("\"number\": 1", "\"number\": 2")
        content.syncBundledContent()

        val words = RoomWordRepository(database.contentDao())
        assertEquals(listOf("gre/common-01", "gre/common-02"), words.observeDecks().first().map { it.id })
        val summaries = words.observeWordSummaries().first().associateBy { it.headword }
        assertEquals(setOf("abate", "wane", "laud"), summaries.keys)
        assertEquals(saved, summaries.getValue("abate").progress)
        assertEquals(WordProgress("gre:laud"), summaries.getValue("laud").progress)
        assertEquals(listOf(Answer(TestData.NOW, knew = true)), progress.observeAnswers().first())

        content.syncBundledContent()
        assertEquals(saved, progress.getProgress("gre:abate"))
        assertEquals("content: gre is up to date", log.messages.last())
    }

    @Test
    fun leavesUnchangedPacksAlone() = runTest {
        val content = repository(StandardTestDispatcher(testScheduler))
        content.syncBundledContent()
        val dao = database.contentDao()
        dao.deleteSenses("gre")

        content.syncBundledContent()

        // The fingerprint still matches, so the (now broken) copy wasn't refreshed.
        assertEquals(emptyList(), dao.observeWordSummaries().first())
        assertEquals("content: gre is up to date", log.messages.last())
    }

    @Test
    fun keepsThePreviousPackAndImportsLaterPacksAfterABadUpdate() = runTest {
        val content = repository(StandardTestDispatcher(testScheduler))
        content.syncBundledContent()
        files["index.json"] = """{ "packs": ["gre", "extra"] }"""
        files["gre/common-01.json"] = "{ not json"
        files["extra/pack.json"] = """{ "id": "extra", "name": "Extra", "decks": ["common-01"] }"""
        files["extra/common-01.json"] = deck("laud")

        val afterRestart = repository(StandardTestDispatcher(testScheduler))
        afterRestart.syncBundledContent()

        assertTrue(afterRestart.isReady.value)
        assertTrue(log.messages.any { it.startsWith("content: skipped gre,") })
        val words = RoomWordRepository(database.contentDao()).observeWordSummaries().first()
        assertEquals(setOf("gre:abate", "gre:wane", "extra:laud"), words.map { it.id }.toSet())
    }

    private fun repository(dispatcher: CoroutineDispatcher) = BundledContentRepository(
        loader = ContentLoader { files[it] },
        contentDao = database.contentDao(),
        ioDispatcher = dispatcher,
        log = log,
    )

    @Test
    fun reorderingTheIndexUpdatesUnchangedPacks() = runTest {
        files["index.json"] = """{"packs":["gre","extra"]}"""
        files["extra/pack.json"] = """{"id":"extra","name":"Extra","decks":["common-01"]}"""
        files["extra/common-01.json"] = deck("laud")
        val content = repository(StandardTestDispatcher(testScheduler))
        content.syncBundledContent()

        files["index.json"] = """{"packs":["extra","gre"]}"""
        content.syncBundledContent()
        assertEquals(listOf("extra", "gre"), database.contentDao().observePacks().first().map { it.id })
    }

    @Test
    fun malformedIndexAndDuplicateWordIdsKeepTheInstalledPackUsable() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        repository(dispatcher).syncBundledContent()
        files["gre/common-01.json"] = deck("abate", "abate")
        repository(dispatcher).syncBundledContent()
        files.remove("index.json")
        val restarted = repository(dispatcher)
        restarted.syncBundledContent()
        assertTrue(restarted.isReady.value)
        assertEquals(
            setOf("gre:abate", "gre:wane"),
            database.contentDao().observeWordSummaries().first().map { it.id }.toSet(),
        )
    }
}
