package org.honeycomb.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Unit tests for the WWDC18 803 Fluid Interfaces physics primitives in Motion.kt and Space.kt. */
class FluidPhysicsTest {

    @Test fun projectionMatchesScrollDecelerationFormula() {
        assertEquals(0f, Motion.project(0f), 0f)
        // 1000 px/s at UIScrollView.DecelerationRate.fast (0.990): (1000/1000) * 0.99 / 0.01 = 99 px
        assertEquals(99f, Motion.project(1000f, Motion.DECEL_FAST), 0.1f)
        // Normal scroll rate (0.998): (1000/1000) * 0.998 / 0.002 = 499 px
        assertEquals(499f, Motion.project(1000f, Motion.DECEL_NORMAL), 0.5f)
        // Symmetry for reverse flicks
        assertEquals(-Motion.project(1500f), Motion.project(-1500f), 0.01f)
    }

    @Test fun rubberBandSoftlyResistsBoundariesWithoutHittingAWall() {
        assertEquals(0f, Motion.rubberBand(0f, 100f), 0f)
        // Strictly monotonic and asymptotic below dimension
        val a = Motion.rubberBand(20f, 100f)
        val b = Motion.rubberBand(200f, 100f)
        val c = Motion.rubberBand(2000f, 100f)
        assertTrue("small offset resists gently ($a)", a > 0f && a < 20f)
        assertTrue("monotonic ($a < $b < $c)", a < b && b < c)
        assertTrue("asymptotic below dimension ($c < 100)", c < 100f)
        // Symmetric in negative direction
        assertEquals(-a, Motion.rubberBand(-20f, 100f), 0.001f)
    }

    @Test fun rubberBandClampIsIdentityInsideRangeAndSoftOutside() {
        assertEquals(0.5f, Motion.rubberBandClamp(0.5f, 0f, 1f, 0.2f), 0f)
        assertEquals(0f, Motion.rubberBandClamp(0f, 0f, 1f, 0.2f), 0f)
        assertEquals(1f, Motion.rubberBandClamp(1f, 0f, 1f, 0.2f), 0f)

        val over = Motion.rubberBandClamp(1.5f, 0f, 1f, 0.2f)
        assertTrue("softly stretches past 1f ($over)", over > 1f && over < 1.2f)
        val under = Motion.rubberBandClamp(-0.5f, 0f, 1f, 0.2f)
        assertTrue("softly stretches below 0f ($under)", under < 0f && under > -0.2f)
    }

    @Test fun purposefulDampingSeparatesTapFromMomentumGesture() {
        // WWDC18 803: tap = critically damped (1.0, zero overshoot); gesture = subtle cushion (~0.84)
        assertEquals(1.0f, Motion.tap.damping, 0f)
        assertTrue("gesture spring rewards momentum with subtle overshoot", Motion.gesture.damping in 0.78f..0.88f)
        assertTrue("press spring responds faster than depth transitions", Motion.press.response < Motion.tap.response)
    }

    @Test fun momentumProjectedCommitRewardsFlicksAndAllowsMidSwipeReversal() {
        val span = 540f
        val minDist = 120f
        // Lightweight flick (short 50 px drag, brisk 1400 px/s velocity) projects ~189 px -> commits!
        assertTrue(EdgeSwipe.commits(travel = 50f, velocity = 1400f, span = span, minDistance = minDist))
        // Slow drag past 40% of span with zero release velocity -> commits!
        assertTrue(EdgeSwipe.commits(travel = 220f, velocity = 0f, span = span, minDistance = minDist))
        // Hesitant drag that reverses direction mid-flight -> cancels cleanly!
        assertFalse(EdgeSwipe.commits(travel = 260f, velocity = -900f, span = span, minDistance = minDist))
        // Tiny accidental twitch -> does not commit
        assertFalse(EdgeSwipe.commits(travel = 15f, velocity = 200f, span = span, minDistance = minDist))
    }

    @Test fun depthControllerClampsSingleDragToOneDepthStepDetent() {
        // Dragging far left from Face (0f) toward Favourites (1f) must rubber-band at 1f and never jump toward Apps (2f)
        val fromFace = DepthController(Depth.Face)
        fromFace.drag(deltaProgress = 2.5f, minProgress = 0f, maxProgress = 1f)
        assertTrue("Face->Favourites drag rubber-bands near 1f (${fromFace.progress})", fromFace.progress in 1f..1.14f)

        // Dragging far up from Favourites (1f) toward Apps (2f) must rubber-band at 2f until finger release
        val fromFav = DepthController(Depth.Favourites)
        fromFav.drag(deltaProgress = 3.0f, minProgress = 1f, maxProgress = 2f)
        assertTrue("Favourites->Apps drag stays latched at 2f detent (${fromFav.progress})", fromFav.progress in 2f..2.14f)
        assertTrue("controller tracks finger until released", fromFav.tracking)
        fromFav.release(0f)
        assertFalse("controller releases tracking on finger lift", fromFav.tracking)
    }

    @Test fun searchFromFaceNeverFlashesFavouritesMidSwipe() {
        // Spotlight Search opened from Watch Face -> Apps (2f) with searchedFromFace=true.
        val searched = reduce(Space(depth = Depth.Face), Intent.Search)
        assertEquals(Depth.Apps, searched.depth)
        assertTrue(searched.searchedFromFace)
        assertEquals(Depth.Face, reduce(searched, Intent.Out).depth)

        // While interactively swiping right out of Search (progress passes directly through 1.0f),
        // Favourites must stay strictly hidden and Face <-> Apps must crossfade directly.
        for (p in listOf(1.9f, 1.5f, 1.0f, 0.5f, 0.1f)) {
            val directVis = depthLayerVisibility(depth = Depth.Apps, progress = p, directFaceApps = true)
            assertFalse("Favourites must never flash at progress=$p during direct Face<->Search drag", directVis.showFavourites)
            assertTrue("Face must reveal directly at progress=$p", directVis.showFace)
            assertTrue("Apps must remain visible during drag at progress=$p", directVis.showApps)
        }

        // Normal Apps -> Favourites swipe (not from Face Search) still shows Favourites mid-swipe.
        val normalVis = depthLayerVisibility(depth = Depth.Apps, progress = 1.5f, directFaceApps = false)
        assertTrue("Normal Apps->Favourites drag shows Favourites", normalVis.showFavourites)
        assertFalse("Normal Apps->Favourites drag hides Face", normalVis.showFace)
    }
}
