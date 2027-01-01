package com.expenseparadox.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import com.expenseparadox.app.data.CategoryEntity
import com.expenseparadox.app.data.TransactionEntity
import com.expenseparadox.app.data.TxType
import com.expenseparadox.app.ui.AppAccent
import com.expenseparadox.app.ui.AppUiState
import com.expenseparadox.app.ui.MainViewModel
import com.expenseparadox.app.ui.ThemeMode
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private fun buildColorScheme(useDark: Boolean, accent: AppAccent, customHex: Long): ColorScheme {
    val primary = if (accent == AppAccent.CUSTOM) Color(customHex) else Color(accent.primaryHex)
    return if (useDark) {
        val darkPrimary = when (accent) {
            AppAccent.OCEAN -> Color(0xFF60A5FA)
            AppAccent.EMERALD -> Color(0xFF2DD4BF)
            AppAccent.AMBER -> Color(0xFFFBBF24)
            AppAccent.VIOLET -> Color(0xFFA78BFA)
            AppAccent.CUSTOM -> lerp(primary, Color.White, 0.25f)
        }
        val darkContainer = when (accent) {
            AppAccent.OCEAN -> Color(0xFF1E3A8A)
            AppAccent.EMERALD -> Color(0xFF115E59)
            AppAccent.AMBER -> Color(0xFF78350F)
            AppAccent.VIOLET -> Color(0xFF4C1D95)
            AppAccent.CUSTOM -> lerp(primary, Color.Black, 0.65f)
        }
        darkColorScheme(
            primary = darkPrimary,
            onPrimary = if (darkPrimary.luminance() > 0.5f) Color(0xFF041C1A) else Color.White,
            primaryContainer = darkContainer,
            onPrimaryContainer = Color(0xFFE2F8F5),
            secondary = Color(0xFFFBBF24),
            background = Color(0xFF0B1110),
            surface = Color(0xFF131C1B),
            surfaceVariant = Color(0xFF1D2826)
        )
    } else {
        val lightContainer = when (accent) {
            AppAccent.OCEAN -> Color(0xFFDBEAFE)
            AppAccent.EMERALD -> Color(0xFFCCFBF1)
            AppAccent.AMBER -> Color(0xFFFEF3C7)
            AppAccent.VIOLET -> Color(0xFFEDE9FE)
            AppAccent.CUSTOM -> lerp(primary, Color.White, 0.82f)
        }
        lightColorScheme(
            primary = primary,
            onPrimary = if (primary.luminance() > 0.5f) Color(0xFF0F172A) else Color.White,
            primaryContainer = lightContainer,
            onPrimaryContainer = Color(0xFF0F172A),
            secondary = Color(0xFFD97706),
            background = Color(0xFFF6F8F7),
            surface = Color.White,
            surfaceVariant = Color(0xFFEAEFEF)
        )
    }
}

