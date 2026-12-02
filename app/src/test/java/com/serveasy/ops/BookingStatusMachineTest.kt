package com.serveasy.ops

import com.serveasy.ops.domain.model.BookingStatus
import com.serveasy.ops.domain.usecase.BookingStatusMachine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BookingStatusMachineTest {

    // Valid transitions
    @Test
    fun `PENDING can transition to CONFIRMED`() {
        assertTrue(BookingStatusMachine.canTransition(BookingStatus.PENDING, BookingStatus.CONFIRMED))
    }

    @Test
    fun `PENDING can transition to CANCELLED`() {
        assertTrue(BookingStatusMachine.canTransition(BookingStatus.PENDING, BookingStatus.CANCELLED))
    }

    @Test
    fun `CONFIRMED can transition to IN_PROGRESS`() {
        assertTrue(BookingStatusMachine.canTransition(BookingStatus.CONFIRMED, BookingStatus.IN_PROGRESS))
    }

    @Test
    fun `CONFIRMED can transition to CANCELLED`() {
        assertTrue(BookingStatusMachine.canTransition(BookingStatus.CONFIRMED, BookingStatus.CANCELLED))
    }

    @Test
    fun `IN_PROGRESS can transition to COMPLETED`() {
        assertTrue(BookingStatusMachine.canTransition(BookingStatus.IN_PROGRESS, BookingStatus.COMPLETED))
    }

    // Invalid transitions
    @Test
    fun `COMPLETED has no allowed transitions`() {
        assertTrue(BookingStatusMachine.allowedTransitions(BookingStatus.COMPLETED).isEmpty())
    }

    @Test
    fun `CANCELLED has no allowed transitions`() {
        assertTrue(BookingStatusMachine.allowedTransitions(BookingStatus.CANCELLED).isEmpty())
    }

    @Test
    fun `PENDING cannot transition directly to IN_PROGRESS`() {
        assertFalse(BookingStatusMachine.canTransition(BookingStatus.PENDING, BookingStatus.IN_PROGRESS))
    }

    @Test
    fun `IN_PROGRESS cannot transition to CANCELLED`() {
        assertFalse(BookingStatusMachine.canTransition(BookingStatus.IN_PROGRESS, BookingStatus.CANCELLED))
    }

    @Test
    fun `allowedTransitions for PENDING returns CONFIRMED and CANCELLED`() {
        val allowed = BookingStatusMachine.allowedTransitions(BookingStatus.PENDING)
        assertEquals(listOf(BookingStatus.CONFIRMED, BookingStatus.CANCELLED), allowed)
    }
}
