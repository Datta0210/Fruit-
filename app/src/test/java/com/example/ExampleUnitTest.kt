package com.example

import com.example.data.BlendyCatalog
import com.example.ui.motion.BlendyMotion
import com.example.ui.stage.StageMetrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun coverageCurveMatchesMeasuredCheckpoints() {
        assertEquals(0f, BlendyMotion.cover(0f), 0.0001f)
        assertEquals(0.246f, BlendyMotion.cover(0.546f), 0.0001f)
        assertEquals(0.550f, BlendyMotion.cover(0.583f), 0.0001f)
        assertEquals(0.825f, BlendyMotion.cover(0.620f), 0.0001f)
        assertEquals(1f, BlendyMotion.cover(1f), 0.0001f)
    }

    @Test
    fun stageMetricsMatchDesktopPortraitAndShortLandscape() {
        val desktop = StageMetrics.calculate(1440f, 900f, 1f)
        assertFalse(desktop.isMobile)
        assertEquals(1f, desktop.uDp, 0.0001f)
        assertEquals(1f, desktop.nDp, 0.0001f)
        assertEquals(0f, desktop.frameLeftPx, 0.001f)
        assertEquals(0f, desktop.frameTopPx, 0.001f)

        val phone = StageMetrics.calculate(390f * 3f, 844f * 3f, 3f)
        assertTrue(phone.isMobile)
        assertEquals(1f, phone.nDp, 0.0001f)
        assertEquals(390f / 640f, phone.uDp, 0.0001f)
        assertEquals(8f, phone.fyDp, 0.0001f)

        val shortLandscape = StageMetrics.calculate(844f * 2f, 390f * 2f, 2f)
        assertFalse(shortLandscape.isMobile)
        assertEquals(0.5f, shortLandscape.nDp, 0.0001f)
    }

    @Test
    fun catalogHasAllFourFlavoursWithHiggsProxyUrlsAndFruitPieces() {
        assertEquals(4, BlendyCatalog.flavours.size)
        BlendyCatalog.flavours.forEach { flavour ->
            assertTrue(flavour.proxiedSheetUrl.startsWith("https://images.higgs.ai/?default=1&output=webp&w=2048&q=85&url="))
            assertEquals(4, flavour.items.size)
            assertEquals(7, flavour.fruits.size)
            assertEquals(2, flavour.fruits.count { it.isCorner })
        }
    }
}