private enum class SettingsSubMenu(val title: String) {
    THEME("App Theme"),
    OPACITY("Widget Opacity"),
    PARSER("Test SMS Parser"),
    GROUPS("Groups & Categories"),
    RULES("Learned Merchant Rules"),
    GUIDE("App Guide")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val launchTarget = intent?.getStringExtra("launch_target")
        setContent {
            val vm: MainViewModel = viewModel()
            val state by vm.uiState.collectAsState()
            val useDark = when (state.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            MaterialTheme(
                colorScheme = buildColorScheme(useDark, state.appAccent, state.customAccentHex)
            ) {
                ExpenseTrackerScreen(initialTarget = launchTarget, vm = vm)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseTrackerScreen(
    initialTarget: String? = null,
    vm: MainViewModel = viewModel()
) {
    val context = LocalContext.current
    val state by vm.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by remember {
        mutableIntStateOf(if (initialTarget == "misc") 1 else 0)
    }
    var settingsSubMenu by remember { mutableStateOf<SettingsSubMenu?>(null) }
    var showAddDialog by remember { mutableStateOf(initialTarget == "add") }
    var addDialogInitialType by remember { mutableStateOf(TxType.DEBIT) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var txToEdit by remember { mutableStateOf<TransactionEntity?>(null) }

    val checkSmsPerm: () -> Boolean = {
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) ==
            PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) ==
            PackageManager.PERMISSION_GRANTED
    }
    val checkNotifAccess: () -> Boolean = {
        NotificationManagerCompat.getEnabledListenerPackages(context)
            .contains(context.packageName)
    }

    var hasSmsPermission by remember { mutableStateOf(checkSmsPerm()) }
    var hasNotifAccess by remember { mutableStateOf(checkNotifAccess()) }
    var showRestrictedHelp by remember { mutableStateOf(false) }
    var setupDismissed by remember { mutableStateOf(false) }

    BackHandler(enabled = selectedTab == 3 && settingsSubMenu != null) {
        settingsSubMenu = null
    }

    @Suppress("DEPRECATION")
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasSmsPermission = checkSmsPerm()
                hasNotifAccess = checkNotifAccess()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = (result[Manifest.permission.READ_SMS] == true) &&
            (result[Manifest.permission.RECEIVE_SMS] == true)
        hasSmsPermission = granted
        if (granted) {
            showRestrictedHelp = false
        } else {
            showRestrictedHelp = true
        }
    }

    LaunchedEffect(hasSmsPermission) {
        if (hasSmsPermission) {
            vm.syncSms(30)
        }
    }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.clearStatus()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "₹",
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text("Paradox", fontWeight = FontWeight.Bold)
                    }
                },
                actions = {
                    IconButton(onClick = {
                        if (hasSmsPermission) {
                            vm.syncSms(30)
                        } else {
                            permissionLauncher.launch(
                                arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS)
                            )
                        }
                    }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Sync SMS")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    addDialogInitialType = TxType.DEBIT
                    showAddDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add manual transaction")
            }
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Text("₹", fontWeight = FontWeight.Bold) },
                    label = { Text("Overview") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (state.miscTransactions.isNotEmpty()) {
                                    Badge { Text("${state.miscTransactions.size}") }
                                }
                            }
                        ) {
                            Text("?", fontWeight = FontWeight.Bold)
                        }
                    },
                    label = { Text("Unknown") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Text("≡", fontWeight = FontWeight.Bold) },
                    label = { Text("All") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = {
                        if (selectedTab == 3) settingsSubMenu = null
                        selectedTab = 3
                    },
                    icon = { Text("⚙", fontWeight = FontWeight.Bold) },
                    label = { Text("Settings") }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 14.dp)
        ) {
            if (!hasSmsPermission) {
                PermissionBanner(
                    showRestrictedHelp = showRestrictedHelp,
                    onRequest = {
                        permissionLauncher.launch(
                            arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS)
                        )
                    },
                    onOpenSettings = {
                        val intent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null)
                        )
                        context.startActivity(intent)
                    }
                )
                Spacer(Modifier.height(10.dp))
            }

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    val direction = if (targetState > initialState) 1 else -1
                    (fadeIn(animationSpec = tween(220)) +
                        slideInHorizontally(animationSpec = tween(220)) { it / 6 * direction })
                        .togetherWith(
                            fadeOut(animationSpec = tween(160)) +
                                slideOutHorizontally(animationSpec = tween(160)) { -it / 6 * direction }
                        )
                },
                label = "tab_transition"
            ) { tab ->
                when (tab) {
                    0 -> OverviewTab(
                        state = state,
                        hasSmsPermission = hasSmsPermission,
                        hasNotifAccess = hasNotifAccess,
                        showSetupCard = !setupDismissed && (!hasSmsPermission || !hasNotifAccess),
                        onDismissSetup = { setupDismissed = true },
                        onGrantSms = {
                            permissionLauncher.launch(
                                arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS)
                            )
                        },
                        onEnableNotif = {
                            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        },
                        onPrevCycle = { vm.prevCycle() },
                        onNextCycle = { vm.nextCycle() },
                        onEditBudget = { showBudgetDialog = true },
                        onAddMoney = {
                            addDialogInitialType = TxType.CREDIT
                            showAddDialog = true
                        },
                        onTapTx = { txToEdit = it },
                        onDeleteTx = { vm.deleteTransaction(it.id) }
                    )
                    1 -> UnknownTab(
                        state = state,
                        onTapTx = { txToEdit = it },
                        onDeleteTx = { vm.deleteTransaction(it.id) }
                    )
                    2 -> AllTransactionsTab(
                        state = state,
                        onTapTx = { txToEdit = it },
                        onDeleteTx = { vm.deleteTransaction(it.id) }
                    )
                    3 -> SettingsTab(
                        state = state,
                        activeSubMenu = settingsSubMenu,
                        onOpenSubMenu = { settingsSubMenu = it },
                        onBack = { settingsSubMenu = null },
                        hasNotifAccess = hasNotifAccess,
                        onOpenNotifSettings = {
                            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        },
                        onOpenGitHub = {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/naved-me/paradox-expense"))
                            )
                        },
                        onSelectTheme = { vm.setThemeMode(it) },
                        onSelectAccent = { vm.setAppAccent(it) },
                        onSelectCustomHex = { vm.setCustomAccentHex(it) },
                        onChangeWidgetOpacity = { vm.setWidgetOpacity(it) },
                        onAddCategory = { vm.addCategory(it) },
                        onDeleteCategory = { vm.deleteCategory(it) },
                        onDeleteRule = { vm.deleteRule(it) },
                        onTestSampleSms = { vm.testSampleSms(it) }
                    )
                }
            }
        }
    }

    txToEdit?.let { tx ->
        EditTransactionDialog(
            tx = tx,
            categories = state.categories,
            onDismiss = { txToEdit = null },
            onSave = { newAmt, newType, newMerchant, newCatId, rememberRule ->
                vm.updateTransaction(tx, newAmt, newType, newMerchant, newCatId, rememberRule)
                txToEdit = null
            }
        )
    }

    if (showAddDialog) {
        AddManualDialog(
            categories = state.categories,
            initialType = addDialogInitialType,
            onDismiss = { showAddDialog = false },
            onAdd = { amount, type, merchant, catId ->
                vm.addManual(amount, type, merchant, catId)
                showAddDialog = false
            }
        )
    }

    if (showBudgetDialog) {
        EditBudgetDialog(
            currentBudget = state.budgetConfig.monthlyBudget,
            currentStartDay = state.budgetConfig.cycleStartDay,
            onDismiss = { showBudgetDialog = false },
            onSave = { budget, startDay ->
                vm.updateBudget(budget, startDay)
                showBudgetDialog = false
            }
        )
    }
}

