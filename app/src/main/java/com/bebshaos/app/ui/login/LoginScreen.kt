package com.bebshaos.app.ui.login

import com.bebshaos.app.ui.theme.BsColors
import com.bebshaos.app.ui.theme.BsRadius
import com.bebshaos.app.ui.theme.BsSize
import com.bebshaos.app.ui.theme.BsSegmented
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.bebshaos.app.BuildConfig
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.R

// Precise BebshaOS Theme Colors matching the web reference
// Design-system aliases (see ui/theme/Color.kt)
private val PageBg = BsColors.Canvas
private val BrandAmber = BsColors.Brand
private val CardBg = BsColors.Surface
private val CardBorder = BsColors.Border
private val InputBg = BsColors.Surface
private val InputBorder = BsColors.BorderStrong
private val TextMain = BsColors.Ink
private val TextMuted = BsColors.InkMuted
private val TextPlaceholder = BsColors.InkDisabled
private val SegmentBg = BsColors.SurfaceSunken
private val BadgeBg = BsColors.SurfaceSunken
private val AlertErrorBg = BsColors.DangerSubtle
private val AlertErrorBorder = BsColors.DangerSubtle
private val AlertErrorText = BsColors.Danger
private val AlertSuccessBg = BsColors.SuccessSubtle
private val AlertSuccessBorder = BsColors.SuccessSubtle
private val AlertSuccessText = BsColors.Success

