package com.serveasy.ops

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.serveasy.ops.data.repository.BookingRepository
import com.serveasy.ops.domain.model.Booking
import com.serveasy.ops.domain.model.BookingStatus
import com.serveasy.ops.ui.bookings.list.BookingListScreen
import com.serveasy.ops.ui.bookings.list.BookingListViewModel
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BookingListScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val repository: BookingRepository =
        mockk(relaxed = true) {
            every { observeBookings() } returns flowOf(emptyList())
            coEvery { syncFromNetwork() } returns Result.success(Unit)
        }

    private val viewModel: BookingListViewModel by lazy {
        BookingListViewModel(repository)
    }

    @Test
    fun filterChips_allStatusLabels_areDisplayed() {
        composeRule.setContent {
            BookingListScreen(
                onBookingClick = {},
                onBack = {},
                viewModel = viewModel,
            )
        }

        val chipsRow = composeRule.onNodeWithTag("statusFilterChips")
        chipsRow.performScrollToNode(hasText("All"))
        composeRule.onNodeWithText("All").assertIsDisplayed()
        chipsRow.performScrollToNode(hasText("Pending"))
        composeRule.onNodeWithText("Pending").assertIsDisplayed()
        chipsRow.performScrollToNode(hasText("Confirmed"))
        composeRule.onNodeWithText("Confirmed").assertIsDisplayed()
        chipsRow.performScrollToNode(hasText("In Progress"))
        composeRule.onNodeWithText("In Progress").assertIsDisplayed()
        chipsRow.performScrollToNode(hasText("Completed"))
        composeRule.onNodeWithText("Completed").assertIsDisplayed()
        chipsRow.performScrollToNode(hasText("Cancelled"))
        composeRule.onNodeWithText("Cancelled").assertIsDisplayed()
    }

    @Test
    fun searchField_acceptsTextInput() {
        composeRule.setContent {
            BookingListScreen(
                onBookingClick = {},
                onBack = {},
                viewModel = viewModel,
            )
        }

        composeRule
            .onNodeWithText("Search by customer or service")
            .performTextInput("Alice")

        composeRule.onNodeWithText("Alice").assertIsDisplayed()
    }

    @Test
    fun bookingList_displaysBookingCards() {
        val bookings =
            listOf(
                Booking(
                    id = "b-1",
                    customerName = "Alice",
                    serviceName = "Plumbing",
                    serviceSlot = "2026-12-03 10:00",
                    address = "123 Test St",
                    status = BookingStatus.PENDING,
                    lastUpdated = "2026-12-03T10:00:00Z",
                ),
                Booking(
                    id = "b-2",
                    customerName = "Bob",
                    serviceName = "AC Repair",
                    serviceSlot = "2026-12-03 14:00",
                    address = "456 Main St",
                    status = BookingStatus.CONFIRMED,
                    lastUpdated = "2026-12-03T14:00:00Z",
                ),
            )
        val repoWithData: BookingRepository =
            mockk(relaxed = true) {
                every { observeBookings() } returns flowOf(bookings)
                coEvery { syncFromNetwork() } returns Result.success(Unit)
            }
        val vmWithData = BookingListViewModel(repoWithData)

        composeRule.setContent {
            BookingListScreen(
                onBookingClick = {},
                onBack = {},
                viewModel = vmWithData,
            )
        }

        composeRule.onNodeWithText("Alice").assertIsDisplayed()
        composeRule.onNodeWithText("Bob").assertIsDisplayed()
        composeRule.onNodeWithText("Plumbing").assertIsDisplayed()
        composeRule.onNodeWithText("AC Repair").assertIsDisplayed()
    }

    @Test
    fun emptyState_showsNoBookingsMessage() {
        composeRule.setContent {
            BookingListScreen(
                onBookingClick = {},
                onBack = {},
                viewModel = viewModel,
            )
        }

        composeRule.onNodeWithText("No bookings found").assertIsDisplayed()
    }
}
