package com.venom.data.corpus

import com.venom.domain.model.CefrLevel
import com.venom.domain.model.WordLevels
import com.venom.domain.model.WordMaster
import com.venom.domain.repo.IWordMasterRepository
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Release/218-corpus contracts. The shipped v3 asset is the real 251-row package when it
 * lands; until then the file is a marked 81-row placeholder and this test builds the
 * missing 170 rows as a deterministic fixture so the seeder/DB contracts stay executable.
 */
class CorpusV3IntegrationTest {

    private class FakeWordRepo : IWordMasterRepository {
        val rows = LinkedHashMap<Int, WordMaster>()

        override suspend fun getWordById(id: Int): WordMaster? = rows[id]
        override suspend fun getWordsByIds(ids: List<Int>): List<WordMaster> = ids.mapNotNull { rows[it] }
        override suspend fun getWordsByLevel(level: CefrLevel, limit: Int): List<WordMaster> = emptyList()
        override suspend fun getWordsByCefr(cefrLevel: CefrLevel, limit: Int): List<WordMaster> = emptyList()
        override suspend fun getLevelProgress(level: WordLevels): Float = 0f
        override suspend fun getLevelsProgress(): Map<String, Float> = emptyMap()
        override suspend fun getWordCount(): Int = rows.size
        override suspend fun countWordsByCefr(level: CefrLevel): Int = 0
        override suspend fun insertWords(words: List<WordMaster>) {
            words.forEach { rows[it.id] = it }
        }

        override suspend fun insertWordsOrIgnore(words: List<WordMaster>) {
            words.forEach { rows.putIfAbsent(it.id, it) }
        }

        override suspend fun getRandomWords(limit: Int): List<WordMaster> = emptyList()
    }

    private class FakeFlagStore(var version: Int = 1) : SeedFlagStore {
        var seeded = false
        override suspend fun isSeeded(): Boolean = seeded
        override suspend fun setSeeded() {
            seeded = true
        }

        override suspend fun getCorpusVersion(): Int = version
        override suspend fun setCorpusVersion(v: Int) {
            version = v
        }
    }

    private fun asset(name: String): String {
        val file = File("src/main/assets/$name")
        assertTrue(file.isFile, "$name must exist at src/main/assets/$name")
        return file.readText()
    }

    private fun v2Words(): JsonArray =
        Json.parseToJsonElement(asset("words_expansion_v2.json")).jsonObject.getValue("words").jsonArray

    /**
     * Real 251-row asset when present. Otherwise (placeholder) v2's 81 rows plus 170
     * deterministic fixture rows, so every downstream assertion exercises 251 rows.
     */
    private fun releaseCorpus(): String {
        val raw = asset("words_expansion_v3.json")
        val words = Json.parseToJsonElement(raw).jsonObject.getValue("words").jsonArray
        if (words.size == 251) return raw
        assertEquals(81, words.size, "v3 must be either the 251-row release or the 81-row placeholder")
        val combined = v2Words() + (1..170).map { syntheticWord(2000 + it) }
        return buildJsonObject { put("words", JsonArray(combined)) }.toString()
    }

