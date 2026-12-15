package com.moneytrack.ui.screens

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moneytrack.data.preferences.AppAccentColor
import com.moneytrack.data.preferences.AppIconStyle
import com.moneytrack.data.preferences.AppThemeMode
import com.moneytrack.domain.model.CategoryDefaults
import com.moneytrack.ui.components.GlassButton
import com.moneytrack.ui.components.GlassButtonVariant
import com.moneytrack.ui.components.GlassCard
import com.moneytrack.ui.components.GlassField
import com.moneytrack.ui.components.GlassIconButton
import com.moneytrack.ui.components.SegmentedControl
import com.moneytrack.ui.theme.LocalGlassTokens
import com.moneytrack.ui.viewmodel.MoneyTrackViewModel
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BackupAndSettingsScreen(viewModel: MoneyTrackViewModel) {
    val tokens = LocalGlassTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val customCategories by viewModel.customCategories.collectAsStateWithLifecycle()

    // Collapsible section states (Privacy & Backup stay open by default for fast access)
    var appearanceExpanded by remember { mutableStateOf(true) }
    var appLockExpanded by remember { mutableStateOf(false) }
    var categoriesExpanded by remember { mutableStateOf(false) }

    // Safer PIN management state
    val hasActivePin = settings.pinCode.length in 4..6
    var currentPinVerify by remember { mutableStateOf("") }
    var newPinDraft by remember { mutableStateOf("") }
    var pinFeedbackMsg by remember { mutableStateOf("") }

    var gmailDraft by remember(settings.backupEmail) { mutableStateOf(settings.backupEmail) }

    // Custom categories & direct subcategory creation state
    var categoryModeIndex by remember { mutableIntStateOf(0) } // 0 = Add to existing, 1 = New category
    var catTypeIndex by remember { mutableIntStateOf(0) } // 0 = Expense, 1 = Income
    val isIncomeCat = catTypeIndex == 1
    val existingCatOptions = remember(isIncomeCat, customCategories) {
        CategoryDefaults.mergedCategoryNames(isIncomeCat, customCategories)
    }
    var selectedExistingCat by remember(existingCatOptions) {
        mutableStateOf(existingCatOptions.firstOrNull() ?: "Food & Dining")
    }
    var existingCatMenuOpen by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }
    var subcategoriesCsv by remember { mutableStateOf("") }

    val appVersionName = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.1"
        }.getOrDefault("1.0.1")
    }

    // Restore JSON file picker
    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!content.isNullOrBlank()) {
                    viewModel.restoreFromBackupJson(content)
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // HEADER + COMPACT PROFILE & VERSION CARD
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Settings",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary
                )

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val initials = remember(settings.userName) {
                            settings.userName
                                .split(" ")
                                .filter { it.isNotBlank() }
                                .take(2)
                                .joinToString("") { it.first().uppercaseChar().toString() }
                                .ifBlank { "MT" }
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(tokens.accentStart, tokens.accentEnd)
                                    )
                                )
                        ) {
                            Text(
                                text = initials,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = settings.userName.ifBlank { "MoneyTrack User" },
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "Local-First Ledger · v$appVersionName",
                                fontSize = 12.sp,
                                color = tokens.textMuted
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (hasActivePin) Color(0xFF10B981).copy(alpha = 0.16f)
                                    else tokens.rowFill
                                )
                                .border(1.dp, tokens.borderColor, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = if (hasActivePin) "PIN Active" else "No PIN",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (hasActivePin) Color(0xFF10B981) else tokens.textSecondary
                            )
                        }
                    }
                }
            }
        }

        // 1. APPEARANCE (Collapsible, Wrap Grids, Live Preview, Visual App Icon Switcher)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                CollapsibleSectionHeader(
                    title = "Appearance",
                    subtitle = "${settings.themeMode.label} · ${settings.accentColor.label} · ${settings.iconStyle.label}",
                    expanded = appearanceExpanded,
                    onToggle = { appearanceExpanded = !appearanceExpanded }
                )

                AnimatedVisibility(visible = appearanceExpanded) {
                    Column {
                        Spacer(modifier = Modifier.height(12.dp))

                        // Live Theme & Color Preview Strip
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(tokens.rowFill)
                                .border(1.dp, tokens.borderColor, RoundedCornerShape(16.dp))
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Live Card & Text Preview",
                                        fontSize = 11.sp,
                                        color = tokens.textMuted
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Groceries · Slice CC",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.textPrimary
                                    )
                                    Text(
                                        text = "Food & Dining · Today",
                                        fontSize = 12.sp,
                                        color = tokens.textSecondary
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(tokens.accentStart)
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "₹1,250.00",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        val modes = AppThemeMode.entries
                        SegmentedControl(
                            options = modes.map { it.label },
                            selectedIndex = modes.indexOf(settings.themeMode).coerceAtLeast(0),
                            onSelect = { idx -> viewModel.setThemeMode(modes[idx]) }
                        )

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Accent palette",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = tokens.textSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        // Non-clipped wrap grid for accent colors
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            maxItemsInEachRow = 3
                        ) {
                            AppAccentColor.entries.forEach { accent ->
                                val selected = settings.accentColor == accent && settings.customAccentHex == 0L
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (selected) tokens.rowFill else Color.Transparent)
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) tokens.accentStart else tokens.borderColor.copy(alpha = 0.45f),
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable { viewModel.setAccentColor(accent) }
                                        .padding(vertical = 8.dp, horizontal = 4.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(Color(accent.startHex), Color(accent.endHex))
                                                )
                                            )
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = accent.label,
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = accent.label,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = tokens.textPrimary,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Granular Text & Surface Color Customization (Non-clipped FlowRow)
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Text & glass card colors",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = tokens.textSecondary
                            )
                            if (settings.customAccentHex != 0L ||
                                settings.customPrimaryTextHex != 0L ||
                                settings.customSecondaryTextHex != 0L ||
                                settings.customCardSurfaceHex != 0L
                            ) {
                                Text(
                                    text = "Reset defaults",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.accentStart,
                                    modifier = Modifier.clickable { viewModel.resetCustomColors() }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        ColorSwatchWrapGroup(
                            label = "Primary text",
                            swatches = listOf(
                                "Default" to 0L,
                                "Charcoal" to 0xFF1C1917,
                                "Snow" to 0xFFF8FAFC,
                                "Espresso" to 0xFF3E2723,
                                "Navy" to 0xFF0F172A
                            ),
                            selectedHex = settings.customPrimaryTextHex,
                            onSelect = { viewModel.setCustomPrimaryTextHex(it) }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        ColorSwatchWrapGroup(
                            label = "Card surface tint",
                            swatches = listOf(
                                "Default" to 0L,
                                "Warm Ivory" to 0xFFFFFDF8,
                                "Soft Sand" to 0xFFF5EFE6,
                                "Rose Mist" to 0xFFFFF5F6,
                                "Midnight" to 0xFF162442
                            ),
                            selectedHex = settings.customCardSurfaceHex,
                            onSelect = { viewModel.setCustomCardSurfaceHex(it) }
                        )

                        // App Launcher Icon Style Switcher with Visual Icon Previews
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "App icon style (updates home screen icon)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = tokens.textSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            maxItemsInEachRow = 3
                        ) {
                            AppIconStyle.entries.forEach { style ->
                                val active = settings.iconStyle == style
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (active) tokens.accentStart.copy(alpha = 0.16f) else tokens.rowFill)
                                        .border(
                                            width = if (active) 1.5.dp else 1.dp,
                                            color = if (active) tokens.accentStart else tokens.borderColor,
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .clickable {
                                            viewModel.setIconStyle(style)
                                            applyLauncherIconStyle(context, style)
                                        }
                                        .padding(horizontal = 8.dp, vertical = 10.dp)
                                ) {
                                    LauncherIconPreviewBadge(style = style)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = style.label,
                                        fontSize = 11.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = tokens.textPrimary,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. PRIVACY (Always Expanded for Quick Access)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Privacy",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.textPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hide amounts (••••)",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = tokens.textPrimary
                        )
                        Text(
                            text = "Mask balances, entries, and charts across all screens",
                            fontSize = 12.sp,
                            color = tokens.textMuted
                        )
                    }
                    Switch(
                        checked = settings.isPrivacyMasked,
                        onCheckedChange = { viewModel.togglePrivacyMask() }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hide screen in Recent Apps",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = tokens.textPrimary
                        )
                        Text(
                            text = "Protects financial screens in app switcher & blocks screenshots",
                            fontSize = 12.sp,
                            color = tokens.textMuted
                        )
                    }
                    Switch(
                        checked = settings.secureAppSwitcher,
                        onCheckedChange = { viewModel.setSecureAppSwitcher(it) }
                    )
                }
            }
        }

        // 3. APP LOCK (Collapsible with Status Badge & Current-PIN Verification)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { appLockExpanded = !appLockExpanded }
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.accentStart.copy(alpha = 0.16f))
                    ) {
                        Icon(
                            imageVector = if (hasActivePin) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = null,
                            tint = tokens.accentStart
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "App Lock (PIN & Biometric)",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.textPrimary
                        )
                        Text(
                            text = if (hasActivePin) "Protected with ${settings.pinCode.length}-digit PIN" else "Unlocked · Tap to set a PIN",
                            fontSize = 12.sp,
                            color = tokens.textMuted
                        )
                    }
                    Icon(
                        imageVector = if (appLockExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = tokens.textSecondary
                    )
                }

                AnimatedVisibility(visible = appLockExpanded) {
                    Column {
                        Spacer(modifier = Modifier.height(12.dp))

                        if (hasActivePin) {
                            GlassField(
                                label = "Current PIN (required to change or disable)",
                                value = currentPinVerify,
                                onValueChange = { raw ->
                                    currentPinVerify = raw.filter { it.isDigit() }.take(6)
                                    pinFeedbackMsg = ""
                                },
                                isPassword = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        GlassField(
                            label = if (hasActivePin) "New 4–6 Digit PIN" else "Set 4–6 Digit PIN",
                            value = newPinDraft,
                            onValueChange = { raw ->
                                newPinDraft = raw.filter { it.isDigit() }.take(6)
                                pinFeedbackMsg = ""
                            },
                            isPassword = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                        )

                        if (pinFeedbackMsg.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = pinFeedbackMsg,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (pinFeedbackMsg.startsWith("PIN")) Color(0xFF10B981) else Color(0xFFE11D48)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassButton(
                                text = if (hasActivePin) "Update PIN" else "Enable PIN",
                                variant = GlassButtonVariant.PRIMARY,
                                onClick = {
                                    when {
                                        hasActivePin && currentPinVerify != settings.pinCode -> {
                                            pinFeedbackMsg = "Incorrect current PIN."
                                        }
                                        newPinDraft.length !in 4..6 -> {
                                            pinFeedbackMsg = "Enter a 4 to 6 digit PIN."
                                        }
                                        else -> {
                                            viewModel.setPinCode(newPinDraft)
                                            currentPinVerify = ""
                                            newPinDraft = ""
                                            pinFeedbackMsg = "PIN saved successfully."
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )

                            if (hasActivePin) {
                                GlassButton(
                                    text = "Disable PIN",
                                    variant = GlassButtonVariant.GLASS,
                                    onClick = {
                                        if (currentPinVerify != settings.pinCode) {
                                            pinFeedbackMsg = "Enter your current PIN above to disable lock."
                                        } else {
                                            viewModel.setPinCode("")
                                            viewModel.setBiometricEnabled(false)
                                            currentPinVerify = ""
                                            newPinDraft = ""
                                            pinFeedbackMsg = "PIN lock disabled."
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(tokens.rowFill)
                                .border(1.dp, tokens.borderColor, RoundedCornerShape(16.dp))
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Fingerprint / Face Unlock",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (hasActivePin) tokens.textPrimary else tokens.textMuted
                                )
                                if (!hasActivePin) {
                                    Text(
                                        text = "Set a PIN first to enable biometrics",
                                        fontSize = 11.sp,
                                        color = tokens.textMuted
                                    )
                                }
                            }
                            Switch(
                                checked = settings.biometricEnabled && hasActivePin,
                                enabled = hasActivePin,
                                onCheckedChange = { viewModel.setBiometricEnabled(it) }
                            )
                        }
                    }
                }
            }
        }

        // 4. CUSTOM CATEGORIES (Collapsible)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                CollapsibleSectionHeader(
                    title = "Custom categories (${customCategories.size})",
                    subtitle = "Add or manage custom categories & subcategories",
                    expanded = categoriesExpanded,
                    onToggle = { categoriesExpanded = !categoriesExpanded }
                )

                AnimatedVisibility(visible = categoriesExpanded) {
                    Column {
                        Spacer(modifier = Modifier.height(10.dp))

                        SegmentedControl(
                            options = listOf("Expense", "Income"),
                            selectedIndex = catTypeIndex,
                            onSelect = { catTypeIndex = it }
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        SegmentedControl(
                            options = listOf("Add to existing", "New category"),
                            selectedIndex = categoryModeIndex,
                            onSelect = { categoryModeIndex = it }
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        if (categoryModeIndex == 0) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                GlassField(
                                    label = "Existing category",
                                    value = selectedExistingCat,
                                    onValueChange = {},
                                    onClick = { existingCatMenuOpen = true }
                                )
                                DropdownMenu(
                                    expanded = existingCatMenuOpen,
                                    onDismissRequest = { existingCatMenuOpen = false }
                                ) {
                                    existingCatOptions.forEach { cat ->
                                        DropdownMenuItem(
                                            text = { Text(cat) },
                                            onClick = {
                                                selectedExistingCat = cat
                                                existingCatMenuOpen = false
                                            }
                                        )
                                    }
                                }
                            }
                        } else {
                            GlassField(
                                label = "Category name",
                                value = newCategoryName,
                                onValueChange = { newCategoryName = it }
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        GlassField(
                            label = "Subcategories, separated by commas",
                            value = subcategoriesCsv,
                            onValueChange = { subcategoriesCsv = it },
                            placeholder = "e.g., Appliance EMI, Solar Loan"
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        GlassButton(
                            text = "Save category",
                            variant = GlassButtonVariant.PRIMARY,
                            onClick = {
                                val subs = subcategoriesCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
                                if (categoryModeIndex == 0) {
                                    subs.forEach { sub ->
                                        viewModel.addSubcategoryToExistingCategory(selectedExistingCat, isIncomeCat, sub)
                                    }
                                    subcategoriesCsv = ""
                                } else if (newCategoryName.isNotBlank()) {
                                    viewModel.addCustomCategory(newCategoryName, isIncomeCat, subs)
                                    newCategoryName = ""
                                    subcategoriesCsv = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (customCategories.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                customCategories.forEach { cat ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(tokens.rowFill)
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${cat.name} (${if (cat.isIncome) "Income" else "Expense"})",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = tokens.textPrimary
                                            )
                                            if (cat.subcategoriesCsv.isNotBlank()) {
                                                Text(
                                                    text = cat.subcategoriesCsv,
                                                    fontSize = 12.sp,
                                                    color = tokens.textMuted
                                                )
                                            }
                                        }
                                        GlassIconButton(
                                            icon = Icons.Rounded.Delete,
                                            contentDescription = "Delete ${cat.name}",
                                            tint = Color(0xFFE11D48),
                                            containerColor = Color.Transparent,
                                            onClick = { viewModel.deleteCustomCategory(cat) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. BACKUP & EXPORT (Always Expanded for Fast One-Tap Exports)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Backup & export",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.textPrimary
                )
                Text(
                    text = "Offline-first JSON, PDF & CSV exports via Android Share",
                    fontSize = 12.sp,
                    color = tokens.textMuted
                )
                Spacer(modifier = Modifier.height(10.dp))

                GlassField(
                    label = "Gmail address for backups",
                    value = gmailDraft,
                    onValueChange = {
                        gmailDraft = it
                        viewModel.setBackupEmail(it)
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                )

                Spacer(modifier = Modifier.height(12.dp))
                GlassButton(
                    text = "Back up to Gmail / Drive",
                    icon = Icons.Rounded.CloudUpload,
                    variant = GlassButtonVariant.PRIMARY,
                    onClick = {
                        scope.launch {
                            runCatching {
                                val json = viewModel.getJsonBackupData()
                                val backupFile = File(context.cacheDir, "MoneyTrack_Backup.json")
                                backupFile.writeText(json)
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    backupFile
                                )
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    if (gmailDraft.isNotBlank()) {
                                        putExtra(Intent.EXTRA_EMAIL, arrayOf(gmailDraft))
                                    }
                                    putExtra(Intent.EXTRA_SUBJECT, "MoneyTrack Backup")
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Send Backup"))
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))
                GlassButton(
                    text = "Generate PDF report",
                    icon = Icons.Rounded.PictureAsPdf,
                    variant = GlassButtonVariant.GLASS,
                    onClick = {
                        scope.launch {
                            runCatching {
                                val file = viewModel.generatePdfStatement()
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    file
                                )
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/pdf"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share MoneyTrack Statement"))
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassButton(
                        text = "Export file",
                        icon = Icons.Rounded.Backup,
                        variant = GlassButtonVariant.GLASS,
                        onClick = {
                            scope.launch {
                                runCatching {
                                    val json = viewModel.getJsonBackupData()
                                    val file = File(context.cacheDir, "MoneyTrack_Backup.json")
                                    file.writeText(json)
                                    val uri = FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        file
                                    )
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/json"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Export Backup File"))
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    GlassButton(
                        text = "Restore",
                        icon = Icons.Rounded.FileOpen,
                        variant = GlassButtonVariant.GLASS,
                        onClick = {
                            restoreLauncher.launch(arrayOf("application/json", "*/*"))
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                GlassButton(
                    text = "Export CSV ledger",
                    variant = GlassButtonVariant.GLASS,
                    onClick = {
                        scope.launch {
                            runCatching {
                                val csv = viewModel.getCsvExportData()
                                val file = File(context.cacheDir, "MoneyTrack_Ledger.csv")
                                file.writeText(csv)
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    file
                                )
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/csv"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Export CSV"))
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 6. APP UPDATES & PATCH NOTES
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "App updates & patch notes",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Notify when new patch releases",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = tokens.textPrimary
                        )
                        Text(
                            text = "Shows what changed in each update",
                            fontSize = 12.sp,
                            color = tokens.textMuted
                        )
                    }
                    Switch(
                        checked = settings.autoCheckUpdates,
                        onCheckedChange = { viewModel.setAutoCheckUpdates(it) }
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                GlassButton(
                    text = "Check for updates",
                    icon = Icons.Rounded.SystemUpdate,
                    variant = GlassButtonVariant.GLASS,
                    onClick = {
                        viewModel.checkForAppUpdates(appVersionName, manualTrigger = true)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun CollapsibleSectionHeader(
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = tokens.textPrimary
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = tokens.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = if (expanded) "Collapse" else "Expand",
            tint = tokens.textSecondary
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorSwatchWrapGroup(
    label: String,
    swatches: List<Pair<String, Long>>,
    selectedHex: Long,
    onSelect: (Long) -> Unit
) {
    val tokens = LocalGlassTokens.current
    Column {
        Text(text = label, fontSize = 12.sp, color = tokens.textMuted)
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            swatches.forEach { (name, hex) ->
                val selected = selectedHex == hex
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) tokens.accentStart.copy(alpha = 0.16f) else tokens.rowFill)
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) tokens.accentStart else tokens.borderColor,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelect(hex) }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    if (hex == 0L) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = tokens.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(1.dp, Color.Gray.copy(alpha = 0.4f), CircleShape)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = name,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = tokens.textPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun LauncherIconPreviewBadge(style: AppIconStyle) {
    val (bgColor, topWaveColor, strokeColor, showChartLine) = when (style) {
        AppIconStyle.DEFAULT -> Quadruple(Color(0xFF065F46), Color(0xFF047857), Color.Transparent, false)
        AppIconStyle.WARM_IVORY -> Quadruple(Color(0xFFF5EFE6), Color(0xFFFFFDF9), Color(0xFFC87D4B), true)
        AppIconStyle.MIDNIGHT_GLASS -> Quadruple(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF38BDF8), true)
        AppIconStyle.CORAL_GOLD -> Quadruple(Color(0xFFC8324B), Color(0xFFE85D75), Color(0xFFFDE68A), true)
        AppIconStyle.SAGE_EMERALD -> Quadruple(Color(0xFF0A5C46), Color(0xFF158063), Color(0xFFA7F3D0), true)
    }

    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(bgColor)
            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(13.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val wavePath = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.63f)
                quadraticTo(w * 0.5f, h * 0.89f, 0f, h * 0.63f)
                close()
            }
            drawPath(path = wavePath, color = topWaveColor)

            if (showChartLine) {
                val trendPath = Path().apply {
                    moveTo(w * 0.26f, h * 0.61f)
                    lineTo(w * 0.41f, h * 0.46f)
                    lineTo(w * 0.54f, h * 0.54f)
                    lineTo(w * 0.74f, h * 0.33f)
                }
                drawPath(
                    path = trendPath,
                    color = strokeColor,
                    style = Stroke(
                        width = w * 0.065f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
                drawCircle(
                    color = strokeColor,
                    radius = w * 0.055f,
                    center = Offset(w * 0.74f, h * 0.33f)
                )
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

private fun applyLauncherIconStyle(context: Context, style: AppIconStyle) {
    val pm = context.packageManager
    val pkg = context.packageName

    // Enable chosen alias first so launcher always has an active entry point,
    // then disable inactive components.
    if (style == AppIconStyle.DEFAULT) {
        pm.setComponentEnabledSetting(
            ComponentName(pkg, "$pkg.MainActivity"),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )
    } else {
        style.aliasSuffix?.let { targetSuffix ->
            pm.setComponentEnabledSetting(
                ComponentName(pkg, "$pkg$targetSuffix"),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
        }
        pm.setComponentEnabledSetting(
            ComponentName(pkg, "$pkg.MainActivity"),
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP
        )
    }

    AppIconStyle.entries.forEach { entry ->
        val suffix = entry.aliasSuffix ?: return@forEach
        if (entry != style) {
            pm.setComponentEnabledSetting(
                ComponentName(pkg, "$pkg$suffix"),
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
        }
    }
}
