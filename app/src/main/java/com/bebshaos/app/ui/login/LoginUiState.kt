package com.bebshaos.app.ui.login

enum class ForgotPasswordStep {
    REQUEST_OTP,
    VERIFY_OTP,
    NEW_PASSWORD,
    SUCCESS
}

data class LoginUiState(
    // Common / Auth Mode
    val isSignUpMode: Boolean = false,
    val isForgotPasswordMode: Boolean = false,
    val forgotPasswordStep: ForgotPasswordStep = ForgotPasswordStep.REQUEST_OTP,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successNotice: String? = null,
    val isSuccess: Boolean = false,

    // Login Form
    val email: String = "",
    val emailError: String? = null,
    val password: String = "",
    val passwordError: String? = null,
    val isPasswordVisible: Boolean = false,

    // Register Form
    val storeName: String = "",
    val storeNameError: String? = null,
    val businessType: String = com.bebshaos.app.domain.model.BusinessTypes.RETAIL,
    val ownerName: String = "",
    val ownerNameError: String? = null,
    val registerEmail: String = "",
    val registerEmailError: String? = null,
    val registerPassword: String = "",
    val registerPasswordError: String? = null,
    val registerConfirmPassword: String = "",
    val registerConfirmPasswordError: String? = null,
    val isRegisterPasswordVisible: Boolean = false,
    val isRegisterConfirmPasswordVisible: Boolean = false,

    // Register OTP Verification Step
    val isOtpStep: Boolean = false,
    val registeredUserId: String? = null,
    val otpCode: String = "",
    val otpError: String? = null,
    val isResendingOtp: Boolean = false,

    // Forgot Password Flow
    val forgotEmail: String = "",
    val forgotEmailError: String? = null,
    val forgotOtp: String = "",
    val forgotOtpError: String? = null,
    val resetToken: String? = null,
    val newPassword: String = "",
    val newPasswordError: String? = null,
    val confirmNewPassword: String = "",
    val confirmNewPasswordError: String? = null,
    val isNewPasswordVisible: Boolean = false,
    val isConfirmNewPasswordVisible: Boolean = false,
    val forgotCooldownSeconds: Int = 0,
    val isResendingForgotOtp: Boolean = false
) {
    val isSubmitEnabled: Boolean
        get() = when {
            isForgotPasswordMode -> !isLoading
            isOtpStep -> otpCode.isNotBlank() && !isLoading
            isSignUpMode -> storeName.isNotBlank() &&
                ownerName.isNotBlank() &&
                registerEmail.isNotBlank() &&
                registerPassword.isNotBlank() &&
                registerConfirmPassword.isNotBlank() &&
                !isLoading
            else -> email.isNotBlank() && password.isNotBlank() && !isLoading
        }
}
