package com.venom.data.local

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.venom.analytics.CrashlyticsManager
import com.venom.data.local.dao.DayCount
import com.venom.data.local.dao.UserActivityDao
import com.venom.data.local.dao.UserProfileDao
import com.venom.data.local.dao.UserWordProgressDao
import com.venom.data.local.dao.XpEventDao
import com.venom.data.local.entity.UserActivityEntity
import com.venom.data.local.entity.UserProfileEntity
import com.venom.data.local.entity.UserWordProgressEntity
import com.venom.data.local.entity.XpEventEntity
import com.venom.data.repo.UserActivityRepository
import com.venom.domain.provider.AppConfigProvider
import com.venom.domain.repo.IRemoteConfig
import com.venom.domain.repo.IUserIdentityRepository
import com.venom.wordvibe.ui.viewmodel.RootViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Onboarding redesign P1 (ob01): completing onboarding / confirming the daily-goal
 * step must persist the chosen dailyGoalXp (O1 tiers 30/50/100, default 50) AND
 * guarantee the userProfile row exists on a fresh install, so the frozen
 * PlacementViewModel.finalize() UPDATE cannot silently hit 0 rows. Also pins the
 * O2 placement-handled flag alongside ONBOARDING_DONE in OnboardingStore.
 *
 * The profile fake mirrors real SQLite UPDATE semantics: `UPDATE ... WHERE
 * userId = :userId` mutates the row only when it exists — otherwise it is a
 * silent no-op (the fresh-install loss this flow closes).
 */
class OnboardingFlowContractTest {

    // ── Fakes (hand-written, zero mocks) ──

    private class FakeIdentityRepository(
        private val userId: String,
    ) : IUserIdentityRepository {
        override val authState: StateFlow<IUserIdentityRepository.AuthState> =
            MutableStateFlow(IUserIdentityRepository.AuthState(isSignedIn = true))
        override fun isSignedIn(): Boolean = true
        override suspend fun getCurrentUserId(): String = userId
    }

    /** UPDATE semantics are SQLite-true: no row → silent 0-row no-op. */
    private class FakeProfileDao : UserProfileDao {
        private val store = mutableMapOf<String, UserProfileEntity>()

        override suspend fun upsert(entity: UserProfileEntity) {
            store[entity.userId] = entity
        }

        override suspend fun getProfile(userId: String): UserProfileEntity? = store[userId]

        override suspend fun addXpAtomic(userId: String, xp: Int, now: Long) {
            val row = store[userId] ?: return
            store[userId] = row.copy(totalXp = row.totalXp + xp, updatedAt = now)
        }

        override suspend fun updateStreak(userId: String, streak: Int, lastActive: String, now: Long) {}

        override suspend fun grantStreakFreeze(userId: String, now: Long) {}

        override suspend fun consumeStreakFreeze(userId: String, now: Long) {}

        override suspend fun updateDailyGoal(userId: String, goal: Int, now: Long) {
            val row = store[userId] ?: return
            store[userId] = row.copy(dailyGoalXp = goal, updatedAt = now)
        }

        override suspend fun migrateUserId(fromUserId: String, toUserId: String) {}

        override suspend fun updatePlacementAndXp(
            userId: String,
            unit: Int,
            cefr: String,
            assignedXp: Int,
            takenAt: Long,
            now: Long,
        ) {
            val row = store[userId] ?: return
            store[userId] = row.copy(
                placementUnit = unit,
                placementCefr = cefr,
                placementTakenAt = takenAt,
                updatedAt = now,
                totalXp = assignedXp,
            )
        }

        override suspend fun getPlacementUnit(userId: String): Int? = store[userId]?.placementUnit

        override suspend fun deleteByUserId(userId: String) {}
    }

