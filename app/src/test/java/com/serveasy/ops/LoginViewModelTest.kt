package com.serveasy.ops

import app.cash.turbine.test
import com.serveasy.ops.data.repository.AuthRepository
import com.serveasy.ops.domain.model.User
import com.serveasy.ops.domain.model.UserRole
import com.serveasy.ops.ui.auth.LoginViewModel
import com.serveasy.ops.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class LoginViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val authRepository: AuthRepository = mockk()
    private lateinit var viewModel: LoginViewModel

    @Before
    fun setUp() {
        viewModel = LoginViewModel(authRepository)
    }

    @Test
    fun `blank email emits validation error without calling repository`() =
        runTest {
            viewModel.uiState.test {
                awaitItem() // initial state

                viewModel.login()

                val errorState = awaitItem()
                assertEquals("Email is required", errorState.errorMessage)
                assertTrue(!errorState.isLoading)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `short password emits validation error`() =
        runTest {
            viewModel.onEmailChange("admin@test.com")
            viewModel.onPasswordChange("123") // too short

            viewModel.uiState.test {
                awaitItem() // current state with email + password set

                viewModel.login()

                val errorState = awaitItem()
                assertEquals("Password must be at least 6 characters", errorState.errorMessage)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `successful login sets isLoginSuccess true`() =
        runTest {
            viewModel.onEmailChange("admin@test.com")
            viewModel.onPasswordChange("password")
            coEvery { authRepository.login("admin@test.com", "password") } returns
                Result.success(User("1", "Admin", "admin@test.com", UserRole.ADMIN))

            viewModel.login()
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertTrue(state.isLoginSuccess)
            assertNull(state.errorMessage)
        }

    @Test
    fun `wrong credentials sets errorMessage`() =
        runTest {
            viewModel.onEmailChange("wrong@test.com")
            viewModel.onPasswordChange("wrongpass")
            coEvery { authRepository.login(any(), any()) } returns
                Result.failure(Exception("Invalid email or password"))

            viewModel.login()
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertNotNull(state.errorMessage)
            assertEquals("Invalid email or password", state.errorMessage)
            assertFalse(state.isLoginSuccess)
        }
}
