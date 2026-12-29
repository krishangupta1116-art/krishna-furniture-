package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.ui.components.FurnitureImage
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldBright
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ForestGreenDarkSurface
import com.example.ui.theme.StockOutBg
import com.example.ui.theme.StockOutRed
import com.example.util.AppLanguage
import com.example.util.LocalAppStrings
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val AUTH_TAG = "Auth"

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun resolveWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier(
        "default_web_client_id",
        "string",
        context.packageName
    )
    if (resId == 0) return null
    return context.getString(resId).takeIf { it.isNotBlank() }
}

private suspend fun signInWithGoogleIdToken(idToken: String) {
    val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
    Firebase.auth.signInWithCredential(firebaseCredential).await()
}

suspend fun attemptAutoSignIn(context: Context): Boolean {
    val activity = context.findActivity() ?: return false
    if (FirebaseApp.getApps(context).isEmpty()) return false
    if (runCatching { Firebase.auth.currentUser }.getOrNull() != null) return true
    val clientId = resolveWebClientId(context) ?: return false
    return try {
        val credentialManager = CredentialManager.create(context)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setServerClientId(clientId)
            .setFilterByAuthorizedAccounts(true)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()
        val response = credentialManager.getCredential(activity, request)
        val credential = response.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
            signInWithGoogleIdToken(token)
            true
        } else {
            false
        }
    } catch (_: NoCredentialException) {
        false
    } catch (_: GetCredentialCancellationException) {
        Log.w(AUTH_TAG, "Auto sign-in cancelled by user")
        false
    } catch (e: CancellationException) {
        throw e
    } catch (e: GetCredentialException) {
        Log.w(AUTH_TAG, "Auto sign-in unavailable: ${e.message}")
        false
    } catch (e: Exception) {
        Log.e(AUTH_TAG, "Auto sign-in failed", e)
        false
    }
}

suspend fun onGoogleSignInClicked(
    context: Context,
    onCancelled: () -> Unit,
    onError: (String) -> Unit
): Boolean {
    val activity = context.findActivity()
    if (activity == null) {
        onError("Unable to open Google Sign-In screen.")
        return false
    }
    val clientId = resolveWebClientId(context)
    if (clientId == null) {
        onError("Google Sign-In config (google-services.json) is missing in this build.")
        return false
    }
    return try {
        val credentialManager = CredentialManager.create(context)
        val signInOption = GetSignInWithGoogleOption.Builder(
            serverClientId = clientId
        ).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()
        val response = credentialManager.getCredential(activity, request)
        val credential = response.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
            signInWithGoogleIdToken(token)
            true
        } else {
            onError("Unsupported Google credential returned.")
            false
        }
    } catch (e: GetCredentialCancellationException) {
        Log.w(AUTH_TAG, "Google sign-in cancelled by user", e)
        onCancelled()
        false
    } catch (e: CancellationException) {
        throw e
    } catch (e: GetCredentialException) {
        Log.e(AUTH_TAG, "Google sign-in credential error", e)
        onError(e.localizedMessage ?: "Google Sign-In failed. Please try again.")
        false
    } catch (e: Exception) {
        Log.e(AUTH_TAG, "Google sign-in failed", e)
        onError(e.localizedMessage ?: "Google Sign-In failed. Please try again.")
        false
    }
}

suspend fun signOutFromCloud(context: Context) {
    withContext(NonCancellable) {
        try {
            val credentialManager = CredentialManager.create(context)
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
            Log.w(AUTH_TAG, "Could not clear credential state", e)
        }
        if (FirebaseApp.getApps(context).isNotEmpty()) {
            runCatching { Firebase.auth.signOut() }
        }
    }
}