@Composable
private fun PermissionBanner(
    showRestrictedHelp: Boolean,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(
                "SMS permission needed to auto-track bank & UPI expenses.",
                fontWeight = FontWeight.SemiBold
            )
            if (showRestrictedHelp) {
                Spacer(Modifier.height(4.dp))
                Text(
                    "Android blocks SMS for sideloaded APKs by default. To unlock once: Open App Info → ⋮ (top-right) → Allow restricted settings → Permissions → SMS → Allow.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onRequest) { Text("Grant SMS") }
                if (showRestrictedHelp) {
                    OutlinedButton(onClick = onOpenSettings) { Text("Open App Info") }
                }
            }
        }
    }
}

@Composable
private fun OverviewTab(
    state: AppUiState,
    hasSmsPermission: Boolean,
    hasNotifAccess: Boolean,
    showSetupCard: Boolean,
    onDismissSetup: () -> Unit,
    onGrantSms: () -> Unit,
    onEnableNotif: () -> Unit,
    onPrevCycle: () -> Unit,
    onNextCycle: () -> Unit,
    onEditBudget: () -> Unit,
    onAddMoney: () -> Unit,
    onTapTx: (TransactionEntity) -> Unit,
    onDeleteTx: (TransactionEntity) -> Unit
) {
    val summary = state.budgetSummary
    val catMap = remember(state.categories) { state.categories.associateBy { it.id } }
    val cycleFmt = remember { DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (showSetupCard) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Quick Setup", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            IconButton(onClick = onDismissSetup, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Dismiss setup")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("1. SMS Debit Reader", style = MaterialTheme.typography.bodySmall)
                            if (hasSmsPermission) {
                                Text("Done ✓", color = Color(0xFF15803D), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            } else {
                                TextButton(onClick = onGrantSms) { Text("Grant") }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("2. GPay / UPI Credit Reader", style = MaterialTheme.typography.bodySmall)
                            if (hasNotifAccess) {
                                Text("Done ✓", color = Color(0xFF15803D), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            } else {
                                TextButton(onClick = onEnableNotif) { Text("Enable") }
                            }
                        }
                    }
                }
            }
        }

        item {
            if (summary != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onPrevCycle) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Previous cycle")
                    }
                    Text(
                        "${summary.cycleStart.format(cycleFmt)} – ${summary.cycleEnd.format(cycleFmt)}" +
                            if (state.cycleOffset == 0) " (Current)" else "",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(onClick = onNextCycle, enabled = state.cycleOffset < 0) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "Next cycle")
                    }
                }
            }

            ElevatedCard(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp)) {
                    if (summary != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        if (state.cycleOffset == 0) "Daily Allowance" else "Cycle Spent",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    if (state.cycleOffset == 0) {
                                        Spacer(Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                                        ) {
                                            Text(
                                                "${summary.daysRemaining}d left",
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    if (state.cycleOffset == 0) {
                                        "${formatInr(summary.dailyAllowance)}/day"
                                    } else {
                                        formatInr(summary.totalSpentInCycle)
                                    },
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // Budget Box next to Daily Allowance
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                modifier = Modifier.clickable(onClick = onEditBudget)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Text(
                                        "Budget",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        formatInr(summary.monthlyBudget),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        "Tap to edit",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        val progress = if (summary.monthlyBudget > 0) {
                            (summary.totalSpentInCycle / summary.monthlyBudget).toFloat().coerceIn(0f, 1f)
                        } else 0f
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = if (summary.remainingBudget >= 0) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                Color(0xFFC62828)
                            }
                        )
                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatChip(
                                label = "Monthly Left",
                                value = if (summary.remainingBudget >= 0) {
                                    formatInr(summary.remainingBudget)
                                } else {
                                    "-${formatInr(-summary.remainingBudget)}"
                                },
                                valueColor = if (summary.remainingBudget >= 0) {
                                    Color(0xFF15803D)
                                } else {
                                    Color(0xFFC62828)
                                },
                                modifier = Modifier.weight(1f)
                            )
                            StatChip(
                                label = "Spent",
                                value = formatInr(summary.totalSpentInCycle),
                                valueColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            StatChip(
                                label = "Money Added",
                                value = "+${formatInr(summary.totalCreditsInCycle)}",
                                valueColor = Color(0xFF15803D),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(onClick = onAddMoney)
                            )
                        }
                    }
                }
            }
        }

        item {
            CategoryPieChartCard(state = state)
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Cycle Transactions (${state.cycleTransactions.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(onClick = onAddMoney) {
                    Text("+ Add Money")
                }
            }
        }

        if (state.cycleTransactions.isEmpty()) {
            item {
                Text(
                    "No transactions recorded in this cycle.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(state.cycleTransactions.take(25), key = { it.id }) { tx ->
                TransactionRow(
                    tx = tx,
                    category = catMap[tx.categoryId],
                    onClick = { onTapTx(tx) },
                    onDelete = { onDeleteTx(tx) }
                )
            }
        }
        item { Spacer(Modifier.height(76.dp)) }
    }
}

