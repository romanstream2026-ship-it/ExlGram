package com.example.auth

import android.app.Activity
import android.content.Context
import android.net.Uri
import android.util.Log
import android.util.Patterns
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.ui.components.FrostedGlassSurface
import com.example.ui.components.GoogleBlurredBackground
import com.example.ui.theme.GoogleBrandBlue
import com.example.ui.theme.GoogleBrandGreen
import com.example.ui.theme.GoogleBrandRed
import com.example.ui.theme.GoogleBrandYellow
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

const val FOUNDER_ADMIN_EMAIL = "roman.stream2026@gmail.com"

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

private fun resolveIdentifierToEmail(rawIdentifier: String): String {
    val trimmed = rawIdentifier.trim()
    if (trimmed.contains("@") && !trimmed.startsWith("@")) {
        return trimmed.lowercase()
    }
    val username = trimmed.lowercase().removePrefix("@").replace(Regex("[^a-z0-9_]"), "")
    require(username.length >= 3) {
        "Укажите корректный email или @username (от 3 латинских символов)"
    }
    return "$username@users.exlgram.app"
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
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
    onAuthCancelled: () -> Unit = {}
) {
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Конфигурация входа Google отсутствует: default_web_client_id не найден")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val activity = context as? Activity
                ?: return@launch onAuthError("Не удалось получить контекст экрана для входа")
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Получен неожиданный тип учетных данных")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Ошибка входа через Google")
        }
    }
}

suspend fun signInWithUsernameOrEmail(
    identifier: String,
    password: String
): Result<FirebaseUser> {
    return try {
        val email = resolveIdentifierToEmail(identifier)
        require(password.length >= 6) { "Пароль должен содержать минимум 6 символов" }
        val result = Firebase.auth.signInWithEmailAndPassword(email, password).await()
        val user = result.user ?: return Result.failure(IllegalStateException("Не удалось получить профиль пользователя"))
        Result.success(user)
    } catch (e: Exception) {
        Result.failure(e)
    }
}

suspend fun registerWithUsernameOrEmail(
    displayName: String,
    identifier: String,
    password: String
): Result<FirebaseUser> {
    return try {
        val cleanName = displayName.trim().take(80)
        require(cleanName.length >= 2) { "Укажите отображаемое имя (от 2 символов)" }
        val email = resolveIdentifierToEmail(identifier)
        require(password.length >= 6) { "Пароль должен содержать минимум 6 символов" }
        val result = Firebase.auth.createUserWithEmailAndPassword(email, password).await()
        val user = result.user ?: return Result.failure(IllegalStateException("Не удалось создать аккаунт"))
        val profileUpdates = userProfileChangeRequest {
            this.displayName = cleanName
        }
        runCatching { user.updateProfile(profileUpdates).await() }
        Result.success(user)
    } catch (e: Exception) {
        Result.failure(e)
    }
}

private fun extractRecoveryCode(rawInput: String): String {
    val trimmed = rawInput.trim()
    if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
        val parsed = runCatching { Uri.parse(trimmed).getQueryParameter("oobCode") }.getOrNull()
        if (!parsed.isNullOrBlank()) return parsed.trim()
        val match = Regex("[?&]oobCode=([^&]+)").find(trimmed)?.groupValues?.getOrNull(1)
        if (!match.isNullOrBlank()) return match.trim()
    }
    return trimmed
}

suspend fun sendAccountRecoveryEmail(rawEmail: String): Result<Unit> {
    return try {
        val cleanEmail = rawEmail.trim().lowercase()
        require(Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            "Введите корректный адрес электронной почты (Email)"
        }
        Firebase.auth.setLanguageCode("ru")
        Firebase.auth.sendPasswordResetEmail(cleanEmail).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }
}

suspend fun confirmAccountRecovery(
    rawCodeOrLink: String,
    newPassword: String
): Result<Unit> {
    return try {
        val code = extractRecoveryCode(rawCodeOrLink)
        require(code.length >= 6) {
            "Укажите код восстановления (oobCode) или полную ссылку из письма"
        }
        require(newPassword.length >= 6) {
            "Новый пароль должен содержать минимум 6 символов"
        }
        Firebase.auth.confirmPasswordReset(code, newPassword).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }
}

