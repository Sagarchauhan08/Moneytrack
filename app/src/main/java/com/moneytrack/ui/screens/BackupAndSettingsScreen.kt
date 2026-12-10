package com.moneytrack.ui.screens

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Lock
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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

@Composable
fun BackupAndSettingsScreen(viewModel: MoneyTrackViewModel) {
    val tokens = LocalGlassTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val customCategories by viewModel.customCategories.collectAsStateWithLifecycle()

    var pinDraft by remember(settings.pinCode) { mutableStateOf(settings.pinCode) }
    var gmailDraft by remember(settings.backupEmail) { mutableStateOf(settings.backupEmail) }

    // Custom categories & direct subcategory creation state
    var categoryModeIndex by remember { mutableIntStateOf(0) } // 0 = Add to existing category, 1 = New category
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Settings",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.textPrimary
            )
        }

        // 1. APPEARANCE (Theme Mode, Warm Accents, User Text/Card Color Controls, Launcher Icon Switcher)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Appearance",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.textPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))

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

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppAccentColor.entries.forEach { accent ->
                        val selected = settings.accentColor == accent && settings.customAccentHex == 0L
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { viewModel.setAccentColor(accent) }
                                .padding(4.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(accent.startHex), Color(accent.endHex))
                                        )
                                    )
                                    .then(
                                        if (selected) Modifier.border(2.5.dp, Color.White, CircleShape)
                                        else Modifier
                                    )
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = accent.label,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = accent.label,
                                fontSize = 11.sp,
                                color = tokens.textSecondary
                            )
                        }
                    }
                }

                // Granular Text & Surface Color Customization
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
                ColorSwatchPickerRow(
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
                Spacer(modifier = Modifier.height(8.dp))
                ColorSwatchPickerRow(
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

                // App Launcher Icon Style Switcher (keeps Original Default intact)
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "App icon style",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = tokens.textSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppIconStyle.entries.forEach { style ->
                        val active = settings.iconStyle == style
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) tokens.accentStart else tokens.rowFill)
                                .border(1.dp, tokens.borderColor, RoundedCornerShape(14.dp))
                                .clickable {
                                    viewModel.setIconStyle(style)
                                    applyLauncherIconStyle(context, style)
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = style.label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) Color.White else tokens.textPrimary
                            )
                        }
                    }
                }
            }
        }

        // 2. PRIVACY (Clean frosted glass; no muddy blur over numbers)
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

        // 3. APP LOCK (Exact wording preserved per brief)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.accentStart.copy(alpha = 0.16f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = tokens.accentStart
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "App Lock (PIN & Biometric)",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.textPrimary
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                GlassField(
                    label = "Set 4-6 Digit PIN (Leave blank to disable)",
                    value = pinDraft,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(6)
                        pinDraft = digits
                        if (digits.length in 4..6 || digits.isEmpty()) {
                            viewModel.setPinCode(digits)
                        }
                    },
                    isPassword = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                )

                Spacer(modifier = Modifier.height(10.dp))
                GlassButton(
                    text = "Disable PIN Lock",
                    variant = GlassButtonVariant.GLASS,
                    onClick = {
                        pinDraft = ""
                        viewModel.setPinCode("")
                    },
                    modifier = Modifier.fillMaxWidth()
                )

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
                    Text(
                        text = "Fingerprint / Face Unlock",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = tokens.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = settings.biometricEnabled,
                        onCheckedChange = { viewModel.setBiometricEnabled(it) }
                    )
                }
            }
        }

        // 4. CUSTOM CATEGORIES (Supports adding subcategory to existing category OR creating new category)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Custom categories (${customCategories.size})",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.textPrimary
                )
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

        // 5. BACKUP & EXPORT
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Backup & export",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.textPrimary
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

        // 6. APP UPDATES (GitHub Releases Patch Notification & What's Changing)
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
                        val versionName = runCatching {
                            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0"
                        }.getOrDefault("1.0")
                        viewModel.checkForAppUpdates(versionName, manualTrigger = true)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun ColorSwatchPickerRow(
    label: String,
    swatches: List<Pair<String, Long>>,
    selectedHex: Long,
    onSelect: (Long) -> Unit
) {
    val tokens = LocalGlassTokens.current
    Column {
        Text(text = label, fontSize = 12.sp, color = tokens.textMuted)
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                        .padding(horizontal = 10.dp, vertical = 6.dp)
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

private fun applyLauncherIconStyle(context: Context, style: AppIconStyle) {
    val pm = context.packageManager
    val pkg = context.packageName

    // Enable chosen alias (or main activity if DEFAULT)
    val mainComponent = ComponentName(pkg, "$pkg.MainActivity")
    pm.setComponentEnabledSetting(
        mainComponent,
        if (style == AppIconStyle.DEFAULT) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
        PackageManager.DONT_KILL_APP
    )

    AppIconStyle.entries.forEach { entry ->
        val suffix = entry.aliasSuffix ?: return@forEach
        val comp = ComponentName(pkg, "$pkg$suffix")
        pm.setComponentEnabledSetting(
            comp,
            if (entry == style) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP
        )
    }
}