@Composable
private fun StatChip(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
        modifier = modifier
    ) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class CategorySlice(
    val category: CategoryEntity,
    val amount: Double,
    val percent: Float
)

@Composable
private fun CategoryPieChartCard(state: AppUiState) {
    val catMap = remember(state.categories) { state.categories.associateBy { it.id } }

    val slices = remember(state.cycleTransactions, catMap) {
        val debits = state.cycleTransactions.filter { it.type == TxType.DEBIT.name }
        val total = debits.sumOf { it.amount }
        if (total <= 0.0) return@remember emptyList()
        debits.groupBy { it.categoryId }
            .mapNotNull { (catId, list) ->
                val cat = catMap[catId] ?: return@mapNotNull null
                val sum = list.sumOf { it.amount }
                CategorySlice(cat, sum, (sum / total).toFloat())
            }
            .sortedByDescending { it.amount }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                "Spend Breakdown (This Cycle)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(12.dp))
            if (slices.isEmpty()) {
                Text(
                    "No expenses recorded in this cycle yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val totalSpent = slices.sumOf { it.amount }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(124.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(116.dp)) {
                            val strokeWidth = 22.dp.toPx()
                            val diameter = size.minDimension - strokeWidth
                            val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                            val arcSize = Size(diameter, diameter)
                            var startAngle = -90f
                            slices.forEach { slice ->
                                val sweep = (slice.percent * 360f).coerceAtLeast(2f)
                                drawArc(
                                    color = Color(slice.category.colorHex),
                                    startAngle = startAngle,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                                )
                                startAngle += sweep
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "Spent",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                formatInr(totalSpent),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(Modifier.width(14.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        slices.take(6).forEach { slice ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color(slice.category.colorHex))
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    slice.category.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    "${formatInr(slice.amount)} (${(slice.percent * 100).roundToInt()}%)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UnknownTab(
    state: AppUiState,
    onTapTx: (TransactionEntity) -> Unit,
    onDeleteTx: (TransactionEntity) -> Unit
) {
    val catMap = remember(state.categories) { state.categories.associateBy { it.id } }
    if (state.miscTransactions.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("No unknown transactions!", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(
                "All transactions are categorised.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Text(
                    "Tap any Unknown item to edit name/amount or assign a group:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(state.miscTransactions, key = { it.id }) { tx ->
                TransactionRow(
                    tx = tx,
                    category = catMap[tx.categoryId],
                    onClick = { onTapTx(tx) },
                    onDelete = { onDeleteTx(tx) }
                )
            }
            item { Spacer(Modifier.height(76.dp)) }
        }
    }
}

@Composable
private fun AllTransactionsTab(
    state: AppUiState,
    onTapTx: (TransactionEntity) -> Unit,
    onDeleteTx: (TransactionEntity) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCatId by remember { mutableStateOf<Long?>(null) }
    val catMap = remember(state.categories) { state.categories.associateBy { it.id } }

    val filtered = remember(state.transactions, query, selectedCatId) {
        state.transactions.filter { tx ->
            val matchesCat = selectedCatId == null || tx.categoryId == selectedCatId
            val matchesQ = query.isBlank() ||
                tx.merchantRaw.contains(query, ignoreCase = true) ||
                tx.smsBodySnippet.contains(query, ignoreCase = true)
            matchesCat && matchesQ
        }
    }

    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Search merchant or SMS") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = selectedCatId == null,
                onClick = { selectedCatId = null },
                label = { Text("All") }
            )
            state.categories.forEach { cat ->
                FilterChip(
                    selected = selectedCatId == cat.id,
                    onClick = { selectedCatId = if (selectedCatId == cat.id) null else cat.id },
                    label = { Text(cat.name) }
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered, key = { it.id }) { tx ->
                TransactionRow(
                    tx = tx,
                    category = catMap[tx.categoryId],
                    onClick = { onTapTx(tx) },
                    onDelete = { onDeleteTx(tx) }
                )
            }
            item { Spacer(Modifier.height(76.dp)) }
        }
    }
}

@Composable
private fun SettingsTab(
    state: AppUiState,
    activeSubMenu: SettingsSubMenu?,
    onOpenSubMenu: (SettingsSubMenu) -> Unit,
    onBack: () -> Unit,
    hasNotifAccess: Boolean,
    onOpenNotifSettings: () -> Unit,
    onOpenGitHub: () -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectAccent: (AppAccent) -> Unit,
    onSelectCustomHex: (Long) -> Unit,
    onChangeWidgetOpacity: (Int) -> Unit,
    onAddCategory: (String) -> Unit,
    onDeleteCategory: (Long) -> Unit,
    onDeleteRule: (Long) -> Unit,
    onTestSampleSms: (String) -> Unit
) {
    AnimatedContent(
        targetState = activeSubMenu,
        transitionSpec = {
            if (targetState != null) {
                (fadeIn(tween(200)) + slideInHorizontally(tween(200)) { it / 4 })
                    .togetherWith(fadeOut(tween(150)))
            } else {
                fadeIn(tween(200))
                    .togetherWith(fadeOut(tween(150)) + slideOutHorizontally(tween(150)) { it / 4 })
            }
        },
        label = "settings_submenu_transition"
    ) { subMenu ->
        if (subMenu == null) {
            SettingsMainList(
                state = state,
                hasNotifAccess = hasNotifAccess,
                onOpenNotifSettings = onOpenNotifSettings,
                onOpenSubMenu = onOpenSubMenu,
                onOpenGitHub = onOpenGitHub
            )
        } else {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Text(
                        subMenu.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(6.dp))
                when (subMenu) {
                    SettingsSubMenu.THEME -> ThemeSubMenu(
                        themeMode = state.themeMode,
                        appAccent = state.appAccent,
                        customAccentHex = state.customAccentHex,
                        onSelectTheme = onSelectTheme,
                        onSelectAccent = onSelectAccent,
                        onSelectCustomHex = onSelectCustomHex
                    )
                    SettingsSubMenu.OPACITY -> WidgetOpacitySubMenu(
                        opacity = state.widgetOpacity,
                        onChangeOpacity = onChangeWidgetOpacity
                    )
                    SettingsSubMenu.PARSER -> TestSmsParserSubMenu(onTestSampleSms = onTestSampleSms)
                    SettingsSubMenu.GROUPS -> GroupsSubMenu(
                        categories = state.categories,
                        onAddCategory = onAddCategory,
                        onDeleteCategory = onDeleteCategory
                    )
                    SettingsSubMenu.RULES -> LearnedRulesSubMenu(
                        state = state,
                        onDeleteRule = onDeleteRule
                    )
                    SettingsSubMenu.GUIDE -> AppGuideSubMenu(onOpenGitHub = onOpenGitHub)
                }
            }
        }
    }
}

@Composable
private fun SettingsMainList(
    state: AppUiState,
    hasNotifAccess: Boolean,
    onOpenNotifSettings: () -> Unit,
    onOpenSubMenu: (SettingsSubMenu) -> Unit,
    onOpenGitHub: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Stays outside: GPay / UPI Notification Reader
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "GPay / UPI Notification Reader",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            if (hasNotifAccess) "Enabled" else "Off",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (hasNotifAccess) Color(0xFF15803D) else Color(0xFFD97706)
                        )
                    }
                    Text(
                        "Reads incoming credit & payment notifications from GPay, PhonePe, and Paytm automatically (deduplicated with SMS).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = onOpenNotifSettings) {
                        Text(if (hasNotifAccess) "Manage Notification Access" else "Enable Notification Access")
                    }
                }
            }
        }

        // Sub-menu rows
        item {
            SettingsMenuRow(
                title = "App Theme",
                subtitle = "${state.themeMode.label} • ${state.appAccent.label}",
                onClick = { onOpenSubMenu(SettingsSubMenu.THEME) }
            )
        }
        item {
            SettingsMenuRow(
                title = "Widget Opacity",
                subtitle = "${state.widgetOpacity}% transparency",
                onClick = { onOpenSubMenu(SettingsSubMenu.OPACITY) }
            )
        }
        item {
            SettingsMenuRow(
                title = "Test SMS Parser",
                subtitle = "Paste any bank/UPI SMS to test extraction",
                onClick = { onOpenSubMenu(SettingsSubMenu.PARSER) }
            )
        }
        item {
            SettingsMenuRow(
                title = "Groups & Categories",
                subtitle = "${state.categories.size} groups configured",
                onClick = { onOpenSubMenu(SettingsSubMenu.GROUPS) }
            )
        }
        item {
            SettingsMenuRow(
                title = "Learned Merchant Rules",
                subtitle = "${state.rules.size} saved auto-categorisation rules",
                onClick = { onOpenSubMenu(SettingsSubMenu.RULES) }
            )
        }
        item {
            SettingsMenuRow(
                title = "App Guide",
                subtitle = "How Paradox tracks SMS, UPI credits, Unknown & Widget",
                onClick = { onOpenSubMenu(SettingsSubMenu.GUIDE) }
            )
        }

        // Stays outside: About Paradox
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "About Paradox",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Made by Naved • Version 0.7.0",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        "100% offline SMS & UPI expense tracker.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = onOpenGitHub) {
                        Text("GitHub: github.com/naved-me/paradox-expense")
                    }
                }
            }
        }
        item { Spacer(Modifier.height(76.dp)) }
    }
}

