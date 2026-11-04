package com.venom.wordvibe.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.DeviceConfigurationOverride as OverrideSpec
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.Locales
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.text.intl.LocaleList
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.venom.domain.model.CefrLevel
import com.venom.domain.model.DashboardData
import com.venom.domain.model.RelatedWords
import com.venom.domain.model.WordFamily
import com.venom.data.repo.UserWordProgressRepository
import com.venom.domain.model.WordMaster
import com.venom.stackcard.session.UnitGate
import com.venom.wordvibe.ui.designsystem.WordVibeTheme
import com.venom.wordvibe.ui.screen.HomeContent
import com.venom.wordvibe.ui.screen.OnboardingScreen
import com.venom.wordvibe.ui.screen.OnboardingStep
import com.venom.wordvibe.ui.screen.ProgressContent
import com.venom.wordvibe.ui.screen.SpellingQueueContent
import com.venom.wordvibe.ui.viewmodel.SpellingQueueViewModel
import androidx.compose.runtime.Composable
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.experimental.categories.Category
import java.io.File
import java.io.FileOutputStream

/**
 * Device evidence for Phase 1/2 closure: renders each tab surface in light and
 * dark and saves PNGs to the app's external files dir for adb pull. Running on
 * the API 24 emulator also proves the Cairo fallback path renders real Arabic.
 */
@RunWith(AndroidJUnit4::class)
class ShellScreenshotTest {

    private val apiLevel = android.os.Build.VERSION.SDK_INT

    @get:Rule
    val compose = createComposeRule()

    private fun word(id: Int, en: String) = WordMaster(
        id = id,
        wordEn = en,
        pos = "verb",
        cefrLevel = CefrLevel.B1,
        fromOxford = 1,
        rank = 1000 + id,
        frequency = 3,
        difficultyScore = 5,
        phoneticUs = "əbˈteɪn",
        phoneticUk = null,
        phoneticAr = "أوبتين",
        translit = "obtain",
        syllabify = "ob•tain",
        definitionEn = "To get or acquire something.",
        definitionAr = "يحصل على شيء ما",
        usageNote = null,
        category = null,
        primarySense = null,
        semanticTags = emptyList(),
        register = "Neutral",
        mnemonicAr = null,
        wordFamily = WordFamily(noun = "obtainment"),
        synonyms = listOf("acquire"),
        antonyms = listOf("lose"),
        examples = mapOf(CefrLevel.B1 to "She obtained her degree last year."),
        collocations = listOf("obtain permission"),
        relatedWords = RelatedWords(emptyList(), emptyList()),
        arabicAr = "يحصل على",
        productionExpected = "obtain",
        productionVariants = listOf("acquire"),
    )

    private fun capture(name: String, dark: Boolean, content: @Composable () -> Unit) {
        compose.setContent {
            WordVibeTheme(darkTheme = dark) {
                // A real Surface so the root paints colorScheme.background — a bare
                // node captures as white and makes the dark capture lie.
                Surface(modifier = Modifier.fillMaxSize()) {
                    content()
                }
            }
        }
        compose.waitForIdle()
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val dir = InstrumentationRegistry.getInstrumentation()
            .targetContext.getExternalFilesDir(null)!!
        val out = File(dir, name)
        FileOutputStream(out).use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }

    private val dashboard = DashboardData(
        currentStreak = 4,
        bestStreak = 9,
        totalXp = 640,
        todayXp = 45,
        levelProgress = 0.62f,
        dailyGoalProgress = 45,
        dailyGoalTarget = 50,
        totalWordsMastered = 8,
        totalWordsLearning = 14,
        totalWordsNeedsReview = 7,
        totalDaysActive = 11,
        totalSessionCount = 13,
        // ADR-0010 evidence: the freeze balance must be visible in the captures.
        streakFreezes = 2,
    )

    private val queue = listOf(
        SpellingQueueViewModel.QueueItem(word(1, "substantial"), isDue = true, productionWeak = true),
        SpellingQueueViewModel.QueueItem(word(2, "inevitable"), isDue = false, productionWeak = false),
    )

