package com.denis.dryink.ui.statistics

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.denis.dryink.domain.AppTheme
import com.denis.dryink.domain.PeriodStatistics
import com.denis.dryink.domain.StatisticsCalculator
import com.denis.dryink.domain.StatisticsPeriod
import com.denis.dryink.ui.AppTab
import com.denis.dryink.ui.DryInkBottomTabBar
import com.denis.dryink.ui.theme.DryInkColors
import com.denis.dryink.ui.theme.DryInkTheme
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

private val HeaderDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)

private val ShortDayMonthFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

private val ShortDayMonthYearFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM ''yy", Locale.ENGLISH)

@Composable
fun StatisticsRoute(
    viewModel: StatisticsViewModel,
    modifier: Modifier = Modifier,
    applySystemInsets: Boolean = false,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        viewModel.refreshToday()
        onPauseOrDispose {}
    }

    // Automatically roll over at local midnight if the screen remains open across a day boundary.
    LaunchedEffect(uiState.today) {
        while (true) {
            val zone = ZoneId.systemDefault()
            val now = ZonedDateTime.now(zone)
            val nextMidnight = uiState.today.plusDays(1).atStartOfDay(zone)
            val delayMillis = Duration.between(now, nextMidnight).toMillis()
            if (delayMillis <= 0L) {
                viewModel.refreshToday()
                if (LocalDate.now(zone) != uiState.today) break
                delay(1_000L)
            } else {
                delay(delayMillis + 150L)
                viewModel.refreshToday()
                if (LocalDate.now(zone) != uiState.today) break
            }
        }
    }

    StatisticsScreen(
        state = uiState,
        applySystemInsets = applySystemInsets,
        modifier = modifier,
    )
}

