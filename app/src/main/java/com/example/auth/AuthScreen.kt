package com.example.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlacierCyan
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RoyaleGold
import com.example.ui.theme.RoyaleGoldBright
import com.google.firebase.auth.PhoneAuthProvider

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isGoogleLoading by remember { mutableStateOf(false) }
    var isPhoneLoading by remember { mutableStateOf(false) }
    var isCheckingAutoSignIn by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var phoneInput by remember { mutableStateOf("") }
    var sentPhoneNumber by remember { mutableStateOf("") }
    var smsCodeInput by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }

    val anyBusy = isGoogleLoading || isPhoneLoading || isCheckingAutoSignIn

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isCheckingAutoSignIn = false
                onAuthSuccess()
            },
            onUnauthenticated = {
                isCheckingAutoSignIn = false
            },
            scope = scope,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(RoyaleGold.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.12f),
                        radius = size.width * 0.8f,
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(GlacierCyan.copy(alpha = 0.08f), Color.Transparent),
                        center = Offset(size.width * 0.15f, size.height * 0.85f),
                        radius = size.width * 0.7f,
                    )
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                // Hero Artwork Card with luminous gold border
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .border(
                            width = 1.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    RoyaleGold.copy(alpha = 0.6f),
                                    ObsidianOutline,
                                    GlacierCyan.copy(alpha = 0.4f),
                                )
                            ),
                            shape = RoundedCornerShape(26.dp),
                        ),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_banner),
                        contentDescription = "TürkmenPUBG Witrina Suraty",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        ObsidianBackground.copy(alpha = 0.92f),
                                    )
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.5.dp, RoyaleGold, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_uc_market_icon),
                                contentDescription = "TürkmenPUBG Nyşany",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                            )
                            Text(
                                text = stringResource(R.string.tagline),
                                style = MaterialTheme.typography.bodyMedium,
                                color = RoyaleGoldBright,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "PUBG UC sat, satyn al we obzorlary gör",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Satyjy hökmünde UC paketlerini we ýörite hasap obzorlaryny paýlaşyň, alyjy hökmünde bolsa ygtybarly sargyt beriň.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(16.dp))

                FeatureHighlightRow(
                    icon = Icons.Filled.Bolt,
                    iconTint = RoyaleGold,
                    title = "ID bilen Çalt UC Iberiş",
                    subtitle = "60 UC-den 8100 UC çenli amatly paketler we çalt sargyt yzarlaýjy",
                )
                Spacer(modifier = Modifier.height(10.dp))
                FeatureHighlightRow(
                    icon = Icons.Filled.Storefront,
                    iconTint = GlacierCyan,
                    title = "Giňişleýin Hasap Obzorlary",
                    subtitle = "Dereje, mifik sany, suratlar we saýlama skin bellikleri",
                )
                Spacer(modifier = Modifier.height(10.dp))
                FeatureHighlightRow(
                    icon = Icons.Filled.VerifiedUser,
                    iconTint = EmeraldSuccess,
                    title = "Iki Taraplaýyn Ygtybarly Söwda",
                    subtitle = "Janly söhbet, synlar we ädimme-ädim gowşuryş tassyklamasy",
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (errorMessage != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = errorMessage ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                // Phone Number SMS OTP Sign-In Card
                Surface(
                    color = ObsidianSurface.copy(alpha = 0.96f),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            brush = Brush.horizontalGradient(
                                colors = listOf(GlacierCyan.copy(alpha = 0.45f), ObsidianOutline)
                            ),
                            shape = RoundedCornerShape(20.dp),
                        ),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Phone,
                                contentDescription = null,
                                tint = GlacierCyan,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Telefon Belgisi bilen Giriş",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                        }

                        if (verificationId == null) {
                            OutlinedTextField(
                                value = phoneInput,
                                onValueChange = { if (it.length <= 20) phoneInput = it },
                                label = { Text("Telefon belgisi") },
                                placeholder = { Text("+99365123456") },
                                supportingText = {
                                    Text("Halkara kody bilen giriziň (Mysal: +99365123456)")
                                },
                                leadingIcon = {
                                    Icon(Icons.Filled.Phone, contentDescription = null)
                                },
                                singleLine = true,
                                enabled = !anyBusy,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("phone_number_input"),
                            )

                            OutlinedButton(
                                onClick = {
                                    errorMessage = null
                                    isPhoneLoading = true
                                    startPhoneVerification(
                                        context = context,
                                        rawPhoneNumber = phoneInput,
                                        resendToken = null,
                                        scope = scope,
                                        onCodeSent = { verId, token, formatted ->
                                            isPhoneLoading = false
                                            verificationId = verId
                                            resendToken = token
                                            sentPhoneNumber = formatted
                                            smsCodeInput = ""
                                        },
                                        onAuthSuccess = {
                                            isPhoneLoading = false
                                            onAuthSuccess()
                                        },
                                        onError = { msg ->
                                            isPhoneLoading = false
                                            errorMessage = msg
                                        },
                                    )
                                },
                                enabled = !anyBusy && phoneInput.trim().length >= 8,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("send_phone_code_button"),
                            ) {
                                if (isPhoneLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = GlacierCyan,
                                        strokeWidth = 2.dp,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("SMS kod ugradylýar...")
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Sms,
                                        contentDescription = null,
                                        tint = GlacierCyan,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "SMS Kod Ugrat",
                                        color = GlacierCyan,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "$sentPhoneNumber belgisine 6 belgili SMS kod ugradyldy.",
                                style = MaterialTheme.typography.bodySmall,
                                color = GlacierCyan,
                            )

                            OutlinedTextField(
                                value = smsCodeInput,
                                onValueChange = { updated ->
                                    smsCodeInput = updated.filter { it.isDigit() }.take(6)
                                },
                                label = { Text("SMS Tassyklama Kody") },
                                placeholder = { Text("123456") },
                                leadingIcon = {
                                    Icon(Icons.Filled.Sms, contentDescription = null)
                                },
                                singleLine = true,
                                enabled = !anyBusy,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sms_code_input"),
                            )

                            Button(
                                onClick = {
                                    val verId = verificationId ?: return@Button
                                    errorMessage = null
                                    isPhoneLoading = true
                                    verifySmsCodeAndSignIn(
                                        verificationId = verId,
                                        smsCode = smsCodeInput,
                                        scope = scope,
                                        onSuccess = {
                                            isPhoneLoading = false
                                            onAuthSuccess()
                                        },
                                        onError = { msg ->
                                            isPhoneLoading = false
                                            errorMessage = msg
                                        },
                                    )
                                },
                                enabled = !anyBusy && smsCodeInput.length == 6,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GlacierCyan,
                                    contentColor = ObsidianBackground,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("verify_phone_code_button"),
                            ) {
                                if (isPhoneLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = ObsidianBackground,
                                        strokeWidth = 2.dp,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Tassyklanylýar...", fontWeight = FontWeight.Bold)
                                } else {
                                    Text("Kody Tassykla we Gir", fontWeight = FontWeight.Bold)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                TextButton(
                                    enabled = !anyBusy,
                                    onClick = {
                                        verificationId = null
                                        resendToken = null
                                        smsCodeInput = ""
                                        errorMessage = null
                                    },
                                ) {
                                    Text("Belgini Üýtget")
                                }
                                TextButton(
                                    enabled = !anyBusy,
                                    onClick = {
                                        errorMessage = null
                                        isPhoneLoading = true
                                        startPhoneVerification(
                                            context = context,
                                            rawPhoneNumber = sentPhoneNumber.ifBlank { phoneInput },
                                            resendToken = resendToken,
                                            scope = scope,
                                            onCodeSent = { verId, token, formatted ->
                                                isPhoneLoading = false
                                                verificationId = verId
                                                resendToken = token
                                                sentPhoneNumber = formatted
                                            },
                                            onAuthSuccess = {
                                                isPhoneLoading = false
                                                onAuthSuccess()
                                            },
                                            onError = { msg ->
                                                isPhoneLoading = false
                                                errorMessage = msg
                                            },
                                        )
                                    },
                                ) {
                                    Text("Gaýtadan Ugrat", color = RoyaleGold)
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = ObsidianOutline)
                    Text(
                        text = "ÝA-DA",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f), color = ObsidianOutline)
                }

                Button(
                    onClick = {
                        errorMessage = null
                        isGoogleLoading = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isGoogleLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isGoogleLoading = false
                                errorMessage = msg
                            },
                            scope = scope,
                            onAuthCancelled = {
                                isGoogleLoading = false
                            },
                        )
                    },
                    enabled = !anyBusy,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyaleGold,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("google_sign_in_button"),
                ) {
                    if (isGoogleLoading || isCheckingAutoSignIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.5.dp,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = if (isCheckingAutoSignIn) "Oturym barlanýar..." else "Girilýär...",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Security,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.sign_in_with_google),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureHighlightRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
) {
    Surface(
        color = ObsidianSurface.copy(alpha = 0.92f),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    colors = listOf(iconTint.copy(alpha = 0.35f), ObsidianOutline)
                ),
                shape = RoundedCornerShape(18.dp),
            ),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
