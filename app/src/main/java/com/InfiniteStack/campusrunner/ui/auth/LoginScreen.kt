package com.InfiniteStack.campusrunner.ui.auth

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.InfiniteStack.campusrunner.BuildConfig
import com.InfiniteStack.campusrunner.data.repository.AuthRepository
import com.InfiniteStack.campusrunner.ui.components.*
import com.InfiniteStack.campusrunner.ui.theme.*
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LoginViewModel(private val authRepository: AuthRepository) : ViewModel() {
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun setErrorMessage(message: String?) {
        _errorMessage.value = message
    }

    fun customLogin(email: String, pass: String, onLoggedIn: () -> Unit) {
        if (email.isBlank() || pass.isBlank()) {
            _errorMessage.value = "Please enter both email and password"
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            val result = authRepository.customLogin(email.trim(), pass)
            _isLoading.value = false
            if (result.isSuccess) {
                onLoggedIn()
            } else {
                _errorMessage.value = result.exceptionOrNull()?.message ?: "Login failed"
            }
        }
    }

    fun customSignup(name: String, email: String, pass: String, phone: String, onLoggedIn: () -> Unit) {
        if (name.isBlank() || email.isBlank() || pass.isBlank()) {
            _errorMessage.value = "Name, email, and password are required"
            return
        }
        if (pass.length < 6) {
            _errorMessage.value = "Password must be at least 6 characters"
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            val result = authRepository.customSignup(
                name.trim(),
                email.trim(),
                pass,
                phone.trim().ifEmpty { null }
            )
            _isLoading.value = false
            if (result.isSuccess) {
                onLoggedIn()
            } else {
                _errorMessage.value = result.exceptionOrNull()?.message ?: "Signup failed"
            }
        }
    }

    fun googleLogin(idToken: String, onLoggedIn: () -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            val result = authRepository.googleLogin(idToken)
            _isLoading.value = false
            if (result.isSuccess) {
                onLoggedIn()
            } else {
                _errorMessage.value = result.exceptionOrNull()?.message ?: "Google login failed"
            }
        }
    }

    class Factory(private val authRepository: AuthRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(LoginViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return LoginViewModel(authRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}

@Composable
fun LoginScreen(
    authRepository: AuthRepository,
    onLoggedIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel: LoginViewModel = viewModel(factory = LoginViewModel.Factory(authRepository))
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    var isSignUpTab by remember { mutableStateOf(false) }

    // Form fields
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isPasswordVisible by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .neoDotBackground()
    ) {
        // Upper Header Block (Matching Image 2)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(310.dp)
                .background(NeoYellow)
                .drawBehind {
                    drawLine(
                        color = NeoBorder,
                        start = Offset(0f, size.height),
                        end = Offset(size.width, size.height),
                        strokeWidth = 3.dp.toPx()
                    )
                }
        ) {
            // Dotted route line background graphic
            Canvas(modifier = Modifier.fillMaxSize()) {
                val path = Path().apply {
                    moveTo(0f, size.height * 0.85f)
                    cubicTo(
                        size.width * 0.35f, size.height * 0.7f,
                        size.width * 0.45f, size.height * 0.95f,
                        size.width * 0.85f, size.height * 0.3f
                    )
                }
                drawPath(
                    path = path,
                    color = NeoDarkNavy,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = 4.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 10.dp.toPx()), 0f)
                    )
                )

                // Blue Node Circle
                val blueNodeCenter = Offset(size.width * 0.32f, size.height * 0.79f)
                drawCircle(color = NeoDarkNavy, radius = 15.dp.toPx(), center = blueNodeCenter)
                drawCircle(color = NeoBlue, radius = 11.dp.toPx(), center = blueNodeCenter)

                // Red Target Circle
                val redNodeCenter = Offset(size.width * 0.85f, size.height * 0.3f)
                drawCircle(color = Color(0xFFFF5232), radius = 16.dp.toPx(), center = redNodeCenter)
                drawCircle(color = NeoDarkNavy, radius = 16.dp.toPx(), center = redNodeCenter, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx()))
                drawCircle(color = NeoDarkNavy, radius = 5.dp.toPx(), center = redNodeCenter)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Tilted Banner Top Right (Image 2)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    NeoStamp(text = "STUDENTS HELPING STUDENTS", rotationDegrees = -6f)
                }

                // Stacked Title: campus runner (Image 2)
                Column {
                    Text(
                        text = "campus",
                        fontSize = 54.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = NeoDarkNavy,
                        lineHeight = 48.sp,
                        letterSpacing = (-1.5).sp
                    )
                    Text(
                        text = "runner",
                        fontSize = 54.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = NeoDarkNavy,
                        lineHeight = 48.sp,
                        letterSpacing = (-1.5).sp
                    )
                }
            }
        }

        // Lower Form Block (Matching Image 2)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 24.dp)
        ) {
            Text(
                text = if (isSignUpTab) "Join the campus network!" else "Too busy to shop? Hop in.",
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = NeoDarkNavy,
                letterSpacing = (-0.5).sp
            )

            Spacer(modifier = Modifier.height(18.dp))

            if (errorMessage != null) {
                ErrorBanner(
                    message = errorMessage!!,
                    onDismiss = { viewModel.setErrorMessage(null) }
                )
                Spacer(modifier = Modifier.height(14.dp))
            }

            if (isSignUpTab) {
                Text("Full Name", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = NeoDarkNavy)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("e.g. Varun Joshi", color = NeoDarkNavy.copy(alpha = 0.4f)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = NeoDarkNavy,
                        unfocusedTextColor = NeoDarkNavy,
                        cursorColor = NeoDarkNavy,
                        focusedPlaceholderColor = NeoDarkNavy.copy(alpha = 0.4f),
                        unfocusedPlaceholderColor = NeoDarkNavy.copy(alpha = 0.4f),
                        focusedBorderColor = NeoBorder,
                        unfocusedBorderColor = NeoBorder,
                        focusedContainerColor = NeoWhite,
                        unfocusedContainerColor = NeoWhite
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))
            }

            Text("College email", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = NeoDarkNavy)
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                placeholder = { Text("varun@campus.edu", color = NeoDarkNavy.copy(alpha = 0.4f)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = NeoDarkNavy,
                    unfocusedTextColor = NeoDarkNavy,
                    cursorColor = NeoDarkNavy,
                    focusedPlaceholderColor = NeoDarkNavy.copy(alpha = 0.4f),
                    unfocusedPlaceholderColor = NeoDarkNavy.copy(alpha = 0.4f),
                    focusedBorderColor = NeoBorder,
                    unfocusedBorderColor = NeoBorder,
                    focusedContainerColor = NeoWhite,
                    unfocusedContainerColor = NeoWhite
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (isSignUpTab) {
                Text("Phone (Optional)", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = NeoDarkNavy)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    placeholder = { Text("+91 98765 43210", color = NeoDarkNavy.copy(alpha = 0.4f)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = NeoDarkNavy,
                        unfocusedTextColor = NeoDarkNavy,
                        cursorColor = NeoDarkNavy,
                        focusedPlaceholderColor = NeoDarkNavy.copy(alpha = 0.4f),
                        unfocusedPlaceholderColor = NeoDarkNavy.copy(alpha = 0.4f),
                        focusedBorderColor = NeoBorder,
                        unfocusedBorderColor = NeoBorder,
                        focusedContainerColor = NeoWhite,
                        unfocusedContainerColor = NeoWhite
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))
            }

            Text("Password", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = NeoDarkNavy)
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                placeholder = { Text("••••••••••", color = NeoDarkNavy.copy(alpha = 0.4f)) },
                trailingIcon = {
                    IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                        Icon(
                            imageVector = if (isPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = if (isPasswordVisible) "Hide password" else "Show password",
                            tint = NeoDarkNavy
                        )
                    }
                },
                singleLine = true,
                visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    focusManager.clearFocus()
                    if (isSignUpTab) {
                        viewModel.customSignup(name, email, password, phone, onLoggedIn)
                    } else {
                        viewModel.customLogin(email, password, onLoggedIn)
                    }
                }),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = NeoDarkNavy,
                    unfocusedTextColor = NeoDarkNavy,
                    cursorColor = NeoDarkNavy,
                    focusedPlaceholderColor = NeoDarkNavy.copy(alpha = 0.4f),
                    unfocusedPlaceholderColor = NeoDarkNavy.copy(alpha = 0.4f),
                    focusedBorderColor = NeoBorder,
                    unfocusedBorderColor = NeoBorder,
                    focusedContainerColor = NeoWhite,
                    unfocusedContainerColor = NeoWhite
                )
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Log in Button (Image 2 - Solid Blue with hard shadow)
            NeoButton(
                onClick = {
                    focusManager.clearFocus()
                    if (isSignUpTab) {
                        viewModel.customSignup(name, email, password, phone, onLoggedIn)
                    } else {
                        viewModel.customLogin(email, password, onLoggedIn)
                    }
                },
                containerColor = NeoBlue,
                contentColor = Color.White,
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White)
                } else {
                    Text(
                        text = if (isSignUpTab) "Create account" else "Log in",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Continue with Google Button (Image 2 - White with hard shadow)
            NeoButton(
                onClick = {
                    coroutineScope.launch {
                        try {
                            val credentialManager = CredentialManager.create(context)
                            val googleIdOption = GetGoogleIdOption.Builder()
                                .setServerClientId(BuildConfig.GOOGLE_WEB_CLIENT_ID)
                                .setFilterByAuthorizedAccounts(false)
                                .build()

                            val request = GetCredentialRequest.Builder()
                                .addCredentialOption(googleIdOption)
                                .build()

                            val result = credentialManager.getCredential(context, request)
                            val credential = result.credential
                            if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                                val idToken = googleIdTokenCredential.idToken
                                viewModel.googleLogin(idToken, onLoggedIn)
                            } else {
                                viewModel.setErrorMessage("Unexpected credential type")
                            }
                        } catch (e: Exception) {
                            viewModel.setErrorMessage("Google Sign-In: ${e.localizedMessage}")
                        }
                    }
                },
                containerColor = NeoWhite,
                contentColor = NeoDarkNavy,
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Continue with Google",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = NeoDarkNavy
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Bottom Switch Link (Image 2)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isSignUpTab) "Already have an account? " else "New here? ",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = NeoDarkNavy
                )
                Text(
                    text = if (isSignUpTab) "Log in" else "Create an account",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = NeoBlue,
                    modifier = Modifier.clickable {
                        isSignUpTab = !isSignUpTab
                        viewModel.setErrorMessage(null)
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