@Composable
fun StatisticsScreen(
    state: StatisticsUiState,
    modifier: Modifier = Modifier,
    applySystemInsets: Boolean = false,
) {
    val colors = DryInkTheme.colors
    val pageShape = RoundedCornerShape(16.dp)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.coverDesk)
            .then(
                if (applySystemInsets) {
                    Modifier
                        .statusBarsPadding()
                        .navigationBarsPadding()
                } else {
                    Modifier
                },
            ),
    ) {
        val isLandscapeShort = maxWidth > maxHeight && maxHeight < 500.dp
        val isCompactScreen = maxHeight < 600.dp
        val outerVerticalPadding = if (isLandscapeShort) 6.dp else 10.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = outerVerticalPadding),
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = pageShape,
                color = colors.paperSurface,
                shadowElevation = if (colors.isDark) 0.dp else 4.dp,
                border = BorderStroke(1.dp, colors.paperBorder),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    StatisticsPageHeader(
                        today = state.today,
                        isLandscapeShort = isLandscapeShort,
                        isCompactScreen = isCompactScreen,
                    )

                    // Classic double ruled header separator
                    HorizontalDivider(thickness = 1.dp, color = colors.headerDoubleRule)
                    Spacer(modifier = Modifier.height(2.dp))
                    HorizontalDivider(thickness = 0.75.dp, color = colors.ruledLine)

                    // Non-scrolling responsive grid that guarantees all 7 periods fit on screen
                    StatisticsPeriodGrid(
                        state = state,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun StatisticsPageHeader(
    today: LocalDate,
    isLandscapeShort: Boolean,
    isCompactScreen: Boolean,
) {
    val colors = DryInkTheme.colors
    val subtitle = "Through ${today.format(HeaderDateFormatter)}"
    if (isLandscapeShort) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Statistics",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = colors.inkPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "·",
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkMuted,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontStyle = FontStyle.Italic,
                ),
                color = colors.inkMuted,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    } else {
        val headerPadV = if (isCompactScreen) 10.dp else 14.dp
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = headerPadV),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Statistics",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.inkPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontStyle = FontStyle.Italic,
                ),
                color = colors.inkMuted,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StatisticsPeriodGrid(
    state: StatisticsUiState,
    modifier: Modifier = Modifier,
) {
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)

    val last100Days = state.period(StatisticsPeriod.LAST_100_DAYS)
    val thisWeek = state.period(StatisticsPeriod.THIS_WEEK)
    val last7Days = state.period(StatisticsPeriod.LAST_7_DAYS)
    val thisMonth = state.period(StatisticsPeriod.THIS_MONTH)
    val last30Days = state.period(StatisticsPeriod.LAST_30_DAYS)
    val thisYear = state.period(StatisticsPeriod.THIS_YEAR)
    val last365Days = state.period(StatisticsPeriod.LAST_365_DAYS)

    BoxWithConstraints(modifier = modifier) {
        val bodyWidth = maxWidth
        val bodyHeight = maxHeight
        val useLandscapeLayout = bodyWidth > bodyHeight && bodyHeight < 440.dp

        if (useLandscapeLayout) {
            val padH = 12.dp
            val padV = 8.dp
            val gap = 8.dp
            val innerW = (bodyWidth - padH * 2).coerceAtLeast(0.dp)
            val innerH = (bodyHeight - padV * 2).coerceAtLeast(0.dp)
            val heroWidth = ((innerW - gap) * 0.34f).coerceAtLeast(0.dp)
            val rightWidth = ((innerW - gap) * 0.66f).coerceAtLeast(0.dp)
            val pairCardWidth = ((rightWidth - gap * 2) / 3f).coerceAtLeast(0.dp)
            val pairCardHeight = ((innerH - gap) / 2f).coerceAtLeast(0.dp)

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = padH, vertical = padV),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                HeroPeriodCard(
                    stat = last100Days,
                    isVerticalLayout = true,
                    cardWidth = heroWidth,
                    cardHeight = innerH,
                    fontScale = fontScale,
                    modifier = Modifier
                        .weight(0.34f)
                        .fillMaxHeight(),
                )

                Column(
                    modifier = Modifier
                        .weight(0.66f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(gap),
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gap),
                    ) {
                        PeriodStatCard(
                            stat = thisWeek,
                            cardWidth = pairCardWidth,
                            cardHeight = pairCardHeight,
                            fontScale = fontScale,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        PeriodStatCard(
                            stat = thisMonth,
                            cardWidth = pairCardWidth,
                            cardHeight = pairCardHeight,
                            fontScale = fontScale,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        PeriodStatCard(
                            stat = thisYear,
                            cardWidth = pairCardWidth,
                            cardHeight = pairCardHeight,
                            fontScale = fontScale,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gap),
                    ) {
                        PeriodStatCard(
                            stat = last7Days,
                            cardWidth = pairCardWidth,
                            cardHeight = pairCardHeight,
                            fontScale = fontScale,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        PeriodStatCard(
                            stat = last30Days,
                            cardWidth = pairCardWidth,
                            cardHeight = pairCardHeight,
                            fontScale = fontScale,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        PeriodStatCard(
                            stat = last365Days,
                            cardWidth = pairCardWidth,
                            cardHeight = pairCardHeight,
                            fontScale = fontScale,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                }
            }
        } else {
            val padH = if (bodyWidth < 320.dp) 12.dp else 16.dp
            val padV = when {
                bodyHeight < 420.dp -> 10.dp
                bodyHeight < 540.dp -> 12.dp
                else -> 16.dp
            }
            val gap = when {
                bodyHeight < 420.dp -> 8.dp
                bodyHeight < 540.dp -> 10.dp
                else -> 12.dp
            }
            val heroWeight = 1.15f
            val totalWeight = heroWeight + 3f
            val availableHeight = (bodyHeight - padV * 2 - gap * 3).coerceAtLeast(0.dp)
            val heroCardHeight = availableHeight * (heroWeight / totalWeight)
            val pairCardHeight = availableHeight * (1f / totalWeight)
            val heroCardWidth = (bodyWidth - padH * 2).coerceAtLeast(0.dp)
            val pairCardWidth = ((heroCardWidth - gap) / 2f).coerceAtLeast(0.dp)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = padH, vertical = padV),
                verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                HeroPeriodCard(
                    stat = last100Days,
                    isVerticalLayout = false,
                    cardWidth = heroCardWidth,
                    cardHeight = heroCardHeight,
                    fontScale = fontScale,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(heroWeight),
                )

                PeriodPairRow(
                    left = thisWeek,
                    right = last7Days,
                    gap = gap,
                    cardWidth = pairCardWidth,
                    cardHeight = pairCardHeight,
                    fontScale = fontScale,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )

                PeriodPairRow(
                    left = thisMonth,
                    right = last30Days,
                    gap = gap,
                    cardWidth = pairCardWidth,
                    cardHeight = pairCardHeight,
                    fontScale = fontScale,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )

                PeriodPairRow(
                    left = thisYear,
                    right = last365Days,
                    gap = gap,
                    cardWidth = pairCardWidth,
                    cardHeight = pairCardHeight,
                    fontScale = fontScale,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
            }
        }
    }
}

@Composable
private fun PeriodPairRow(
    left: PeriodStatistics,
    right: PeriodStatistics,
    gap: Dp,
    cardWidth: Dp,
    cardHeight: Dp,
    fontScale: Float,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
        PeriodStatCard(
            stat = left,
            cardWidth = cardWidth,
            cardHeight = cardHeight,
            fontScale = fontScale,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        )
        PeriodStatCard(
            stat = right,
            cardWidth = cardWidth,
            cardHeight = cardHeight,
            fontScale = fontScale,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        )
    }
}