@Composable
private fun SettingsMenuRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemeSubMenu(
    themeMode: ThemeMode,
    appAccent: AppAccent,
    customAccentHex: Long,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectAccent: (AppAccent) -> Unit,
    onSelectCustomHex: (Long) -> Unit
) {
    val initialHsv = remember(customAccentHex) {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(Color(customAccentHex).toArgb(), hsv)
        hsv
    }
    var hue by remember { mutableStateOf(initialHsv[0]) }
    var sat by remember { mutableStateOf(initialHsv[1].coerceAtLeast(0.4f)) }
    var value by remember { mutableStateOf(initialHsv[2].coerceAtLeast(0.5f)) }

    val pickedColor = remember(hue, sat, value) {
        Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value)))
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Brightness Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { onSelectTheme(mode) },
                                label = { Text(mode.label) }
                            )
                        }
                    }

                    Text("Accent Color", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AppAccent.entries.forEach { accent ->
                            val dotColor = if (accent == AppAccent.CUSTOM) Color(customAccentHex) else Color(accent.primaryHex)
                            FilterChip(
                                selected = appAccent == accent,
                                onClick = { onSelectAccent(accent) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                },
                                label = { Text(accent.label) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Custom Color Picker", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(pickedColor)
                        )
                    }

                    // 2D Saturation / Brightness square
                    val pureHueColor = remember(hue) {
                        Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 1f, 1f)))
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .pointerInput(Unit) {
                                detectTapGestures { pos ->
                                    sat = (pos.x / size.width).coerceIn(0f, 1f)
                                    value = 1f - (pos.y / size.height).coerceIn(0f, 1f)
                                }
                            }
                            .pointerInput(Unit) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    sat = (change.position.x / size.width).coerceIn(0f, 1f)
                                    value = 1f - (change.position.y / size.height).coerceIn(0f, 1f)
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(Color.White, pureHueColor)
                                )
                            )
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black)
                                )
                            )
                            val cx = sat * size.width
                            val cy = (1f - value) * size.height
                            drawCircle(
                                color = Color.White,
                                radius = 9.dp.toPx(),
                                center = Offset(cx, cy),
                                style = Stroke(width = 2.5.dp.toPx())
                            )
                        }
                    }

                    // Hue Rainbow Bar
                    val rainbow = remember {
                        listOf(
                            Color.Red, Color.Yellow, Color.Green,
                            Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                            .clip(RoundedCornerShape(50))
                            .pointerInput(Unit) {
                                detectTapGestures { pos ->
                                    hue = ((pos.x / size.width).coerceIn(0f, 1f)) * 360f
                                }
                            }
                            .pointerInput(Unit) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    hue = ((change.position.x / size.width).coerceIn(0f, 1f)) * 360f
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(brush = Brush.horizontalGradient(colors = rainbow))
                            val hx = (hue / 360f) * size.width
                            drawCircle(
                                color = Color.White,
                                radius = 10.dp.toPx(),
                                center = Offset(hx, size.height / 2f),
                                style = Stroke(width = 2.5.dp.toPx())
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val argbLong = pickedColor.toArgb().toLong() and 0xFFFFFFFFL
                            onSelectCustomHex(argbLong)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Apply Custom Color")
                    }
                }
            }
        }
        item { Spacer(Modifier.height(76.dp)) }
    }
}

