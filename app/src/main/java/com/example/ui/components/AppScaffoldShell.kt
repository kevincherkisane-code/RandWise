package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.navigation.AppRoute
import com.example.ui.navigation.NavSection
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.SidebarTextMuted
import com.example.ui.theme.SidebarTextPrimary
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScaffoldShell(
    currentRoute: AppRoute,
    uncategorisedCount: Int,
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onNavigate: (AppRoute) -> Unit,
    snackbarHostState: SnackbarHostState,
    content: @Composable (PaddingValues) -> Unit,
) {
    val semantic = LocalSemanticColors.current
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 840.dp
        if (isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                DarkSidebarContent(
                    currentRoute = currentRoute,
                    uncategorisedCount = uncategorisedCount,
                    isDarkMode = isDarkMode,
                    onToggleDarkMode = onToggleDarkMode,
                    onNavigate = onNavigate,
                    modifier = Modifier
                        .width(264.dp)
                        .fillMaxHeight(),
                )
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        Column {
                            TopAppBar(
                                title = {
                                    Text(
                                        text = currentRoute.title,
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = (-0.2).sp,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                actions = {
                                    PrivacyPill(modifier = Modifier.padding(end = 4.dp))
                                    IconButton(
                                        onClick = onToggleDarkMode,
                                        modifier = Modifier.testTag("topbar_dark_mode_toggle"),
                                    ) {
                                        Icon(
                                            imageVector = if (isDarkMode) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                            contentDescription = stringResource(R.string.cd_toggle_dark_mode),
                                        )
                                    }
                                    IconButton(
                                        onClick = { onNavigate(AppRoute.UPLOAD) },
                                        modifier = Modifier.testTag("topbar_upload_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.UploadFile,
                                            contentDescription = stringResource(R.string.cd_upload_pdf),
                                        )
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.background,
                                ),
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = semantic.border)
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                ) { innerPadding ->
                    content(innerPadding)
                }
            }
        } else {
            val drawerState = rememberDrawerState(DrawerValue.Closed)
            val scope = rememberCoroutineScope()
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = semantic.sidebarBg,
                        drawerContentColor = SidebarTextPrimary,
                        modifier = Modifier.width(292.dp),
                    ) {
                        DarkSidebarContent(
                            currentRoute = currentRoute,
                            uncategorisedCount = uncategorisedCount,
                            isDarkMode = isDarkMode,
                            onToggleDarkMode = onToggleDarkMode,
                            onNavigate = { route ->
                                scope.launch { drawerState.close() }
                                onNavigate(route)
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                },
            ) {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        Column {
                            TopAppBar(
                                navigationIcon = {
                                    IconButton(
                                        onClick = { scope.launch { drawerState.open() } },
                                        modifier = Modifier.testTag("open_menu_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Menu,
                                            contentDescription = stringResource(R.string.cd_open_menu),
                                        )
                                    }
                                },
                                title = {
                                    Text(
                                        text = currentRoute.title,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = (-0.2).sp,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                actions = {
                                    PrivacyPill(modifier = Modifier.padding(end = 2.dp))
                                    IconButton(
                                        onClick = onToggleDarkMode,
                                        modifier = Modifier.testTag("topbar_dark_mode_toggle"),
                                    ) {
                                        Icon(
                                            imageVector = if (isDarkMode) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                            contentDescription = stringResource(R.string.cd_toggle_dark_mode),
                                        )
                                    }
                                    IconButton(
                                        onClick = { onNavigate(AppRoute.UPLOAD) },
                                        modifier = Modifier.testTag("topbar_upload_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.UploadFile,
                                            contentDescription = stringResource(R.string.cd_upload_pdf),
                                        )
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.background,
                                ),
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = semantic.border)
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                ) { innerPadding ->
                    content(innerPadding)
                }
            }
        }
    }
}

@Composable
private fun DarkSidebarContent(
    currentRoute: AppRoute,
    uncategorisedCount: Int,
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onNavigate: (AppRoute) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalSemanticColors.current
    Column(
        modifier = modifier
            .background(semantic.sidebarBg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 18.dp),
    ) {
        // Refined Brand Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                modifier = Modifier.size(38.dp),
                shape = RoundedCornerShape(11.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, Color(0xFF5EEAD4).copy(alpha = 0.28f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF0D6B54), Color(0xFF149E7C)),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = stringResource(R.string.cd_app_logo),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column {
                Text(
                    text = "RandWise",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        letterSpacing = (-0.2).sp,
                    ),
                    color = SidebarTextPrimary,
                )
                Text(
                    text = "PRIVATE WEALTH VAULT",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        letterSpacing = 0.9.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = Color(0xFF5EEAD4).copy(alpha = 0.85f),
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(thickness = 0.7.dp, color = semantic.sidebarBorder)
        Spacer(modifier = Modifier.height(6.dp))

        // Grouped Navigation Items
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            NavSection.entries.forEach { section ->
                Text(
                    text = section.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.0.sp,
                        fontSize = 10.sp,
                    ),
                    color = SidebarTextMuted.copy(alpha = 0.62f),
                    modifier = Modifier.padding(start = 10.dp, top = 14.dp, bottom = 5.dp),
                )
                AppRoute.entries.filter { it.section == section }.forEach { route ->
                    val selected = route == currentRoute
                    val bg = if (selected) Color(0xFF149E7C).copy(alpha = 0.16f) else Color.Transparent
                    val fg = if (selected) Color.White else SidebarTextMuted
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(bg)
                            .clickable { onNavigate(route) }
                            .padding(end = 10.dp)
                            .testTag("nav_${route.route}"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Crisp active vertical accent bar
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(22.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) Color(0xFF5EEAD4) else Color.Transparent),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = route.icon,
                            contentDescription = null,
                            tint = if (selected) Color(0xFF5EEAD4) else fg.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = route.title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (route == AppRoute.TRANSACTIONS && uncategorisedCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0xFFD97706),
                            ) {
                                Text(
                                    text = uncategorisedCount.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(thickness = 0.7.dp, color = semantic.sidebarBorder)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(11.dp))
                .clickable { onToggleDarkMode() }
                .padding(horizontal = 10.dp)
                .testTag("sidebar_dark_mode_row"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = if (isDarkMode) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                contentDescription = null,
                tint = if (isDarkMode) Color(0xFF5EEAD4) else SidebarTextMuted,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = if (isDarkMode) "Dark Mode" else "Light Mode",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = SidebarTextPrimary,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Switch(
                checked = isDarkMode,
                onCheckedChange = { onToggleDarkMode() },
                modifier = Modifier.testTag("sidebar_dark_mode_switch"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF06281F),
                    checkedTrackColor = Color(0xFF5EEAD4),
                    uncheckedThumbColor = SidebarTextMuted,
                    uncheckedTrackColor = semantic.sidebarElevated,
                    uncheckedBorderColor = semantic.sidebarBorder,
                ),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "On-device SQLite • ZAR",
            style = MaterialTheme.typography.labelSmall,
            color = SidebarTextMuted.copy(alpha = 0.65f),
            modifier = Modifier.padding(horizontal = 10.dp),
        )
    }
}