@Composable
private fun HeroPeriodCard(
    stat: PeriodStatistics,
    isVerticalLayout: Boolean,
    cardWidth: Dp,
    cardHeight: Dp,
    fontScale: Float,
    modifier: Modifier = Modifier,
) {
    val colors = DryInkTheme.colors
    val accentColor = statAccentColor(stat, colors)
    val ratioColor = if (stat.hasTasks) colors.inkSecondary else colors.inkMuted
    val effectiveHeight = cardHeight / fontScale
    val isUltraCompact = !isVerticalLayout && effectiveHeight < 78.dp
    val isCompact = effectiveHeight < 104.dp
    val isLarge = effectiveHeight >= 180.dp && cardWidth >= 420.dp
    val showDateRange = effectiveHeight >= 118.dp && cardWidth >= 140.dp
    val padH = when {
        isLarge -> 20.dp
        isCompact -> 12.dp
        else -> 15.dp
    }
    val padV = when {
        isLarge -> 18.dp
        isUltraCompact -> 5.dp
        isCompact -> 7.dp
        else -> 12.dp
    }
    val cardShape = RoundedCornerShape(14.dp)

    Column(
        modifier = modifier
            .clip(cardShape)
            .background(colors.heroCardBackground)
            .border(1.dp, colors.heroCardBorder, cardShape)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = padH, vertical = padV),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        if (isVerticalLayout) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stat.period.label,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = if (isCompact) 15.sp else 17.sp,
                        lineHeight = if (isCompact) 19.sp else 21.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.inkPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (showDateRange) {
                    Text(
                        text = formatDateRange(stat.startDate, stat.endDate),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkMuted,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stat.percentText,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = if (effectiveHeight < 120.dp) 24.sp else 30.sp,
                        lineHeight = if (effectiveHeight < 120.dp) 28.sp else 34.sp,
                    ),
                    color = accentColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (cardWidth >= 150.dp) {
                        Text(
                            text = "Completed",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                            ),
                            color = colors.inkMuted,
                            maxLines = 1,
                        )
                        Text(
                            text = "·",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkMuted,
                            maxLines = 1,
                        )
                    }
                    Text(
                        text = stat.ratioText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = ratioColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }

            InkProgressBar(
                fraction = stat.completionFraction,
                fillColor = accentColor,
                trackColor = colors.heroProgressTrack,
                height = if (isCompact) 5.dp else 6.dp,
            )
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = stat.period.label,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = when {
                            isLarge -> 22.sp
                            isUltraCompact -> 13.sp
                            isCompact -> 15.sp
                            else -> 18.sp
                        },
                        lineHeight = when {
                            isLarge -> 26.sp
                            isUltraCompact -> 16.sp
                            isCompact -> 18.sp
                            else -> 22.sp
                        },
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.inkPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (showDateRange) {
                    Text(
                        text = formatDateRange(stat.startDate, stat.endDate),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (isLarge) 13.sp else 11.sp,
                            lineHeight = if (isLarge) 16.sp else 14.sp,
                            letterSpacing = 0.sp,
                        ),
                        color = colors.inkMuted,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (isUltraCompact) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stat.percentText,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 18.sp,
                            lineHeight = 20.sp,
                        ),
                        color = accentColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                    Text(
                        text = stat.ratioText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = ratioColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                InkProgressBar(
                    fraction = stat.completionFraction,
                    fillColor = accentColor,
                    trackColor = colors.heroProgressTrack,
                    height = 4.dp,
                )
            } else {
                Text(
                    text = stat.percentText,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = when {
                            isLarge -> 42.sp
                            isCompact -> 22.sp
                            effectiveHeight < 135.dp -> 26.sp
                            else -> 32.sp
                        },
                        lineHeight = when {
                            isLarge -> 46.sp
                            isCompact -> 25.sp
                            effectiveHeight < 135.dp -> 30.sp
                            else -> 36.sp
                        },
                    ),
                    color = accentColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(
                        if (isLarge) 8.dp else if (isCompact) 3.dp else 5.dp,
                    ),
                ) {
                    InkProgressBar(
                        fraction = stat.completionFraction,
                        fillColor = accentColor,
                        trackColor = colors.heroProgressTrack,
                        height = when {
                            isLarge -> 8.dp
                            isCompact -> 4.5.dp
                            else -> 6.dp
                        },
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Completed",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = if (isLarge) 13.sp else 11.sp,
                                lineHeight = if (isLarge) 16.sp else 14.sp,
                            ),
                            color = colors.inkMuted,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                        )
                        Text(
                            text = "·",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkMuted,
                            maxLines = 1,
                        )
                        Text(
                            text = stat.ratioText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = when {
                                    isLarge -> 15.sp
                                    isCompact -> 11.sp
                                    else -> 12.5.sp
                                },
                                lineHeight = if (isLarge) 18.sp else 15.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = ratioColor,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PeriodStatCard(
    stat: PeriodStatistics,
    cardWidth: Dp,
    cardHeight: Dp,
    fontScale: Float,
    modifier: Modifier = Modifier,
) {
    val colors = DryInkTheme.colors
    val accentColor = statAccentColor(stat, colors)
    val ratioColor = if (stat.hasTasks) colors.inkSecondary else colors.inkMuted
    val effectiveHeight = cardHeight / fontScale
    val isUltraCompact = effectiveHeight < 64.dp
    val isCompact = effectiveHeight < 88.dp
    val isSpacious = effectiveHeight >= 112.dp
    val isLarge = effectiveHeight >= 175.dp && cardWidth >= 220.dp
    val showDateRange = isSpacious && cardWidth >= 135.dp

    val padH = when {
        isLarge -> 18.dp
        cardWidth < 125.dp -> 9.dp
        isCompact -> 10.dp
        else -> 13.dp
    }
    val padV = when {
        isLarge -> 16.dp
        isUltraCompact -> 5.dp
        isCompact -> 7.dp
        isSpacious -> 11.dp
        else -> 9.dp
    }

    val titleSize = when {
        isLarge -> 18.sp
        isUltraCompact -> 11.5.sp
        isCompact -> 12.5.sp
        isSpacious -> 14.5.sp
        else -> 13.5.sp
    }
    val percentSize = when {
        isLarge -> 36.sp
        isUltraCompact -> 16.sp
        isCompact -> 19.sp
        isSpacious -> 25.sp
        else -> 22.sp
    }
    val ratioSize = when {
        isLarge -> 14.5.sp
        isUltraCompact -> 10.5.sp
        isCompact -> 11.sp
        isSpacious -> 12.sp
        else -> 11.5.sp
    }
    val barHeight = when {
        isLarge -> 7.dp
        isUltraCompact -> 3.5.dp
        isCompact -> 4.dp
        else -> 5.dp
    }

    val cardShape = RoundedCornerShape(14.dp)

    Column(
        modifier = modifier
            .clip(cardShape)
            .background(colors.statCardBackground)
            .border(1.dp, colors.paperBorder, cardShape)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = padH, vertical = padV),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = stat.period.label,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = titleSize,
                    lineHeight = (titleSize.value + 3f).sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = colors.inkPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (showDateRange) {
                Text(
                    text = formatDateRange(stat.startDate, stat.endDate),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (isLarge) 12.5.sp else 10.sp,
                        lineHeight = if (isLarge) 16.sp else 13.sp,
                        letterSpacing = 0.sp,
                    ),
                    color = colors.inkMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (isUltraCompact) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stat.percentText,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = percentSize,
                        lineHeight = (percentSize.value + 2f).sp,
                    ),
                    color = accentColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
                Text(
                    text = stat.ratioText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = ratioSize,
                        lineHeight = (ratioSize.value + 2f).sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = ratioColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            InkProgressBar(
                fraction = stat.completionFraction,
                fillColor = accentColor,
                trackColor = colors.statProgressTrack,
                height = barHeight,
            )
        } else {
            Text(
                text = stat.percentText,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = percentSize,
                    lineHeight = (percentSize.value + 3f).sp,
                ),
                color = accentColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isCompact) 3.dp else 5.dp),
            ) {
                InkProgressBar(
                    fraction = stat.completionFraction,
                    fillColor = accentColor,
                    trackColor = colors.statProgressTrack,
                    height = barHeight,
                )
                Text(
                    text = stat.ratioText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = ratioSize,
                        lineHeight = (ratioSize.value + 3f).sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = ratioColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun InkProgressBar(
    fraction: Float,
    fillColor: Color,
    trackColor: Color,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    val animatedFraction by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 250),
        label = "stats_progress_fraction",
    )
    val barShape = RoundedCornerShape(height / 2)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(barShape)
            .background(trackColor),
    ) {
        if (animatedFraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction)
                    .fillMaxHeight()
                    .clip(barShape)
                    .background(fillColor),
            )
        }
    }
}

