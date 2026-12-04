package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.ConnectionPill
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.ServerSettingsSheet
import com.example.ui.screens.LicensesScreen
import com.example.ui.screens.VerifyScreen
import com.example.ui.theme.GoBillingKeyTheme
import com.example.ui.theme.LocalLiquidGlass
import com.example.viewmodel.LicenseViewModel
import kotlinx.coroutines.launch

const val ROUTE_LICENSES = "licenses"
const val ROUTE_VERIFY = "verify"

private data class SimpleNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val appTabs = listOf(
    SimpleNavTab(ROUTE_LICENSES, "Lisensi", Icons.Filled.Key, Icons.Outlined.Key),
    SimpleNavTab(ROUTE_VERIFY, "Validasi", Icons.Filled.VerifiedUser, Icons.Outlined.VerifiedUser),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GoBillingKeyTheme {
                val vm: LicenseViewModel = viewModel(factory = LicenseViewModel.Factory(applicationContext))
                GoBillingSimpleApp(vm)
            }
        }
    }
}

@Composable
fun GoBillingSimpleApp(viewModel: LicenseViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_LICENSES

    val connectionStatus by viewModel.connectionStatus.collectAsStateWithLifecycle()
    val licensesState by viewModel.licensesState.collectAsStateWithLifecycle()
    val verifyState by viewModel.verifyState.collectAsStateWithLifecycle()
    val serverSheet by viewModel.serverSheet.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.snackbar.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    LiquidGlassBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Box(modifier = Modifier.fillMaxSize()) {
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier.padding(bottom = if (useRail) 12.dp else 82.dp),
                        )
                    },
                    topBar = {
                        LiquidGlassTopBar(
                            appName = stringResource(R.string.app_name),
                            connectionStatus = connectionStatus,
                            onOpenServerSettings = viewModel::openServerSheet,
                        )
                    },
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        if (useRail) {
                            val glass = LocalLiquidGlass.current
                            NavigationRail(
                                modifier = Modifier.fillMaxHeight(),
                                containerColor = glass.glassDockFill,
                            ) {
                                appTabs.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateTo(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label,
                                            )
                                        },
                                        label = { Text(tab.label) },
                                        modifier = Modifier.testTag("rail_item_${tab.route}"),
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = ROUTE_LICENSES,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 680.dp),
                            ) {
                                composable(ROUTE_LICENSES) {
                                    LicensesScreen(
                                        state = licensesState,
                                        connectionStatus = connectionStatus,
                                        onRegenerateKey = viewModel::regenerateKey,
                                        onClientNameChange = viewModel::updateClientName,
                                        onSelectDurationUnit = viewModel::selectDurationUnit,
                                        onDurationValueChange = viewModel::updateDurationValue,
                                        onSelectDeviceCount = viewModel::selectDeviceCount,
                                        onHwidAtChange = viewModel::updateHwidAt,
                                        onCreateLicense = viewModel::createLicense,
                                        onSearchChange = viewModel::updateSearchQuery,
                                        onRefreshList = viewModel::loadLicenses,
                                        onToggleStatus = viewModel::toggleLicenseStatus,
                                        onUpdateHwids = viewModel::updateLicenseHwids,
                                        onExtendLicense = viewModel::extendLicense,
                                        onDeleteLicense = viewModel::deleteLicense,
                                        onCheckInValidator = { record ->
                                            viewModel.prefillVerify(record.licenseKey, record.hwid)
                                            navigateTo(ROUTE_VERIFY)
                                        },
                                        onOpenServerSettings = viewModel::openServerSheet,
                                        onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                                    )
                                }

                                composable(ROUTE_VERIFY) {
                                    VerifyScreen(
                                        state = verifyState,
                                        onKeyChange = viewModel::updateVerifyKey,
                                        onHwidChange = viewModel::updateVerifyHwid,
                                        onVerifyClick = viewModel::verifyNow,
                                    )
                                }
                            }
                        }
                    }
                }

                // Floating iOS 27 Liquid Glass Capsule Dock
                if (!useRail) {
                    LiquidGlassFloatingDock(
                        tabs = appTabs,
                        currentRoute = currentRoute,
                        onNavigate = ::navigateTo,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 36.dp, vertical = 14.dp),
                    )
                }
            }
        }
    }

    ServerSettingsSheet(
        state = serverSheet,
        onDismiss = viewModel::closeServerSheet,
        onUrlChange = viewModel::updateServerUrl,
        onSecretChange = viewModel::updateServerSecret,
        onSaveAndTest = viewModel::saveAndTestServer,
        onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
    )
}

@Composable
private fun LiquidGlassTopBar(
    appName: String,
    connectionStatus: com.example.viewmodel.ConnectionStatus,
    onOpenServerSettings: () -> Unit,
) {
    val glass = LocalLiquidGlass.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = if (glass.isDark) 10.dp else 6.dp,
                    shape = RoundedCornerShape(24.dp),
                    ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                ),
            shape = RoundedCornerShape(24.dp),
            color = glass.glassDockFill,
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.linearGradient(listOf(glass.rimBright, glass.rimSoft)),
            ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Key,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column {
                        Text(
                            text = appName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "License Manager",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ConnectionPill(
                        status = connectionStatus,
                        onClick = onOpenServerSettings,
                    )
                    IconButton(
                        onClick = onOpenServerSettings,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("open_settings_button"),
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = "Pengaturan Server API")
                    }
                }
            }
        }
    }
}

@Composable
private fun LiquidGlassFloatingDock(
    tabs: List<SimpleNavTab>,
    currentRoute: String,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalLiquidGlass.current
    val haptics = LocalHapticFeedback.current

    Surface(
        modifier = modifier
            .widthIn(max = 360.dp)
            .shadow(
                elevation = if (glass.isDark) 18.dp else 14.dp,
                shape = CircleShape,
                ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                spotColor = Color.Black.copy(alpha = 0.25f),
            ),
        shape = CircleShape,
        color = glass.glassDockFill,
        border = BorderStroke(
            width = 1.15.dp,
            brush = Brush.verticalGradient(listOf(glass.rimBright, glass.rimSoft)),
        ),
    ) {
        Row(
            modifier = Modifier.padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEach { tab ->
                val selected = currentRoute == tab.route
                val pillBg by animateColorAsState(
                    targetValue = if (selected) glass.activeCapsuleFill else Color.Transparent,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "dock_pill_bg",
                )
                val fg by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "dock_fg",
                )
                val scale by animateFloatAsState(
                    targetValue = if (selected) 1.0f else 0.95f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "dock_scale",
                )

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .scale(scale)
                        .clip(CircleShape)
                        .background(pillBg)
                        .then(
                            if (selected) {
                                Modifier.border(
                                    width = 1.dp,
                                    brush = Brush.verticalGradient(listOf(glass.rimBright, glass.rimSoft)),
                                    shape = CircleShape,
                                )
                            } else Modifier
                        )
                        .clickable {
                            if (!selected) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onNavigate(tab.route)
                        }
                        .minimumInteractiveComponentSize()
                        .testTag("nav_item_${tab.route}")
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                        tint = fg,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = fg,
                    )
                }
            }
        }
    }
}