@Composable
private fun WidgetOpacitySubMenu(
    opacity: Int,
    onChangeOpacity: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Background Opacity", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        "$opacity%",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = opacity.toFloat(),
                    onValueChange = { onChangeOpacity(it.roundToInt()) },
                    valueRange = 0f..100f
                )
                Text(
                    "0% = fully transparent glass • 100% = solid dark card. Updates your home screen widget immediately.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Live preview box
        val alpha = opacity / 100f
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF0B1F1B).copy(alpha = alpha))
                .padding(16.dp)
        ) {
            Column {
                Text("₹ Paradox • Daily Allowance", color = Color(0xFF2DD4BF), style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.height(4.dp))
                Text("₹1,250/day", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Monthly Left: ₹25,000 • Spent: ₹15,000", color = Color(0xFF6EE7B7), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun TestSmsParserSubMenu(onTestSampleSms: (String) -> Unit) {
    var sampleSms by remember {
        mutableStateOf("Rs.249.00 debited from A/c XX1234 to SWIGGY via UPI on 29-12-26")
    }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Paste any bank or UPI SMS to test how Paradox extracts the amount, merchant, and category.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = sampleSms,
                onValueChange = { sampleSms = it },
                label = { Text("Sample bank / UPI SMS") },
                modifier = Modifier.fillMaxWidth()
            )
            Button(onClick = { onTestSampleSms(sampleSms) }) {
                Text("Parse Sample SMS")
            }
        }
    }
}