private fun statAccentColor(
    stat: PeriodStatistics,
    colors: DryInkColors,
): Color = when {
    !stat.hasTasks -> colors.inkMuted
    stat.allCompleted -> colors.completedAccent
    else -> colors.accentPrimary
}

private fun formatDateRange(startDate: LocalDate, endDate: LocalDate): String {
    if (startDate == endDate) {
        return endDate.format(ShortDayMonthFormatter)
    }
    return if (startDate.year == endDate.year) {
        "${startDate.format(ShortDayMonthFormatter)} – ${endDate.format(ShortDayMonthFormatter)}"
    } else {
        "${startDate.format(ShortDayMonthYearFormatter)} – ${endDate.format(ShortDayMonthFormatter)}"
    }
}

private fun sampleStatisticsState(today: LocalDate = LocalDate.of(2026, 12, 29)): StatisticsUiState =
    StatisticsUiState(
        today = today,
        periods = listOf(
            PeriodStatistics(
                period = StatisticsPeriod.LAST_100_DAYS,
                startDate = today.minusDays(99),
                endDate = today,
                completedTasks = 312,
                totalTasks = 365,
            ),
            PeriodStatistics(
                period = StatisticsPeriod.THIS_WEEK,
                startDate = LocalDate.of(2026, 12, 28),
                endDate = today,
                completedTasks = 8,
                totalTasks = 8,
            ),
            PeriodStatistics(
                period = StatisticsPeriod.LAST_7_DAYS,
                startDate = today.minusDays(6),
                endDate = today,
                completedTasks = 30,
                totalTasks = 35,
            ),
            PeriodStatistics(
                period = StatisticsPeriod.THIS_MONTH,
                startDate = LocalDate.of(2026, 12, 1),
                endDate = today,
                completedTasks = 114,
                totalTasks = 140,
            ),
            PeriodStatistics(
                period = StatisticsPeriod.LAST_30_DAYS,
                startDate = today.minusDays(29),
                endDate = today,
                completedTasks = 118,
                totalTasks = 146,
            ),
            PeriodStatistics(
                period = StatisticsPeriod.THIS_YEAR,
                startDate = LocalDate.of(2026, 1, 1),
                endDate = today,
                completedTasks = 980,
                totalTasks = 1160,
            ),
            PeriodStatistics(
                period = StatisticsPeriod.LAST_365_DAYS,
                startDate = today.minusDays(364),
                endDate = today,
                completedTasks = 986,
                totalTasks = 1168,
            ),
        ),
    )

