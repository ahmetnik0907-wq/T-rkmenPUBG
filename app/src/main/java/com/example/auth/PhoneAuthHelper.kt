package com.example.auth

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private const val PHONE_AUTH_TAG = "PhoneAuth"
private val E164_REGEX = Regex("^\\+[1-9]\\d{7,14}$")

fun normalizePhoneNumber(raw: String): String {
    val compact = raw.trim().replace(Regex("[\\s\\-()]"), "")
    val normalized = when {
        compact.startsWith("+") -> "+" + compact.drop(1).filter { it.isDigit() }
        compact.startsWith("00") -> "+" + compact.drop(2).filter { it.isDigit() }
        compact.length == 8 && compact.startsWith("6") && compact.all { it.isDigit() } -> "+993$compact"
        compact.all { it.isDigit() } && compact.length >= 10 -> "+$compact"
        else -> compact
    }
    return normalized
}

fun isValidE164Phone(phone: String): Boolean = E164_REGEX.matches(phone)

fun startPhoneVerification(
    context: Context,
    rawPhoneNumber: String,
    resendToken: PhoneAuthProvider.ForceResendingToken?,
    scope: CoroutineScope,
    onCodeSent: (verificationId: String, token: PhoneAuthProvider.ForceResendingToken, formattedPhone: String) -> Unit,
    onAuthSuccess: () -> Unit,
    onError: (String) -> Unit,
) {
    val activity = context.findActivity() ?: run {
        onError("Telefon tassyklama penjiresini açyp bolmady.")
        return
    }
    val formattedPhone = normalizePhoneNumber(rawPhoneNumber)
    if (!isValidE164Phone(formattedPhone)) {
        onError("Dogry halkara belgisi giriziň (Mysal: +99365123456).")
        return
    }

    val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
            signInWithPhoneCredential(
                credential = credential,
                scope = scope,
                onSuccess = onAuthSuccess,
                onError = onError,
            )
        }

        override fun onVerificationFailed(e: FirebaseException) {
            Log.e(PHONE_AUTH_TAG, "Phone verification failed", e)
            onError(mapPhoneAuthError(e))
        }

        override fun onCodeSent(
            verificationId: String,
            token: PhoneAuthProvider.ForceResendingToken,
        ) {
            onCodeSent(verificationId, token, formattedPhone)
        }
    }

    val builder = PhoneAuthOptions.newBuilder(Firebase.auth)
        .setPhoneNumber(formattedPhone)
        .setTimeout(60L, TimeUnit.SECONDS)
        .setActivity(activity)
        .setCallbacks(callbacks)

    if (resendToken != null) {
        builder.setForceResendingToken(resendToken)
    }

    PhoneAuthProvider.verifyPhoneNumber(builder.build())
}

fun verifySmsCodeAndSignIn(
    verificationId: String,
    smsCode: String,
    scope: CoroutineScope,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
) {
    val cleanedCode = smsCode.trim().filter { it.isDigit() }
    if (cleanedCode.length < 6) {
        onError("6 belgili SMS koduny doly giriziň.")
        return
    }
    val credential = PhoneAuthProvider.getCredential(verificationId, cleanedCode)
    signInWithPhoneCredential(
        credential = credential,
        scope = scope,
        onSuccess = onSuccess,
        onError = onError,
    )
}

fun signInWithPhoneCredential(
    credential: PhoneAuthCredential,
    scope: CoroutineScope,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
) {
    scope.launch {
        try {
            Firebase.auth.signInWithCredential(credential).await()
            onSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(PHONE_AUTH_TAG, "signInWithCredential failed", e)
            onError(mapPhoneAuthError(e))
        }
    }
}

private fun mapPhoneAuthError(e: Exception): String {
    val authCode = (e as? FirebaseAuthException)?.errorCode.orEmpty()
    val rawMessage = e.localizedMessage.orEmpty()
    return when {
        authCode == "ERROR_OPERATION_NOT_ALLOWED" ||
            rawMessage.contains("OPERATION_NOT_ALLOWED", ignoreCase = true) ||
            rawMessage.contains("not enabled", ignoreCase = true) ->
            "Telefon bilen giriş Firebase Console-da heniz açylmadyk (Authentication → Phone). Häzirlikçe Google bilen girip bilersiňiz."
        authCode == "ERROR_INVALID_VERIFICATION_CODE" ->
            "SMS kody nädogry. Kody täzeden barlap giriziň."
        authCode == "ERROR_SESSION_EXPIRED" ->
            "SMS kodynyň wagty gutardy. Täze kod ugradyň."
        authCode == "ERROR_QUOTA_EXCEEDED" ||
            e is FirebaseTooManyRequestsException ->
            "SMS ugratma çäginden aşyldy ýa-da köp synanyşyk edildi. Biraz garaşyp täzeden synanyşyň."
        e is FirebaseAuthInvalidCredentialsException ||
            authCode == "ERROR_INVALID_PHONE_NUMBER" ->
            "Telefon belgisi nädogry. Halkara kody bilen giriziň (Mysal: +99365123456)."
        rawMessage.contains("BILLING_NOT_ENABLED", ignoreCase = true) ->
            "SMS ugratmak üçin Firebase taslamasynda töleg meýilnamasy ýa-da synag belgisi gerek. Google bilen girip bilersiňiz."
        else -> rawMessage.ifBlank { "Telefon tassyklamasy amala aşyrylmady." }
    }
}