@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    onLoginSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current

    LaunchedEffect(uiState.isSuccess) {
        if (uiState.isSuccess) {
            onLoginSuccess()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PageBg)
    ) {

        val scrollState = rememberScrollState()

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            val minScreenHeight = maxHeight

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = minScreenHeight)
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 430.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Main Centered Card
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(BsRadius.sheet))
                                .background(CardBg)
                                .border(BorderStroke(1.dp, CardBorder), RoundedCornerShape(BsRadius.sheet))
                                .padding(horizontal = 20.dp, vertical = 24.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                    // 1. Logo
                    Image(
                        painter = painterResource(id = R.drawable.bebshaos_logo),
                        contentDescription = "BebshaOS",
                        modifier = Modifier
                            .height(44.dp)
                            .fillMaxWidth(0.55f),
                        contentScale = ContentScale.Fit
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // 2. Title & Subtitle Header
                    val headerTitle = when {
                        uiState.isForgotPasswordMode -> when (uiState.forgotPasswordStep) {
                            ForgotPasswordStep.REQUEST_OTP -> "পাসওয়ার্ড ভুলে গেছেন?"
                            ForgotPasswordStep.VERIFY_OTP -> "ইমেইল ওটিপি যাচাই"
                            ForgotPasswordStep.NEW_PASSWORD -> "নতুন পাসওয়ার্ড সেট করুন"
                            ForgotPasswordStep.SUCCESS -> "পাসওয়ার্ড সফলভাবে পরিবর্তন হয়েছে!"
                        }
                        uiState.isOtpStep -> "ইমেইল ওটিপি যাচাই করুন"
                        uiState.isSignUpMode -> "নতুন দোকান তৈরি করুন"
                        else -> "অ্যাকাউন্টে লগইন করুন"
                    }
                    val headerSubtitle = when {
                        uiState.isForgotPasswordMode -> when (uiState.forgotPasswordStep) {
                            ForgotPasswordStep.REQUEST_OTP -> "আপনার অ্যাকাউন্টের রেজিস্টার্ড ইমেইল অ্যাড্রেসটি লিখুন। আমরা আপনাকে একটি ওটিপি পাঠাব।"
                            ForgotPasswordStep.VERIFY_OTP -> "${uiState.forgotEmail} ঠিকানায় পাঠানো ৬-সংখ্যার ওটিপি কোডটি লিখুন।"
                            ForgotPasswordStep.NEW_PASSWORD -> "আপনার অ্যাকাউন্টের জন্য একটি শক্তিশালী নতুন পাসওয়ার্ড তৈরি করুন।"
                            ForgotPasswordStep.SUCCESS -> "আপনার পাসওয়ার্ড আপডেট সম্পন্ন হয়েছে। এখন আপনি নতুন পাসওয়ার্ড দিয়ে লগইন করতে পারবেন।"
                        }
                        uiState.isOtpStep -> "${uiState.registerEmail} ঠিকানায় প্রেরিত ৬-সংখ্যার ওটিপি কোডটি লিখুন"
                        uiState.isSignUpMode -> "আপনার ব্যবসার হিসাব ও পিওএস পরিচালনার জন্য অ্যাকাউন্ট তৈরি করুন"
                        else -> "আপনার প্রতিষ্ঠানের ড্যাশবোর্ডে প্রবেশ করতে লগইন করুন"
                    }

                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextMain,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(3.dp))

                    Text(
                        text = headerSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // 3. Segmented Pill Switcher (Tab) - hidden on OTP step or Forgot Password mode
                    if (!uiState.isOtpStep && !uiState.isForgotPasswordMode) {
                        SegmentTabSwitcher(
                            isSignUp = uiState.isSignUpMode,
                            onTabSelected = { isSignUp ->
                                focusManager.clearFocus()
                                viewModel.setSignUpMode(isSignUp)
                            }
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                    }

                    // 4. Server Alerts (Error & Success Notice)
                    if (!uiState.errorMessage.isNullOrBlank()) {
                        AlertBanner(
                            message = uiState.errorMessage!!,
                            isError = true
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    if (!uiState.successNotice.isNullOrBlank()) {
                        AlertBanner(
                            message = uiState.successNotice!!,
                            isError = false
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    // 5. Active Form (Login / Register / OTP / Forgot Password)
                    when {
                        uiState.isForgotPasswordMode -> {
                            ForgotPasswordForm(
                                uiState = uiState,
                                viewModel = viewModel,
                                focusManager = focusManager
                            )
                        }
                        uiState.isOtpStep -> {
                            OtpVerifyForm(
                                uiState = uiState,
                                viewModel = viewModel,
                                focusManager = focusManager
                            )
                        }
                        uiState.isSignUpMode -> {
                            RegisterForm(
                                uiState = uiState,
                                viewModel = viewModel,
                                focusManager = focusManager
                            )
                        }
                        else -> {
                            LoginForm(
                                uiState = uiState,
                                viewModel = viewModel,
                                focusManager = focusManager
                            )
                        }
                    }
                }
            }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Footer
                        Text(
                            text = "© 2026 BebshaOS. সর্বস্বত্ব সংরক্ষিত।",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            fontSize = 11.5.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Segment Switcher (Pill tab matching web reference)
// ---------------------------------------------------------------------------
@Composable
private fun SegmentTabSwitcher(
    isSignUp: Boolean,
    onTabSelected: (Boolean) -> Unit
) {
    BsSegmented(
        options = listOf("লগইন", "নতুন দোকান তৈরি"),
        selectedIndex = if (isSignUp) 1 else 0,
        onSelect = { onTabSelected(it == 1) }
    )
}

// ---------------------------------------------------------------------------
// Login Form
// ---------------------------------------------------------------------------
@Composable
private fun LoginForm(
    uiState: LoginUiState,
    viewModel: LoginViewModel,
    focusManager: androidx.compose.ui.focus.FocusManager
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Email Field
        BebshaStyledInput(
            label = "ইমেইল অ্যাড্রেস",
            value = uiState.email,
            onValueChange = { viewModel.onEmailChanged(it) },
            placeholder = "admin@example.com",
            isError = uiState.emailError != null,
            errorText = uiState.emailError,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(
                onNext = { focusManager.moveFocus(FocusDirection.Down) }
            )
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Password Field with "পাসওয়ার্ড ভুলে গেছেন?" in label row
        BebshaStyledInput(
            label = "পাসওয়ার্ড",
            headerAction = {
                Text(
                    text = "পাসওয়ার্ড ভুলে গেছেন?",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrandAmber,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable {
                        focusManager.clearFocus()
                        viewModel.openForgotPassword()
                    }
                )
            },
            value = uiState.password,
            onValueChange = { viewModel.onPasswordChanged(it) },
            placeholder = "••••••••",
            isPassword = true,
            isPasswordVisible = uiState.isPasswordVisible,
            onTogglePasswordVisibility = { viewModel.togglePasswordVisibility() },
            isError = uiState.passwordError != null,
            errorText = uiState.passwordError,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    focusManager.clearFocus()
                    viewModel.submitLogin()
                }
            )
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Submit Button: Always vibrant amber-orange matching web reference
        BebshaPrimaryButton(
            text = "লগইন করুন",
            isLoading = uiState.isLoading,
            onClick = {
                focusManager.clearFocus()
                viewModel.submitLogin()
            }
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                color = CardBorder.copy(alpha = 0.7f)
            )
            Text(
                text = "অথবা",
                color = TextMuted,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 10.dp)
            )
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                color = CardBorder.copy(alpha = 0.7f)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        GoogleSignInButton(
            enabled = !uiState.isLoading,
            onIdToken = { idToken -> viewModel.submitGoogleIdToken(idToken) },
            onError = { msg -> viewModel.onGoogleSignInError(msg) }
        )

        Spacer(modifier = Modifier.height(20.dp))

        TrustNote(text = "আপনার ডেটা ক্লাউডে সুরক্ষিত থাকে")
    }
}

// ---------------------------------------------------------------------------
// Register Form (নতুন দোকান তৈরি করুন)
// ---------------------------------------------------------------------------
@Composable
private fun RegisterForm(
    uiState: LoginUiState,
    viewModel: LoginViewModel,
    focusManager: androidx.compose.ui.focus.FocusManager
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Row 1: Store Name & Owner Name
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            if (maxWidth > 300.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BebshaStyledInput(
                        label = "দোকানের নাম *",
                        leadingIcon = Icons.Default.Storefront,
                        value = uiState.storeName,
                        onValueChange = { viewModel.onStoreNameChanged(it) },
                        placeholder = "যেমন: খান ব্রাদার্স",
                        isError = uiState.storeNameError != null,
                        errorText = uiState.storeNameError,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Right) }),
                        modifier = Modifier.weight(1f)
                    )

                    BebshaStyledInput(
                        label = "আপনার নাম (ওনার) *",
                        value = uiState.ownerName,
                        onValueChange = { viewModel.onOwnerNameChanged(it) },
                        placeholder = "যেমন: নাজমুল খান",
                        isError = uiState.ownerNameError != null,
                        errorText = uiState.ownerNameError,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    BebshaStyledInput(
                        label = "দোকানের নাম *",
                        leadingIcon = Icons.Default.Storefront,
                        value = uiState.storeName,
                        onValueChange = { viewModel.onStoreNameChanged(it) },
                        placeholder = "যেমন: খান ব্রাদার্স",
                        isError = uiState.storeNameError != null,
                        errorText = uiState.storeNameError,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    BebshaStyledInput(
                        label = "আপনার নাম (ওনার) *",
                        value = uiState.ownerName,
                        onValueChange = { viewModel.onOwnerNameChanged(it) },
                        placeholder = "যেমন: নাজমুল খান",
                        isError = uiState.ownerNameError != null,
                        errorText = uiState.ownerNameError,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        com.bebshaos.app.ui.components.BusinessTypePicker(
            value = uiState.businessType,
            onValueChange = { viewModel.onBusinessTypeChanged(it) }
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Row 2: Email Address
        BebshaStyledInput(
            label = "ইমেইল অ্যাড্রেস *",
            leadingIcon = Icons.Default.Email,
            value = uiState.registerEmail,
            onValueChange = { viewModel.onRegisterEmailChanged(it) },
            placeholder = "owner@example.com",
            isError = uiState.registerEmailError != null,
            errorText = uiState.registerEmailError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Row 3: Password & Confirm Password
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            if (maxWidth > 300.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BebshaStyledInput(
                        label = "পাসওয়ার্ড *",
                        value = uiState.registerPassword,
                        onValueChange = { viewModel.onRegisterPasswordChanged(it) },
                        placeholder = "কমপক্ষে ৮ অক্ষর",
                        isPassword = true,
                        isPasswordVisible = uiState.isRegisterPasswordVisible,
                        onTogglePasswordVisibility = { viewModel.toggleRegisterPasswordVisibility() },
                        isError = uiState.registerPasswordError != null,
                        errorText = uiState.registerPasswordError,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Right) }),
                        modifier = Modifier.weight(1f)
                    )

                    BebshaStyledInput(
                        label = "নিশ্চিত করুন *",
                        value = uiState.registerConfirmPassword,
                        onValueChange = { viewModel.onRegisterConfirmPasswordChanged(it) },
                        placeholder = "পুনরায় লিখুন",
                        isPassword = true,
                        isPasswordVisible = uiState.isRegisterConfirmPasswordVisible,
                        onTogglePasswordVisibility = { viewModel.toggleRegisterConfirmPasswordVisibility() },
                        isError = uiState.registerConfirmPasswordError != null,
                        errorText = uiState.registerConfirmPasswordError,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            focusManager.clearFocus()
                            viewModel.submitRegister()
                        }),
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    BebshaStyledInput(
                        label = "পাসওয়ার্ড *",
                        value = uiState.registerPassword,
                        onValueChange = { viewModel.onRegisterPasswordChanged(it) },
                        placeholder = "কমপক্ষে ৮ অক্ষর",
                        isPassword = true,
                        isPasswordVisible = uiState.isRegisterPasswordVisible,
                        onTogglePasswordVisibility = { viewModel.toggleRegisterPasswordVisibility() },
                        isError = uiState.registerPasswordError != null,
                        errorText = uiState.registerPasswordError,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    BebshaStyledInput(
                        label = "নিশ্চিত করুন *",
                        value = uiState.registerConfirmPassword,
                        onValueChange = { viewModel.onRegisterConfirmPasswordChanged(it) },
                        placeholder = "পুনরায় লিখুন",
                        isPassword = true,
                        isPasswordVisible = uiState.isRegisterConfirmPasswordVisible,
                        onTogglePasswordVisibility = { viewModel.toggleRegisterConfirmPasswordVisibility() },
                        isError = uiState.registerConfirmPasswordError != null,
                        errorText = uiState.registerConfirmPasswordError,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            focusManager.clearFocus()
                            viewModel.submitRegister()
                        })
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Submit Button: Always vibrant amber-orange matching web reference
        BebshaPrimaryButton(
            text = "দোকান তৈরি শুরু করুন",
            isLoading = uiState.isLoading,
            onClick = {
                focusManager.clearFocus()
                viewModel.submitRegister()
            }
        )

        Spacer(modifier = Modifier.height(20.dp))

        TrustNote(text = "প্রথম ১০০টি পণ্য পর্যন্ত ফ্রি · ডেটা ক্লাউডে সুরক্ষিত")
    }
}

// ---------------------------------------------------------------------------
// OTP Verification Form (ইমেইল ওটিপি যাচাই করুন)
// ---------------------------------------------------------------------------
@Composable
private fun OtpVerifyForm(
    uiState: LoginUiState,
    viewModel: LoginViewModel,
    focusManager: androidx.compose.ui.focus.FocusManager
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Summary Details Box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(BsRadius.card))
                .background(BadgeBg)
                .border(BorderStroke(1.dp, CardBorder), RoundedCornerShape(BsRadius.card))
                .padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "দোকানের নাম:",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                    Text(
                        text = uiState.storeName,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = TextMain,
                        fontSize = 12.sp
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "ইমেইল:",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                    Text(
                        text = uiState.registerEmail,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = TextMain,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // OTP Code Label
        Text(
            text = "৬-সংখ্যার ওটিপি কোড",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = TextMain,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        // OTP Input Field
        val interactionSource = remember { MutableInteractionSource() }
        val isFocused by interactionSource.collectIsFocusedAsState()

        BasicTextField(
            value = uiState.otpCode,
            onValueChange = { viewModel.onOtpCodeChanged(it) },
            interactionSource = interactionSource,
            textStyle = TextStyle(
                textAlign = TextAlign.Center,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 6.sp,
                color = TextMain
            ),
            singleLine = true,
            cursorBrush = SolidColor(BrandAmber),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    focusManager.clearFocus()
                    viewModel.submitOtp()
                }
            ),
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(BsRadius.control))
                        .background(InputBg)
                        .border(
                            BorderStroke(
                                if (isFocused) 1.5.dp else 1.dp,
                                if (uiState.otpError != null) AlertErrorText else if (isFocused) BrandAmber else InputBorder
                            ),
                            RoundedCornerShape(BsRadius.control)
                        )
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (uiState.otpCode.isEmpty()) {
                        Text(
                            text = "123456",
                            color = TextPlaceholder,
                            textAlign = TextAlign.Center,
                            fontSize = 20.sp,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 6.sp
                        )
                    }
                    innerTextField()
                }
            }
        )

        if (uiState.otpError != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = uiState.otpError!!,
                color = AlertErrorText,
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Submit Button
        BebshaPrimaryButton(
            text = "যাচাই করুন ও ড্যাশবোর্ডে যান",
            isLoading = uiState.isLoading,
            onClick = {
                focusManager.clearFocus()
                viewModel.submitOtp()
            }
        )

        Spacer(modifier = Modifier.height(14.dp))

        // OTP Helper Links
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "তথ্যাদি পরিবর্তন করুন",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                fontSize = 12.sp,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.clickable { viewModel.cancelOtpStep() }
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable(enabled = !uiState.isResendingOtp && !uiState.isLoading) {
                    viewModel.resendOtp()
                }
            ) {
                if (uiState.isResendingOtp) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(12.dp),
                        color = BrandAmber,
                        strokeWidth = 1.5.dp
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = "ওটিপি পুনরায় পাঠান",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrandAmber,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    textDecoration = TextDecoration.Underline
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        TrustNote(text = "প্রথম ১০০টি পণ্য পর্যন্ত ফ্রি · ডেটা ক্লাউডে সুরক্ষিত")
    }
}