@Composable
private fun GroupsSubMenu(
    categories: List<CategoryEntity>,
    onAddCategory: (String) -> Unit,
    onDeleteCategory: (Long) -> Unit
) {
    var newGroupName by remember { mutableStateOf("") }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newGroupName,
                    onValueChange = { newGroupName = it },
                    label = { Text("New group name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Button(onClick = {
                    if (newGroupName.isNotBlank()) {
                        onAddCategory(newGroupName)
                        newGroupName = ""
                    }
                }) { Text("Add") }
            }
        }
        items(categories, key = { "cat_${it.id}" }) { cat ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(cat.colorHex))
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(if (cat.isMisc) "${cat.name} (Default fallback)" else cat.name)
                    }
                    if (!cat.isMisc) {
                        IconButton(onClick = { onDeleteCategory(cat.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete group")
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(76.dp)) }
    }
}

@Composable
private fun LearnedRulesSubMenu(
    state: AppUiState,
    onDeleteRule: (Long) -> Unit
) {
    val catMap = remember(state.categories) { state.categories.associateBy { it.id } }
    if (state.rules.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("No saved rules yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(
                "Assign any Unknown transaction to a group with 'Remember' checked to create a rule.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.rules, key = { "rule_${it.id}" }) { rule ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(rule.pattern, fontWeight = FontWeight.Medium)
                            Text(
                                "→ ${catMap[rule.categoryId]?.name ?: "Unknown"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteRule(rule.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete rule")
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(76.dp)) }
        }
    }
}

@Composable
private fun AppGuideSubMenu(onOpenGitHub: () -> Unit) {
    val guides = listOf(
        "1. Automatic SMS Tracking" to "Paradox reads incoming bank & UPI SMS to log debits automatically, while filtering out OTPs, failed alerts, and promo messages.",
        "2. GPay / UPI Credits" to "Enable 'GPay / UPI Notification Reader' in Settings so incoming payments (like 'Rahul paid you ₹500') are logged under Money Added without affecting your budget.",
        "3. Unknown Queue & Learning" to "Unrecognised merchants land in the Unknown tab. Tap any item to edit its name/amount or assign a group—Paradox remembers it for future SMS.",
        "4. Daily Allowance & Budget" to "Tap the Budget box on Overview to set your monthly budget and cycle start day. Daily Allowance = Remaining Budget ÷ Days Left in Cycle.",
        "5. Resizable Home Widget" to "Long-press your home screen → Widgets → Paradox. Resize it between 2×2, 2×3, 2×4, or larger, and adjust transparency in Settings → Widget Opacity.",
        "6. Doubts & Discussion" to "For further doubts, bug reports, or feature discussions, visit our GitHub repository: github.com/naved-me/paradox-expense"
    )
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(guides) { (title, body) ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (title.startsWith("6.")) {
                        TextButton(onClick = onOpenGitHub) {
                            Text("Visit GitHub Repository")
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(76.dp)) }
    }
}

