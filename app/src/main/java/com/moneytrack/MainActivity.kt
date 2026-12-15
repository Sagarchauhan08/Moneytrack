package com.moneytrack

import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.moneytrack.data.update.AppReleaseInfo
import com.moneytrack.data.update.AppUpdateChecker
import com.moneytrack.ui.components.GlassBackground
import com.moneytrack.ui.components.GlassButton
import com.moneytrack.ui.components.GlassButtonVariant
import com.moneytrack.ui.components.GlassCard
import com.moneytrack.ui.components.GlassSheet
import com.moneytrack.ui.screens.AccountsScreen
import com.moneytrack.ui.screens.BackupAndSettingsScreen
import com.moneytrack.ui.screens.BudgetsScreen
import com.moneytrack.ui.screens.CreditCardsScreen
import com.moneytrack.ui.screens.DashboardScreen
import com.moneytrack.ui.screens.LoansScreen
import com.moneytrack.ui.screens.ReportsScreen
import com.moneytrack.ui.screens.TransactionsScreen
import com.moneytrack.ui.theme.LocalGlassTokens
import com.moneytrack.ui.theme.MoneyTrackTheme
import com.moneytrack.ui.viewmodel.MoneyTrackViewModel
import com.moneytrack.ui.viewmodel.MoneyTrackViewModelFactory
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class NavTabItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val vm: MoneyTrackViewModel = viewModel(factory = MoneyTrackViewModelFactory(context))
            val settings by vm.settings.collectAsStateWithLifecycle()
            val isUnlocked by vm.isUnlocked.collectAsStateWithLifecycle()
            val statusMessage by vm.statusMessage.collectAsStateWithLifecycle()
            val availableUpdate by vm.availableUpdate.collectAsStateWithLifecycle()

            // Privacy lock for Recent Apps & Screenshots when enabled
            LaunchedEffect(settings.secureAppSwitcher) {
                if (settings.secureAppSwitcher) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            // Automatic GitHub Release update check
            LaunchedEffect(settings.autoCheckUpdates) {
                if (settings.autoCheckUpdates) {
                    val versionName = runCatching {
                        packageManager.getPackageInfo(packageName, 0).versionName ?: "1.0.1"
                    }.getOrDefault("1.0.1")
                    vm.checkForAppUpdates(versionName, manualTrigger = false)
                }
            }

            MoneyTrackTheme(settings = settings) {
                if (!isUnlocked && settings.pinCode.isNotBlank()) {
                    GlassAppLockScreen(
                        expectedPin = settings.pinCode,
                        biometricEnabled = settings.biometricEnabled,
                        onUnlocked = { vm.unlockApp() }
                    )
                } else {
                    MainAppScaffold(
                        viewModel = vm,
                        statusMessage = statusMessage,
                        availableUpdate = availableUpdate,
                        onDismissUpdate = { rememberChoice -> vm.dismissUpdateSheet(rememberChoice) }
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassAppLockScreen(
    expectedPin: String,
    biometricEnabled: Boolean,
    onUnlocked: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var enteredPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val shakeOffset = remember { Animatable(0f) }

    fun triggerBiometric() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val prompt = BiometricPrompt.Builder(context)
                .setTitle("Unlock Money Track")
                .setSubtitle("Verify your fingerprint or face")
                .setNegativeButton("Use PIN", context.mainExecutor) { _, _ -> }
                .build()
            prompt.authenticate(
                CancellationSignal(),
                context.mainExecutor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        onUnlocked()
                    }
                }
            )
        }
    }

    LaunchedEffect(biometricEnabled) {
        if (biometricEnabled) triggerBiometric()
    }

    fun onDigitPressed(digit: String) {
        if (enteredPin.length >= expectedPin.length) return
        val next = enteredPin + digit
        enteredPin = next
        errorMessage = null

        if (next.length == expectedPin.length) {
            if (next == expectedPin) {
                onUnlocked()
            } else {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                errorMessage = "Incorrect PIN. Try again."
                scope.launch {
                    val keyframes = listOf(-18f, 18f, -12f, 12f, -6f, 0f)
                    for (target in keyframes) {
                        shakeOffset.animateTo(target, animationSpec = tween(45))
                    }
                    enteredPin = ""
                }
            }
        }
    }

    GlassBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(72.dp)
                    .shadow(10.dp, RoundedCornerShape(22.dp))
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(tokens.accentStart, tokens.accentEnd)))
                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Money Track Locked",
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Money Track",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.textPrimary
            )
            Text(
                text = "Enter your PIN to unlock",
                fontSize = 14.sp,
                color = tokens.textSecondary
            )

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
            ) {
                repeat(expectedPin.length.coerceIn(4, 6)) { index ->
                    val filled = index < enteredPin.length
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(if (filled) tokens.accentStart else tokens.rowFill)
                            .border(1.5.dp, if (filled) tokens.accentStart else tokens.borderColor, CircleShape)
                    )
                }
            }

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = errorMessage!!,
                    fontSize = 13.sp,
                    color = Color(0xFFE11D48),
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(26.dp))

            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("", "0", "DEL")
            )
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                rows.forEach { rowKeys ->
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        rowKeys.forEach { key ->
                            when (key) {
                                "" -> Spacer(modifier = Modifier.size(72.dp))
                                "DEL" -> {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(CircleShape)
                                            .background(tokens.cardFill)
                                            .border(1.dp, tokens.borderColor, CircleShape)
                                            .clickable {
                                                if (enteredPin.isNotEmpty()) {
                                                    enteredPin = enteredPin.dropLast(1)
                                                }
                                            }
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                            contentDescription = "Delete digit",
                                            tint = tokens.textPrimary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                else -> {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(CircleShape)
                                            .background(tokens.cardFill)
                                            .border(1.dp, tokens.borderColor, CircleShape)
                                            .clickable { onDigitPressed(key) }
                                    ) {
                                        Text(
                                            text = key,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = tokens.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (biometricEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                Spacer(modifier = Modifier.height(22.dp))
                GlassButton(
                    text = "Use Fingerprint / Face Unlock",
                    onClick = { triggerBiometric() },
                    variant = GlassButtonVariant.GLASS,
                    icon = Icons.Rounded.Fingerprint
                )
            }
        }
    }
}

@Composable
private fun MainAppScaffold(
    viewModel: MoneyTrackViewModel,
    statusMessage: String?,
    availableUpdate: AppReleaseInfo?,
    onDismissUpdate: (Boolean) -> Unit
) {
    val tokens = LocalGlassTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // In-app update download state
    var isDownloadingUpdate by remember(availableUpdate) { mutableStateOf(false) }
    var downloadProgress by remember(availableUpdate) { mutableFloatStateOf(0f) }
    var updateError by remember(availableUpdate) { mutableStateOf<String?>(null) }

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusMessage()
        }
    }

    val navItems = listOf(
        NavTabItem("calendar_hub", "Calendar", Icons.Rounded.CalendarMonth),
        NavTabItem("transactions", "Ledger", Icons.Rounded.ReceiptLong),
        NavTabItem("budgets", "Budgets", Icons.Rounded.PieChart),
        NavTabItem("reports", "Reports", Icons.Rounded.Analytics),
        NavTabItem("settings", "Settings", Icons.Rounded.Settings)
    )

    GlassBackground {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (navItems.any { it.route == currentRoute }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(12.dp, RoundedCornerShape(32.dp), ambientColor = tokens.shadowColor)
                                .clip(RoundedCornerShape(32.dp))
                                .background(tokens.tabBarFill)
                                .border(1.dp, tokens.borderColor, RoundedCornerShape(32.dp))
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            navItems.forEach { item ->
                                val selected = currentRoute == item.route
                                val pillBg by animateColorAsState(
                                    targetValue = if (selected) tokens.accentStart else Color.Transparent,
                                    animationSpec = tween(200),
                                    label = "tabPillBg"
                                )
                                val contentColor by animateColorAsState(
                                    targetValue = if (selected) Color.White else tokens.textSecondary,
                                    animationSpec = tween(200),
                                    label = "tabContentColor"
                                )

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(pillBg)
                                        .clickable {
                                            if (!selected) {
                                                navController.navigate(item.route) {
                                                    popUpTo("calendar_hub") { saveState = true }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            }
                                        }
                                        .padding(vertical = 7.dp, horizontal = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.label,
                                        tint = contentColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = item.label,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = contentColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding())
            ) {
                NavHost(
                    navController = navController,
                    startDestination = "calendar_hub",
                    enterTransition = { fadeIn(animationSpec = tween(200)) },
                    exitTransition = { fadeOut(animationSpec = tween(200)) }
                ) {
                    composable("calendar_hub") {
                        DashboardScreen(
                            viewModel = viewModel,
                            onOpenAccounts = { navController.navigate("accounts") },
                            onOpenLoans = { navController.navigate("loans") },
                            onOpenCreditCards = { navController.navigate("credit_cards") }
                        )
                    }
                    composable("transactions") {
                        TransactionsScreen(viewModel = viewModel)
                    }
                    composable("budgets") {
                        BudgetsScreen(
                            viewModel = viewModel,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }
                    composable("reports") {
                        ReportsScreen(
                            viewModel = viewModel,
                            onDrillDownToLedger = { categoryOrSub ->
                                viewModel.updateCategoryFilter(categoryOrSub)
                                navController.navigate("transactions") {
                                    popUpTo("calendar_hub") { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                    composable("settings") {
                        BackupAndSettingsScreen(viewModel = viewModel)
                    }
                    composable("accounts") {
                        AccountsScreen(
                            viewModel = viewModel,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }
                    composable("loans") {
                        LoansScreen(
                            viewModel = viewModel,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }
                    composable("credit_cards") {
                        CreditCardsScreen(
                            viewModel = viewModel,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }
                }
            }

            // In-App GitHub Release Update & Installer Sheet (Stays Inside App)
            if (availableUpdate != null) {
                GlassSheet(
                    onDismiss = {
                        if (!isDownloadingUpdate) onDismissUpdate(false)
                    }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(tokens.accentStart.copy(alpha = 0.16f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NewReleases,
                                contentDescription = "Update available",
                                tint = tokens.accentStart
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Update Available (${availableUpdate.tagName})",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = availableUpdate.title,
                                fontSize = 13.sp,
                                color = tokens.textSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    GlassCard(fillColor = tokens.rowFill) {
                        Text(
                            text = "What's Changing in This Patch",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.accentStart
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = availableUpdate.changelog,
                            fontSize = 14.sp,
                            color = tokens.textPrimary
                        )
                    }

                    if (isDownloadingUpdate) {
                        Spacer(modifier = Modifier.height(14.dp))
                        val pctText = "${(downloadProgress * 100).roundToInt()}%"
                        Text(
                            text = "Downloading update inside MoneyTrack... $pctText",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { downloadProgress },
                            color = tokens.accentStart,
                            trackColor = tokens.rowFill,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                    }

                    if (updateError != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = updateError!!,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFE11D48)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassButton(
                            text = "Later",
                            variant = GlassButtonVariant.GLASS,
                            enabled = !isDownloadingUpdate,
                            onClick = { onDismissUpdate(true) },
                            modifier = Modifier.weight(1f)
                        )
                        GlassButton(
                            text = if (isDownloadingUpdate) "Downloading..." else "Download & Install",
                            variant = GlassButtonVariant.PRIMARY,
                            enabled = !isDownloadingUpdate,
                            onClick = {
                                isDownloadingUpdate = true
                                updateError = null
                                downloadProgress = 0f
                                scope.launch {
                                    val result = AppUpdateChecker.downloadAndInstallApk(
                                        context = context,
                                        release = availableUpdate,
                                        onProgress = { pct -> downloadProgress = pct }
                                    )
                                    isDownloadingUpdate = false
                                    result.onSuccess {
                                        onDismissUpdate(false)
                                    }.onFailure { err ->
                                        updateError = err.message ?: "Failed to download update."
                                    }
                                }
                            },
                            modifier = Modifier.weight(1.4f)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}
