@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.venom.wordvibe.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.venom.domain.model.CefrLevel
import com.venom.domain.model.RelatedWords
import com.venom.domain.model.WordFamily
import com.venom.domain.model.WordMaster
import com.venom.wordvibe.R
import com.venom.wordvibe.ui.designsystem.EmptyState
import com.venom.wordvibe.ui.designsystem.ExpandableWordCard
import com.venom.wordvibe.ui.designsystem.NumberFormatter
import com.venom.wordvibe.ui.designsystem.SectionHeader
import com.venom.wordvibe.ui.designsystem.Spacing
import com.venom.wordvibe.ui.designsystem.WordStateChipStyle
import com.venom.wordvibe.ui.designsystem.WordVibeTheme
import com.venom.wordvibe.ui.viewmodel.SpellingQueueViewModel
import com.venom.lingospell.presentation.SpellingGameScreen

/**
 * Phase 2 writing tab: one queue, production-weak words first (ADR-0008).
 * Picking a word opens the typing editor fullscreen; closing returns to the
 * refreshed queue.
 */
@Composable
fun SpellingQueueRoute(viewModel: SpellingQueueViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SpellingQueueContent(
        isLoading = state.isLoading,
        items = state.items,
        selectedWord = state.selectedWord,
        onPick = viewModel::pick,
        onDismissEditor = viewModel::dismissEditor,
    )
}

@Composable
fun SpellingQueueContent(
    isLoading: Boolean,
    items: List<SpellingQueueViewModel.QueueItem>,
    selectedWord: WordMaster?,
    onPick: (WordMaster) -> Unit,
    onDismissEditor: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (isLoading) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (items.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.write_queue_empty_title),
                body = stringResource(R.string.write_queue_empty_body),
                modifier = Modifier.align(Alignment.Center),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                item {
                    SectionHeader(
                        title = stringResource(R.string.write_queue_title),
                        trailingText = NumberFormatter.toArabicDigits(
                            stringResource(R.string.write_count_label, items.size)
                        ),
                    )
                }
                items(items, key = { it.word.id }) { item ->
                    QueueRow(item) { onPick(item.word) }
                }
            }
        }

        selectedWord?.let { word ->
            SpellingGameScreen(
                customWord = word,
                onNavigateBack = onDismissEditor,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun QueueRow(item: SpellingQueueViewModel.QueueItem, onClick: () -> Unit) {
    var isExpanded by rememberSaveable(item.word.id) { mutableStateOf(false) }

    val phoneticText = buildString {
        if (item.word.phoneticUs.isNotBlank()) append("/${item.word.phoneticUs}/")
        if (item.word.phoneticUs.isNotBlank() && item.word.phoneticAr.isNotBlank()) append("  •  ")
        if (item.word.phoneticAr.isNotBlank()) append(item.word.phoneticAr)
    }

    // Whole-card tap opens the spelling game (behavior preserved); the card's own
    // header chevron toggles the inline details via the DS v2 component.
    Box(modifier = Modifier.clickable(onClick = onClick)) {
        ExpandableWordCard(
            word = item.word.wordEn,
            pos = posLabelRes(item.word.pos)?.let { stringResource(it) },
            cefr = item.word.cefrLevel.displayName,
            meaning = item.word.arabicAr,
            ipa = phoneticText.takeIf { it.isNotBlank() },
            definitionEn = item.word.definitionEn.takeIf { it.isNotBlank() },
            definitionAr = item.word.definitionAr?.takeIf { it.isNotBlank() },
            example = item.word.examples.values.firstOrNull()?.takeIf { it.isNotBlank() },
            stateStyle = if (item.isDue) WordStateChipStyle.DUE else WordStateChipStyle.LEARNING,
            stateLabel = stringResource(if (item.isDue) R.string.state_due else R.string.state_learning),
            expanded = isExpanded,
            onToggle = { isExpanded = !isExpanded },
        )
    }
}

@Preview(name = "Spelling queue — Arabic RTL", showBackground = true)
@Composable
private fun SpellingQueueContentPreview() {
    WordVibeTheme {
        SpellingQueueContent(
            isLoading = false,
            items = listOf(
                SpellingQueueViewModel.QueueItem(previewWord(1, "substantial"), isDue = true, productionWeak = true),
                SpellingQueueViewModel.QueueItem(previewWord(2, "inevitable"), isDue = false, productionWeak = false),
            ),
            selectedWord = null,
            onPick = {},
            onDismissEditor = {},
        )
    }
}

private fun previewWord(id: Int, wordEn: String): WordMaster = WordMaster(
    id = id,
    wordEn = wordEn,
    pos = "adjective",
    cefrLevel = CefrLevel.B2,
    fromOxford = 1,
    rank = 1000 + id,
    frequency = 3,
    difficultyScore = 5,
    phoneticUs = "test",
    phoneticUk = null,
    phoneticAr = "اختبار",
    translit = "test",
    syllabify = null,
    definitionEn = "Test definition.",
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