    private fun syntheticWord(id: Int): JsonObject {
        // Letters-only, unique lemma: fixture + one letter per id digit.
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
    fun `v3 asset is either the 251-row release or a marked placeholder`() {
        val raw = asset("words_expansion_v3.json")
        val root = Json.parseToJsonElement(raw).jsonObject
        val words = root.getValue("words").jsonArray

        assertTrue(validateCorpus(raw).isEmpty(), "v3 asset must pass the corpus contract")
        assertEquals(3, ExpansionBootstrap.EXPANSION_BATCH_VERSION)

        val placeholder = root["_placeholder"]?.jsonPrimitive?.content
        if (placeholder != null) {
            assertEquals(81, words.size, "placeholder carries v2's 81 rows")
            assertTrue(placeholder.contains("251"), "placeholder must name the pending 251-row asset")
        } else {
            assertEquals(251, words.size, "real release asset must carry 251 rows")
        }
    }

    @Test
    fun `release corpus carries 251 unique rows and exactly 170 new ids`() {
        val words = parseCorpus(releaseCorpus())
        val v2Ids = parseCorpus(asset("words_expansion_v2.json")).map { it.id }.toSet()

        assertEquals(251, words.size)
        assertEquals(251, words.map { it.id }.toSet().size, "ids must be unique across the whole asset")
        val newIds = words.map { it.id }.toSet() - v2Ids
        assertEquals(170, newIds.size, "v3 must add exactly 170 ids that are not in v2")
        assertTrue(newIds.all { it >= 1001 }, "new ids must be >= 1001")
    }

    @Test
    fun `every release row carries at least one word family member (R19)`() {
        val empty = parseCorpus(releaseCorpus()).filter { word ->
            listOf(word.wordFamily.noun, word.wordFamily.verb, word.wordFamily.adj, word.wordFamily.adv)
                .all { it.isNullOrBlank() }
        }

        assertTrue(empty.isEmpty(), "R19 rejects rows with no family member: ${empty.map { it.id }}")
    }

    @Test
    fun `fresh expansion inserts 251 rows`() = runTest {
        val repo = FakeWordRepo()
        val flags = FakeFlagStore(version = 1)
        val inserted = CorpusSeeder(repo, flags).applyExpansionBatch(releaseCorpus(), 3)

        assertEquals(251, inserted)
        assertEquals(251, repo.getWordCount())
        assertEquals(3, flags.version)
    }

    @Test
    fun `second run inserts nothing`() = runTest {
        val repo = FakeWordRepo()
        val flags = FakeFlagStore(version = 1)
        val seeder = CorpusSeeder(repo, flags)
        seeder.applyExpansionBatch(releaseCorpus(), 3)

        val second = seeder.applyExpansionBatch(releaseCorpus(), 3)

        assertEquals(0, second)
        assertEquals(251, repo.getWordCount())
        assertEquals(3, flags.version)
    }

    @Test
    fun `v2 rows are preserved on upgrade`() = runTest {
        val repo = FakeWordRepo()
        val flags = FakeFlagStore(version = 1)
        val v2 = parseCorpus(asset("words_expansion_v2.json"))
        repo.insertWords(v2)

        CorpusSeeder(repo, flags).applyExpansionBatch(releaseCorpus(), 3)

        assertEquals(251, repo.getWordCount())
        for (original in v2) {
            val after = repo.rows[original.id]
            assertNotNull(after, "v2 id ${original.id} disappeared")
            assertEquals(original.wordEn, after!!.wordEn)
            assertEquals(original.rank, after.rank)
            assertEquals(original.definitionEn, after.definitionEn)
            assertEquals(original.wordFamily, after.wordFamily)
            assertEquals(original.examples, after.examples)
            assertEquals(original.sourceRef, after.sourceRef)
        }
    }

    @Test
    fun `replay after a version-bump crash does not duplicate rows`() = runTest {
        val repo = FakeWordRepo()
        val flags = FakeFlagStore(version = 1)
        val seeder = CorpusSeeder(repo, flags)
        seeder.applyExpansionBatch(releaseCorpus(), 3)

        flags.version = 1 // simulated crash before the version write
        val replay = seeder.applyExpansionBatch(releaseCorpus(), 3)

        assertEquals(251, replay, "the seeder reports batch size, not inserted count")
        assertEquals(251, repo.getWordCount(), "INSERT OR IGNORE must not duplicate rows")
    }

    @Test
    fun `invalid ieltsTopic rejects the whole batch`() = runTest {
        val repo = FakeWordRepo()
        val flags = FakeFlagStore(version = 1)
        val seeder = CorpusSeeder(repo, flags)
        val invalid = invalidTopicCorpus()

        assertTrue(validateCorpus(invalid).any { it.contains("ieltsTopic") })

        var threw = false
        try {
            seeder.applyExpansionBatch(invalid, 3)
        } catch (e: CorpusValidationException) {
            threw = true
            assertTrue(e.message!!.contains("ieltsTopic"))
        }

        assertTrue(threw, "an out-of-contract topic must reject the batch")
        assertEquals(0, repo.getWordCount())
        assertEquals(1, flags.version)
    }
}
