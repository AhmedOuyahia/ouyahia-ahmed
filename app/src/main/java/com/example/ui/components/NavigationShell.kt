package com.example.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.AppThemeMode
import com.example.core.LocalAppLanguage
import com.example.core.LocalAppStrings
import com.example.data.model.AppModule
import com.example.data.model.Organization
import kotlinx.coroutines.launch

enum class RaedDestination(val module: AppModule?, val icon: ImageVector) {
    DASHBOARD(AppModule.DASHBOARD, Icons.Filled.Dashboard),
    FINANCE(AppModule.FINANCE, Icons.Filled.AccountBalance),
    CRM(AppModule.CRM, Icons.Filled.Group),
    PROCUREMENT(AppModule.PROCUREMENT, Icons.Filled.LocalShipping),
    INVENTORY(AppModule.INVENTORY, Icons.Filled.Inventory2),
    HR(AppModule.HR, Icons.Filled.Badge),
    PROJECTS(AppModule.PROJECTS, Icons.Filled.WorkOutline),
    DOCUMENTS(AppModule.DOCUMENTS, Icons.Filled.Description),
    REPORTS(AppModule.REPORTS, Icons.Filled.Analytics),
    RAED_AI(AppModule.AI, Icons.Filled.AutoAwesome),
    SETTINGS(AppModule.SETTINGS, Icons.Filled.Settings),
    SUPER_ADMIN(null, Icons.Filled.AdminPanelSettings)
}

