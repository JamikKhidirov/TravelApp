 package com.example.khlink.feature.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.khlink.core.designsystem.components.GradientButton
import com.example.khlink.core.designsystem.components.GradientHeader
import com.example.khlink.core.designsystem.components.KhSegmentedControl
import com.example.khlink.core.designsystem.components.KhErrorBanner
import com.example.khlink.core.designsystem.components.LinkText
import com.example.khlink.core.designsystem.theme.KhLinkGradients
import com.example.khlink.core.domain.usecase.ForgotPasswordUseCase
import com.example.khlink.feature.auth.components.AuthModeSwitch
import com.example.khlink.feature.auth.components.ForgotPasswordDialog
import com.example.khlink.feature.auth.components.KhAuthField
import com.example.khlink.feature.auth.components.authFieldColors

 /**
 * Вход и регистрация.
 *
 * Экран намеренно построен как «визитка» приложения: градиентная шапка,
 * крупный бренд, пружинное появление карточки и плавная смена режимов.
 */
@Composable
fun AuthScreen(
    onAuthorized: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var revealed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        revealed = true
    }
    LaunchedEffect(state.isSuccess) {
        if (state.isSuccess) onAuthorized()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Верхняя градиентная подложка — задаёт настроение всему экрану.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(322.dp)
        ) {
            GradientHeader(
                modifier = Modifier.fillMaxSize(),
                gradient = KhLinkGradients.aurora,
                shape = RoundedCornerShape(bottomStart = 42.dp, bottomEnd = 42.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .background(Color.White.copy(alpha = 0.17f), RoundedCornerShape(15.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Forum,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(25.dp)
                            )
                        }
                        Spacer(Modifier.size(12.dp))
                        Text(
                            text = "khLink",
                            color = Color.White,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Column {
                        Text(
                            text = if (state.mode == AuthMode.LOGIN) {
                                "С возвращением"
                            } else {
                                "Создайте аккаунт"
                            },
                            color = Color.White,
                            style = MaterialTheme.typography.displaySmall
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (state.mode == AuthMode.LOGIN) {
                                "Продолжайте общение там, где остановились."
                            } else {
                                "Пара шагов - и вы в khLink."
                            },
                            color = Color.White.copy(alpha = 0.82f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(Modifier.height(30.dp))
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(top = 274.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedVisibility(
                visible = revealed,
                enter = fadeIn(tween(420)) +
                    slideInVertically(tween(520)) { it / 7 }
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(30.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    shadowElevation = 14.dp
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        if (state.twoFactorRequired) {
                            Text(
                                text = "Двухфакторная аутентификация",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Введите код из приложения-аутентификатора или из письма.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(16.dp))
                            KhAuthField(
                                value = state.twoFactorCode,
                                onValueChange = viewModel::onTwoFactorCodeChange,
                                label = "Код подтверждения",
                                icon = Icons.Default.Lock,
                                keyboardType = KeyboardType.Number
                            )
                            Spacer(Modifier.height(10.dp))
                            KhErrorBanner(message = state.error.orEmpty())
                            Spacer(Modifier.height(8.dp))
                            GradientButton(
                                text = "Подтвердить",
                                onClick = viewModel::submit,
                                loading = state.isLoading
                            )
                            Spacer(Modifier.height(10.dp))
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                LinkText(
                                    text = "Назад ко входу",
                                    onClick = viewModel::cancelTwoFactor
                                )
                            }
                        } else {
                            KhSegmentedControl(
                                options = listOf(
                                    AuthMode.LOGIN to "Вход",
                                    AuthMode.REGISTER to "Регистрация"
                                ),
                                selected = state.mode,
                                onSelect = viewModel::setMode
                            )

                            Spacer(Modifier.height(18.dp))

                            AnimatedVisibility(
                                visible = state.mode == AuthMode.REGISTER,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Column {
                                    KhAuthField(
                                        value = state.username,
                                        onValueChange = viewModel::onUsernameChange,
                                        label = "Username",
                                        icon = Icons.Default.AlternateEmail,
                                        keyboardType = KeyboardType.Text
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    KhAuthField(
                                        value = state.phone,
                                        onValueChange = viewModel::onPhoneChange,
                                        label = "Телефон (необязательно)",
                                        icon = Icons.Default.Phone,
                                        keyboardType = KeyboardType.Phone
                                    )
                                    Spacer(Modifier.height(12.dp))
                                }
                            }

                            KhAuthField(
                                value = state.email,
                                onValueChange = viewModel::onEmailChange,
                                label = "Email",
                                icon = Icons.Default.Email,
                                keyboardType = KeyboardType.Email
                            )

                            Spacer(Modifier.height(12.dp))

                            OutlinedTextField(
                                value = state.password,
                                onValueChange = viewModel::onPasswordChange,
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Пароль") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                trailingIcon = {
                                    IconButton(onClick = viewModel::togglePasswordVisibility) {
                                        Icon(
                                            imageVector = if (state.isPasswordVisible) {
                                                Icons.Default.VisibilityOff
                                            } else {
                                                Icons.Default.Visibility
                                            },
                                            contentDescription = if (state.isPasswordVisible) {
                                                "Скрыть пароль"
                                            } else {
                                                "Показать пароль"
                                            },
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                textStyle = MaterialTheme.typography.bodyMedium,
                                visualTransformation = if (state.isPasswordVisible) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = { viewModel.submit() }
                                ),
                                colors = authFieldColors()
                            )

                            Spacer(Modifier.height(10.dp))

                            KhErrorBanner(message = state.error.orEmpty())

                            Spacer(Modifier.height(8.dp))

                            GradientButton(
                                text = if (state.mode == AuthMode.LOGIN) "Войти" else "Создать аккаунт",
                                onClick = viewModel::submit,
                                loading = state.isLoading
                            )

                            Spacer(Modifier.height(10.dp))

                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                if (state.mode == AuthMode.LOGIN) {
                                    LinkText(
                                        text = "Забыли пароль?",
                                        onClick = viewModel::openForgotDialog
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            AuthModeSwitch(
                mode = state.mode,
                onSwitch = viewModel::setMode
            )

            Spacer(Modifier.height(14.dp))

            Text(
                text = "Продолжая, вы соглашаетесь с правилами сервиса\nи политикой конфиденциальности khLink.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }

    if (state.forgotDialogVisible) {
        ForgotPasswordDialog(
            email = state.forgotEmail,
            loading = state.forgotLoading,
            message = state.forgotMessage,
            onEmailChange = viewModel::onForgotEmailChange,
            onSend = viewModel::sendForgotPassword,
            onDismiss = viewModel::closeForgotDialog
        )
    }
}




 @Preview(
     name = "Auth — Вход",
     showBackground = true,
     showSystemUi = true,
     locale = "ru",
     device = "id:pixel_7"
 )
 @Composable
 private fun AuthScreenLoginPreview() {
     // Создаём фейковый ViewModel для превью, чтобы не зависеть от Hilt
     val fakeViewModel = FakeAuthViewModel(
         initialState = AuthUiState(
             mode = AuthMode.LOGIN,
             email = "user@example.com",
             password = "password123"
         )
     )
     MaterialTheme {
         AuthScreen(
             onAuthorized = {},
             viewModel = fakeViewModel
         )
     }
 }

 @Preview(
     name = "Auth — Регистрация",
     showBackground = true,
     showSystemUi = true,
     locale = "ru",
     device = "id:pixel_7"
 )
 @Composable
 private fun AuthScreenRegisterPreview() {
     val fakeViewModel = FakeAuthViewModel(
         initialState = AuthUiState(
             mode = AuthMode.REGISTER,
             username = "newuser",
             phone = "+7 999 123-45-67",
             email = "new@example.com",
             password = "password123"
         )
     )
     MaterialTheme {
         AuthScreen(
             onAuthorized = {},
             viewModel = fakeViewModel
         )
     }
 }

 @Preview(
     name = "Auth — 2FA",
     showBackground = true,
     showSystemUi = true,
     locale = "ru",
     device = "id:pixel_7"
 )
 @Composable
 private fun AuthScreenTwoFactorPreview() {
     val fakeViewModel = FakeAuthViewModel(
         initialState = AuthUiState(
             mode = AuthMode.LOGIN,
             twoFactorRequired = true,
             twoFactorCode = "123456"
         )
     )
     MaterialTheme {
         AuthScreen(
             onAuthorized = {},
             viewModel = fakeViewModel
         )
     }
 }

 @Composable
 private fun FakeAuthViewModel(
     initialState: AuthUiState
 ): AuthViewModel {

     error(
         "Замените FakeAuthViewModel на реальный способ создания " +
                 "AuthViewModel в превью. См. комментарий ниже."
     )
 }