@Composable
private fun TransactionRow(
    tx: TransactionEntity,
    category: CategoryEntity?,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val dateStr = remember(tx.smsTimestamp) {
        SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(tx.smsTimestamp))
    }
    val isDebit = tx.type == TxType.DEBIT.name
    val catColor = Color(category?.colorHex ?: 0xFF78909C)

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(catColor)
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    tx.merchantRaw,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${category?.name ?: "Unknown"} • $dateStr" +
                        if (tx.accountHint.isNotBlank()) " • ${tx.accountHint}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = (if (isDebit) "-" else "+") + formatInr(tx.amount),
                fontWeight = FontWeight.Bold,
                color = if (isDebit) Color(0xFFDC2626) else Color(0xFF15803D)
            )
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditTransactionDialog(
    tx: TransactionEntity,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSave: (Double, TxType, String, Long, Boolean) -> Unit
) {
    var merchantText by remember { mutableStateOf(tx.merchantRaw) }
    var amountText by remember {
        mutableStateOf(
            if (tx.amount % 1.0 == 0.0) tx.amount.roundToLong().toString() else tx.amount.toString()
        )
    }
    var selectedType by remember {
        mutableStateOf(runCatching { TxType.valueOf(tx.type) }.getOrDefault(TxType.DEBIT))
    }
    var selectedCatId by remember { mutableStateOf(tx.categoryId) }
    var rememberRule by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Transaction") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedType == TxType.DEBIT,
                        onClick = { selectedType = TxType.DEBIT },
                        label = { Text("Expense") }
                    )
                    FilterChip(
                        selected = selectedType == TxType.CREDIT,
                        onClick = { selectedType = TxType.CREDIT },
                        label = { Text("Add Money") }
                    )
                }
                OutlinedTextField(
                    value = merchantText,
                    onValueChange = { merchantText = it },
                    label = { Text("Merchant / Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (tx.smsBodySnippet.isNotBlank()) {
                    Text(
                        tx.smsBodySnippet,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text("Group", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCatId == cat.id,
                            onClick = { selectedCatId = cat.id },
                            label = { Text(cat.name) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = rememberRule, onCheckedChange = { rememberRule = it })
                    Text("Remember group for future SMS", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amountText.toDoubleOrNull()
                if (amt != null && amt > 0.0) {
                    onSave(amt, selectedType, merchantText, selectedCatId, rememberRule)
                }
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddManualDialog(
    categories: List<CategoryEntity>,
    initialType: TxType = TxType.DEBIT,
    onDismiss: () -> Unit,
    onAdd: (Double, TxType, String, Long) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var merchantText by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(initialType) }
    var selectedCatId by remember { mutableStateOf(categories.firstOrNull()?.id ?: 1L) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (selectedType == TxType.CREDIT) "Add Money / Credit" else "Add Manual Expense")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedType == TxType.DEBIT,
                        onClick = { selectedType = TxType.DEBIT },
                        label = { Text("Expense") }
                    )
                    FilterChip(
                        selected = selectedType == TxType.CREDIT,
                        onClick = { selectedType = TxType.CREDIT },
                        label = { Text("Add Money") }
                    )
                }
                if (selectedType == TxType.CREDIT) {
                    Text(
                        "Increases your Money Added / balance without affecting your monthly budget.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = merchantText,
                    onValueChange = { merchantText = it },
                    label = { Text(if (selectedType == TxType.CREDIT) "Source (e.g. Salary, Refund)" else "Merchant / Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCatId == cat.id,
                            onClick = { selectedCatId = cat.id },
                            label = { Text(cat.name) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amountText.toDoubleOrNull()
                if (amt != null && amt > 0.0) {
                    onAdd(amt, selectedType, merchantText, selectedCatId)
                }
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun EditBudgetDialog(
    currentBudget: Double,
    currentStartDay: Int,
    onDismiss: () -> Unit,
    onSave: (Double, Int) -> Unit
) {
    var budgetText by remember { mutableStateOf(currentBudget.roundToLong().toString()) }
    var startDayText by remember { mutableStateOf(currentStartDay.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Monthly Budget") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = budgetText,
                    onValueChange = { budgetText = it },
                    label = { Text("Monthly Budget (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = startDayText,
                    onValueChange = { startDayText = it },
                    label = { Text("Cycle Start Day (1–28)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val b = budgetText.toDoubleOrNull() ?: currentBudget
                val d = startDayText.toIntOrNull() ?: currentStartDay
                onSave(b, d)
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun formatInr(value: Double): String {
    val formatter = NumberFormat.getNumberInstance(Locale("en", "IN"))
    return "₹${formatter.format(value.roundToLong())}"
}