    private class FakeXpEventDao : XpEventDao {
        override suspend fun insert(event: XpEventEntity) {}
        override suspend fun insertAll(events: List<XpEventEntity>) {}
        override suspend fun getTodayXp(userId: String, dateKey: String): Int = 0
        override suspend fun getTotalXp(userId: String): Int = 0
        override suspend fun getUnsyncedEvents(limit: Int): List<XpEventEntity> = emptyList()
        override suspend fun markSynced(ids: List<Long>) {}
        override suspend fun migrateUserId(fromUserId: String, toUserId: String) {}
        override suspend fun getXpInRange(userId: String, from: String, to: String): Int = 0
        override suspend fun pruneSyncedOlderThan(before: Long) {}
    }

    private class FakeActivityDao : UserActivityDao {
        override suspend fun upsert(entity: UserActivityEntity) {}
        override suspend fun insertOrIgnore(entity: UserActivityEntity): Long = -1L
        override suspend fun getActivityForDate(userId: String, dateKey: String): UserActivityEntity? = null
        override suspend fun getAllActivities(userId: String): List<UserActivityEntity> = emptyList()
        override suspend fun getRecentActivities(userId: String, limit: Int): List<UserActivityEntity> = emptyList()
        override suspend fun getActiveDays(userId: String): List<String> = emptyList()
        override suspend fun getTotalActiveDays(userId: String): Int = 0
        override suspend fun getTotalXp(userId: String): Int? = 0
        override suspend fun getProductionCountsByDate(userId: String, fromDateKey: String): List<DayCount> = emptyList()
        override suspend fun getTotalWordsViewed(userId: String): Int = 0
        override suspend fun getTotalSessionCount(userId: String): Int = 0
        override suspend fun getTotalTimeMs(userId: String): Long = 0L
        override suspend fun incrementWordsViewed(userId: String, dateKey: String, now: Long) {}
        override suspend fun incrementRecallSuccess(userId: String, dateKey: String, xp: Int, now: Long) {}
        override suspend fun incrementRecallFail(userId: String, dateKey: String, now: Long) {}
        override suspend fun incrementPracticeSuccess(userId: String, dateKey: String, xp: Int, now: Long) {}
        override suspend fun incrementMastered(userId: String, dateKey: String, xp: Int, now: Long) {}
        override suspend fun addXp(userId: String, dateKey: String, xp: Int, now: Long) {}
        override suspend fun addSessionTime(userId: String, dateKey: String, durationMs: Long, now: Long) {}
        override suspend fun incrementSessionCount(userId: String, dateKey: String, now: Long) {}
        override suspend fun markDailyGoalMet(userId: String, dateKey: String, bonusXp: Int, now: Long) {}
        override suspend fun migrateUserId(fromUserId: String, toUserId: String) {}
        override suspend fun deleteByUserId(userId: String) {}
    }

    private class FakeProgressDao : UserWordProgressDao {
        override suspend fun getProgress(userId: String, wordId: Int): UserWordProgressEntity? = null
        override fun getAllProgress(userId: String): Flow<List<UserWordProgressEntity>> = flowOf(emptyList())
        override suspend fun getDueWords(userId: String, now: Long, limit: Int): List<UserWordProgressEntity> = emptyList()
        override suspend fun getHighLapseWords(userId: String, limit: Int): List<UserWordProgressEntity> = emptyList()
        override fun getBookmarkedWords(userId: String): Flow<List<UserWordProgressEntity>> = flowOf(emptyList())
        override suspend fun getAllProgressSnapshot(userId: String): List<UserWordProgressEntity> = emptyList()
        override suspend fun getSeenWordIds(userId: String): List<Int> = emptyList()
        override suspend fun migrateUserId(oldUserId: String, newUserId: String) {}
        override suspend fun getProgressCount(userId: String): Int = 0
        override suspend fun upsert(progress: UserWordProgressEntity) {}
        override suspend fun upsertAll(progressList: List<UserWordProgressEntity>) {}
        override suspend fun setBookmarked(userId: String, wordId: Int, bookmarked: Boolean) {}
        override suspend fun getSeenCountByCefr(userId: String, cefrLevel: String): Int = 0
        override suspend fun getMasteredCount(userId: String): Int = 0
        override suspend fun getLearningCount(userId: String): Int = 0
        override suspend fun getNeedsReviewCount(userId: String, now: Long): Int = 0
        override suspend fun getScheduledReviewTimes(userId: String, fromTime: Long): List<Long> = emptyList()
        override suspend fun incrementRecallSuccess(userId: String, wordId: Int) {}
        override suspend fun getKnownCount(userId: String): Int = 0
        override suspend fun incrementProductionSuccess(userId: String, wordId: Int) {}
        override suspend fun incrementTotalAttempts(userId: String, wordId: Int) {}
        override suspend fun updateSrsFields(
            userId: String,
            wordId: Int,
            stability: Float,
            difficulty: Int,
            knownState: String,
            lastReview: Long,
            nextReview: Long,
            lapsesCount: Int,
        ) {}
        override suspend fun deleteByUserId(userId: String) {}
    }

