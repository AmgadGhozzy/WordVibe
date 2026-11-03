package com.venom.wordvibe.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Update
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.venom.quiz.placement.PlacementScreen
import com.venom.wordvibe.R
import com.venom.wordvibe.ui.designsystem.ContinuousProgressBar
import com.venom.wordvibe.ui.designsystem.EditorialGlassCard
import com.venom.wordvibe.ui.designsystem.EditorialHeroCard
import com.venom.wordvibe.ui.designsystem.LocalWordStateColors
import com.venom.wordvibe.ui.designsystem.MinTouchTarget
import com.venom.wordvibe.ui.designsystem.Motion
import com.venom.wordvibe.ui.designsystem.NumberFormatter
import com.venom.wordvibe.ui.designsystem.PrimaryButton
import com.venom.wordvibe.ui.designsystem.Radii
import com.venom.wordvibe.ui.designsystem.Spacing
import com.venom.wordvibe.ui.designsystem.StatePill
import com.venom.wordvibe.ui.viewmodel.RootViewModel

/**
 * Onboarding steps within the single `wordvibe/onboarding` destination. The
 * step machine stays internal (frozen ShellRouteContractTest pins the route
 * set); [PLACEMENT_QUIZ] shares step 3 with [LEVEL_CHOICE] and hosts the real
 * placement flow inline. Public so the P3 screenshot gate can seed steps.
 */
enum class OnboardingStep(val stepNumber: Int) {
    VALUE_PROP(1),
    DAILY_GOAL(2),
    LEVEL_CHOICE(3),
    PLACEMENT_QUIZ(3),
}

/**
 * Onboarding redesign (DS v2, 3 steps — spec O1/O2/O3a): value proposition,
 * daily-goal picker (30/50/100 XP), then the starting-level choice that hosts
 * the real [PlacementScreen]. All numerals flow through [NumberFormatter],
 * every touch floor is ≥ [MinTouchTarget], and scrolling keeps `fontScale 1.3`
 * clip-free.
 */
@Composable
fun OnboardingScreen(
    onStart: () -> Unit = {},
    initialStep: OnboardingStep = OnboardingStep.VALUE_PROP,
    initialDailyGoalXp: Int = RootViewModel.GOAL_REGULAR_XP,
    onSelectDailyGoal: (Int) -> Unit = {},
    onConfirmDailyGoal: (Int) -> Unit = {},
    onCompleteOnboarding: (Int) -> Unit = { onStart() },
    placementContent: (@Composable (onComplete: () -> Unit, onBack: () -> Unit) -> Unit)? = null,
) {
    var currentStep by rememberSaveable { mutableStateOf(initialStep) }
    var selectedGoalXp by rememberSaveable {
        mutableIntStateOf(RootViewModel.normalizeDailyGoal(initialDailyGoalXp))
    }

    BackHandler(enabled = currentStep != OnboardingStep.VALUE_PROP) {
        currentStep = when (currentStep) {
            OnboardingStep.PLACEMENT_QUIZ -> OnboardingStep.LEVEL_CHOICE
            OnboardingStep.LEVEL_CHOICE -> OnboardingStep.DAILY_GOAL
            else -> OnboardingStep.VALUE_PROP
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = Spacing.lg),
        ) {
            if (currentStep != OnboardingStep.PLACEMENT_QUIZ) {
                OnboardingTopHeader(
                    stepNumber = currentStep.stepNumber,
                    onBack = {
                        currentStep = when (currentStep) {
                            OnboardingStep.LEVEL_CHOICE -> OnboardingStep.DAILY_GOAL
                            else -> OnboardingStep.VALUE_PROP
                        }
                    },
                )
                Spacer(modifier = Modifier.height(Spacing.md))
            }

            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    fadeIn(tween(Motion.BASE_MS)) togetherWith fadeOut(tween(Motion.BASE_MS))
                },
                label = "onboardingStep",
            ) { step ->
                when (step) {
                    OnboardingStep.VALUE_PROP -> ValuePropStep(
                        onContinue = { currentStep = OnboardingStep.DAILY_GOAL },
                    )

                    OnboardingStep.DAILY_GOAL -> DailyGoalStep(
                        selectedGoalXp = selectedGoalXp,
                        onSelect = { goal ->
                            selectedGoalXp = goal
                            onSelectDailyGoal(goal)
                        },
                        onContinue = {
                            onConfirmDailyGoal(selectedGoalXp)
                            currentStep = OnboardingStep.LEVEL_CHOICE
                        },
                    )

                    OnboardingStep.LEVEL_CHOICE -> LevelChoiceStep(
                        onStartPlacement = {
                            onConfirmDailyGoal(selectedGoalXp)
                            currentStep = OnboardingStep.PLACEMENT_QUIZ
                        },
                        onComplete = { onCompleteOnboarding(selectedGoalXp) },
                    )

                    OnboardingStep.PLACEMENT_QUIZ -> placementContent?.invoke(
                        { onCompleteOnboarding(selectedGoalXp) },
                        { currentStep = OnboardingStep.LEVEL_CHOICE },
                    ) ?: PlacementScreen(
                        onComplete = { onCompleteOnboarding(selectedGoalXp) },
                        onBack = { currentStep = OnboardingStep.LEVEL_CHOICE },
                    )
                }
            }
        }
    }
}