@Composable
private fun StatisticsShellPreviewContent(
    state: StatisticsUiState,
    appTheme: AppTheme = AppTheme.CLASSIC_PAPER,
) {
    DryInkTheme(appTheme = appTheme) {
        Scaffold(
            containerColor = DryInkTheme.colors.coverDesk,
            bottomBar = {
                DryInkBottomTabBar(
                    activeTab = AppTab.STATISTICS,
                    onSelectTab = {},
                )
            },
        ) { innerPadding ->
            StatisticsScreen(
                state = state,
                modifier = Modifier.padding(innerPadding),
            )
        }
    }
}

@Preview(name = "Standard Phone 390x820", showBackground = true, widthDp = 390, heightDp = 820)
@Composable
fun StatisticsScreenPreview() {
    StatisticsShellPreviewContent(state = sampleStatisticsState())
}

@Preview(name = "White Paper 390x820", showBackground = true, widthDp = 390, heightDp = 820)
@Composable
fun StatisticsScreenWhitePaperPreview() {
    StatisticsShellPreviewContent(
        state = sampleStatisticsState(),
        appTheme = AppTheme.WHITE_PAPER,
    )
}

@Preview(name = "OLED Dark 390x820", showBackground = true, widthDp = 390, heightDp = 820)
@Composable
fun StatisticsScreenOledDarkPreview() {
    StatisticsShellPreviewContent(
        state = sampleStatisticsState(),
        appTheme = AppTheme.OLED_DARK,
    )
}

