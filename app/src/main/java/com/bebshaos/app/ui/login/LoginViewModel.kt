package com.bebshaos.app.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.domain.repository.AuthRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LoginViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private val emailRegex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun setSignUpMode(isSignUp: Boolean) {
        _uiState.update {
            it.copy(
                isSignUpMode = isSignUp,
                isOtpStep = false,
                errorMessage = null,
                successNotice = null,
                emailError = null,
                passwordError = null,
                storeNameError = null,
                ownerNameError = null,
                registerEmailError = null,
                registerPasswordError = null,
                registerConfirmPasswordError = null,
                otpError = null
            )
        }
    }

    // --- Login Handlers ---

    fun onEmailChanged(newEmail: String) {
        _uiState.update {
            it.copy(
                email = newEmail,
                emailError = null,
                errorMessage = null
            )
        }
    }

    fun onPasswordChanged(newPassword: String) {
        _uiState.update {
            it.copy(
                password = newPassword,
                passwordError = null,
                errorMessage = null
            )
        }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun submitLogin() {
        val currentState = _uiState.value
        if (currentState.isLoading) return

        var hasError = false
        var emailError: String? = null
        var passwordError: String? = null

        val emailTrimmed = currentState.email.trim()
        if (emailTrimmed.isEmpty()) {
            emailError = "ইমেইল অ্যাড্রেস লিখুন"
            hasError = true
        } else if (!emailRegex.matches(emailTrimmed)) {
            emailError = "সঠিক ইমেইল অ্যাড্রেস প্রদান করুন"
            hasError = true
        }

        if (currentState.password.isEmpty()) {
            passwordError = "পাসওয়ার্ড লিখুন"
            hasError = true
        }

        if (hasError) {
            _uiState.update {
                it.copy(
                    emailError = emailError,
                    passwordError = passwordError
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successNotice = null) }

            val result = authRepository.login(
                email = emailTrimmed,
                password = currentState.password
            )

            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(isLoading = false, isSuccess = true) }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.localizedMessage ?: "ইমেইল অথবা পাসওয়ার্ড সঠিক নয়"
                        )
                    }
                }
            )
        }
    }

    fun submitGoogleIdToken(idToken: String) {
        if (_uiState.value.isLoading) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successNotice = null) }

            val result = authRepository.loginWithGoogle(idToken)

            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(isLoading = false, isSuccess = true) }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.localizedMessage ?: "Google লগইন ব্যর্থ হয়েছে"
                        )
                    }
                }
            )
        }
    }

    fun onGoogleSignInError(message: String) {
        _uiState.update {
            it.copy(
                isLoading = false,
                errorMessage = message
            )
        }
    }

    // --- Registration Handlers ---

    fun onStoreNameChanged(newName: String) {
        _uiState.update {
            it.copy(
                storeName = newName,
                storeNameError = null,
                errorMessage = null
            )
        }
    }

    fun onBusinessTypeChanged(value: String) {
        _uiState.update { it.copy(businessType = value) }
    }

    fun onOwnerNameChanged(newName: String) {
        _uiState.update {
            it.copy(
                ownerName = newName,
                ownerNameError = null,
                errorMessage = null
            )
        }
    }

    fun onRegisterEmailChanged(newEmail: String) {
        _uiState.update {
            it.copy(
                registerEmail = newEmail,
                registerEmailError = null,
                errorMessage = null
            )
        }
    }

    fun onRegisterPasswordChanged(newPassword: String) {
        _uiState.update {
            it.copy(
                registerPassword = newPassword,
                registerPasswordError = null,
                errorMessage = null
            )
        }
    }

    fun onRegisterConfirmPasswordChanged(newPassword: String) {
        _uiState.update {
            it.copy(
                registerConfirmPassword = newPassword,
                registerConfirmPasswordError = null,
                errorMessage = null
            )
        }
    }

    fun toggleRegisterPasswordVisibility() {
        _uiState.update { it.copy(isRegisterPasswordVisible = !it.isRegisterPasswordVisible) }
    }

    fun toggleRegisterConfirmPasswordVisibility() {
        _uiState.update { it.copy(isRegisterConfirmPasswordVisible = !it.isRegisterConfirmPasswordVisible) }
    }

    fun submitRegister() {
        val currentState = _uiState.value
        if (currentState.isLoading) return

        var hasError = false
        var storeNameError: String? = null
        var ownerNameError: String? = null
        var emailError: String? = null
        var passwordError: String? = null
        var confirmPasswordError: String? = null

        val storeNameTrimmed = currentState.storeName.trim()
        val ownerNameTrimmed = currentState.ownerName.trim()
        val emailTrimmed = currentState.registerEmail.trim()
        val password = currentState.registerPassword
        val confirmPassword = currentState.registerConfirmPassword

        if (storeNameTrimmed.length < 2) {
            storeNameError = "দোকান বা ব্যবসার নাম কমপক্ষে ২ অক্ষরের হতে হবে"
            hasError = true
        }

        if (ownerNameTrimmed.length < 2) {
            ownerNameError = "আপনার নাম কমপক্ষে ২ অক্ষরের হতে হবে"
            hasError = true
        }

        if (emailTrimmed.isEmpty() || !emailRegex.matches(emailTrimmed)) {
            emailError = "সঠিক ইমেইল অ্যাড্রেস প্রদান করুন"
            hasError = true
        }

        if (password.length < 8) {
            passwordError = "পাসওয়ার্ড কমপক্ষে ৮ অক্ষরের হতে হবে"
            hasError = true
        }

        if (password != confirmPassword) {
            confirmPasswordError = "পাসওয়ার্ড দুটি মিলছে না"
            hasError = true
        }

        if (hasError) {
            _uiState.update {
                it.copy(
                    storeNameError = storeNameError,
                    ownerNameError = ownerNameError,
                    registerEmailError = emailError,
                    registerPasswordError = passwordError,
                    registerConfirmPasswordError = confirmPasswordError
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successNotice = null) }

            val result = authRepository.register(
                name = ownerNameTrimmed,
                email = emailTrimmed,
                password = password
            )

            result.fold(
                onSuccess = { res ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isOtpStep = true,
                            registeredUserId = res.userId,
                            otpCode = "",
                            otpError = null,
                            successNotice = "যাচাইকরণ ওটিপি কোডটি $emailTrimmed এ পাঠানো হয়েছে।"
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.localizedMessage ?: "Registration failed"
                        )
                    }
                }
            )
        }
    }

    // --- OTP Verification Handlers ---

    fun onOtpCodeChanged(newOtp: String) {
        if (newOtp.length <= 6) {
            _uiState.update {
                it.copy(
                    otpCode = newOtp,
                    otpError = null,
                    errorMessage = null
                )
            }
        }
    }

    fun submitOtp() {
        val currentState = _uiState.value
        if (currentState.isLoading) return

        val userId = currentState.registeredUserId
        val otp = currentState.otpCode.trim()

        if (otp.isEmpty()) {
            _uiState.update { it.copy(otpError = "দয়া করে ওটিপি কোডটি লিখুন") }
            return
        }

        if (userId.isNullOrBlank()) {
            _uiState.update { it.copy(errorMessage = "ইউজার আইডি পাওয়া যায়নি, পুনরায় রেজিস্ট্রেশন করুন") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successNotice = null, otpError = null) }

            // 1. Verify OTP
            val verifyRes = authRepository.verifyEmailOtp(userId, otp)
            if (verifyRes.isFailure) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = verifyRes.exceptionOrNull()?.localizedMessage ?: "ওটিপি যাচাইকরণ ব্যর্থ হয়েছে"
                    )
                }
                return@launch
            }

            // 2. Automatically Log In
            val loginRes = authRepository.login(
                email = currentState.registerEmail.trim(),
                password = currentState.registerPassword
            )
            if (loginRes.isFailure) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = loginRes.exceptionOrNull()?.localizedMessage ?: "লগইন ব্যর্থ হয়েছে"
                    )
                }
                return@launch
            }

            // 3. Create Store (Organization)
            val orgRes = authRepository.createOrganization(
                name = currentState.storeName.trim(),
                businessType = currentState.businessType
            )

            // Even if org creation was already completed or returned an org, we are logged in with active org
            if (orgRes.isFailure) {
                // If org creation fails, try fetching organizations or proceed if session active
                authRepository.fetchOrganizations()
            }

            _uiState.update {
                it.copy(
                    isLoading = false,
                    isSuccess = true
                )
            }
        }
    }

    fun resendOtp() {
        val userId = _uiState.value.registeredUserId ?: return
        if (_uiState.value.isResendingOtp) return

        viewModelScope.launch {
            _uiState.update { it.copy(isResendingOtp = true, errorMessage = null, successNotice = null) }

            val result = authRepository.resendEmailOtp(userId)
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isResendingOtp = false,
                            successNotice = "নতুন ওটিপি কোড পুনরায় পাঠানো হয়েছে।"
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isResendingOtp = false,
                            errorMessage = error.localizedMessage ?: "Failed to resend OTP"
                        )
                    }
                }
            )
        }
    }

    fun cancelOtpStep() {
        _uiState.update {
            it.copy(
                isOtpStep = false,
                errorMessage = null,
                successNotice = null,
                otpError = null
            )
        }
    }

    private var cooldownJob: Job? = null

    // --- Forgot Password Handlers ---

    fun openForgotPassword() {
        cooldownJob?.cancel()
        _uiState.update {
            it.copy(
                isForgotPasswordMode = true,
                forgotPasswordStep = ForgotPasswordStep.REQUEST_OTP,
                forgotEmail = if (it.email.isNotBlank()) it.email else it.forgotEmail,
                forgotEmailError = null,
                forgotOtp = "",
                forgotOtpError = null,
                resetToken = null,
                newPassword = "",
                newPasswordError = null,
                confirmNewPassword = "",
                confirmNewPasswordError = null,
                errorMessage = null,
                successNotice = null,
                forgotCooldownSeconds = 0,
                isResendingForgotOtp = false
            )
        }
    }

    fun closeForgotPassword() {
        cooldownJob?.cancel()
        _uiState.update {
            it.copy(
                isForgotPasswordMode = false,
                forgotPasswordStep = ForgotPasswordStep.REQUEST_OTP,
                errorMessage = null,
                successNotice = null,
                forgotEmailError = null,
                forgotOtpError = null,
                newPasswordError = null,
                confirmNewPasswordError = null
            )
        }
    }

    fun setForgotStep(step: ForgotPasswordStep) {
        _uiState.update {
            it.copy(
                forgotPasswordStep = step,
                errorMessage = null,
                successNotice = null
            )
        }
    }

    fun onForgotEmailChanged(newEmail: String) {
        _uiState.update {
            it.copy(
                forgotEmail = newEmail,
                forgotEmailError = null,
                errorMessage = null
            )
        }
    }

    fun onForgotOtpChanged(newOtp: String) {
        val cleanOtp = newOtp.filter { it.isDigit() }.take(6)
        _uiState.update {
            it.copy(
                forgotOtp = cleanOtp,
                forgotOtpError = null,
                errorMessage = null
            )
        }
    }

    fun onNewPasswordChanged(newPassword: String) {
        _uiState.update {
            it.copy(
                newPassword = newPassword,
                newPasswordError = null,
                errorMessage = null
            )
        }
    }

    fun onConfirmNewPasswordChanged(confirmPassword: String) {
        _uiState.update {
            it.copy(
                confirmNewPassword = confirmPassword,
                confirmNewPasswordError = null,
                errorMessage = null
            )
        }
    }

    fun toggleNewPasswordVisibility() {
        _uiState.update { it.copy(isNewPasswordVisible = !it.isNewPasswordVisible) }
    }

    fun toggleConfirmNewPasswordVisibility() {
        _uiState.update { it.copy(isConfirmNewPasswordVisible = !it.isConfirmNewPasswordVisible) }
    }

    fun submitForgotRequestOtp() {
        val currentState = _uiState.value
        if (currentState.isLoading) return

        val emailTrimmed = currentState.forgotEmail.trim()
        if (emailTrimmed.isEmpty()) {
            _uiState.update { it.copy(forgotEmailError = "দয়া করে সঠিক ইমেইল অ্যাড্রেস লিখুন।") }
            return
        }
        if (!emailRegex.matches(emailTrimmed)) {
            _uiState.update { it.copy(forgotEmailError = "সঠিক ইমেইল অ্যাড্রেস প্রদান করুন") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successNotice = null) }

            val result = authRepository.requestPasswordReset(emailTrimmed)
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            forgotPasswordStep = ForgotPasswordStep.VERIFY_OTP,
                            successNotice = "আপনার ইমেইলে ৬-সংখ্যার ওটিপি কোড পাঠানো হয়েছে।"
                        )
                    }
                    startCooldownTimer(60)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.localizedMessage ?: "Failed to request password reset"
                        )
                    }
                }
            )
        }
    }

    fun submitForgotVerifyOtp() {
        val currentState = _uiState.value
        if (currentState.isLoading) return

        val otp = currentState.forgotOtp.trim()
        if (otp.length < 6) {
            _uiState.update { it.copy(forgotOtpError = "দয়া করে ৬-সংখ্যার সঠিক ওটিপি কোড লিখুন।") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successNotice = null) }

            val result = authRepository.verifyPasswordResetOtp(currentState.forgotEmail.trim(), otp)
            result.fold(
                onSuccess = { token ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            resetToken = token,
                            forgotPasswordStep = ForgotPasswordStep.NEW_PASSWORD,
                            errorMessage = null,
                            successNotice = null
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.localizedMessage ?: "Invalid or expired OTP"
                        )
                    }
                }
            )
        }
    }

    fun resendForgotOtp() {
        val currentState = _uiState.value
        if (currentState.forgotCooldownSeconds > 0 || currentState.isResendingForgotOtp) return

        viewModelScope.launch {
            _uiState.update { it.copy(isResendingForgotOtp = true, errorMessage = null, successNotice = null) }

            val result = authRepository.requestPasswordReset(currentState.forgotEmail.trim())
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isResendingForgotOtp = false,
                            successNotice = "নতুন ওটিপি কোড পুনরায় পাঠানো হয়েছে।"
                        )
                    }
                    startCooldownTimer(60)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isResendingForgotOtp = false,
                            errorMessage = error.localizedMessage ?: "Failed to resend OTP"
                        )
                    }
                }
            )
        }
    }

    fun submitResetPassword() {
        val currentState = _uiState.value
        if (currentState.isLoading) return

        val token = currentState.resetToken
        if (token.isNullOrBlank()) {
            _uiState.update { it.copy(errorMessage = "রিসেট টোকেন পাওয়া যায়নি, অনুগ্রহ করে পুনরায় চেষ্টা করুন") }
            return
        }

        if (currentState.newPassword.length < 8) {
            _uiState.update { it.copy(newPasswordError = "পাসওয়ার্ড অন্তত ৮ অক্ষরের হতে হবে।") }
            return
        }

        if (currentState.newPassword != currentState.confirmNewPassword) {
            _uiState.update { it.copy(confirmNewPasswordError = "পাসওয়ার্ড দুটি মিলছে না।") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successNotice = null) }

            val result = authRepository.confirmPasswordReset(token, currentState.newPassword)
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            forgotPasswordStep = ForgotPasswordStep.SUCCESS,
                            email = it.forgotEmail,
                            password = "",
                            errorMessage = null,
                            successNotice = null
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.localizedMessage ?: "Failed to reset password"
                        )
                    }
                }
            )
        }
    }

    private fun startCooldownTimer(seconds: Int = 60) {
        cooldownJob?.cancel()
        cooldownJob = viewModelScope.launch {
            for (i in seconds downTo 1) {
                _uiState.update { it.copy(forgotCooldownSeconds = i) }
                delay(1000)
            }
            _uiState.update { it.copy(forgotCooldownSeconds = 0) }
        }
    }

    class Factory(private val authRepository: AuthRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LoginViewModel(authRepository) as T
        }
    }
}
