package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ShopProfile
import com.example.ui.components.FurnitureImage
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.SoftGoldWash
import com.example.ui.theme.WarmCream
import com.example.util.AppLanguage
import com.example.util.ExportUtils
import com.example.util.LocalAppStrings
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val scale = remember { Animatable(0.85f) }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        scale.animateTo(1f, animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessLow))
        delay(800)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF102A1D), ForestGreen, Color(0xFF102A1D))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.scale(scale.value)
        ) {
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .clip(CircleShape)
                    .border(2.dp, AntiqueGold, CircleShape)
            ) {
                FurnitureImage(
                    uri = "res:ic_kf_logo_fg",
                    contentDescription = "Krishna Furniture",
                    modifier = Modifier.fillMaxSize(),
                    fallbackColor = ForestGreen
                )
            }
            Spacer(Modifier.height(22.dp))
            Text(
                text = "Krishna Furniture",
                style = MaterialTheme.typography.displaySmall,
                color = WarmCream
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "कृष्णा फर्नीचर · बीदासर",
                style = MaterialTheme.typography.titleMedium,
                color = AntiqueGold
            )
        }
    }
}

@Composable
fun WelcomeScreen(
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onGetStarted: () -> Unit
) {
    val strings = LocalAppStrings.current
    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed showroom hero photo
        FurnitureImage(
            uri = "res:img_hero_showroom",
            contentDescription = "Krishna Furniture Showroom",
            modifier = Modifier.fillMaxSize()
        )
        // Rich dark gradient scrim for crisp legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.25f),
                        0.45f to ForestGreen.copy(alpha = 0.35f),
                        0.75f to ForestGreen.copy(alpha = 0.90f),
                        1.0f to Color(0xFF0E2419)
                    )
                )
        )

        // Language toggle top-right
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AppLanguage.entries.forEach { lang ->
                val active = lang == language
                Surface(
                    onClick = { onLanguageChange(lang) },
                    color = if (active) AntiqueGold else Color.Black.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = lang.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Bottom content card
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = AntiqueGold.copy(alpha = 0.22f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, AntiqueGold)
            ) {
                Text(
                    text = "EST. BIDASAR · RAJASTHAN",
                    style = MaterialTheme.typography.labelSmall,
                    color = SoftGoldWash,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }

            Text(
                text = strings.appName,
                style = MaterialTheme.typography.displaySmall,
                color = Color.White
            )
            Text(
                text = strings.welcomeTagline,
                style = MaterialTheme.typography.titleLarge,
                color = AntiqueGold
            )
            Text(
                text = strings.welcomeSubtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = WarmCream.copy(alpha = 0.88f)
            )

            Spacer(Modifier.height(10.dp))

            Button(
                onClick = onGetStarted,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AntiqueGold,
                    contentColor = Color(0xFF13291D)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("welcome_get_started_button")
            ) {
                Text(
                    text = strings.getStarted,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
        }
    }
}

@Composable
fun ShopSetupScreen(
    initialProfile: ShopProfile,
    onSave: (ShopProfile) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var shopName by remember(initialProfile) { mutableStateOf(initialProfile.shopName.ifBlank { "Krishna Furniture" }) }
    var ownerName by remember(initialProfile) { mutableStateOf(initialProfile.ownerName) }
    var phone by remember(initialProfile) { mutableStateOf(initialProfile.phone) }
    var address by remember(initialProfile) { mutableStateOf(initialProfile.address.ifBlank { "Patwar Ghar Ke Pass" }) }
    var city by remember(initialProfile) { mutableStateOf(initialProfile.city.ifBlank { "Bidasar" }) }
    var logoUri by remember(initialProfile) { mutableStateOf(initialProfile.logoUri) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            ExportUtils.saveImageUriLocally(context, uri)?.let { saved ->
                logoUri = saved
            }
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ForestGreen,
        focusedLabelColor = ForestGreen,
        cursorColor = ForestGreen
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = strings.shopSetupTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = ForestGreen
        )
        Text(
            text = strings.shopSetupSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Optional Logo picker card
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(ForestGreen),
                    contentAlignment = Alignment.Center
                ) {
                    if (logoUri.isNotBlank()) {
                        FurnitureImage(
                            uri = logoUri,
                            contentDescription = "Shop Logo",
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        FurnitureImage(
                            uri = "res:ic_kf_logo_fg",
                            contentDescription = "Default logo",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.shopLogoLabel, style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.pickLogo)
                    }
                }
            }
        }

        OutlinedTextField(
            value = shopName,
            onValueChange = { shopName = it; errorMsg = null },
            label = { Text(strings.shopNameLabel) },
            leadingIcon = { Icon(Icons.Default.Storefront, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("setup_shop_name_input")
        )

        OutlinedTextField(
            value = ownerName,
            onValueChange = { ownerName = it },
            label = { Text(strings.ownerNameLabel) },
            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text(strings.mobileLabel) },
            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            label = { Text(strings.addressLabel) },
            leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = city,
            onValueChange = { city = it },
            label = { Text(strings.cityLabel) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )

        if (errorMsg != null) {
            Text(
                text = errorMsg.orEmpty(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(6.dp))

        Button(
            onClick = {
                if (shopName.isBlank()) {
                    errorMsg = "Shop name is required / दुकान का नाम जरूरी है"
                    return@Button
                }
                onSave(
                    initialProfile.copy(
                        shopName = shopName.trim(),
                        ownerName = ownerName.trim().ifBlank { "Owner" },
                        phone = phone.trim(),
                        address = address.trim(),
                        city = city.trim(),
                        logoUri = logoUri,
                        isOnboardingDone = true
                    )
                )
            },
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("setup_save_button")
        ) {
            Text(strings.startManaging, style = MaterialTheme.typography.titleMedium)
        }
    }
}
