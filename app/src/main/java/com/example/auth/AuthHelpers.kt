package com.example.auth

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

enum class AuthMode {
    SIGN_IN,
    SIGN_UP,
}

object AuthValidator {
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun isValidEmail(raw: String): Boolean {
        val trimmed = raw.trim()
        return trimmed.isNotEmpty() && trimmed.length <= 254 && EMAIL_REGEX.matches(trimmed)
    }

    fun validateSignIn(email: String, password: String): String? {
        if (!isValidEmail(email)) return "Enter a valid email address."
        if (password.isEmpty()) return "Enter your password."
        return null
    }

    fun validateSignUp(
        displayName: String,
        email: String,
        password: String,
        confirmPassword: String,
    ): String? {
        if (displayName.trim().length > 60) return "Name must be 60 characters or fewer."
        if (!isValidEmail(email)) return "Enter a valid email address."
        if (password.length < 8) return "Password must be at least 8 characters."
        if (password != confirmPassword) return "Passwords do not match."
        return null
    }
}

class EmailAlreadyInUseException(
    message: String,
    cause: Throwable? = null,
) : IllegalStateException(message, cause)

internal fun mapFirebaseAuthError(error: Throwable): IllegalStateException {
    val chain = generateSequence(error) { it.cause }.toList()
    val authException = chain.filterIsInstance<FirebaseAuthException>().firstOrNull()
    val userCollision = chain.filterIsInstance<FirebaseAuthUserCollisionException>().firstOrNull()

    if (userCollision != null ||
        authException?.errorCode == "ERROR_EMAIL_ALREADY_IN_USE" ||
        error.message?.contains("already in use", ignoreCase = true) == true
    ) {
        return EmailAlreadyInUseException(
            message = "An account with this email already exists. Switch to Sign In with your password or Continue with Google.",
            cause = error,
        )
    }
    if (chain.any { it is FirebaseAuthWeakPasswordException }) {
        return IllegalStateException("Choose a stronger password (at least 8 characters).", error)
    }
    if (chain.any { it is FirebaseAuthInvalidUserException } ||
        chain.any { it is FirebaseAuthInvalidCredentialsException }
    ) {
        return IllegalStateException("Incorrect email or password.", error)
    }
    if (authException != null) {
        val msg = when (authException.errorCode) {
            "ERROR_OPERATION_NOT_ALLOWED" ->
                "Email/Password sign-in is not enabled in Firebase Authentication yet. Enable it in the Firebase Console or continue with Google."
            "ERROR_INVALID_EMAIL" -> "Enter a valid email address."
            "ERROR_USER_DISABLED" -> "This account has been disabled."
            "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Please wait a moment and try again."
            "ERROR_NETWORK_REQUEST_FAILED" -> "Network error. Check your connection and try again."
            else -> authException.localizedMessage ?: "Authentication failed. Please try again."
        }
        return IllegalStateException(msg, error)
    }
    return IllegalStateException(error.localizedMessage ?: "Authentication failed. Please try again.", error)
}

suspend fun signInWithEmail(
    email: String,
    password: String,
    auth: FirebaseAuth = Firebase.auth,
): Result<Unit> {
    return try {
        val cleanEmail = email.trim()
        auth.signInWithEmailAndPassword(cleanEmail, password).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("Auth", "Email sign-in failed: ${e.message}")
        Result.failure(mapFirebaseAuthError(e))
    }
}

suspend fun signUpWithEmail(
    displayName: String,
    email: String,
    password: String,
    auth: FirebaseAuth = Firebase.auth,
): Result<Unit> {
    return try {
        val cleanEmail = email.trim()
        val cleanName = displayName.trim().take(60)
        val result = auth.createUserWithEmailAndPassword(cleanEmail, password).await()
        if (cleanName.isNotBlank()) {
            withContext(NonCancellable) {
                try {
                    result.user?.updateProfile(
                        userProfileChangeRequest {
                            this.displayName = cleanName
                        }
                    )?.await()
                } catch (e: Exception) {
                    Log.w("Auth", "Profile displayName update skipped: ${e.message}")
                }
            }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("Auth", "Email sign-up failed: ${e.message}")
        Result.failure(mapFirebaseAuthError(e))
    }
}

suspend fun sendPasswordReset(
    email: String,
    auth: FirebaseAuth = Firebase.auth,
): Result<Unit> {
    return try {
        val cleanEmail = email.trim()
        auth.sendPasswordResetEmail(cleanEmail).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("Auth", "Password reset failed: ${e.message}")
        Result.failure(mapFirebaseAuthError(e))
    }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope,
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(context, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (_: NoCredentialException) {
            onUnauthenticated()
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
) {
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val activity = context as? Activity
                ?: throw IllegalStateException("Activity context required for Google Sign-In")
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type received.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: NoCredentialException) {
            Log.w("Auth", "No Google credentials found on device: ${e.message}", e)
            onAuthError("No Google account found on this device. Add a Google account or sign in with email.")
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Sign in failed")
        }
    }
}

fun signOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}

