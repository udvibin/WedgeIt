package com.udvibin.wedgeit.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.udvibin.wedgeit.domain.AqiCalculator
import com.udvibin.wedgeit.domain.CelestialEngine
import com.udvibin.wedgeit.domain.CircadianSlot
import com.udvibin.wedgeit.domain.MoonPhaseCalculator
import com.udvibin.wedgeit.domain.NewsItem
import com.udvibin.wedgeit.domain.ResolvedMood
import com.udvibin.wedgeit.domain.SparkItem
import com.udvibin.wedgeit.domain.TaskBucket
import com.udvibin.wedgeit.domain.TaskItem
import com.udvibin.wedgeit.domain.WeatherAnimKind
import com.udvibin.wedgeit.domain.WeatherSnapshot
import com.udvibin.wedgeit.domain.WedgeItCacheSnapshot
import com.udvibin.wedgeit.domain.WedgeItUiState
import com.udvibin.wedgeit.ui.screens.OnePagerPreviewCard
import com.udvibin.wedgeit.ui.theme.WedgeItTheme

private fun sampleState(mood: ResolvedMood, slot: CircadianSlot): WedgeItUiState {
    val weather = WeatherSnapshot(
        cityName = "Gurugram",
        latitude = 28.46,
        longitude = 77.03,
        currentTempC = 10,
        feelsLikeC = 9,
        highC = 19,
        lowC = 8,
        weatherCode = 3,
        conditionLabel = "Overcast",
        isDay = mood != ResolvedMood.MIDNIGHT_TIDE,
        sunriseEpochMs = 0L,
        sunsetEpochMs = 0L,
        sunriseLabel = "7:12 AM",
        sunsetLabel = "5:35 PM",
        goldenHourLabel = "4:50 PM",
        tomorrowTempC = 15,
        tomorrowHighC = 20,
        tomorrowLowC = 9,
        tomorrowCondition = "Clear"
    )
    return WedgeItUiState(
        cache = WedgeItCacheSnapshot(
            weather = weather,
            aqi = AqiCalculator.compute(68.0, 125.0, 114),
            briefItems = listOf(
                NewsItem("1", "New open-weights reasoning model ships with local mobile speed", "HN", "https://example.com", "AI", isAi = true),
                NewsItem("2", "Android Compose tooling adds zero-device preview trees", "Android", "https://example.com", "Tech", isAi = false)
            )
        ),
        tasks = listOf(TaskItem("t1", "Finish afternoon interval run", TaskBucket.DAILY, false)),
        sparks = listOf(SparkItem("s1", "Coastal vinyl tracker widget", pinned = true)),
        moon = MoonPhaseCalculator.calculate(1798632000000L),
        resolvedMood = mood,
        activeSlot = slot
    )
}

@Preview(name = "One-Pager · Sunrise", showBackground = true, widthDp = 390)
@Composable
private fun PreviewSunrise() {
    val st = sampleState(ResolvedMood.GOLDEN_HOUR, CircadianSlot.BRIEF)
    val c = CelestialEngine.compute(1798632000000L, moon = st.moon, aqiValue = 114, weatherCode = 3, forcedHourFloat = 7.0f)
    WedgeItTheme(c.waveAvdTier) {
        Box(Modifier.padding(14.dp)) {
            OnePagerPreviewCard(st, c, WeatherAnimKind.OVERCAST, 7.0f, {}, {}, {}, {}, {}, {})
        }
    }
}

@Preview(name = "One-Pager · Midnight Rain", showBackground = true, widthDp = 390)
@Composable
private fun PreviewMidnightRain() {
    val st = sampleState(ResolvedMood.MIDNIGHT_TIDE, CircadianSlot.NIGHT)
    val c = CelestialEngine.compute(1798632000000L, moon = st.moon, aqiValue = 60, weatherCode = 61, forcedHourFloat = 23.0f)
    WedgeItTheme(c.waveAvdTier) {
        Box(Modifier.padding(14.dp)) {
            OnePagerPreviewCard(st, c, WeatherAnimKind.RAIN, 23.0f, {}, {}, {}, {}, {}, {})
        }
    }
}