@Composable
fun destinationLabel(dest: RaedDestination): String {
    val s = LocalAppStrings.current
    return when (dest) {
        RaedDestination.DASHBOARD -> s.dashboard
        RaedDestination.FINANCE -> s.finance
        RaedDestination.CRM -> s.crm
        RaedDestination.PROCUREMENT -> s.procurement
        RaedDestination.INVENTORY -> s.inventory
        RaedDestination.HR -> s.hr
        RaedDestination.PROJECTS -> s.projects
        RaedDestination.DOCUMENTS -> s.documents
        RaedDestination.REPORTS -> s.reports
        RaedDestination.RAED_AI -> s.raedAi
        RaedDestination.SETTINGS -> s.settings
        RaedDestination.SUPER_ADMIN -> s.superAdmin
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RaedAdaptiveShell(
    activeOrg: Organization?,
    organizations: List<Organization>,
    selectedDestination: RaedDestination,
    isPlatformAdmin: Boolean,
    unreadNotificationsCount: Int,
    themeMode: AppThemeMode,
    userName: String,
    userEmail: String,
    canAccessModule: (AppModule) -> Boolean,
    onSelectDestination: (RaedDestination) -> Unit,
    onSelectOrganization: (String) -> Unit,
    onCreateOrganizationClick: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    onChangeLanguage: (AppLanguage) -> Unit,
    onToggleTheme: (AppThemeMode) -> Unit,
    onSignOut: () -> Unit,
    content: @Composable () -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var sidebarCollapsed by remember { mutableStateOf(false) }

    val availableDestinations = RaedDestination.entries.filter { dest ->
        when (dest) {
            RaedDestination.SUPER_ADMIN -> isPlatformAdmin
            else -> dest.module == null || canAccessModule(dest.module)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpandedScreen = maxWidth >= 840.dp

        val drawerContent: @Composable (Boolean) -> Unit = { compactRail ->
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(if (compactRail) 84.dp else 280.dp)
                    .background(MaterialTheme.colorScheme.surface)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (compactRail) Arrangement.Center else Arrangement.SpaceBetween
                ) {
                    if (!compactRail) {
                        RaedLogoImage(height = 32.dp)
                    } else {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("R", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (isExpandedScreen) {
                        IconButton(onClick = { sidebarCollapsed = !sidebarCollapsed }) {
                            Icon(Icons.Filled.Menu, contentDescription = "Toggle Sidebar")
                        }
                    }
                }

                if (!compactRail && activeOrg != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectDestination(RaedDestination.SETTINGS) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.Business,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeOrg.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${activeOrg.planTier} · ${activeOrg.currency}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                availableDestinations.forEach { dest ->
                    val selected = dest == selectedDestination
                    val label = destinationLabel(dest)
                    NavigationDrawerItem(
                        icon = {
                            Icon(
                                imageVector = dest.icon,
                                contentDescription = label
                            )
                        },
                        label = {
                            if (!compactRail) {
                                Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        },
                        selected = selected,
                        onClick = {
                            onSelectDestination(dest)
                            scope.launch { drawerState.close() }
                        },
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .padding(vertical = 2.dp)
                            .testTag("nav_${dest.name.lowercase()}")
                    )
                }

                if (!compactRail) {
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(10.dp))
                    if (organizations.size > 1) {
                        Text(
                            text = strings.switchOrganization,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                        organizations.forEach { org ->
                            Text(
                                text = "• ${org.name}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (org.id == activeOrg?.id) FontWeight.Bold else FontWeight.Normal,
                                color = if (org.id == activeOrg?.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectOrganization(org.id)
                                        scope.launch { drawerState.close() }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    Text(
                        text = "+ ${strings.createOrganization}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onCreateOrganizationClick()
                                scope.launch { drawerState.close() }
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = userName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                    Text(
                        text = userEmail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = strings.signOut,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSignOut() }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("sign_out_button")
                    )
                }
            }
        }

        val mainScaffold: @Composable () -> Unit = {
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        navigationIcon = {
                            if (!isExpandedScreen) {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("drawer_menu_button")
                                ) {
                                    Icon(Icons.Filled.Menu, contentDescription = "Menu")
                                }
                            }
                        },
                        title = {
                            Column {
                                Text(
                                    text = destinationLabel(selectedDestination),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (activeOrg != null && selectedDestination != RaedDestination.SUPER_ADMIN) {
                                    Text(
                                        text = activeOrg.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = onOpenSearch,
                                modifier = Modifier.testTag("universal_search_button")
                            ) {
                                Icon(Icons.Filled.Search, contentDescription = strings.searchPlaceholder)
                            }
                            IconButton(
                                onClick = onOpenNotifications,
                                modifier = Modifier.testTag("notifications_button")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (unreadNotificationsCount > 0) {
                                            Badge { Text(unreadNotificationsCount.toString()) }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Filled.Notifications, contentDescription = strings.notifications)
                                }
                            }
                            IconButton(
                                onClick = {
                                    val next = when (language) {
                                        AppLanguage.AR -> AppLanguage.EN
                                        AppLanguage.EN -> AppLanguage.FR
                                        AppLanguage.FR -> AppLanguage.AR
                                    }
                                    onChangeLanguage(next)
                                },
                                modifier = Modifier.testTag("language_cycle_button")
                            ) {
                                Icon(Icons.Filled.Language, contentDescription = strings.languageLabel)
                            }
                            IconButton(
                                onClick = {
                                    val next = if (themeMode == AppThemeMode.DARK) AppThemeMode.LIGHT else AppThemeMode.DARK
                                    onToggleTheme(next)
                                },
                                modifier = Modifier.testTag("theme_toggle_button")
                            ) {
                                Icon(
                                    imageVector = if (themeMode == AppThemeMode.DARK) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                    contentDescription = strings.darkMode
                                )
                            }
                        }
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(innerPadding)
                ) {
                    content()
                }
            }
        }

        if (isExpandedScreen) {
            PermanentNavigationDrawer(
                drawerContent = {
                    PermanentDrawerSheet(
                        drawerContainerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.width(if (sidebarCollapsed) 84.dp else 280.dp)
                    ) {
                        drawerContent(sidebarCollapsed)
                    }
                }
            ) {
                mainScaffold()
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(drawerContainerColor = MaterialTheme.colorScheme.surface) {
                        drawerContent(false)
                    }
                }
            ) {
                mainScaffold()
            }
        }
    }
}