@Composable
fun AuthScreen(
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onSignedIn: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isCheckingAuto by remember { mutableStateOf(false) }
    var isSigningIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        // Yield until the first frame has rendered cleanly so SurfaceSyncGroup never stalls.
        withFrameNanos { }
        delay(350)
        isCheckingAuto = true
        val ok = attemptAutoSignIn(context)
        isCheckingAuto = false
        if (ok) onSignedIn()
    }

    Box(modifier = Modifier.fillMaxSize().background(ForestGreenDarkSurface)) {
        FurnitureImage(
            uri = "res:img_hero_showroom",
            contentDescription = strings.appName,
            modifier = Modifier.fillMaxSize(),
            fallbackColor = ForestGreenDarkSurface
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to ForestGreenDarkSurface.copy(alpha = 0.65f),
                            0.45f to ForestGreen.copy(alpha = 0.85f),
                            1.0f to ForestGreenDarkSurface.copy(alpha = 0.98f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, AntiqueGoldBright.copy(alpha = 0.5f))
                ) {
                    TextButton(
                        onClick = {
                            val next = if (language == AppLanguage.HINDI) {
                                AppLanguage.ENGLISH
                            } else {
                                AppLanguage.HINDI
                            }
                            onLanguageChange(next)
                        },
                        modifier = Modifier.testTag("auth_language_toggle")
                    ) {
                        Icon(
                            Icons.Default.Language,
                            contentDescription = null,
                            tint = AntiqueGoldBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (language == AppLanguage.HINDI) "English" else "हिंदी",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    border = BorderStroke(2.dp, AntiqueGoldBright),
                    color = ForestGreen,
                    modifier = Modifier.size(92.dp)
                ) {
                    FurnitureImage(
                        uri = "res:ic_kf_logo_fg",
                        contentDescription = strings.appName,
                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                        fallbackColor = ForestGreen
                    )
                }

                Text(
                    text = strings.appName,
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = strings.cloudSignInTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = AntiqueGoldBright,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = strings.cloudSignInSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.86f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                Spacer(Modifier.height(6.dp))

                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.1f)),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AuthBenefitRow(
                            icon = Icons.Default.CloudDone,
                            text = if (language == AppLanguage.HINDI) {
                                "बिल, स्टॉक, ग्राहक और AI डिजाइन सुरक्षित क्लाउड में बैकअप"
                            } else {
                                "Automatic cloud backup for bills, stock, customers & designs"
                            }
                        )
                        AuthBenefitRow(
                            icon = Icons.Default.PhoneAndroid,
                            text = if (language == AppLanguage.HINDI) {
                                "नए फोन में वही Google अकाउंट खोलें और पूरा डेटा पाएं"
                            } else {
                                "Sign in on any new phone to restore your complete shop data"
                            }
                        )
                        AuthBenefitRow(
                            icon = Icons.Default.Lock,
                            text = if (language == AppLanguage.HINDI) {
                                "आपका डेटा केवल आपके Google अकाउंट के लिए निजी है"
                            } else {
                                "Private and isolated strictly to your Google account"
                            }
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (errorMessage != null) {
                    Surface(
                        color = StockOutBg,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage.orEmpty(),
                            color = StockOutRed,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Button(
                    onClick = {
                        if (isSigningIn) return@Button
                        errorMessage = null
                        isSigningIn = true
                        scope.launch {
                            val ok = onGoogleSignInClicked(
                                context = context,
                                onCancelled = {
                                    errorMessage = null
                                },
                                onError = { msg ->
                                    errorMessage = msg
                                }
                            )
                            isSigningIn = false
                            if (ok) onSignedIn()
                        }
                    },
                    enabled = !isSigningIn,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = ForestGreen
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("google_sign_in_button")
                ) {
                    if (isSigningIn || isCheckingAuto) {
                        CircularProgressIndicator(
                            color = ForestGreen,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = if (isCheckingAuto) strings.cloudCheckingAccount else strings.cloudSigningIn,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = AntiqueGold,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = strings.signInWithGoogle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Text(
                    text = if (language == AppLanguage.HINDI) {
                        "ऑफलाइन होने पर भी डेटा फोन में सुरक्षित रहेगा और इंटरनेट आते ही बैकअप हो जाएगा।"
                    } else {
                        "Works offline too — data stays saved locally and syncs when you reconnect."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun AuthBenefitRow(icon: ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = AntiqueGoldBright.copy(alpha = 0.18f),
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = AntiqueGoldBright,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.92f),
            modifier = Modifier.weight(1f)
        )
    }
}
