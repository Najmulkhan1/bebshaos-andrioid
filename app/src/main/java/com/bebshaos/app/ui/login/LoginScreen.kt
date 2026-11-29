package com.bebshaos.app.ui.login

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
private val PageBg = Color(0xFFFDFBF7)
private val BrandAmber = Color(0xFFD97706) // BebshaOS Signature Amber
private val CardBg = Color(0xFFFFFFFF)
private val CardBorder = Color(0xFFEEDCC9)
private val InputBg = Color(0xFFFDFBF7)
private val InputBorder = Color(0xFFEEDCC9)
private val TextMain = Color(0xFF2A1B12)
private val TextMuted = Color(0xFF786558)
private val TextPlaceholder = Color(0xFF9E8E81)
private val SegmentBg = Color(0xFFF7F3EE)
private val BadgeBg = Color(0xFFF7F3EE)
private val AlertErrorBg = Color(0xFFFEE2E2)
private val AlertErrorBorder = Color(0xFFFCA5A5)
private val AlertErrorText = Color(0xFFDC2626)
private val AlertSuccessBg = Color(0xFFD1FAE5)
private val AlertSuccessBorder = Color(0xFF6EE7B7)
private val AlertSuccessText = Color(0xFF059669)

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
        // Exact web-like ambient radial light halo behind the card
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    // Central warm amber ambient halo matching web bg-radial
                    val haloRadius = size.width * 0.95f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to BrandAmber.copy(alpha = 0.22f),
                                0.35f to Color(0xFFF59E0B).copy(alpha = 0.12f),
                                0.70f to Color(0xFFFDE68A).copy(alpha = 0.04f),
                                1.0f to Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.28f),
                            radius = haloRadius
                        ),
                        radius = haloRadius,
                        center = Offset(size.width * 0.5f, size.height * 0.28f)
                    )

                    // Secondary soft ambient warmth in lower area
                    val secondaryRadius = size.width * 1.15f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to Color(0xFFF59E0B).copy(alpha = 0.08f),
                                0.60f to Color(0xFFFDFBF7).copy(alpha = 0.01f),
                                1.0f to Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.55f),
                            radius = secondaryRadius
                        ),
                        radius = secondaryRadius,
                        center = Offset(size.width * 0.5f, size.height * 0.55f)
                    )
                }
        )

        // Bottom decorative design matching the reference image - stays anchored at bottom
        Image(
            painter = painterResource(id = R.drawable.auth_bg_illustration),
            contentDescription = null,
            contentScale = ContentScale.FillWidth,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
        )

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
                                .shadow(
                                    elevation = 16.dp,
                                    shape = RoundedCornerShape(26.dp),
                                    ambientColor = BrandAmber.copy(alpha = 0.06f),
                                    spotColor = BrandAmber.copy(alpha = 0.16f)
                                )
                                .clip(RoundedCornerShape(26.dp))
                                .background(CardBg)
                                .border(BorderStroke(1.dp, CardBorder), RoundedCornerShape(26.dp))
                                .padding(horizontal = 24.dp, vertical = 26.dp)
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
                        fontWeight = FontWeight.Black,
                        fontSize = 21.sp,
                        color = TextMain,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(3.dp))

                    Text(
                        text = headerSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 11.5.sp,
                        color = TextMuted,
                        textAlign = TextAlign.Center,
                        lineHeight = 16.sp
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(SegmentBg)
            .border(BorderStroke(1.dp, CardBorder.copy(alpha = 0.8f)), RoundedCornerShape(16.dp))
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Tab 1: লগইন
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .then(
                    if (!isSignUp) {
                        Modifier
                            .shadow(2.dp, RoundedCornerShape(12.dp), spotColor = Color.Black.copy(alpha = 0.08f))
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .border(BorderStroke(0.5.dp, CardBorder.copy(alpha = 0.5f)), RoundedCornerShape(12.dp))
                    } else {
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Transparent)
                    }
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onTabSelected(false) },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "লগইন",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (!isSignUp) FontWeight.Bold else FontWeight.Medium,
                color = if (!isSignUp) TextMain else TextMuted,
                fontSize = 13.sp
            )
        }

        // Tab 2: নতুন দোকান তৈরি
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .then(
                    if (isSignUp) {
                        Modifier
                            .shadow(2.dp, RoundedCornerShape(12.dp), spotColor = Color.Black.copy(alpha = 0.08f))
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .border(BorderStroke(0.5.dp, CardBorder.copy(alpha = 0.5f)), RoundedCornerShape(12.dp))
                    } else {
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Transparent)
                    }
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onTabSelected(true) },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "নতুন দোকান তৈরি",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSignUp) FontWeight.Bold else FontWeight.Medium,
                color = if (isSignUp) TextMain else TextMuted,
                fontSize = 13.sp
            )
        }
    }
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

        HorizontalDivider(color = CardBorder.copy(alpha = 0.6f))

        Spacer(modifier = Modifier.height(16.dp))

        // Trust Badges
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TrustBadge(
                text = "🔒 ১০০% ক্লাউড নিরাপদ",
                modifier = Modifier.weight(1f)
            )
            TrustBadge(
                text = "⚡ ২৪/৭ সহায়তা",
                modifier = Modifier.weight(1f)
            )
        }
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

        HorizontalDivider(color = CardBorder.copy(alpha = 0.6f))

        Spacer(modifier = Modifier.height(16.dp))

        // Trust Badges
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TrustBadge(
                text = "🎁 ১০০টি পণ্য ফ্রি",
                modifier = Modifier.weight(1f)
            )
            TrustBadge(
                text = "🔒 ১০০% ক্লাউড নিরাপদ",
                modifier = Modifier.weight(1f)
            )
        }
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
                .clip(RoundedCornerShape(14.dp))
                .background(BadgeBg)
                .border(BorderStroke(1.dp, CardBorder), RoundedCornerShape(14.dp))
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
                        .clip(RoundedCornerShape(16.dp))
                        .background(InputBg)
                        .border(
                            BorderStroke(
                                if (isFocused) 1.5.dp else 1.dp,
                                if (uiState.otpError != null) AlertErrorText else if (isFocused) BrandAmber else InputBorder
                            ),
                            RoundedCornerShape(16.dp)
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

        HorizontalDivider(color = CardBorder.copy(alpha = 0.6f))

        Spacer(modifier = Modifier.height(16.dp))

        // Trust Badges
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TrustBadge(
                text = "🎁 ১০০টি পণ্য ফ্রি",
                modifier = Modifier.weight(1f)
            )
            TrustBadge(
                text = "🔒 ১০০% ক্লাউড নিরাপদ",
                modifier = Modifier.weight(1f)
            )
        }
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
                                .clip(RoundedCornerShape(16.dp))
                                .background(InputBg)
                                .border(
                                    BorderStroke(
                                        if (isFocused) 1.5.dp else 1.dp,
                                        if (uiState.forgotOtpError != null) AlertErrorText else if (isFocused) BrandAmber else InputBorder
                                    ),
                                    RoundedCornerShape(16.dp)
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

        HorizontalDivider(color = CardBorder.copy(alpha = 0.6f))

        Spacer(modifier = Modifier.height(16.dp))

        // Trust Badges
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TrustBadge(
                text = "🔒 ১০০% ক্লাউড নিরাপদ",
                modifier = Modifier.weight(1f)
            )
            TrustBadge(
                text = "⚡ ২৪/৭ সহায়তা",
                modifier = Modifier.weight(1f)
            )
        }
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
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = TextMain,
                    fontSize = 12.sp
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
            fontSize = 14.sp,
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
                        .height(46.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(InputBg)
                        .border(BorderStroke(if (isFocused) 1.5.dp else 1.dp, borderColor), RoundedCornerShape(16.dp))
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
                                contentDescription = if (isPasswordVisible) "Hide password" else "Show password",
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
            .height(50.dp),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, CardBorder),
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
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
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
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = BrandAmber,
            contentColor = Color.White
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = BrandAmber.copy(alpha = 0.3f),
                spotColor = BrandAmber.copy(alpha = 0.45f)
            )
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
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun TrustBadge(
    text: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(BadgeBg)
            .border(BorderStroke(0.5.dp, CardBorder.copy(alpha = 0.5f)), RoundedCornerShape(12.dp))
            .padding(vertical = 9.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            fontSize = 11.5.sp,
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
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(BorderStroke(1.dp, border), RoundedCornerShape(14.dp))
            .padding(11.dp)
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