// ---------------------------------------------------------------------------
// Forgot Password Form (পাসওয়ার্ড ভুলে গেছেন? ফ্লো)
// ---------------------------------------------------------------------------
@Composable
private fun ForgotPasswordForm(
    uiState: LoginUiState,
    viewModel: LoginViewModel,
    focusManager: androidx.compose.ui.focus.FocusManager
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when (uiState.forgotPasswordStep) {
            ForgotPasswordStep.REQUEST_OTP -> {
                BebshaStyledInput(
                    label = "ইমেইল অ্যাড্রেস *",
                    value = uiState.forgotEmail,
                    onValueChange = { viewModel.onForgotEmailChanged(it) },
                    placeholder = "owner@example.com",
                    isError = uiState.forgotEmailError != null,
                    errorText = uiState.forgotEmailError,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            focusManager.clearFocus()
                            viewModel.submitForgotRequestOtp()
                        }
                    )
                )

                Spacer(modifier = Modifier.height(18.dp))

                BebshaPrimaryButton(
                    text = "ওটিপি কোড পাঠান",
                    isLoading = uiState.isLoading,
                    onClick = {
                        focusManager.clearFocus()
                        viewModel.submitForgotRequestOtp()
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            focusManager.clearFocus()
                            viewModel.closeForgotPassword()
                        }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "← লগইনে ফিরে যান",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            ForgotPasswordStep.VERIFY_OTP -> {
                // OTP Code Label
                Text(
                    text = "৬-সংখ্যার ওটিপি কোড *",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextMain,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                val interactionSource = remember { MutableInteractionSource() }
                val isFocused by interactionSource.collectIsFocusedAsState()

                BasicTextField(
                    value = uiState.forgotOtp,
                    onValueChange = { viewModel.onForgotOtpChanged(it) },
                    interactionSource = interactionSource,
                    textStyle = TextStyle(
                        textAlign = TextAlign.Center,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 6.sp,
                        color = TextMain
                    ),
                    singleLine = true,
                    cursorBrush = SolidColor(BrandAmber),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            focusManager.clearFocus()
                            viewModel.submitForgotVerifyOtp()
                        }
                    ),
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(BsRadius.control))
                                .background(InputBg)
                                .border(
                                    BorderStroke(
                                        if (isFocused) 1.5.dp else 1.dp,
                                        if (uiState.forgotOtpError != null) AlertErrorText else if (isFocused) BrandAmber else InputBorder
                                    ),
                                    RoundedCornerShape(BsRadius.control)
                                )
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (uiState.forgotOtp.isEmpty()) {
                                Text(
                                    text = "123456",
                                    color = TextPlaceholder,
                                    textAlign = TextAlign.Center,
                                    fontSize = 20.sp,
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 6.sp
                                )
                            }
                            innerTextField()
                        }
                    }
                )

                if (uiState.forgotOtpError != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = uiState.forgotOtpError,
                        color = AlertErrorText,
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                BebshaPrimaryButton(
                    text = "ওটিপি যাচাই করুন",
                    isLoading = uiState.isLoading,
                    onClick = {
                        focusManager.clearFocus()
                        viewModel.submitForgotVerifyOtp()
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "← ইমেইল পরিবর্তন",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.clickable {
                            viewModel.setForgotStep(ForgotPasswordStep.REQUEST_OTP)
                        }
                    )

                    val resendText = if (uiState.forgotCooldownSeconds > 0) {
                        "পুনরায় পাঠান (${uiState.forgotCooldownSeconds}s)"
                    } else {
                        "ওটিপি পুনরায় পাঠান"
                    }
                    Text(
                        text = resendText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (uiState.forgotCooldownSeconds > 0) TextPlaceholder else BrandAmber,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable(enabled = uiState.forgotCooldownSeconds <= 0 && !uiState.isResendingForgotOtp) {
                            viewModel.resendForgotOtp()
                        }
                    )
                }
            }

            ForgotPasswordStep.NEW_PASSWORD -> {
                BebshaStyledInput(
                    label = "নতুন পাসওয়ার্ড *",
                    value = uiState.newPassword,
                    onValueChange = { viewModel.onNewPasswordChanged(it) },
                    placeholder = "কমপক্ষে ৮ অক্ষর",
                    isPassword = true,
                    isPasswordVisible = uiState.isNewPasswordVisible,
                    onTogglePasswordVisibility = { viewModel.toggleNewPasswordVisibility() },
                    isError = uiState.newPasswordError != null,
                    errorText = uiState.newPasswordError,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    )
                )

                Spacer(modifier = Modifier.height(14.dp))

                BebshaStyledInput(
                    label = "পাসওয়ার্ড নিশ্চিত করুন *",
                    value = uiState.confirmNewPassword,
                    onValueChange = { viewModel.onConfirmNewPasswordChanged(it) },
                    placeholder = "পুনরায় লিখুন",
                    isPassword = true,
                    isPasswordVisible = uiState.isConfirmNewPasswordVisible,
                    onTogglePasswordVisibility = { viewModel.toggleConfirmNewPasswordVisibility() },
                    isError = uiState.confirmNewPasswordError != null,
                    errorText = uiState.confirmNewPasswordError,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            focusManager.clearFocus()
                            viewModel.submitResetPassword()
                        }
                    )
                )

                Spacer(modifier = Modifier.height(18.dp))

                BebshaPrimaryButton(
                    text = "পাসওয়ার্ড সংরক্ষণ করুন",
                    isLoading = uiState.isLoading,
                    onClick = {
                        focusManager.clearFocus()
                        viewModel.submitResetPassword()
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            focusManager.clearFocus()
                            viewModel.closeForgotPassword()
                        }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "← লগইনে ফিরে যান",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            ForgotPasswordStep.SUCCESS -> {
                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(AlertSuccessBg)
                        .border(BorderStroke(1.dp, AlertSuccessBorder), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "✓",
                        color = AlertSuccessText,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "আপনার পাসওয়ার্ড সফলভাবে রিসেট সম্পন্ন হয়েছে।",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMain,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(20.dp))

                BebshaPrimaryButton(
                    text = "লগইন করুন",
                    isLoading = false,
                    onClick = {
                        viewModel.closeForgotPassword()
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        TrustNote(text = "আপনার ডেটা ক্লাউডে সুরক্ষিত থাকে")
    }
}

// ---------------------------------------------------------------------------
// Precision Styled Input Field (Exact rounded-2xl & colors matching web)
// ---------------------------------------------------------------------------
@Composable
private fun BebshaStyledInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    headerAction: (@Composable () -> Unit)? = null,
    isPassword: Boolean = false,
    isPasswordVisible: Boolean = false,
    onTogglePasswordVisibility: (() -> Unit)? = null,
    isError: Boolean = false,
    errorText: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Column(modifier = modifier.fillMaxWidth()) {
        // Label Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = BrandAmber,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextMain
                )
            }
            headerAction?.invoke()
        }

        Spacer(modifier = Modifier.height(5.dp))

        // Custom Styled Box with rounded-2xl (16dp) matching reference
        val borderColor = when {
            isError -> AlertErrorText
            isFocused -> BrandAmber
            else -> InputBorder
        }

        val inputTextStyle = TextStyle(
            fontSize = 15.sp,
            color = TextMain,
            fontWeight = FontWeight.Normal
        )

        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            interactionSource = interactionSource,
            textStyle = inputTextStyle,
            singleLine = true,
            cursorBrush = SolidColor(BrandAmber),
            visualTransformation = if (isPassword && !isPasswordVisible) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            decorationBox = { innerTextField ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(BsSize.controlHeight)
                        .clip(RoundedCornerShape(BsRadius.control))
                        .background(InputBg)
                        .border(BorderStroke(if (isFocused) 1.5.dp else 1.dp, borderColor), RoundedCornerShape(BsRadius.control))
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = inputTextStyle.copy(color = TextPlaceholder)
                            )
                        }
                        innerTextField()
                    }

                    if (isPassword && onTogglePasswordVisibility != null) {
                        IconButton(
                            onClick = onTogglePasswordVisibility,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = if (isPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = if (isPasswordVisible) "পাসওয়ার্ড লুকান" else "পাসওয়ার্ড দেখুন",
                                tint = TextMuted.copy(alpha = 0.75f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        )

        if (isError && !errorText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = errorText,
                color = AlertErrorText,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}

@Composable
private fun GoogleSignInButton(
    enabled: Boolean,
    onIdToken: (String) -> Unit,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    OutlinedButton(
        onClick = {
            val webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID
                .ifBlank { context.getString(R.string.google_web_client_id) }
                .trim()

            if (webClientId.isBlank()) {
                onError("Google Sign-In কনফিগার করা হয়নি (Web Client ID প্রয়োজন)")
                return@OutlinedButton
            }

            coroutineScope.launch {
                try {
                    val credentialManager = CredentialManager.create(context)
                    val googleIdOption = GetGoogleIdOption.Builder()
                        .setFilterByAuthorizedAccounts(false)
                        .setServerClientId(webClientId)
                        .setAutoSelectEnabled(false)
                        .build()

                    val request = GetCredentialRequest.Builder()
                        .addCredentialOption(googleIdOption)
                        .build()

                    val result = credentialManager.getCredential(
                        context = context,
                        request = request
                    )

                    val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(result.credential.data)
                    onIdToken(googleIdTokenCredential.idToken)
                } catch (_: GetCredentialCancellationException) {
                    // User dismissed the Google account picker
                } catch (e: GetCredentialException) {
                    onError(e.errorMessage?.toString() ?: "Google অ্যাকাউন্ট নির্বাচন ব্যর্থ হয়েছে")
                } catch (e: Exception) {
                    onError(e.localizedMessage ?: "Google Sign-In ব্যর্থ হয়েছে")
                }
            }
        },
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(BsSize.controlHeight),
        shape = RoundedCornerShape(BsRadius.control),
        border = BorderStroke(1.dp, BsColors.BorderStrong),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color.White,
            contentColor = TextMain
        )
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_google),
            contentDescription = "Google",
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "Google দিয়ে লগইন করুন",
            style = MaterialTheme.typography.titleSmall,
            color = TextMain
        )
    }
}

