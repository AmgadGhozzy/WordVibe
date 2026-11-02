package com.venom.wordvibe.ui.screen

import androidx.annotation.StringRes
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.venom.data.repo.UserWordProgressRepository
import com.venom.domain.model.CefrLevel
import com.venom.domain.model.DashboardData
import com.venom.domain.model.RelatedWords
import com.venom.domain.model.WordFamily
import com.venom.domain.model.WordMaster
import com.venom.wordvibe.R
import com.venom.wordvibe.ui.designsystem.ContinuousProgressBar
import com.venom.wordvibe.ui.designsystem.EditorialGlassCard
import com.venom.wordvibe.ui.designsystem.EditorialHeroCard
import com.venom.wordvibe.ui.designsystem.ExpandableWordCard
import com.venom.wordvibe.ui.designsystem.GoalRing
import com.venom.wordvibe.ui.designsystem.LocalWordStateColors
import com.venom.wordvibe.ui.designsystem.MinTouchTarget
import com.venom.wordvibe.ui.designsystem.NumberFormatter
import com.venom.wordvibe.ui.designsystem.PrimaryButton
import com.venom.wordvibe.ui.designsystem.Spacing
import com.venom.wordvibe.ui.designsystem.StatePill
import com.venom.wordvibe.ui.designsystem.StatTile
import com.venom.wordvibe.ui.designsystem.UnitRow
import com.venom.wordvibe.ui.designsystem.WordStateChipStyle
import com.venom.wordvibe.ui.designsystem.WordVibeTheme
import com.venom.wordvibe.ui.viewmodel.HomeViewModel

/**
 * Phase 1 home: greeting + streak, today's session card (due/new/minutes), start,
 * and the needs-attention rail. Content is a pure composable; [HomeRoute] binds it
 * to Hilt and navigation.
 */
@Composable
fun HomeRoute(
    onStartSession: () -> Unit,
    onPractice: () -> Unit,
    onUnitLesson: (String) -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeContent(
        isLoading = state.isLoading,
        dashboard = state.dashboard,
        newWordsCount = state.newWordsCount,
        attentionWords = state.attentionWords,
        units = state.units,
        estimatedMinutes = viewModel.estimatedMinutes(
            due = state.dashboard?.totalWordsNeedsReview ?: 0,
            new = state.newWordsCount,
        ),
        onStartSession = onStartSession,
        onPractice = onPractice,
        onUnitLesson = onUnitLesson,
    )
}