fun signOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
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
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var isCheckingAuto by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    var showPasswordForm by remember { mutableStateOf(false) }
    var isRegisterMode by remember { mutableStateOf(false) }
    var displayNameInput by remember { mutableStateOf("") }
    var identifierInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var showRecoveryDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isCheckingAuto = false
                onAuthSuccess()
            },
            onUnauthenticated = {
                isCheckingAuto = false
            },
            scope = scope
        )
    }

    GoogleBlurredBackground(blurIntensity = "vivid") {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    GoogleBrandBlue,
                                    GoogleBrandRed,
                                    GoogleBrandYellow,
                                    GoogleBrandGreen
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Exlgram Google логотип",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Exlgram Google",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Быстрый облачный мессенджер в размытом стиле Google с чатами, каналами, панелью разработчика и Exl premium.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
                Card(
                    shape = RoundedCornerShape(28.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_welcome_hero_1796913758418),
                        contentDescription = "Иллюстрация Exlgram Google",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(164.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FeatureRow(
                        icon = Icons.Outlined.CloudSync,
                        title = "Своя облачная база Firestore",
                        subtitle = "Чаты, группы, каналы, папки и Exl premium"
                    )
                    FeatureRow(
                        icon = Icons.Outlined.Forum,
                        title = "Вход через Google или Логин/Пароль",
                        subtitle = "Поддержка @username, Email и восстановления доступа"
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!successMessage.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Text(
                            text = successMessage ?: "",
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Text(
                            text = errorMessage ?: "",
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                // Primary Google Sign-In
                Button(
                    onClick = {
                        errorMessage = null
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
                                errorMessage = msg
                            },
                            scope = scope,
                            onAuthCancelled = {
                                isLoading = false
                            }
                        )
                    },
                    enabled = !isLoading && !isCheckingAuto,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoogleBrandBlue,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("google_sign_in_button")
                ) {
                    if (isLoading || isCheckingAuto) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = if (isCheckingAuto) "Проверка аккаунта..." else "Вход...",
                            style = MaterialTheme.typography.labelLarge
                        )
                    } else {
                        Text(
                            text = "Войти через Google",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = { showPasswordForm = !showPasswordForm },
                    enabled = !isLoading && !isCheckingAuto,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("toggle_password_auth_button")
                ) {
                    Text(
                        text = if (showPasswordForm) "Скрыть вход по логину и паролю" else "Войти по логину / Email и паролю"
                    )
                }

                TextButton(
                    onClick = {
                        errorMessage = null
                        showRecoveryDialog = true
                    },
                    enabled = !isLoading && !isCheckingAuto,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .testTag("account_recovery_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LockReset,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Восстановить аккаунт")
                }

                if (showPasswordForm) {
                    Spacer(modifier = Modifier.height(12.dp))
                    FrostedGlassSurface(
                        shape = RoundedCornerShape(24.dp),
                        alpha = 0.86f,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                FilterChip(
                                    selected = !isRegisterMode,
                                    onClick = {
                                        isRegisterMode = false
                                        errorMessage = null
                                    },
                                    label = { Text("Вход") },
                                    modifier = Modifier.weight(1f)
                                )
                                FilterChip(
                                    selected = isRegisterMode,
                                    onClick = {
                                        isRegisterMode = true
                                        errorMessage = null
                                    },
                                    label = { Text("Регистрация") },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (isRegisterMode) {
                                OutlinedTextField(
                                    value = displayNameInput,
                                    onValueChange = { displayNameInput = it.take(80) },
                                    label = { Text("Имя профиля") },
                                    leadingIcon = { Icon(Icons.Outlined.Badge, contentDescription = null) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_display_name_input")
                                )
                            }

                            OutlinedTextField(
                                value = identifierInput,
                                onValueChange = { identifierInput = it.trim().take(120) },
                                label = { Text("Username (@) или Email") },
                                placeholder = { Text("roman_dev или email@gmail.com") },
                                leadingIcon = { Icon(Icons.Outlined.AlternateEmail, contentDescription = null) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_identifier_input")
                            )

                            OutlinedTextField(
                                value = passwordInput,
                                onValueChange = { passwordInput = it.take(64) },
                                label = { Text("Пароль (от 6 символов)") },
                                leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                                trailingIcon = {
                                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                        Icon(
                                            imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                            contentDescription = "Показать пароль"
                                        )
                                    }
                                },
                                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_password_input")
                            )

                            Button(
                                onClick = {
                                    errorMessage = null
                                    successMessage = null
                                    isLoading = true
                                    scope.launch {
                                        val res = if (isRegisterMode) {
                                            registerWithUsernameOrEmail(
                                                displayName = displayNameInput,
                                                identifier = identifierInput,
                                                password = passwordInput
                                            )
                                        } else {
                                            signInWithUsernameOrEmail(
                                                identifier = identifierInput,
                                                password = passwordInput
                                            )
                                        }
                                        isLoading = false
                                        res.onSuccess { onAuthSuccess() }
                                            .onFailure { err ->
                                                errorMessage = err.localizedMessage ?: "Ошибка авторизации"
                                            }
                                    }
                                },
                                enabled = !isLoading && identifierInput.isNotBlank() && passwordInput.length >= 6 &&
                                    (!isRegisterMode || displayNameInput.trim().length >= 2),
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("password_submit_button")
                            ) {
                                Text(if (isRegisterMode) "Создать аккаунт" else "Войти в Exlgram")
                            }

                            if (!isRegisterMode) {
                                TextButton(
                                    onClick = {
                                        errorMessage = null
                                        showRecoveryDialog = true
                                    },
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .testTag("forgot_password_button")
                                ) {
                                    Text(
                                        text = "Забыли данные? Восстановить по почте",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRecoveryDialog) {
        AccountRecoveryDialog(
            initialEmail = if (identifierInput.contains("@") && !identifierInput.startsWith("@")) identifierInput else "",
            onDismiss = { showRecoveryDialog = false },
            onRecoveryEmailSent = { email ->
                identifierInput = email
                successMessage = "Письмо с кодом и ссылкой восстановления отправлено на $email."
            },
            onPasswordResetDone = { email, newPass ->
                showRecoveryDialog = false
                showPasswordForm = true
                isRegisterMode = false
                identifierInput = email
                passwordInput = newPass
                errorMessage = null
                successMessage = "Пароль обновлён! Нажмите «Войти в Exlgram»."
            }
        )
    }
}

@Composable
private fun AccountRecoveryDialog(
    initialEmail: String,
    onDismiss: () -> Unit,
    onRecoveryEmailSent: (email: String) -> Unit,
    onPasswordResetDone: (email: String, newPassword: String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var emailInput by remember { mutableStateOf(initialEmail) }
    var emailSent by remember { mutableStateOf(false) }
    var codeOrLinkInput by remember { mutableStateOf("") }
    var newPasswordInput by remember { mutableStateOf("") }
    var showNewPassword by remember { mutableStateOf(false) }
    var isBusy by remember { mutableStateOf(false) }
    var dialogError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Outlined.LockReset,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = if (!emailSent) "Восстановление аккаунта" else "Код из письма и новый пароль",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (!emailSent) {
                        "Укажите электронную почту от вашего аккаунта. На неё придёт письмо со ссылкой и кодом подтверждения для сброса пароля."
                    } else {
                        "Письмо отправлено на ${emailInput.trim()}. Перейдите по ссылке в письме или вставьте код подтверждения (oobCode) из письма ниже."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (!dialogError.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = dialogError ?: "",
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (!emailSent) {
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = {
                            emailInput = it.trim().take(120)
                            dialogError = null
                        },
                        label = { Text("Ваша почта (Email)") },
                        placeholder = { Text("name@gmail.com") },
                        leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recovery_email_input")
                    )
                } else {
                    OutlinedTextField(
                        value = codeOrLinkInput,
                        onValueChange = {
                            codeOrLinkInput = it.take(600)
                            dialogError = null
                        },
                        label = { Text("Код из письма или ссылка") },
                        placeholder = { Text("Вставьте код oobCode или URL") },
                        leadingIcon = { Icon(Icons.Outlined.Key, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recovery_code_input")
                    )

                    OutlinedTextField(
                        value = newPasswordInput,
                        onValueChange = {
                            newPasswordInput = it.take(64)
                            dialogError = null
                        },
                        label = { Text("Новый пароль (от 6 символов)") },
                        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { showNewPassword = !showNewPassword }) {
                                Icon(
                                    imageVector = if (showNewPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = "Показать пароль"
                                )
                            }
                        },
                        visualTransformation = if (showNewPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recovery_new_password_input")
                    )

                    TextButton(
                        onClick = {
                            if (!isBusy) {
                                emailSent = false
                                dialogError = null
                            }
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Отправить на другую почту")
                    }
                }
            }
        },
        confirmButton = {
            if (!emailSent) {
                Button(
                    onClick = {
                        dialogError = null
                        isBusy = true
                        scope.launch {
                            val res = sendAccountRecoveryEmail(emailInput)
                            isBusy = false
                            res.onSuccess {
                                emailSent = true
                                onRecoveryEmailSent(emailInput.trim().lowercase())
                            }.onFailure { err ->
                                dialogError = err.localizedMessage ?: "Не удалось отправить письмо"
                            }
                        }
                    },
                    enabled = !isBusy && emailInput.contains("@"),
                    modifier = Modifier.testTag("send_recovery_email_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Отправить код")
                }
            } else {
                Button(
                    onClick = {
                        dialogError = null
                        isBusy = true
                        scope.launch {
                            val res = confirmAccountRecovery(codeOrLinkInput, newPasswordInput)
                            isBusy = false
                            res.onSuccess {
                                onPasswordResetDone(emailInput.trim().lowercase(), newPasswordInput)
                            }.onFailure { err ->
                                dialogError = err.localizedMessage ?: "Неверный или устаревший код"
                            }
                        }
                    },
                    enabled = !isBusy && codeOrLinkInput.trim().length >= 6 && newPasswordInput.length >= 6,
                    modifier = Modifier.testTag("confirm_recovery_code_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Сменить пароль")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy
            ) {
                Text(if (emailSent) "Готово" else "Отмена")
            }
        }
    )
}

@Composable
private fun FeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    FrostedGlassSurface(
        shape = RoundedCornerShape(20.dp),
        alpha = 0.72f,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