@Composable
fun GoogleSignInButton(
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }

    OutlinedButton(
        onClick = {
            isLoading = true
            onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    isLoading = false
                    onAuthSuccess()
                },
                onAuthError = { msg ->
                    isLoading = false
                    onAuthError(msg)
                },
                scope = scope,
                onAuthCancelled = { isLoading = false }
            )
        },
        enabled = enabled && !isLoading,
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("google_sign_in_button"),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 2.dp
            )
        } else {
            Text(
                text = stringResource(R.string.sign_in_with_google),
                style = MaterialTheme.typography.titleSmall
            )
        }
    }
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onOpenThemeCustomizer: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var authMode by rememberSaveable { mutableStateOf(AuthMode.SIGN_IN) }
    var displayName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var isEmailLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showSwitchToSignIn by remember { mutableStateOf(false) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope,
        )
    }

    fun submitEmailAuth() {
        if (isEmailLoading) return
        errorMessage = null
        showSwitchToSignIn = false
        infoMessage = null
        val validationError = when (authMode) {
            AuthMode.SIGN_IN -> AuthValidator.validateSignIn(email, password)
            AuthMode.SIGN_UP -> AuthValidator.validateSignUp(displayName, email, password, confirmPassword)
        }
        if (validationError != null) {
            errorMessage = validationError
            return
        }
        isEmailLoading = true
        scope.launch {
            val result = when (authMode) {
                AuthMode.SIGN_IN -> signInWithEmail(email = email, password = password)
                AuthMode.SIGN_UP -> signUpWithEmail(displayName = displayName, email = email, password = password)
            }
            isEmailLoading = false
            result.fold(
                onSuccess = {
                    password = ""
                    confirmPassword = ""
                    showSwitchToSignIn = false
                    onAuthSuccess()
                },
                onFailure = { error ->
                    errorMessage = error.message ?: "Authentication failed."
                    showSwitchToSignIn = error is EmailAlreadyInUseException
                }
            )
        }
    }

    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f
    val primaryColor = colorScheme.primary
    val secondaryColor = colorScheme.secondary
    val tertiaryColor = colorScheme.tertiary
    val surfaceColor = colorScheme.surface
    val cardShape = RoundedCornerShape(28.dp)

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = surfaceColor.copy(alpha = if (isDark) 0.46f else 0.72f),
        unfocusedContainerColor = surfaceColor.copy(alpha = if (isDark) 0.34f else 0.52f),
        focusedBorderColor = primaryColor,
        unfocusedBorderColor = colorScheme.outlineVariant.copy(alpha = 0.65f),
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        colorScheme.background,
                        colorScheme.background.copy(alpha = 0.96f),
                        primaryColor.copy(alpha = if (isDark) 0.14f else 0.08f),
                    )
                )
            )
            .drawBehind {
                // Lightweight ambient gradient orbs behind the translucent glass card (smooth on all Android API levels)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = if (isDark) 0.24f else 0.18f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.15f, size.height * 0.22f),
                        radius = size.maxDimension * 0.46f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            secondaryColor.copy(alpha = if (isDark) 0.20f else 0.16f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.76f),
                        radius = size.maxDimension * 0.44f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            tertiaryColor.copy(alpha = if (isDark) 0.12f else 0.10f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.78f, size.height * 0.18f),
                        radius = size.maxDimension * 0.30f
                    )
                )
            }
            .safeDrawingPadding()
            .imePadding()
    ) {
        if (onOpenThemeCustomizer != null) {
            Surface(
                color = surfaceColor.copy(alpha = if (isDark) 0.55f else 0.72f),
                shape = CircleShape,
                border = BorderStroke(
                    width = 1.dp,
                    color = Color.White.copy(alpha = if (isDark) 0.18f else 0.65f)
                ),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 12.dp, end = 16.dp)
                    .shadow(
                        elevation = 6.dp,
                        shape = CircleShape,
                        ambientColor = primaryColor.copy(alpha = 0.16f),
                        spotColor = primaryColor.copy(alpha = 0.20f)
                    )
            ) {
                IconButton(
                    onClick = onOpenThemeCustomizer,
                    modifier = Modifier.testTag("auth_theme_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = "Theme and colors",
                        tint = primaryColor
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = 22.dp,
                    end = 22.dp,
                    top = if (onOpenThemeCustomizer != null) 60.dp else 16.dp,
                    bottom = 16.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                // Minimalist Header: App Name + Short Tagline only
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-1).sp
                        ),
                        color = primaryColor
                    )
                    Text(
                        text = stringResource(R.string.auth_tagline),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                // Subtle Frosted Glass Sign-In / Create Account Window with Soft Shadow
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = if (isDark) 18.dp else 24.dp,
                            shape = cardShape,
                            ambientColor = primaryColor.copy(alpha = if (isDark) 0.32f else 0.26f),
                            spotColor = primaryColor.copy(alpha = if (isDark) 0.40f else 0.32f)
                        )
                        .clip(cardShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    surfaceColor.copy(alpha = if (isDark) 0.82f else 0.96f),
                                    surfaceColor.copy(alpha = if (isDark) 0.70f else 0.90f)
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (isDark) 0.28f else 0.95f),
                                    primaryColor.copy(alpha = if (isDark) 0.20f else 0.30f),
                                    colorScheme.outlineVariant.copy(alpha = if (isDark) 0.30f else 0.50f)
                                )
                            ),
                            shape = cardShape
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Modern Glass Pill Mode Selector (Sign In / Create Account)
                        Surface(
                            color = colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.50f else 0.65f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AuthMode.entries.forEach { mode ->
                                    val selected = authMode == mode
                                    val pillShape = RoundedCornerShape(12.dp)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .then(
                                                if (selected) {
                                                    Modifier.shadow(
                                                        elevation = 6.dp,
                                                        shape = pillShape,
                                                        ambientColor = primaryColor.copy(alpha = 0.22f),
                                                        spotColor = primaryColor.copy(alpha = 0.28f)
                                                    )
                                                } else Modifier
                                            )
                                            .clip(pillShape)
                                            .background(
                                                if (selected) {
                                                    Brush.horizontalGradient(
                                                        colors = listOf(
                                                            primaryColor,
                                                            secondaryColor.copy(alpha = 0.9f)
                                                        )
                                                    )
                                                } else {
                                                    Brush.horizontalGradient(
                                                        colors = listOf(Color.Transparent, Color.Transparent)
                                                    )
                                                }
                                            )
                                            .clickable {
                                                authMode = mode
                                                errorMessage = null
                                                showSwitchToSignIn = false
                                                infoMessage = null
                                            }
                                            .testTag(
                                                if (mode == AuthMode.SIGN_IN) "auth_mode_sign_in" else "auth_mode_sign_up"
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (mode == AuthMode.SIGN_IN) {
                                                stringResource(R.string.auth_sign_in)
                                            } else {
                                                stringResource(R.string.auth_create_account)
                                            },
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                            ),
                                            color = if (selected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = authMode == AuthMode.SIGN_UP,
                            enter = fadeIn(tween(200)) + expandVertically(tween(220)),
                            exit = fadeOut(tween(150)) + shrinkVertically(tween(200))
                        ) {
                            OutlinedTextField(
                                value = displayName,
                                onValueChange = {
                                    displayName = it.take(60)
                                    errorMessage = null
                                },
                                label = { Text(stringResource(R.string.auth_name_label)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = null
                                    )
                                },
                                singleLine = true,
                                enabled = !isEmailLoading,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Next
                                ),
                                colors = fieldColors,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_name_input")
                            )
                        }

                        OutlinedTextField(
                            value = email,
                            onValueChange = {
                                email = it.take(254)
                                errorMessage = null
                                showSwitchToSignIn = false
                                infoMessage = null
                            },
                            label = { Text(stringResource(R.string.auth_email_label)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Email,
                                    contentDescription = null
                                )
                            },
                            singleLine = true,
                            enabled = !isEmailLoading,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next
                            ),
                            colors = fieldColors,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_email_input")
                        )

                        OutlinedTextField(
                            value = password,
                            onValueChange = {
                                password = it
                                errorMessage = null
                            },
                            label = { Text(stringResource(R.string.auth_password_label)) },
                            supportingText = if (authMode == AuthMode.SIGN_UP) {
                                { Text("Minimum 8 characters") }
                            } else null,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null
                                )
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = { showPassword = !showPassword },
                                    modifier = Modifier.testTag("auth_password_visibility_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (showPassword) "Hide password" else "Show password"
                                    )
                                }
                            },
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            enabled = !isEmailLoading,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = if (authMode == AuthMode.SIGN_UP) ImeAction.Next else ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (authMode == AuthMode.SIGN_IN) submitEmailAuth()
                                }
                            ),
                            colors = fieldColors,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_password_input")
                        )

                        AnimatedVisibility(
                            visible = authMode == AuthMode.SIGN_UP,
                            enter = fadeIn(tween(200)) + expandVertically(tween(220)),
                            exit = fadeOut(tween(150)) + shrinkVertically(tween(200))
                        ) {
                            OutlinedTextField(
                                value = confirmPassword,
                                onValueChange = {
                                    confirmPassword = it
                                    errorMessage = null
                                },
                                label = { Text(stringResource(R.string.auth_confirm_password_label)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null
                                    )
                                },
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                singleLine = true,
                                enabled = !isEmailLoading,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = { submitEmailAuth() }
                                ),
                                colors = fieldColors,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_confirm_password_input")
                            )
                        }

                        if (authMode == AuthMode.SIGN_IN) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = {
                                        errorMessage = null
                                        infoMessage = null
                                        if (!AuthValidator.isValidEmail(email)) {
                                            errorMessage = "Enter your email address above to reset your password."
                                            return@TextButton
                                        }
                                        isEmailLoading = true
                                        scope.launch {
                                            val resetResult = sendPasswordReset(email)
                                            isEmailLoading = false
                                            resetResult.fold(
                                                onSuccess = {
                                                    infoMessage = "Password reset link sent to ${email.trim()}."
                                                },
                                                onFailure = { error ->
                                                    errorMessage = error.message ?: "Unable to send reset email."
                                                }
                                            )
                                        }
                                    },
                                    enabled = !isEmailLoading,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.testTag("auth_forgot_password_button")
                                ) {
                                    Text(stringResource(R.string.auth_forgot_password))
                                }
                            }
                        }

                        if (infoMessage != null) {
                            Surface(
                                color = colorScheme.primaryContainer.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = infoMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        if (errorMessage != null) {
                            Surface(
                                color = colorScheme.errorContainer.copy(alpha = 0.90f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_error_banner")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = errorMessage.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onErrorContainer,
                                    )
                                    if (showSwitchToSignIn && authMode == AuthMode.SIGN_UP) {
                                        TextButton(
                                            onClick = {
                                                authMode = AuthMode.SIGN_IN
                                                confirmPassword = ""
                                                errorMessage = null
                                                showSwitchToSignIn = false
                                                infoMessage = "Switched to Sign In for ${email.trim()}. Enter your password or continue with Google."
                                            },
                                            modifier = Modifier.testTag("switch_to_sign_in_button")
                                        ) {
                                            Text("Switch to Sign In")
                                        }
                                    }
                                }
                            }
                        }

                        // Gradient Primary CTA with Soft Elevation Shadow
                        val ctaShape = RoundedCornerShape(16.dp)
                        Button(
                            onClick = { submitEmailAuth() },
                            enabled = !isEmailLoading,
                            contentPadding = PaddingValues(0.dp),
                            shape = ctaShape,
                            elevation = null,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = colorScheme.onPrimary,
                                disabledContainerColor = Color.Transparent,
                                disabledContentColor = colorScheme.onPrimary.copy(alpha = 0.7f),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .shadow(
                                    elevation = if (isEmailLoading) 2.dp else 10.dp,
                                    shape = ctaShape,
                                    ambientColor = primaryColor.copy(alpha = 0.25f),
                                    spotColor = primaryColor.copy(alpha = 0.35f)
                                )
                                .background(
                                    brush = Brush.horizontalGradient(
                                        colors = if (isEmailLoading) {
                                            listOf(primaryColor.copy(alpha = 0.55f), secondaryColor.copy(alpha = 0.55f))
                                        } else {
                                            listOf(primaryColor, secondaryColor)
                                        }
                                    ),
                                    shape = ctaShape
                                )
                                .testTag("auth_submit_button")
                        ) {
                            if (isEmailLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    text = if (authMode == AuthMode.SIGN_IN) {
                                        stringResource(R.string.auth_sign_in)
                                    } else {
                                        stringResource(R.string.auth_create_account)
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                            Text(
                                text = "or",
                                style = MaterialTheme.typography.labelMedium,
                                color = colorScheme.onSurfaceVariant
                            )
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                        }

                        GoogleSignInButton(
                            onAuthSuccess = {
                                errorMessage = null
                                infoMessage = null
                                onAuthSuccess()
                            },
                            onAuthError = { msg -> errorMessage = msg },
                            enabled = !isEmailLoading
                        )
                    }
                }
            }
        }
    }
}