/** Fixed top chrome for steps 1–3: back (≥48dp), centered step counter, progress. */
@Composable
private fun OnboardingTopHeader(
    stepNumber: Int,
    onBack: () -> Unit,
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = MinTouchTarget),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (stepNumber > 1) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(MinTouchTarget),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(MinTouchTarget))
            }
            Text(
                text = stringResource(
                    R.string.onboarding_step_counter,
                    NumberFormatter.formatInt(stepNumber),
                    NumberFormatter.formatInt(3),
                ),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.size(MinTouchTarget))
        }
        ContinuousProgressBar(
            progress = stepNumber / 3f,
            modifier = Modifier.fillMaxWidth(),
            height = 6.dp,
        )
    }
}

/** Step content shell: scrollable body (fontScale 1.3 safe) + fixed bottom action. */
@Composable
private fun StepScaffold(
    bottomAction: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Spacer(modifier = Modifier.height(Spacing.sm))
            content()
            Spacer(modifier = Modifier.height(Spacing.md))
        }
        bottomAction()
        Spacer(modifier = Modifier.height(Spacing.lg))
    }
}

@Composable
private fun ValuePropStep(onContinue: () -> Unit) {
    StepScaffold(
        bottomAction = {
            PrimaryButton(
                text = stringResource(R.string.onboarding_continue),
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        EditorialHeroCard {
            Column {
                Text(
                    text = stringResource(R.string.onboarding_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                )
                Spacer(modifier = Modifier.height(Spacing.xs))
                Text(
                    text = stringResource(R.string.onboarding_tagline_v2),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        PillarCard(
            title = stringResource(R.string.onboarding_pillar_1_title),
            body = stringResource(R.string.onboarding_point_1),
            icon = Icons.Filled.Update,
            tint = LocalWordStateColors.current.isDue,
            container = LocalWordStateColors.current.isDueContainer,
        )
        PillarCard(
            title = stringResource(R.string.onboarding_pillar_2_title),
            body = stringResource(R.string.onboarding_point_2),
            icon = Icons.Filled.Edit,
            tint = LocalWordStateColors.current.isLearning,
            container = LocalWordStateColors.current.isLearningContainer,
        )
        PillarCard(
            title = stringResource(R.string.onboarding_pillar_3_title),
            body = stringResource(R.string.onboarding_point_3),
            icon = Icons.AutoMirrored.Filled.TrendingUp,
            tint = LocalWordStateColors.current.isKnown,
            container = LocalWordStateColors.current.isKnownContainer,
        )
    }
}

@Composable
private fun PillarCard(
    title: String,
    body: String,
    icon: ImageVector,
    tint: Color,
    container: Color,
) {
    EditorialGlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(color = container, shape = CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(Spacing.md))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(Spacing.xs))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun DailyGoalStep(
    selectedGoalXp: Int,
    onSelect: (Int) -> Unit,
    onContinue: () -> Unit,
) {
    StepScaffold(
        bottomAction = {
            PrimaryButton(
                text = stringResource(R.string.onboarding_continue),
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        Text(
            text = stringResource(R.string.onboarding_goal_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
        )
        Text(
            text = stringResource(R.string.onboarding_goal_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        GoalTierCard(
            tierXp = RootViewModel.GOAL_CASUAL_XP,
            title = stringResource(R.string.onboarding_goal_casual_title),
            minutesText = stringResource(
                R.string.onboarding_goal_casual_desc,
                NumberFormatter.formatInt(5),
            ),
            selected = selectedGoalXp == RootViewModel.GOAL_CASUAL_XP,
            badge = null,
            onSelect = onSelect,
        )
        GoalTierCard(
            tierXp = RootViewModel.GOAL_REGULAR_XP,
            title = stringResource(R.string.onboarding_goal_regular_title),
            minutesText = stringResource(
                R.string.onboarding_goal_regular_desc,
                NumberFormatter.formatInt(10),
            ),
            selected = selectedGoalXp == RootViewModel.GOAL_REGULAR_XP,
            badge = stringResource(R.string.onboarding_goal_regular_badge),
            onSelect = onSelect,
        )
        GoalTierCard(
            tierXp = RootViewModel.GOAL_SERIOUS_XP,
            title = stringResource(R.string.onboarding_goal_serious_title),
            minutesText = stringResource(
                R.string.onboarding_goal_serious_desc,
                NumberFormatter.formatInt(15),
            ),
            selected = selectedGoalXp == RootViewModel.GOAL_SERIOUS_XP,
            badge = null,
            onSelect = onSelect,
        )
    }
}

@Composable
private fun GoalTierCard(
    tierXp: Int,
    title: String,
    minutesText: String,
    selected: Boolean,
    badge: String?,
    onSelect: (Int) -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clickable { onSelect(tierXp) },
        shape = RoundedCornerShape(Radii.md),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (selected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                contentDescription = stringResource(
                    if (selected) R.string.cd_state_selected else R.string.cd_state_not_selected
                ),
                tint = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.width(Spacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(Spacing.xs))
                Text(
                    text = minutesText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (badge != null) {
                StatePill(
                    fg = MaterialTheme.colorScheme.primary,
                    bg = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    label = badge,
                )
                Spacer(modifier = Modifier.width(Spacing.sm))
            }
            Text(
                text = stringResource(R.string.onboarding_goal_xp_per_day, NumberFormatter.formatInt(tierXp)),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LevelChoiceStep(
    onStartPlacement: () -> Unit,
    onComplete: () -> Unit,
) {
    StepScaffold(
        bottomAction = {
            // O3a: the explicit skip lives only on step 3.
            TextButton(
                onClick = onComplete,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = MinTouchTarget),
            ) {
                Text(
                    text = stringResource(R.string.placement_cta_skip),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    ) {
        Text(
            text = stringResource(R.string.onboarding_level_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
        )
        Text(
            text = stringResource(R.string.onboarding_level_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // Recommended: the real placement test (6 questions), hosted inline.
        EditorialHeroCard(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 88.dp)
                .clickable(onClick = onStartPlacement),
        ) {
            Row(
                modifier = Modifier.padding(vertical = Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    StatePill(
                        fg = MaterialTheme.colorScheme.primary,
                        bg = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        label = stringResource(R.string.onboarding_goal_regular_badge),
                    )
                    Spacer(modifier = Modifier.height(Spacing.xs))
                    Text(
                        text = stringResource(R.string.placement_cta_test),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(Spacing.xs))
                    Text(
                        text = stringResource(
                            R.string.onboarding_level_test_hint,
                            NumberFormatter.formatInt(6),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(Spacing.sm))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = stringResource(R.string.placement_cta_test),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }

        // Start from the beginning (A1): placement stays untaken (ADR-0010 rank order).
        EditorialGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 88.dp)
                .clickable { onComplete() },
        ) {
            Row(
                modifier = Modifier.padding(vertical = Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.placement_cta_beginner),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(Spacing.xs))
                    Text(
                        text = stringResource(R.string.placement_cta_beginner_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(Spacing.sm))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = stringResource(R.string.placement_cta_beginner),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