@Preview(name = "Small Phone 320x568", showBackground = true, widthDp = 320, heightDp = 568)
@Composable
fun StatisticsScreenSmallPhonePreview() {
    StatisticsShellPreviewContent(state = sampleStatisticsState())
}

@Preview(name = "Small Phone Large Font 360x640", showBackground = true, widthDp = 360, heightDp = 640, fontScale = 1.3f)
@Composable
fun StatisticsScreenLargeFontPreview() {
    StatisticsShellPreviewContent(state = sampleStatisticsState())
}

@Preview(name = "Landscape Phone 640x360", showBackground = true, widthDp = 640, heightDp = 360)
@Composable
fun StatisticsScreenLandscapePreview() {
    StatisticsShellPreviewContent(state = sampleStatisticsState())
}

@Preview(name = "Tablet 800x1280", showBackground = true, widthDp = 800, heightDp = 1280)
@Composable
fun StatisticsScreenTabletPreview() {
    StatisticsShellPreviewContent(state = sampleStatisticsState())
}

@Preview(name = "Empty State 390x820", showBackground = true, widthDp = 390, heightDp = 820)
@Composable
fun StatisticsScreenEmptyPreview() {
    val today = LocalDate.of(2026, 12, 29)
    StatisticsShellPreviewContent(
        state = StatisticsUiState(
            today = today,
            periods = StatisticsCalculator.calculate(today, emptyMap()),
        ),
    )
}
