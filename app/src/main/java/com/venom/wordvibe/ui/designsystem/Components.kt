package com.venom.wordvibe.ui.designsystem

import android.content.res.Configuration
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.venom.wordvibe.R
import kotlin.math.roundToInt

/**
 * The reusable shell components. All interactive elements honour the 48dp touch
 * floor and carry a contentDescription where icon-only. RTL-first: arrows are
 * auto-mirrored, labels centre, nothing depends on LTR order.
 */

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .defaultMinSize(minHeight = 56.dp)
            .widthIn(max = 420.dp),
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = Spacing.sm),
        )
    }
}

@Composable
fun StatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.md, vertical = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Text(
                text = NumberFormatter.toArabicDigits(value),
                style = MaterialTheme.typography.headlineSmall,
                color = accent,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    stroke: Dp = 8.dp,
    content: @Composable () -> Unit = {},
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        val trackColor = MaterialTheme.colorScheme.surfaceVariant
        val progressColor = MaterialTheme.colorScheme.primary
        Canvas(modifier = Modifier.size(96.dp)) {
            val strokePx = stroke.toPx()
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = strokePx,
                    cap = StrokeCap.Round,
                ),
            )
            drawArc(
                color = progressColor,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = strokePx,
                    cap = StrokeCap.Round,
                ),
            )
        }
        content()
    }
}

enum class WordStateChipStyle { NEW, LEARNING, KNOWN, MASTERED, DUE }

@Composable
fun WordStateChip(
    style: WordStateChipStyle,
    label: String,
    modifier: Modifier = Modifier,
) {
    val states = LocalWordStateColors.current
    val (fg, bg) = when (style) {
        WordStateChipStyle.NEW -> states.isNew to states.isNewContainer
        WordStateChipStyle.LEARNING -> states.isLearning to states.isLearningContainer
        WordStateChipStyle.KNOWN -> states.isKnown to states.isKnownContainer
        WordStateChipStyle.MASTERED -> states.isMastered to states.isMasteredContainer
        WordStateChipStyle.DUE -> states.isDue to states.isDueContainer
    }
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = bg,
        contentColor = fg,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = Spacing.sm, vertical = 2.dp),
        )
    }
}

/**
 * Session chrome: exit action, centred title, and a full-width progress bar.
 * The back arrow auto-mirrors under RTL.
 */
@Composable
fun SessionTopBar(
    title: String,
    progress: Float,
    onExit: () -> Unit,
    exitDescription: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.sm, vertical = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onExit, modifier = Modifier.size(MinTouchTarget)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = exitDescription,
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.size(MinTouchTarget))
        }
        ContinuousProgressBar(
            progress = progress.coerceIn(0f, 1f),
            modifier = Modifier.fillMaxWidth(),
            height = 4.dp,
        )
    }
}

@Composable
fun EmptyState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
            Box(modifier = Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                Text(text = "✓", style = MaterialTheme.typography.headlineMedium)
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun ErrorState(
    title: String,
    body: String,
    retryLabel: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Text(
            text = "!",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .size(64.dp)
                .align(Alignment.CenterHorizontally),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        PrimaryButton(text = retryLabel, onClick = onRetry)
    }
}

// ── DS v2 unified components (spec §3.5) ─────────────────────────────────────

/** Continuous pill progress bar: no M3 stop-dot/gap; RTL-safe via start-aligned fill. */
@Composable
fun ContinuousProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(Radii.pill))
            .background(trackColor),
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .clip(RoundedCornerShape(Radii.pill))
                .background(color),
        )
    }
}

/** Word-state capsule that never wraps mid-word (one line, ellipsised). */
@Composable
fun StatePill(
    style: WordStateChipStyle,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
) {
    val states = LocalWordStateColors.current
    val (fg, bg) = when (style) {
        WordStateChipStyle.NEW -> states.isNew to states.isNewContainer
        WordStateChipStyle.LEARNING -> states.isLearning to states.isLearningContainer
        WordStateChipStyle.KNOWN -> states.isKnown to states.isKnownContainer
        WordStateChipStyle.MASTERED -> states.isMastered to states.isMasteredContainer
        WordStateChipStyle.DUE -> states.isDue to states.isDueContainer
    }
    StatePill(fg = fg, bg = bg, label = label, modifier = modifier, leadingIcon = leadingIcon)
}