@Composable
fun HomeContent(
    isLoading: Boolean,
    dashboard: DashboardData?,
    newWordsCount: Int,
    attentionWords: List<WordMaster>,
    estimatedMinutes: Int,
    onStartSession: () -> Unit,
    onPractice: () -> Unit,
    onUnitLesson: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    units: List<UserWordProgressRepository.UnitStatus> = emptyList(),
) {
    if (isLoading) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text(
                    text = stringResource(R.string.home_greeting),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                dashboard?.let { data ->
                    val animatedGoalProgress by animateIntAsState(
                        targetValue = data.dailyGoalProgress,
                        label = "dailyGoalProgressAnim"
                    )
                    val goalFraction = (data.dailyGoalProgress.toFloat() / data.dailyGoalTarget.coerceAtLeast(1))
                        .coerceIn(0f, 1f)

                    EditorialGlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = Spacing.sm),
                                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                            ) {
                                StatePill(
                                    fg = MaterialTheme.colorScheme.tertiary,
                                    bg = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f),
                                    label = NumberFormatter.toArabicDigits(
                                        pluralStringResource(
                                            R.plurals.home_streak_value,
                                            data.currentStreak,
                                            data.currentStreak
                                        )
                                    ),
                                    leadingIcon = Icons.Filled.LocalFireDepartment,
                                )
                                StatePill(
                                    fg = MaterialTheme.colorScheme.primary,
                                    bg = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                    label = NumberFormatter.toArabicDigits(
                                        stringResource(
                                            R.string.home_freeze_balance,
                                            data.streakFreezes
                                        )
                                    ),
                                    leadingIcon = Icons.Filled.AcUnit,
                                )

                                Text(
                                    text = NumberFormatter.toArabicDigits(
                                        stringResource(
                                            R.string.format_label_value,
                                            stringResource(R.string.stat_daily_goal),
                                            stringResource(
                                                R.string.stat_xp_progress,
                                                animatedGoalProgress,
                                                data.dailyGoalTarget
                                            )
                                        )
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )

                                Text(
                                    text = stringResource(R.string.home_freeze_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            GoalRing(
                                progress = goalFraction,
                                size = 64.dp,
                            )
                        }
                    }
                }
            }
        }

        dashboard?.let { data ->
            item {
                EditorialHeroCard {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.home_today_session),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            ) {
                                Text(
                                    text = NumberFormatter.toArabicDigits(
                                        stringResource(R.string.home_estimated_time, estimatedMinutes)
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        ) {
                            StatTile(
                                value = "${data.totalWordsNeedsReview}",
                                label = stringResource(R.string.state_due),
                                accent = LocalWordStateColors.current.isDue,
                                modifier = Modifier.weight(1f),
                            )
                            StatTile(
                                value = "$newWordsCount",
                                label = stringResource(R.string.state_new),
                                accent = LocalWordStateColors.current.isNew,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        val dailyGoalRatio = (data.dailyGoalProgress.toFloat() / data.dailyGoalTarget.coerceAtLeast(1))
                            .coerceIn(0f, 1f)
                        ContinuousProgressBar(progress = dailyGoalRatio)

                        Spacer(modifier = Modifier.height(Spacing.xs))
                        PrimaryButton(
                            text = stringResource(R.string.home_start_button),
                            onClick = onStartSession,
                            modifier = Modifier.fillMaxWidth(),
                            leadingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                        )
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onPractice,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = MinTouchTarget),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
            ) {
                Text(
                    text = stringResource(R.string.home_practice_button),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        if (attentionWords.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.home_attention_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(attentionWords, key = { it.id }) { word ->
                AttentionRow(word = word, onPractice = onPractice)
            }
        } else {
            item {
                Text(
                    text = stringResource(R.string.home_attention_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (units.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.home_units_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            itemsIndexed(units, key = { _, unit -> unit.topic }) { index, unit ->
                val topicTitle = stringResource(unitTopicTitleRes(unit.topic))
                val openWithProgress = unit.isOpen && unit.usableCount > 0
                UnitRow(
                    index = index,
                    title = topicTitle,
                    statusLabel = stringResource(
                        if (unit.isOpen) R.string.unit_status_open else R.string.unit_status_locked
                    ),
                    knownCount = if (openWithProgress) unit.knownCount else null,
                    totalCount = if (openWithProgress) unit.usableCount else null,
                    lockedReason = if (!unit.isOpen && unit.lockReason != null) {
                        NumberFormatter.toArabicDigits(
                            stringResource(
                                R.string.unit_lock_reason,
                                unit.lockReason.remaining,
                                topicTitle,
                            )
                        )
                    } else {
                        null
                    },
                    onClick = if (unit.isOpen) ({ onUnitLesson(unit.topic) }) else null,
                )
            }
        }
    }
}

@StringRes
fun posLabelRes(pos: String): Int? = when (pos.lowercase()) {
    "noun" -> R.string.pos_noun
    "verb" -> R.string.pos_verb
    "adj", "adjective" -> R.string.pos_adj
    "adv", "adverb" -> R.string.pos_adv
    else -> null
}

/** Highlights every case-insensitive occurrence of [wordEn] in [sentence]. */
internal fun highlightWordInSentence(
    builder: AnnotatedString.Builder,
    sentence: String,
    wordEn: String,
    highlightStyle: SpanStyle,
) {
    if (wordEn.isBlank()) {
        builder.append(sentence)
        return
    }
    var index = 0
    while (true) {
        val found = sentence.indexOf(wordEn, index, ignoreCase = true)
        if (found < 0) {
            builder.append(sentence.substring(index))
            break
        }
        builder.append(sentence.substring(index, found))
        builder.pushStyle(highlightStyle)
        builder.append(sentence.substring(found, found + wordEn.length))
        builder.pop()
        index = found + wordEn.length
    }
}

@StringRes
fun unitTopicTitleRes(topic: String): Int = when (topic.lowercase()) {
    "education" -> R.string.unit_topic_education
    "work" -> R.string.unit_topic_work
    "health" -> R.string.unit_topic_health
    "travel" -> R.string.unit_topic_travel
    "technology" -> R.string.unit_topic_technology
    "environment" -> R.string.unit_topic_environment
    "culture" -> R.string.unit_topic_culture
    "society" -> R.string.unit_topic_society
    "economy" -> R.string.unit_topic_economy
    "science" -> R.string.unit_topic_science
    else -> R.string.unit_topic_education
}

@Composable
private fun AttentionRow(
    word: WordMaster,
    onPractice: () -> Unit = {},
) {
    var isExpanded by rememberSaveable(word.id) { mutableStateOf(false) }

    val phoneticText = buildString {
        if (word.phoneticUs.isNotBlank()) append("/${word.phoneticUs}/")
        if (word.phoneticUs.isNotBlank() && word.phoneticAr.isNotBlank()) append("  •  ")
        if (word.phoneticAr.isNotBlank()) append(word.phoneticAr)
    }

    ExpandableWordCard(
        word = word.wordEn,
        pos = posLabelRes(word.pos)?.let { stringResource(it) },
        cefr = word.cefrLevel.displayName,
        meaning = word.arabicAr,
        ipa = phoneticText.takeIf { it.isNotBlank() },
        definitionEn = word.definitionEn.takeIf { it.isNotBlank() },
        definitionAr = word.definitionAr?.takeIf { it.isNotBlank() },
        example = word.examples.values.firstOrNull()?.takeIf { it.isNotBlank() },
        stateStyle = WordStateChipStyle.DUE,
        stateLabel = stringResource(R.string.state_due),
        expanded = isExpanded,
        onToggle = { isExpanded = !isExpanded },
    )
}

@Preview(name = "Home — Arabic RTL", showBackground = true)
@Composable
private fun HomeContentPreview() {
    WordVibeTheme {
        HomeContent(
            isLoading = false,
            dashboard = DashboardData(currentStreak = 4, totalWordsNeedsReview = 7),
            newWordsCount = 12,
            attentionWords = listOf(previewWord()),
            estimatedMinutes = 9,
            onStartSession = {},
            onPractice = {},
        )
    }
}

private fun previewWord(): WordMaster = WordMaster(
    id = 7,
    wordEn = "obtain",
    pos = "verb",
    cefrLevel = CefrLevel.B1,
    fromOxford = 1,
    rank = 1000,
    frequency = 3,
    difficultyScore = 5,
    phoneticUs = "əbˈteɪn",
    phoneticUk = null,
    phoneticAr = "أوبتين",
    translit = "obtain",
    syllabify = null,
    definitionEn = "To get or acquire something.",
    definitionAr = null,
    usageNote = null,
    category = null,
    primarySense = null,
    semanticTags = emptyList(),
    register = "Neutral",
    mnemonicAr = null,
    wordFamily = WordFamily(),
    synonyms = emptyList(),
    antonyms = emptyList(),
    examples = emptyMap(),
    collocations = emptyList(),
    relatedWords = RelatedWords(emptyList(), emptyList()),
    arabicAr = "يحصل على",
)
