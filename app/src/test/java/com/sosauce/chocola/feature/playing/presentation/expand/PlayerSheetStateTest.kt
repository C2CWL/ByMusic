package com.sosauce.chocola.feature.playing.presentation.expand

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FloatSpringSpec
import androidx.compose.animation.core.FloatTweenSpec
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.snapshots.SnapshotStateObserver
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerSheetStateTest {
    @Test
    fun dockSwipesRespectCardStateAndKeepFloatingToolbarDismissal() {
        val expand = PlayerExpandMath.DockSwipe.ExpandCard
        val open = PlayerExpandMath.DockSwipe.OpenFull
        val collapse = PlayerExpandMath.DockSwipe.CollapseCard
        val dismiss = PlayerExpandMath.DockSwipe.DragToolbar
        assertEquals(expand, PlayerExpandMath.dockSwipe(up = true, cardExpanded = false, canDragToolbar = false))
        assertEquals(open, PlayerExpandMath.dockSwipe(up = true, cardExpanded = true, canDragToolbar = false))
        assertEquals(collapse, PlayerExpandMath.dockSwipe(up = false, cardExpanded = true, canDragToolbar = true))
        assertEquals(dismiss, PlayerExpandMath.dockSwipe(up = false, cardExpanded = false, canDragToolbar = true))
        assertNull(PlayerExpandMath.dockSwipe(up = false, cardExpanded = false, canDragToolbar = false))
    }

    @Test
    fun newerRouteInstanceOwnsTheDockBeforeAndAfterItMeasures() {
        val registry = PlayerDockRegistry<String>(mutableMapOf())
        val outgoing = registry.newEntry("library")
        registry.attach(outgoing)
        registry.update(outgoing, "old bounds")
        val incoming = registry.newEntry("library")
        registry.attach(incoming)

        assertSame(incoming, registry.active("library"))
        assertNull(registry.descriptor(registry.active("library")))
        assertNull(registry.active("queue"))
        registry.update(incoming, "new bounds")
        registry.detach(outgoing)
        registry.update(outgoing, "late bounds")
        assertEquals("new bounds", registry.descriptor(registry.active("library")))
        registry.update(incoming, null)
        assertNull(registry.descriptor(registry.active("library")))
    }

    @Test
    fun reversalUsesTheCurrentValueAndSignedVelocity() {
        val opening = FloatTweenSpec(PlayerExpandMath.EXPAND_MS, easing = Easing(PlayerExpandMath::tapEasing))
        val closing = FloatSpringSpec(stiffness = PlayerExpandMath.RELEASE_STIFFNESS, visibilityThreshold = .001f)
        val interruption = 135_000_000L
        val position = opening.getValueFromNanos(interruption, 0f, 1f, 0f)
        val velocity = opening.getVelocityFromNanos(interruption, 0f, 1f, 0f)
        assertTrue(velocity > 0f)
        assertEquals(position, closing.getValueFromNanos(0, position, 0f, velocity), 0f)
        assertEquals(velocity, closing.getVelocityFromNanos(0, position, 0f, velocity), 0f)
        assertTrue(closing.getValueFromNanos(1_000_000, position, 0f, velocity) > position)
        assertTrue(closing.getValueFromNanos(100_000_000, position, 0f, velocity) < position)
    }

    @Test
    fun reversalAndPredictiveBackSampleTheSameContentMapping() {
        for (step in 0..100) {
            val opening = step / 100f
            // A back gesture from full can land at any of the same g values.
            val backing = PlayerExpandMath.backProgress(1f, 1f - opening)
            assertEquals(PlayerExpandMath.miniFaceAlpha(opening), PlayerExpandMath.miniFaceAlpha(backing), .00001f)
            assertEquals(PlayerExpandMath.chromeAlpha(opening), PlayerExpandMath.chromeAlpha(backing), .00001f)
            assertEquals(PlayerExpandMath.settleOffsetDp(opening), PlayerExpandMath.settleOffsetDp(backing), .00001f)
            assertEquals(VinylExpandMath.backdropAlpha(opening), VinylExpandMath.backdropAlpha(backing), .00001f)
        }
        assertEquals(1f, PlayerExpandMath.miniFaceAlpha(0f), 0f)
        assertEquals(0f, PlayerExpandMath.miniFaceAlpha(.12f), 0f)
        assertEquals(0f, PlayerExpandMath.chromeAlpha(.72f), 0f)
        assertEquals(1f, PlayerExpandMath.chromeAlpha(1f), 0f)
        assertEquals(26f, PlayerExpandMath.settleOffsetDp(.6f), 0f)
        assertEquals(0f, PlayerExpandMath.settleOffsetDp(1f), 0f)
        assertTrue(abs(PlayerExpandMath.chromeAlpha(.721f) - PlayerExpandMath.chromeAlpha(.719f)) < .001f)
    }

    @Test
    fun predictiveBackUsesTheInterruptedProgressAndHasExactEndpoints() {
        assertEquals(.64f, PlayerExpandMath.backProgress(.64f, 0f), 0f)
        assertEquals(.32f, PlayerExpandMath.backProgress(.64f, .5f), 0f)
        assertEquals(0f, PlayerExpandMath.backProgress(.64f, 1f), 0f)
    }

    @Test
    fun dockObservingBeforeHostRegistrationCanSeeCardExpansion() {
        val state = PlayerSheetState(CoroutineScope(EmptyCoroutineContext))
        val entry = state.newEntry("player")
        state.attach(entry)
        val observation = Any()
        val observer = SnapshotStateObserver { it() }
        var invalidated = false
        val onChanged: (Any) -> Unit = { invalidated = true }
        observer.start()
        try {
            observer.observeReads(observation, onChanged) {
                assertFalse(state.isCardExpanded(entry))
            }
            Snapshot.withMutableSnapshot { state.updateHost(entry, ready = false) }
            assertTrue("host registration must invalidate the dock's initial read", invalidated)

            invalidated = false
            observer.observeReads(observation, onChanged) {
                assertFalse(state.isCardExpanded(entry))
            }
            Snapshot.withMutableSnapshot { state.expandDockCard(true) }
            assertTrue("expansion must invalidate the hosted dock", invalidated)
            assertTrue(state.isCardExpanded(entry))
        } finally {
            observer.stop()
            observer.clear()
        }
    }

    @Test
    fun earlyTapBeforeMeasurementDoesNotClaimBackOwnership() {
        val state = PlayerSheetState(CoroutineScope(EmptyCoroutineContext))
        state.reduceMotion = true
        val registry = PlayerDockRegistry<String>(mutableMapOf())
        val entry = registry.newEntry("player")
        state.attach(entry)
        state.updateHost(entry, ready = false)

        // A tap while measurements are still landing must only queue the open.
        state.open()
        assertFalse("early tap must not claim back ownership", state.ownsBack)

        // The collapsed bar can still expand by swiping before full art is measured.
        assertTrue(state.canStartDockGesture())
        assertFalse(state.canStartGesture())
        state.expandDockCard(true)
        assertTrue(state.cardExpanded)
    }

    @Test
    fun queuedTapOpensOnceMeasurementLands() {
        val state = PlayerSheetState(CoroutineScope(EmptyCoroutineContext))
        state.reduceMotion = true
        val registry = PlayerDockRegistry<String>(mutableMapOf())
        val entry = registry.newEntry("player")
        state.attach(entry)
        state.updateHost(entry, ready = false)

        state.open()
        assertFalse(state.ownsBack)
        assertFalse("a tap must not expand the small card", state.cardExpanded)

        // When ready turns true, updateHost cashes the queued tap in.
        state.updateHost(entry, ready = true)
        assertTrue("queued open should be cashed in", state.ownsBack)
        assertEquals(1f, state.progress, 0f)
        assertFalse(state.cardExpanded)
    }
}