    private fun shoot(name: String, dark: Boolean, content: @Composable () -> Unit) {
        compose.setContent {
            WordVibeTheme(darkTheme = dark) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    content()
                }
            }
        }
        compose.waitForIdle()
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val dir = InstrumentationRegistry.getInstrumentation()
            .targetContext.getExternalFilesDir(null)!!
        FileOutputStream(File(dir, name)).use {
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test fun homeLight() = shoot("home-light.png", false) {
        HomeContent(
            isLoading = false, dashboard = dashboard, newWordsCount = 12,
            attentionWords = listOf(word(7, "obtain")), estimatedMinutes = 9,
            onStartSession = {}, onPractice = {},
        )
    }

    @Test fun homeDark() = shoot("home-dark.png", true) {
        HomeContent(
            isLoading = false, dashboard = dashboard, newWordsCount = 12,
            attentionWords = listOf(word(7, "obtain")), estimatedMinutes = 9,
            onStartSession = {}, onPractice = {},
        )
    }

    @Test fun progressLight() = shoot("progress-light.png", false) {
        ProgressContent(
            isLoading = false, newWordsCount = 74, knownWordsCount = 11, dashboard = dashboard,
            reviewForecast = listOf(7, 4, 9, 5, 8, 3, 6), scheduledToday = 7,
        )
    }

    @Test fun progressDark() = shoot("progress-dark.png", true) {
        ProgressContent(
            isLoading = false, newWordsCount = 74, knownWordsCount = 11, dashboard = dashboard,
            reviewForecast = listOf(7, 4, 9, 5, 8, 3, 6), scheduledToday = 7,
        )
    }

    private val sampleUnits = listOf(
        UserWordProgressRepository.UnitStatus(
            topic = "Education",
            isOpen = true,
            knownCount = 6,
            usableCount = 10,
            lockReason = null,
        ),
        UserWordProgressRepository.UnitStatus(
            topic = "Work",
            isOpen = false,
            knownCount = 2,
            usableCount = 10,
            lockReason = UnitGate.LockReason(requiredKnownCount = 6, knownCount = 2),
        ),
    )

    @Test fun homeUnitsLight() = shoot("home-units-light.png", false) {
        HomeContent(
            isLoading = false, dashboard = dashboard, newWordsCount = 12,
            attentionWords = listOf(word(7, "obtain")), estimatedMinutes = 9,
            units = sampleUnits,
            onStartSession = {}, onPractice = {},
        )
    }

    @Test fun homeUnitsDark() = shoot("home-units-dark.png", true) {
        HomeContent(
            isLoading = false, dashboard = dashboard, newWordsCount = 12,
            attentionWords = listOf(word(7, "obtain")), estimatedMinutes = 9,
            units = sampleUnits,
            onStartSession = {}, onPractice = {},
        )
    }

    @Test fun writeQueueLight() = shoot("write-queue-light.png", false) {
        SpellingQueueContent(false, queue, null, {}, {})
    }

    @Test fun writeQueueDark() = shoot("write-queue-dark.png", true) {
        SpellingQueueContent(false, queue, null, {}, {})
    }

    // ── P6 expanded-gate additions (additive only; the eight originals above keep
    // their names and criteria untouched) ──

    /** Captures the current composition as-is — for states reached through
     * interaction or a device-configuration override rather than plain setContent. */
    private fun captureCurrent(name: String) {
        compose.waitForIdle()
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val dir = InstrumentationRegistry.getInstrumentation()
            .targetContext.getExternalFilesDir(null)!!
        FileOutputStream(File(dir, name)).use {
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    /** P6 baseline: Write tab with the first card expanded inline (light). */
    @Test fun writeQueueExpandedCardLight() {
        compose.setContent {
            WordVibeTheme(darkTheme = false) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    SpellingQueueContent(false, queue, null, {}, {})
                }
            }
        }
        compose.waitForIdle()
        // The card header row carries the expand toggle; the outer tap-to-open-game
        // stays a no-op with the empty callbacks used here.
        compose.onNodeWithText("substantial").performClick()
        compose.waitForIdle()
        captureCurrent("write-queue-expanded-light.png")
    }

    /** P6 baseline: Write tab with the first card expanded inline (dark). */
    @Test fun writeQueueExpandedCardDark() {
        compose.setContent {
            WordVibeTheme(darkTheme = true) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    SpellingQueueContent(false, queue, null, {}, {})
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("substantial").performClick()
        compose.waitForIdle()
        captureCurrent("write-queue-expanded-dark.png")
    }

    /** P6 baseline: Home at fontScale 1.3 (light) — legibility floor, spec §7. */
    @OptIn(ExperimentalTestApi::class)
    @Test fun homeFontScale130Light() {
        compose.setContent {
            DeviceConfigurationOverride(OverrideSpec.Companion.FontScale(1.3f)) {
                WordVibeTheme(darkTheme = false) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        HomeContent(
                            isLoading = false, dashboard = dashboard, newWordsCount = 12,
                            attentionWords = listOf(word(7, "obtain")), estimatedMinutes = 9,
                            onStartSession = {}, onPractice = {},
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        captureCurrent("home-fontscale-130-light.png")
    }

    /** P6 baseline: Progress at fontScale 1.3 (light) — legibility floor, spec §7. */
    @OptIn(ExperimentalTestApi::class)
    @Test fun progressFontScale130Light() {
        compose.setContent {
            DeviceConfigurationOverride(OverrideSpec.Companion.FontScale(1.3f)) {
                WordVibeTheme(darkTheme = false) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        ProgressContent(
                            isLoading = false, newWordsCount = 74, knownWordsCount = 11, dashboard = dashboard,
                            reviewForecast = listOf(7, 4, 9, 5, 8, 3, 6), scheduledToday = 7,
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        captureCurrent("progress-fontscale-130-light.png")
    }

    /** P6 baseline: Home forced to Arabic locale — RTL + values-ar proof (light). */
    @OptIn(ExperimentalTestApi::class)
    @Test fun homeArabicLocaleLight() {
        compose.setContent {
            DeviceConfigurationOverride(OverrideSpec.Companion.Locales(LocaleList("ar"))) {
                WordVibeTheme(darkTheme = false) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        HomeContent(
                            isLoading = false, dashboard = dashboard, newWordsCount = 12,
                            attentionWords = listOf(word(7, "obtain")), estimatedMinutes = 9,
                            onStartSession = {}, onPractice = {},
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        captureCurrent("home-locale-ar-light.png")
    }

    /** P6 baseline: Progress forced to Arabic locale — RTL + values-ar proof (light). */
    @OptIn(ExperimentalTestApi::class)
    @Test fun progressArabicLocaleLight() {
        compose.setContent {
            DeviceConfigurationOverride(OverrideSpec.Companion.Locales(LocaleList("ar"))) {
                WordVibeTheme(darkTheme = false) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        ProgressContent(
                            isLoading = false, newWordsCount = 74, knownWordsCount = 11, dashboard = dashboard,
                            reviewForecast = listOf(7, 4, 9, 5, 8, 3, 6), scheduledToday = 7,
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        captureCurrent("progress-locale-ar-light.png")
    }

    // ── P3 onboarding-gate additions (additive only; the 14 earlier captures keep
    // their names and criteria untouched) ──

    @Test fun onboardingStep1Light() = shoot("onboarding-step1-light.png", false) {
        OnboardingScreen(
            initialStep = OnboardingStep.VALUE_PROP,
            placementContent = { _, _ -> },
        )
    }

    @Test fun onboardingStep1Dark() = shoot("onboarding-step1-dark.png", true) {
        OnboardingScreen(
            initialStep = OnboardingStep.VALUE_PROP,
            placementContent = { _, _ -> },
        )
    }

    @Test fun onboardingStep2Light() = shoot("onboarding-step2-light.png", false) {
        OnboardingScreen(
            initialStep = OnboardingStep.DAILY_GOAL,
            placementContent = { _, _ -> },
        )
    }

    @Test fun onboardingStep2Dark() = shoot("onboarding-step2-dark.png", true) {
        OnboardingScreen(
            initialStep = OnboardingStep.DAILY_GOAL,
            placementContent = { _, _ -> },
        )
    }

    @Test fun onboardingStep3Light() = shoot("onboarding-step3-light.png", false) {
        OnboardingScreen(
            initialStep = OnboardingStep.LEVEL_CHOICE,
            placementContent = { _, _ -> },
        )
    }

    @Test fun onboardingStep3Dark() = shoot("onboarding-step3-dark.png", true) {
        OnboardingScreen(
            initialStep = OnboardingStep.LEVEL_CHOICE,
            placementContent = { _, _ -> },
        )
    }

    /** P3: Step 1 forced to Arabic — RTL prose wrapping (longest copy). */
    @OptIn(ExperimentalTestApi::class)
    @Test fun onboardingStep1ArabicLight() {
        compose.setContent {
            DeviceConfigurationOverride(OverrideSpec.Companion.Locales(LocaleList("ar"))) {
                WordVibeTheme(darkTheme = false) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        OnboardingScreen(
                            initialStep = OnboardingStep.VALUE_PROP,
                            placementContent = { _, _ -> },
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        captureCurrent("onboarding-step1-locale-ar-light.png")
    }

    /** P3: Step 3 forced to Arabic — mirrored ArrowForward / RTL card order. */
    @OptIn(ExperimentalTestApi::class)
    @Test fun onboardingStep3ArabicLight() {
        compose.setContent {
            DeviceConfigurationOverride(OverrideSpec.Companion.Locales(LocaleList("ar"))) {
                WordVibeTheme(darkTheme = false) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        OnboardingScreen(
                            initialStep = OnboardingStep.LEVEL_CHOICE,
                            placementContent = { _, _ -> },
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        captureCurrent("onboarding-step3-locale-ar-light.png")
    }

    /** P3: Step 2 at fontScale 1.3 — densest card stack (3 goal tiers + badge). */
    @OptIn(ExperimentalTestApi::class)
    @Test fun onboardingStep2FontScale130Light() {
        compose.setContent {
            DeviceConfigurationOverride(OverrideSpec.Companion.FontScale(1.3f)) {
                WordVibeTheme(darkTheme = false) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        OnboardingScreen(
                            initialStep = OnboardingStep.DAILY_GOAL,
                            placementContent = { _, _ -> },
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        captureCurrent("onboarding-step2-fontscale-130-light.png")
    }

    /** P3: Step 3 at fontScale 1.3 — 88dp cards + skip floor. */
    @OptIn(ExperimentalTestApi::class)
    @Test fun onboardingStep3FontScale130Light() {
        compose.setContent {
            DeviceConfigurationOverride(OverrideSpec.Companion.FontScale(1.3f)) {
                WordVibeTheme(darkTheme = false) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        OnboardingScreen(
                            initialStep = OnboardingStep.LEVEL_CHOICE,
                            placementContent = { _, _ -> },
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        captureCurrent("onboarding-step3-fontscale-130-light.png")
    }
}
