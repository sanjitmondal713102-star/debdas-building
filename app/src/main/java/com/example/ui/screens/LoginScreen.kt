package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.CompanySettings
import com.example.ui.components.CompanyLogoBadge
import com.example.ui.components.PinDotsRow
import com.example.ui.components.PinKeypad
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.StatusAbsent
import com.example.ui.viewmodel.AuthUiState
import com.example.ui.viewmodel.PinErrorType

@Composable
fun LoginScreen(
    state: AuthUiState,
    companySettings: CompanySettings,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onRestartSetup: () -> Unit,
    onLanguageChange: (AppLanguage) -> Unit
) {
    val strings = LocalAppStrings.current
    val previewBanner = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_construction_banner)
    } else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NavyDeep)
    ) {
        AsyncImage(
            model = R.drawable.img_construction_banner,
            contentDescription = null,
            placeholder = previewBanner,
            error = previewBanner,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(290.dp)
                .align(Alignment.TopCenter)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(290.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            NavyDeep.copy(alpha = 0.72f),
                            NavyDeep.copy(alpha = 0.88f)
                        )
                    )
                )
        )

        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = OrangeAccent)
            }
            return@Box
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar with language switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = OrangeAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = strings.adminPortal,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
                Surface(
                    onClick = {
                        val next = if (companySettings.language == AppLanguage.BENGALI) {
                            AppLanguage.ENGLISH
                        } else AppLanguage.BENGALI
                        onLanguageChange(next)
                    },
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.18f),
                    modifier = Modifier.testTag("login_language_toggle")
                ) {
                    Text(
                        text = if (companySettings.language == AppLanguage.BENGALI) "EN" else "বাংলা",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }

            // Company Branding Header
            Spacer(modifier = Modifier.height(6.dp))
            CompanyLogoBadge(size = 70.dp)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = companySettings.companyName,
                style = MaterialTheme.typography.titleLarge.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            Text(
                text = companySettings.companyAddress,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = Color.White.copy(alpha = 0.78f)
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 2.dp)
            )
            Spacer(modifier = Modifier.height(18.dp))

            // Elevated White Auth Panel
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.background
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 22.dp)
                        .navigationBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val isSetup = !state.isPinConfigured
                    val heading = when {
                        isSetup && state.isConfirmStep -> strings.confirmNewPin
                        isSetup -> strings.setupPinTitle
                        else -> strings.enterPinToLogin
                    }
                    val subtitle = when {
                        isSetup -> strings.setupPinSubtitle
                        else -> strings.loginSubtitle
                    }
                    val dotsCount = if (isSetup && state.isConfirmStep) {
                        state.confirmPinInput.length
                    } else state.pinInput.length

                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = OrangeAccent,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = heading,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        ),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )

                    Spacer(modifier = Modifier.height(22.dp))
                    PinDotsRow(
                        filledCount = dotsCount,
                        hasError = state.errorType != PinErrorType.NONE
                    )

                    AnimatedVisibility(visible = state.errorType != PinErrorType.NONE) {
                        val errMsg = when (state.errorType) {
                            PinErrorType.WRONG_PIN -> strings.wrongPinError
                            PinErrorType.MISMATCH -> strings.pinMismatchError
                            PinErrorType.INVALID_FORMAT -> strings.pinMustBe4Digits
                            PinErrorType.WRONG_CURRENT_PIN -> strings.currentPinWrong
                            PinErrorType.NONE -> ""
                        }
                        Text(
                            text = errMsg,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = StatusAbsent,
                                fontWeight = FontWeight.SemiBold
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .padding(top = 12.dp)
                                .testTag("login_error_text")
                        )
                    }

                    if (isSetup && state.isConfirmStep) {
                        TextButton(
                            onClick = onRestartSetup,
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Text(strings.back)
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                    PinKeypad(
                        onDigit = onDigit,
                        onBackspace = onBackspace,
                        onClear = onClear
                    )

                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = strings.offlineSecureNote,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
