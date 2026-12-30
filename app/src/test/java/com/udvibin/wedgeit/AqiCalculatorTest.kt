package com.udvibin.wedgeit

import com.udvibin.wedgeit.domain.AqiCalculator
import com.udvibin.wedgeit.domain.AqiScale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AqiCalculatorTest {

    @Test
    fun goodAirProducesGoodIndianAndUsAqi() {
        val reading = AqiCalculator.compute(pm25 = 8.0, pm10 = 20.0, upstreamUsAqi = 32)
        assertTrue(reading.indianNaqi <= 50)
        assertEquals("Good", reading.categoryFor(AqiScale.INDIAN_NAQI))
        assertEquals(32, reading.valueFor(AqiScale.US_AQI))
        assertEquals("Good", reading.categoryFor(AqiScale.US_AQI))
    }

    @Test
    fun highPm25ProducesPoorOrVeryPoorIndianNaqi() {
        val poor = AqiCalculator.compute(pm25 = 105.0, pm10 = 180.0, upstreamUsAqi = 175)
        assertEquals("Poor", poor.indianCategory)
        assertTrue(poor.indianNaqi in 201..300)

        val severe = AqiCalculator.compute(pm25 = 320.0, pm10 = 480.0)
        assertEquals("Severe", severe.indianCategory)
        assertTrue(severe.indianNaqi >= 401)
    }

    @Test
    fun usesMaxOfPm25AndPm10SubIndices() {
        val dustHeavy = AqiCalculator.compute(pm25 = 15.0, pm10 = 300.0)
        assertEquals("Poor", dustHeavy.indianCategory)
    }
}