    private class FakeCrashlytics : CrashlyticsManager {
        override fun initialize(enableCollection: Boolean) {}
        override fun logNonFatalException(throwable: Throwable, message: String?) {}
        override fun logBreadcrumb(message: String) {}
        override fun setCustomKey(key: String, value: String) {}
        override fun setCustomKey(key: String, value: Boolean) {}
        override fun setCustomKey(key: String, value: Int) {}
        override fun setCustomKey(key: String, value: Long) {}
        override fun setCustomKey(key: String, value: Float) {}
        override fun setCustomKey(key: String, value: Double) {}
        override fun setCurrentScreen(screenName: String) {}
        override fun setCurrentFeature(featureName: String) {}
        override fun setUserId(userId: String?) {}
        override fun setCrashlyticsCollectionEnabled(enabled: Boolean) {}
        override suspend fun deleteUnsentReports() {}
        override suspend fun hasUnsentReports(): Boolean = false
        override suspend fun sendUnsentReports() {}
    }

    private class FakeRemoteConfig : IRemoteConfig {
        override suspend fun fetchAndActivate() {}
        override fun getBoolean(key: String, defaultValue: Boolean): Boolean = defaultValue
        override fun getLong(key: String, defaultValue: Long): Long = defaultValue
        override fun getDouble(key: String, defaultValue: Double): Double = defaultValue
        override fun getString(key: String, defaultValue: String): String = defaultValue
    }

    // ── Harness ──

    private class Harness(
        val repo: UserActivityRepository,
        val profileDao: FakeProfileDao,
    )

    /** Repo and its profile fake share one store so UPDATE semantics stay observable. */
    private fun newHarness(): Harness {
        val profileDao = FakeProfileDao()
        val repo = UserActivityRepository(
            activityDao = FakeActivityDao(),
            profileDao = profileDao,
            xpEventDao = FakeXpEventDao(),
            progressDao = FakeProgressDao(),
            crashlytics = FakeCrashlytics(),
            appConfigProvider = AppConfigProvider(FakeRemoteConfig()),
        )
        return Harness(repo, profileDao)
    }

    private fun tempPrefsFile(): File =
        File.createTempFile("onboarding_flow", ".preferences_pb").apply { delete() }

    @BeforeEach
    fun setMainDispatcher() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterEach
    fun resetMainDispatcher() {
        Dispatchers.resetMain()
    }

    // ── Contracts ──

    @Test
    fun `completeWithPlacementHandled persists both onboardingDone and placementCompleted across store instances`() =
        runBlocking {
            val file = tempPrefsFile()
            val firstScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            try {
                val first = OnboardingStore(PreferenceDataStoreFactory.create(scope = firstScope) { file })
                first.completeWithPlacementHandled()
                assertTrue(first.onboardingDone.first())
                assertTrue(first.placementCompleted.first())
            } finally {
                firstScope.cancel()
            }

            val secondScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            try {
                val second = OnboardingStore(PreferenceDataStoreFactory.create(scope = secondScope) { file })
                assertTrue(
                    second.onboardingDone.first(),
                    "onboardingDone must survive a process restart",
                )
                assertTrue(
                    second.placementCompleted.first(),
                    "placementCompleted (O2) must survive a process restart",
                )
            } finally {
                secondScope.cancel()
                file.delete()
            }
        }

