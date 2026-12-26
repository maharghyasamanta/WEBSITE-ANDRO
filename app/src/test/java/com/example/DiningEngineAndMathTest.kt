package com.example

import com.example.data.CalloutSide
import com.example.data.FlavorCatalog
import com.example.data.FlavorId
import com.example.dining.ActorRole
import com.example.dining.DiningEngine
import com.example.dining.EngineResult
import com.example.dining.OrderLineInput
import com.example.dining.OrderStatus
import com.example.dining.PlaceOrderInput
import com.example.dining.TableVisualState
import com.example.utils.PhysicsAndStoryMath
import com.example.utils.QrCodeGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiningEngineAndMathTest {
    @Test
    fun placeOrderTransitionAndBillOutLifecycle() {
        val initial = DiningEngine.createEmptyDiningState()
        val placeRes = DiningEngine.placeOrder(
            state = initial,
            input = PlaceOrderInput(
                tableId = "table-1",
                seat = 2,
                guestName = "Aarav",
                orderNote = "Less ice",
                items = listOf(
                    OrderLineInput(FlavorId.BIRIYANI.key, 1, "Extra raita"),
                    OrderLineInput(FlavorId.CAMPA.key, 2)
                )
            ),
            nowMillis = 1_000_000L
        )
        assertTrue(placeRes is EngineResult.Success)
        val placed = (placeRes as EngineResult.Success).value
        val state1 = placeRes.state
        assertEquals(190, placed.order.totalInr)
        assertEquals(OrderStatus.NEW, placed.order.status)

        val prep = DiningEngine.transitionOrderStatus(state1, placed.order.id, OrderStatus.PREPARING, ActorRole.STAFF, 1_010_000L)
        assertTrue(prep is EngineResult.Success)
        val ready = DiningEngine.transitionOrderStatus((prep as EngineResult.Success).state, placed.order.id, OrderStatus.READY, ActorRole.STAFF, 1_020_000L)
        assertTrue(ready is EngineResult.Success)

        val tableBeforeServe = DiningEngine.deriveAllTableStates((ready as EngineResult.Success).state).first { it.table.id == "table-1" }
        assertEquals(TableVisualState.READY_TO_SERVE, tableBeforeServe.status)

        val served = DiningEngine.transitionOrderStatus(ready.state, placed.order.id, OrderStatus.SERVED, ActorRole.STAFF, 1_030_000L)
        assertTrue(served is EngineResult.Success)
        val rotated = (served as EngineResult.Success).value.rotatedTableCodeId
        assertNotNull(rotated)
        assertNotEquals(placed.order.tableCodeId, rotated)

        val closed = DiningEngine.closeTableSession(served.state, "table-1", 1_040_000L)
        assertTrue(closed is EngineResult.Success)
        val tableAfterClose = DiningEngine.deriveAllTableStates((closed as EngineResult.Success).state).first { it.table.id == "table-1" }
        assertEquals(TableVisualState.AVAILABLE, tableAfterClose.status)
    }

    @Test
    fun priceOverrideAndResetWorks() {
        val initial = DiningEngine.createEmptyDiningState()
        val updated = DiningEngine.setMenuPriceOverride(initial, FlavorId.BIRIYANI, "175")
        assertTrue(updated is EngineResult.Success)
        assertEquals(175, DiningEngine.getEffectivePrice(FlavorId.BIRIYANI, (updated as EngineResult.Success).state.priceOverrides))
        val reset = DiningEngine.resetMenuPriceOverride(updated.state, FlavorId.BIRIYANI)
        assertEquals(FlavorCatalog.ITEMS.getValue(FlavorId.BIRIYANI).price, DiningEngine.getEffectivePrice(FlavorId.BIRIYANI, reset.priceOverrides))
    }

    @Test
    fun storyAndCalloutMathStayBounded() {
        assertEquals(0, PhysicsAndStoryMath.getStoryBeatIndex(0.1f))
        assertEquals(1, PhysicsAndStoryMath.getStoryBeatIndex(0.5f))
        assertEquals(2, PhysicsAndStoryMath.getStoryBeatIndex(0.9f))
        assertEquals(180f, PhysicsAndStoryMath.computeStorySpinDeg(0.5f), 0.01f)
        val slots = PhysicsAndStoryMath.resolveStaggeredCalloutSlots(
            anchors = listOf(100f to CalloutSide.LEFT, 105f to CalloutSide.LEFT),
            minY = 80f,
            maxY = 400f,
            minGap = 50f
        )
        assertTrue(slots[1] - slots[0] >= 49.9f)
    }

    @Test
    fun qrCodeMatrixGeneratesValidSquareGrid() {
        val qr = QrCodeGenerator.encode("resutoran://dine/customer/table-1")
        assertTrue(qr.size >= 21)
        assertEquals(qr.size, qr.modules.size)
        // Top-left finder corner must be dark
        assertTrue(qr.modules[0][0])
    }
}
