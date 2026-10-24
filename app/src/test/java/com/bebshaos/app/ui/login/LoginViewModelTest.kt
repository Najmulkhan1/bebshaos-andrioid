package com.bebshaos.app.ui.login

import com.bebshaos.app.data.remote.dto.RegisterResponseDto
import com.bebshaos.app.domain.model.AuthSession
import com.bebshaos.app.domain.model.Organization
import com.bebshaos.app.domain.repository.AuthRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var authRepository: AuthRepository
    private lateinit var viewModel: LoginViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        authRepository = mockk(relaxed = true)
        viewModel = LoginViewModel(authRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun validation_emptyFieldsSetsValidationErrors() {
        viewModel.onEmailChanged("")
        viewModel.onPasswordChanged("")

        viewModel.submitLogin()

        val state = viewModel.uiState.value
        assertEquals("ইমেইল অ্যাড্রেস লিখুন", state.emailError)
        assertEquals("পাসওয়ার্ড লিখুন", state.passwordError)
        assertFalse(state.isLoading)
        assertFalse(state.isSuccess)
    }

    @Test
    fun submitLogin_successful_triggersAuthRepositoryAndUpdatesState() = runTest {
        val testSession = AuthSession(
            accessToken = "access",
            refreshToken = "refresh",
            sessionId = "sess1"
        )
        coEvery { authRepository.login("user@bebshaos.com", "validPassword123") } returns Result.success(testSession)

        viewModel.onEmailChanged("user@bebshaos.com")
        viewModel.onPasswordChanged("validPassword123")

        viewModel.submitLogin()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertTrue(state.isSuccess)
        assertNull(state.errorMessage)
        coVerify(exactly = 1) { authRepository.login("user@bebshaos.com", "validPassword123") }
    }

    @Test
    fun submitLogin_failure_updatesErrorMessage() = runTest {
        coEvery {
            authRepository.login(any(), any())
        } returns Result.failure(Exception("Invalid credentials."))

        viewModel.onEmailChanged("user@bebshaos.com")
        viewModel.onPasswordChanged("wrongPassword")

        viewModel.submitLogin()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.isSuccess)
        assertEquals("Invalid credentials.", state.errorMessage)
    }

    @Test
    fun togglePasswordVisibility_togglesBooleanFlag() {
        assertFalse(viewModel.uiState.value.isPasswordVisible)
        viewModel.togglePasswordVisibility()
        assertTrue(viewModel.uiState.value.isPasswordVisible)
        viewModel.togglePasswordVisibility()
        assertFalse(viewModel.uiState.value.isPasswordVisible)
    }

    @Test
    fun setSignUpMode_togglesModeAndClearsErrors() {
        viewModel.setSignUpMode(true)
        assertTrue(viewModel.uiState.value.isSignUpMode)
        assertFalse(viewModel.uiState.value.isOtpStep)

        viewModel.setSignUpMode(false)
        assertFalse(viewModel.uiState.value.isSignUpMode)
    }

    @Test
    fun submitRegister_validationErrorsForEmptyFields() {
        viewModel.setSignUpMode(true)
        viewModel.onStoreNameChanged("A")
        viewModel.onOwnerNameChanged("B")
        viewModel.onRegisterEmailChanged("invalid-email")
        viewModel.onRegisterPasswordChanged("short")
        viewModel.onRegisterConfirmPasswordChanged("different")

        viewModel.submitRegister()

        val state = viewModel.uiState.value
        assertEquals("দোকান বা ব্যবসার নাম কমপক্ষে ২ অক্ষরের হতে হবে", state.storeNameError)
        assertEquals("আপনার নাম কমপক্ষে ২ অক্ষরের হতে হবে", state.ownerNameError)
        assertEquals("সঠিক ইমেইল অ্যাড্রেস প্রদান করুন", state.registerEmailError)
        assertEquals("পাসওয়ার্ড কমপক্ষে ৮ অক্ষরের হতে হবে", state.registerPasswordError)
        assertEquals("পাসওয়ার্ড দুটি মিলছে না", state.registerConfirmPasswordError)
    }

    @Test
    fun submitRegister_successful_transitionsToOtpStep() = runTest {
        coEvery {
            authRepository.register("নাজমুল খান", "owner@example.com", "Password123!")
        } returns Result.success(RegisterResponseDto("Success", "user_123"))

        viewModel.setSignUpMode(true)
        viewModel.onStoreNameChanged("খান ব্রাদার্স")
        viewModel.onOwnerNameChanged("নাজমুল খান")
        viewModel.onRegisterEmailChanged("owner@example.com")
        viewModel.onRegisterPasswordChanged("Password123!")
        viewModel.onRegisterConfirmPasswordChanged("Password123!")

        viewModel.submitRegister()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertTrue(state.isOtpStep)
        assertEquals("user_123", state.registeredUserId)
        assertNotNull(state.successNotice)
    }

    @Test
    fun submitRegister_failure_setsErrorMessage() = runTest {
        coEvery {
            authRepository.register(any(), any(), any())
        } returns Result.failure(Exception("An account with this email already exists."))

        viewModel.setSignUpMode(true)
        viewModel.onStoreNameChanged("খান ব্রাদার্স")
        viewModel.onOwnerNameChanged("নাজমুল খান")
        viewModel.onRegisterEmailChanged("owner@example.com")
        viewModel.onRegisterPasswordChanged("Password123!")
        viewModel.onRegisterConfirmPasswordChanged("Password123!")

        viewModel.submitRegister()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.isOtpStep)
        assertEquals("An account with this email already exists.", state.errorMessage)
    }

    @Test
    fun submitOtp_successful_triggersVerifyLoginAndOrgCreation() = runTest {
        val testSession = AuthSession(accessToken = "tok", refreshToken = "ref", sessionId = "s1")
        val testOrg = Organization(id = "org_1", name = "খান ব্রাদার্স", slug = "khan-store", status = "ACTIVE")

        coEvery { authRepository.register(any(), any(), any()) } returns Result.success(RegisterResponseDto("Success", "u1"))
        coEvery { authRepository.verifyEmailOtp("u1", "123456") } returns Result.success(Unit)
        coEvery { authRepository.login("owner@example.com", "Password123!") } returns Result.success(testSession)
        coEvery { authRepository.createOrganization("খান ব্রাদার্স") } returns Result.success(testOrg)

        viewModel.setSignUpMode(true)
        viewModel.onStoreNameChanged("খান ব্রাদার্স")
        viewModel.onOwnerNameChanged("নাজমুল খান")
        viewModel.onRegisterEmailChanged("owner@example.com")
        viewModel.onRegisterPasswordChanged("Password123!")
        viewModel.onRegisterConfirmPasswordChanged("Password123!")

        viewModel.submitRegister()
        advanceUntilIdle()

        viewModel.onOtpCodeChanged("123456")
        viewModel.submitOtp()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertTrue(state.isSuccess)
        assertNull(state.errorMessage)

        coVerify(exactly = 1) { authRepository.verifyEmailOtp("u1", "123456") }
        coVerify(exactly = 1) { authRepository.login("owner@example.com", "Password123!") }
        coVerify(exactly = 1) { authRepository.createOrganization("খান ব্রাদার্স") }
    }

    @Test
    fun resendOtp_successful_setsSuccessNotice() = runTest {
        coEvery { authRepository.register(any(), any(), any()) } returns Result.success(RegisterResponseDto("Success", "u1"))
        coEvery { authRepository.resendEmailOtp("u1") } returns Result.success(Unit)

        viewModel.setSignUpMode(true)
        viewModel.onStoreNameChanged("খান ব্রাদার্স")
        viewModel.onOwnerNameChanged("নাজমুল খান")
        viewModel.onRegisterEmailChanged("owner@example.com")
        viewModel.onRegisterPasswordChanged("Password123!")
        viewModel.onRegisterConfirmPasswordChanged("Password123!")
        viewModel.submitRegister()
        advanceUntilIdle()

        viewModel.resendOtp()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isResendingOtp)
        assertEquals("নতুন ওটিপি কোড পুনরায় পাঠানো হয়েছে।", state.successNotice)
    }

    @Test
    fun openForgotPassword_initializesState() {
        viewModel.onEmailChanged("test@example.com")
        viewModel.openForgotPassword()

        val state = viewModel.uiState.value
        assertTrue(state.isForgotPasswordMode)
        assertEquals(ForgotPasswordStep.REQUEST_OTP, state.forgotPasswordStep)
        assertEquals("test@example.com", state.forgotEmail)
    }

    @Test
    fun submitForgotRequestOtp_successful_transitionsToVerifyOtp() = runTest {
        coEvery { authRepository.requestPasswordReset("test@example.com") } returns Result.success("OTP sent")

        viewModel.openForgotPassword()
        viewModel.onForgotEmailChanged("test@example.com")
        viewModel.submitForgotRequestOtp()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(ForgotPasswordStep.VERIFY_OTP, state.forgotPasswordStep)
        assertNotNull(state.successNotice)
        coVerify(exactly = 1) { authRepository.requestPasswordReset("test@example.com") }
    }

    @Test
    fun submitForgotVerifyOtp_successful_transitionsToNewPassword() = runTest {
        coEvery { authRepository.verifyPasswordResetOtp("test@example.com", "123456") } returns Result.success("sample-reset-token")

        viewModel.openForgotPassword()
        viewModel.onForgotEmailChanged("test@example.com")
        viewModel.setForgotStep(ForgotPasswordStep.VERIFY_OTP)
        viewModel.onForgotOtpChanged("123456")
        viewModel.submitForgotVerifyOtp()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(ForgotPasswordStep.NEW_PASSWORD, state.forgotPasswordStep)
        assertEquals("sample-reset-token", state.resetToken)
        coVerify(exactly = 1) { authRepository.verifyPasswordResetOtp("test@example.com", "123456") }
    }

    @Test
    fun submitResetPassword_successful_transitionsToSuccess() = runTest {
        coEvery { authRepository.confirmPasswordReset("token-123", "NewPassword123!") } returns Result.success("Success")

        viewModel.openForgotPassword()
        viewModel.onForgotEmailChanged("test@example.com")
        viewModel.setForgotStep(ForgotPasswordStep.NEW_PASSWORD)
        // Set resetToken by calling verify OTP
        coEvery { authRepository.verifyPasswordResetOtp(any(), any()) } returns Result.success("token-123")
        viewModel.onForgotOtpChanged("123456")
        viewModel.submitForgotVerifyOtp()
        advanceUntilIdle()

        viewModel.onNewPasswordChanged("NewPassword123!")
        viewModel.onConfirmNewPasswordChanged("NewPassword123!")
        viewModel.submitResetPassword()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(ForgotPasswordStep.SUCCESS, state.forgotPasswordStep)
        assertEquals("test@example.com", state.email)
        assertEquals("", state.password)
        coVerify(exactly = 1) { authRepository.confirmPasswordReset("token-123", "NewPassword123!") }
    }
}