@Composable
private fun BebshaPrimaryButton(
    text: String,
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        enabled = !isLoading,
        shape = RoundedCornerShape(BsRadius.control),
        colors = ButtonDefaults.buttonColors(
            containerColor = BrandAmber,
            contentColor = Color.White,
            disabledContainerColor = BrandAmber.copy(alpha = 0.6f),
            disabledContentColor = Color.White
        ),
        elevation = null,
        modifier = modifier
            .fillMaxWidth()
            .height(BsSize.controlHeight)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = Color.White,
                strokeWidth = 2.dp
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleSmall
                )
            }
        }
    }
}

@Composable
private fun TrustNote(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = Icons.Outlined.Lock,
            contentDescription = null,
            tint = TextMuted,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AlertBanner(
    message: String,
    isError: Boolean
) {
    val bg = if (isError) AlertErrorBg else AlertSuccessBg
    val border = if (isError) AlertErrorBorder else AlertSuccessBorder
    val textCol = if (isError) AlertErrorText else AlertSuccessText

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(BsRadius.control))
            .background(bg)
            .border(BorderStroke(1.dp, border), RoundedCornerShape(BsRadius.control))
            .padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (!isError) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = textCol,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = message,
                color = textCol,
                style = MaterialTheme.typography.bodySmall,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
