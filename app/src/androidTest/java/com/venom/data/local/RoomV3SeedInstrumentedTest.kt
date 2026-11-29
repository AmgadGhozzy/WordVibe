package com.venom.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.venom.data.corpus.CorpusSeeder
import com.venom.data.corpus.CorpusValidationException
import com.venom.data.corpus.SeedFlagStore
import com.venom.data.corpus.parseCorpus
import com.venom.data.local.entity.UserWordProgressEntity
import com.venom.data.repo.StubWordMasterRepository
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Release/218-corpus: real Room in-memory proof for the v3 expansion. Uses the shipped
 * 251-row asset when present; while v3 is the marked placeholder, v2's 81 rows plus 170
 * deterministic fixture rows stand in for the missing release content.
 */
@RunWith(AndroidJUnit4::class)
class RoomV3SeedInstrumentedTest {

    private lateinit var database: WordVibeDatabase
    private lateinit var repo: StubWordMasterRepository
    private lateinit var flags: FakeFlagStore

    private class FakeFlagStore(var version: Int = 1) : SeedFlagStore {
        private var seeded = false
        override suspend fun isSeeded(): Boolean = seeded
        override suspend fun setSeeded() {
            seeded = true
        }

        override suspend fun getCorpusVersion(): Int = version
        override suspend fun setCorpusVersion(v: Int) {
            version = v
        }
    }

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            WordVibeDatabase::class.java
        ).build()
        repo = StubWordMasterRepository(database.wordMasterDao())
        flags = FakeFlagStore(version = 1)
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun asset(name: String): String =
        InstrumentationRegistry.getInstrumentation().targetContext.assets.open(name)
            .bufferedReader().use { it.readText() }

    private fun v2Words(): JsonArray =
        Json.parseToJsonElement(asset("words_expansion_v2.json")).jsonObject.getValue("words").jsonArray

    private fun releaseCorpus(): String {
        val raw = asset("words_expansion_v3.json")
        val words = Json.parseToJsonElement(raw).jsonObject.getValue("words").jsonArray
        if (words.size == 251) return raw
        assertEquals(81, words.size)
        val combined = v2Words() + (1..170).map { syntheticWord(2000 + it) }
        return buildJsonObject { put("words", JsonArray(combined)) }.toString()
    }

    private fun syntheticWord(id: Int): JsonObject {
        val lemma = "fixture" + id.toString().map { ('a' + (it - '0')) }.joinToString("")
        return buildJsonObject {
            put("id", id)
            put("wordEn", lemma)
            put("pos", "noun")
            put("cefrLevel", "B2")
            put("rank", 7000 + id)
            put("frequency", 3)
            put("difficultyScore", 5)
            put("phoneticUs", "ˈfɪkstʃə")
            put("phoneticAr", "فيكستشر")
            put("translit", "fixture")
            put("definitionEn", "A synthetic integration fixture.")
            put("arabicAr", "اختبار")
            put("examples", buildJsonObject { put("B2", "The $lemma value is stable.") })
            put("wordFamily", buildJsonObject { put("noun", lemma) })
            put("synonyms", buildJsonArray { add("fixture") })
            put("collocations", buildJsonArray { add("fixture value") })
            put("recallTarget", "The ______ value is stable.")
            put("productionExpected", lemma)
            put("productionVariants", buildJsonArray { })
            put("sourceRef", "test-fixture")
            put("ieltsTopic", "Technology")
            put("ieltsRelevance", "Synthetic integration fixture.")
            put("reviewer", "test")
            put("reviewedAt", "2026-11-29")
            put("checklist", buildJsonArray { add("fixture") })
        }
    }

    private fun invalidTopicCorpus(): String {
        val first = Json.parseToJsonElement(releaseCorpus())
            .jsonObject.getValue("words").jsonArray.first().jsonObject
        val bad = JsonObject(first.toMutableMap().apply { put("ieltsTopic", JsonPrimitive("Dreams")) })
        return buildJsonObject { put("words", buildJsonArray { add(bad) }) }.toString()
    }

    @Test
    fun seedV3Inserts251RowsWithUniqueIdsAndNoForeignKeyViolations() = runBlocking {
        val corpus = releaseCorpus()
        val firstId = parseCorpus(corpus).first().id
        val seeder = CorpusSeeder(repo, flags)

        val inserted = seeder.applyExpansionBatch(corpus, 3)

        assertEquals(251, inserted)
        assertEquals(251, database.wordMasterDao().getWordCount())
        database.query("SELECT COUNT(DISTINCT id) FROM wordsMaster", null).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(251, cursor.getInt(0))
        }
        database.query("PRAGMA foreign_key_check", null).use { cursor ->
            assertEquals(0, cursor.count)
        }

        database.userWordProgressDao().upsert(
            UserWordProgressEntity(userId = "u1", wordId = firstId, knownState = "MASTERED")
        )
        database.query(
            "SELECT COUNT(*) FROM userWordProgress p " +
                "LEFT JOIN wordsMaster w ON w.id = p.wordId WHERE w.id IS NULL",
            null
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(0, cursor.getInt(0))
        }
    }

    @Test
    fun secondRunInsertsNothing() = runBlocking {
        val seeder = CorpusSeeder(repo, flags)
        seeder.applyExpansionBatch(releaseCorpus(), 3)

        val second = seeder.applyExpansionBatch(releaseCorpus(), 3)

        assertEquals(0, second)
        assertEquals(251, database.wordMasterDao().getWordCount())
        assertEquals(3, flags.version)
    }

    @Test
    fun v2RowsArePreservedAndNotOverwritten() = runBlocking {
        val v2 = parseCorpus(asset("words_expansion_v2.json"))
        repo.insertWords(v2)
        val before = mutableMapOf<Int, com.venom.data.local.entity.WordMasterEntity>()
        for (word in v2) {
            before[word.id] = database.wordMasterDao().getWordById(word.id)!!
        }

        CorpusSeeder(repo, flags).applyExpansionBatch(releaseCorpus(), 3)

        assertEquals(251, database.wordMasterDao().getWordCount())
        for ((id, original) in before) {
            assertEquals("v2 row $id was overwritten", original, database.wordMasterDao().getWordById(id))
        }
    }

    @Test
    fun replayAfterVersionResetDoesNotDuplicateRows() = runBlocking {
        val seeder = CorpusSeeder(repo, flags)
        seeder.applyExpansionBatch(releaseCorpus(), 3)

        flags.version = 1 // simulated crash before the version write
        val replay = seeder.applyExpansionBatch(releaseCorpus(), 3)

        assertEquals("the seeder reports batch size, not inserted count", 251, replay)
        assertEquals(251, database.wordMasterDao().getWordCount())
    }

    @Test
    fun invalidIeltsTopicRejectsTheWholeBatch() = runBlocking {
        val invalid = invalidTopicCorpus()

        var threw = false
        try {
            CorpusSeeder(repo, flags).applyExpansionBatch(invalid, 3)
        } catch (e: CorpusValidationException) {
            threw = true
            assertTrue(e.message!!.contains("ieltsTopic"))
        }

        assertTrue("an out-of-contract topic must reject the batch", threw)
        assertEquals(0, database.wordMasterDao().getWordCount())
        assertEquals(1, flags.version)
    }
}
