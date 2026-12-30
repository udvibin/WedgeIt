package com.udvibin.wedgeit.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.udvibin.wedgeit.domain.AqiCalculator
import com.udvibin.wedgeit.domain.CircadianSlot
import com.udvibin.wedgeit.domain.HourlyTemp
import com.udvibin.wedgeit.domain.MoonPhaseCalculator
import com.udvibin.wedgeit.domain.NewsItem
import com.udvibin.wedgeit.domain.ResolvedMood
import com.udvibin.wedgeit.domain.SparkItem
import com.udvibin.wedgeit.domain.TaskBucket
import com.udvibin.wedgeit.domain.TaskItem
import com.udvibin.wedgeit.domain.WeatherSnapshot
import com.udvibin.wedgeit.domain.WedgeItCacheSnapshot
import com.udvibin.wedgeit.domain.WedgeItUiState
import com.udvibin.wedgeit.ui.screens.OnePagerPreviewCard
import com.udvibin.wedgeit.ui.theme.WedgeItTheme

private fun sampleState(mood: ResolvedMood, slot: CircadianSlot, empty: Boolean = false): WedgeItUiState {
    val weather = if (empty) null else WeatherSnapshot(
        cityName = "Gurugram",
        latitude = 28.46,
        longitude = 77.03,
        currentTempC = 28,
        feelsLikeC = 29,
        highC = 31,
        lowC = 19,
        weatherCode = 0,
        conditionLabel = "Clear",
        isDay = mood != ResolvedMood.MIDNIGHT_TIDE,
        sunriseEpochMs = 0L,
        sunsetEpochMs = 0L,
        sunriseLabel = "7:05 AM",
        sunsetLabel = "5:38 PM",
        goldenHourLabel = "4:53 PM",
        nextHours = listOf(HourlyTemp("10pm", 24, 0), HourlyTemp("11pm", 22, 0), HourlyTemp("12am", 20, 0)),
        tomorrowTempC = 23,
        tomorrowHighC = 30,
        tomorrowLowC = 18,
        tomorrowCondition = "Mostly clear"
    )
    val aqi = if (empty) null else AqiCalculator.compute(72.0, 140.0, 152)
    return WedgeItUiState(
        cache = WedgeItCacheSnapshot(
            weather = weather,
            aqi = aqi,
            briefItems = if (empty) emptyList() else listOf(
                NewsItem("1", "New open-weights reasoning model launches with local mobile speed", "Hacker News", "https://example.com", "AI", isAi = true),
                NewsItem("2", "Android Compose tooling updates add zero-device preview trees", "Android Dev", "https://example.com", "Tech", isAi = false)
            )
        ),
        tasks = if (empty) emptyList() else listOf(
            TaskItem("t1", "Finish afternoon interval run", TaskBucket.DAILY, false),
            TaskItem("t2", "Book weekend Dune re-release tickets", TaskBucket.WEEKLY, true)
        ),
        sparks = if (empty) emptyList() else listOf(
            SparkItem("s1", "Build a coastal sunset vinyl tracker widget", pinned = true)
        ),
        moon = MoonPhaseCalculator.calculate(1798632000000L),
        resolvedMood = mood,
        activeSlot = slot
    )
}

@Preview(name = "One-Pager · Summer Day", showBackground = true, widthDp = 390)
@Composable
private fun PreviewSummerDay() {
    WedgeItTheme(ResolvedMood.SUMMER_DAY) {
        Box(Modifier.padding(16.dp)) {
            OnePagerPreviewCard(sampleState(ResolvedMood.SUMMER_DAY, CircadianSlot.BRIEF), {}, {}, {}, {}, {})
        }
    }
}

@Preview(name = "One-Pager · Golden Hour Tasks", showBackground = true, widthDp = 390)
@Composable
private fun PreviewGoldenHour() {
    WedgeItTheme(ResolvedMood.GOLDEN_HOUR) {
        Box(Modifier.padding(16.dp)) {
            OnePagerPreviewCard(sampleState(ResolvedMood.GOLDEN_HOUR, CircadianSlot.TASKS), {}, {}, {}, {}, {})
        }
    }
}

@Preview(name = "One-Pager · Midnight Tide", showBackground = true, widthDp = 390)
@Composable
private fun PreviewMidnightTide() {
    WedgeItTheme(ResolvedMood.MIDNIGHT_TIDE) {
        Box(Modifier.padding(16.dp)) {
            OnePagerPreviewCard(sampleState(ResolvedMood.MIDNIGHT_TIDE, CircadianSlot.NIGHT), {}, {}, {}, {}, {})
        }
    }
}

@Preview(name = "One-Pager · Empty / Offline", showBackground = true, widthDp = 390)
@Composable
private fun PreviewEmpty() {
    WedgeItTheme(ResolvedMood.SUMMER_DAY) {
        Box(Modifier.padding(16.dp)) {
            OnePagerPreviewCard(sampleState(ResolvedMood.SUMMER_DAY, CircadianSlot.BRIEF, empty = true), {}, {}, {}, {}, {})
        }
    }
}