@Composable
fun StatePill(
    fg: Color,
    bg: Color,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = bg,
        contentColor = fg,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.sm, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(Spacing.xs))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Equal-height stat tile: large bold number on top, one-line label below. Wrap
 * sibling tiles in a Row of IntrinsicSize.Min so all tiles share one height.
 */
@Composable
fun StatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.onSurface,
) {
    Surface(
        modifier = modifier.fillMaxHeight(),
        shape = RoundedCornerShape(Radii.md),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = NumberFormatter.toArabicDigits(value),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                ),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * DS v2 editorial word card: semantic accent bar, `WordDisplay` lemma, POS/CEFR
 * tags, one-line meaning, optional state pill; expands in place to IPA in
 * primary, both definitions, and a soft quote-box example. The header row
 * honours the 48dp touch floor.
 */
@Composable
fun ExpandableWordCard(
    word: String,
    pos: String?,
    cefr: String?,
    meaning: String,
    modifier: Modifier = Modifier,
    ipa: String? = null,
    definitionEn: String? = null,
    definitionAr: String? = null,
    example: String? = null,
    stateStyle: WordStateChipStyle? = null,
    stateLabel: String? = null,
    expanded: Boolean = false,
    onToggle: () -> Unit = {},
) {
    val states = LocalWordStateColors.current
    val accent = when (stateStyle) {
        WordStateChipStyle.NEW -> states.isNew
        WordStateChipStyle.LEARNING -> states.isLearning
        WordStateChipStyle.KNOWN -> states.isKnown
        WordStateChipStyle.MASTERED -> states.isMastered
        WordStateChipStyle.DUE -> states.isDue
        null -> MaterialTheme.colorScheme.primary
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Radii.md),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(accent),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .animateContentSize()
                    .padding(horizontal = Spacing.md, vertical = Spacing.xs),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = MinTouchTarget)
                        .clickable(onClick = onToggle),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = word,
                                style = WordDisplay,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (pos != null) {
                                Text(
                                    text = pos,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = Spacing.sm),
                                )
                            }
                            if (cefr != null) {
                                Text(
                                    text = cefr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .padding(start = Spacing.sm)
                                        .background(
                                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            shape = RoundedCornerShape(Radii.sm),
                                        )
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = meaning,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (stateStyle != null && stateLabel != null) {
                        StatePill(style = stateStyle, label = stateLabel)
                        Spacer(modifier = Modifier.width(Spacing.xs))
                    }
                    Icon(
                        imageVector = Icons.Filled.ExpandMore,
                        contentDescription = stringResource(
                            if (expanded) R.string.cd_collapse else R.string.cd_expand
                        ),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(MinTouchTarget)
                            .rotate(if (expanded) 180f else 0f),
                    )
                }
                if (expanded) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = Spacing.sm)
                            .height(1.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant),
                    )
                    if (ipa != null) {
                        Text(
                            text = ipa,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (definitionEn != null) {
                        Text(
                            text = definitionEn,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    if (definitionAr != null) {
                        Text(
                            text = definitionAr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    example?.let { quote ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = Spacing.sm)
                                .background(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(Radii.sm),
                                )
                                .padding(Spacing.md),
                        ) {
                            Text(
                                text = quote,
                                style = MaterialTheme.typography.bodyMedium,
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * DS v2 unit row: 36dp numbered node (Arabic numeral) or lock icon, title, and
 * either a continuous progress bar with an Arabic fraction (open) or the lock
 * reason (closed). `statusLabel` text comes from the caller (strings parity).
 */
@Composable
fun UnitRow(
    index: Int,
    title: String,
    statusLabel: String,
    modifier: Modifier = Modifier,
    knownCount: Int? = null,
    totalCount: Int? = null,
    lockedReason: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val locked = knownCount == null || totalCount == null || totalCount <= 0
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTarget)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = CircleShape,
            color = if (locked) MaterialTheme.colorScheme.surfaceContainerHighest
            else MaterialTheme.colorScheme.primaryContainer,
            contentColor = if (locked) MaterialTheme.colorScheme.onSurfaceVariant
            else MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(36.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (locked) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                } else {
                    Text(
                        text = NumberFormatter.formatInt(index + 1),
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = Spacing.sm),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!locked && knownCount != null && totalCount != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ContinuousProgressBar(
                        progress = knownCount.toFloat() / totalCount,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = NumberFormatter.formatFraction(knownCount, totalCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = Spacing.sm),
                    )
                }
            } else if (locked && lockedReason != null) {
                Text(
                    text = lockedReason,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        StatePill(
            fg = if (locked) MaterialTheme.colorScheme.onSurfaceVariant
            else MaterialTheme.colorScheme.primary,
            bg = if (locked) MaterialTheme.colorScheme.surfaceContainerHighest
            else MaterialTheme.colorScheme.primaryContainer,
            label = statusLabel,
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailingText: String? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f),
        )
        if (trailingText != null) {
            Text(
                text = NumberFormatter.toArabicDigits(trailingText),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Circular progress ring in the three sanctioned sizes (48/64/72dp). */
@Composable
fun GoalRing(
    progress: Float,
    size: Dp = 64.dp,
    strokeWidth: Dp = 6.dp,
    modifier: Modifier = Modifier,
    centerText: String? = null,
) {
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        val trackColor = MaterialTheme.colorScheme.surfaceVariant
        val progressColor = MaterialTheme.colorScheme.primary
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = strokeWidth.toPx()
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
            drawArc(
                color = progressColor,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
        }
        Text(
            text = centerText
                ?: NumberFormatter.formatPercent(
                    (progress.coerceIn(0f, 1f) * 100).roundToInt(),
                ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** Icon-led empty state alongside the text-only [EmptyState]; `compact` for cards. */
@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    body: String? = null,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.xl, vertical = if (compact) Spacing.md else Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ) {
            Box(
                modifier = Modifier.size(if (compact) 40.dp else 64.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(if (compact) 20.dp else 28.dp),
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        if (body != null) {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** DS v2 glass card: 0dp elevation, hairline border, quiet tonal fill. */
@Composable
fun EditorialGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(Radii.lg),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.lg),
            content = content,
        )
    }
}

/** Hero variant: the same calm shell with a faint primary→tertiary wash (14%). */
@Composable
fun EditorialHeroCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(Radii.lg),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Box(
            modifier = Modifier.background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f),
                    ),
                ),
            ),
        ) {
            Column(
                modifier = Modifier.padding(Spacing.lg),
                content = content,
            )
        }
    }
}

@Composable
private fun DsV2ComponentGallery() {
    Column(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.background)
            .padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        StatePill(style = WordStateChipStyle.DUE, label = "مستحقة")
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            StatTile(value = "7", label = "مستحقة للمراجعة", modifier = Modifier.weight(1f))
            StatTile(value = "12", label = "كلمة جديدة", modifier = Modifier.weight(1f))
        }
        ContinuousProgressBar(progress = 0.45f)
        ExpandableWordCard(
            word = "obtain",
            pos = "فعل",
            cefr = "B1",
            meaning = "يحصل على",
            ipa = "/əbˈteɪn/",
            definitionEn = "to get or achieve something",
            definitionAr = "أن تحصل على شيء أو تبلغه",
            example = "She obtained her degree in 2019.",
            stateStyle = WordStateChipStyle.DUE,
            stateLabel = "مستحقة",
            expanded = true,
        )
        UnitRow(
            index = 0,
            title = "التعليم",
            statusLabel = "مفتوحة",
            knownCount = 6,
            totalCount = 10,
        )
        UnitRow(
            index = 1,
            title = "العمل",
            statusLabel = "مقفلة",
            lockedReason = "أكمل الوحدة السابقة أولًا",
        )
        SectionHeader(title = "وحدات التعلّم", trailingText = "6/10")
        GoalRing(progress = 0.9f, centerText = null)
        EmptyState(
            icon = Icons.Filled.EventBusy,
            title = "لا مراجعات مجدولة",
            body = "لا شيء مستحق اليوم — عد غدًا",
        )
        EditorialGlassCard { Text(text = "بطاقة هادئة", style = MaterialTheme.typography.titleMedium) }
        EditorialHeroCard { Text(text = "جلسة اليوم", style = MaterialTheme.typography.titleLarge) }
    }
}

@Preview(name = "DS v2 components — Light", showBackground = true, widthDp = 380)
@Composable
private fun DsV2ComponentsLightPreview() {
    WordVibeTheme(darkTheme = false) {
        DsV2ComponentGallery()
    }
}

@Preview(
    name = "DS v2 components — Dark",
    showBackground = true,
    widthDp = 380,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun DsV2ComponentsDarkPreview() {
    WordVibeTheme(darkTheme = true) {
        DsV2ComponentGallery()
    }
}