    @Test
    fun `updateDailyGoal on fresh install creates userProfile row first and persists 30, 50, or 100 XP`() =
        runBlocking {
            for (goal in RootViewModel.VALID_DAILY_GOALS) {
                val harness = newHarness()
                // Fresh install: no row exists yet.
                assertNull(harness.profileDao.getProfile("u$goal"))
                harness.repo.updateDailyGoal("u$goal", goal)
                val profile = harness.profileDao.getProfile("u$goal")
                assertEquals(
                    goal,
                    profile!!.dailyGoalXp,
                    "chosen O1 tier must persist on a fresh install (row auto-created)",
                )
            }
        }

    @Test
    fun `fresh install placement update succeeds after Step 2 updateDailyGoal and preserves chosen dailyGoalXp`() =
        runBlocking {
            val harness = newHarness()
            val dao = harness.profileDao

            // Direct DAO-level proof (SQLite-true fake): without a row, the frozen
            // PlacementViewModel.finalize() UPDATE hits 0 rows and the result is lost.
            dao.updatePlacementAndXp("u1", unit = 2, cefr = "B1", assignedXp = 120, takenAt = 1L, now = 1L)
            assertNull(
                dao.getProfile("u1"),
                "UPDATE without a prior row must not fabricate a userProfile row",
            )

            // Step 2 of the new onboarding: updateDailyGoal creates the row first.
            harness.repo.updateDailyGoal("u1", 100)
            assertEquals(100, dao.getProfile("u1")!!.dailyGoalXp)

            // Now finalize()'s UPDATE succeeds on a clean install…
            dao.updatePlacementAndXp("u1", unit = 2, cefr = "B1", assignedXp = 120, takenAt = 2L, now = 3L)
            val profile = dao.getProfile("u1")!!
            assertEquals("B1", profile.placementCefr)
            assertEquals(2, profile.placementUnit)
            // …and the chosen daily goal from Step 2 is preserved (SET clause
            // of updatePlacementAndXp does not touch dailyGoalXp).
            assertEquals(
                100,
                profile.dailyGoalXp,
                "placement finalize must not overwrite the learner's chosen daily goal",
            )
        }

    @Test
    fun `RootViewModel normalizeDailyGoal clamps invalid values to 50 XP and persistSelectedDailyGoal writes to profile`() =
        runBlocking {
            assertEquals(50, RootViewModel.normalizeDailyGoal(50))
            assertEquals(50, RootViewModel.normalizeDailyGoal(0))
            assertEquals(50, RootViewModel.normalizeDailyGoal(-5))
            assertEquals(50, RootViewModel.normalizeDailyGoal(999))
            assertEquals(30, RootViewModel.normalizeDailyGoal(30))
            assertEquals(100, RootViewModel.normalizeDailyGoal(100))

            val file = tempPrefsFile()
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            try {
                val store = OnboardingStore(PreferenceDataStoreFactory.create(scope = scope) { file })
                val harness = newHarness()
                val vm = RootViewModel(
                    onboardingStore = store,
                    identityRepository = FakeIdentityRepository("u1"),
                    activityRepository = harness.repo,
                )
                assertEquals(50, vm.selectedDailyGoalXp.first())
                vm.persistSelectedDailyGoal(100)
                assertEquals(100, vm.selectedDailyGoalXp.first())
                assertEquals(
                    100,
                    harness.repo.getOrCreateProfile("u1").dailyGoalXp,
                    "persistSelectedDailyGoal must write the normalized goal to the profile row",
                )
            } finally {
                scope.cancel()
                file.delete()
            }
        }

    @Test
    fun `O1 daily goal tiers are 30, 50, and 100 XP`() {
        assertEquals(30, RootViewModel.GOAL_CASUAL_XP)
        assertEquals(50, RootViewModel.GOAL_REGULAR_XP)
        assertEquals(100, RootViewModel.GOAL_SERIOUS_XP)
        assertEquals(setOf(30, 50, 100), RootViewModel.VALID_DAILY_GOALS)
    }
}
