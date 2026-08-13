package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.PortfolioViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainAppLayout()
            }
        }
    }
}

sealed class NavigationItem(
    val route: String,
    val title: String,
    val selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector
) {
    object Dashboard : NavigationItem(
        route = "dashboard",
        title = "Dashboard",
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard
    )
    object Portfolio : NavigationItem(
        route = "portfolio",
        title = "Web Creator",
        selectedIcon = Icons.Filled.Language,
        unselectedIcon = Icons.Outlined.Language
    )
    object AIWorkbench : NavigationItem(
        route = "ai_workbench",
        title = "AI Bench",
        selectedIcon = Icons.Filled.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome
    )
    object Resume : NavigationItem(
        route = "resume",
        title = "Resume",
        selectedIcon = Icons.Filled.Article,
        unselectedIcon = Icons.Outlined.Article
    )
    object Analytics : NavigationItem(
        route = "analytics",
        title = "Analytics",
        selectedIcon = Icons.Filled.Analytics,
        unselectedIcon = Icons.Outlined.Analytics
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppLayout() {
    val viewModel: PortfolioViewModel = viewModel()
    var currentScreen by remember { mutableStateOf<NavigationItem>(NavigationItem.Dashboard) }

    val navItems = listOf(
        NavigationItem.Dashboard,
        NavigationItem.Portfolio,
        NavigationItem.AIWorkbench,
        NavigationItem.Resume,
        NavigationItem.Analytics
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(modifier = Modifier.padding(vertical = 4.dp)) {
                        Icon(
                            imageVector = Icons.Default.IntegrationInstructions,
                            contentDescription = "Logo",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "GitPortfolio",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(elevation = 2.dp)
                )
            )
        },
        bottomBar = {
            NavigationBar(
                windowInsets = WindowInsets.navigationBars,
                containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(elevation = 2.dp)
            ) {
                navItems.forEach { item ->
                    val isSelected = currentScreen.route == item.route
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { currentScreen = item },
                        label = { Text(item.title, style = MaterialTheme.typography.labelSmall) },
                        icon = {
                            Icon(
                                imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.title
                            )
                        },
                        modifier = Modifier.testTag("nav_${item.route}")
                    )
                }
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentScreen) {
                is NavigationItem.Dashboard -> DashboardScreen(viewModel = viewModel)
                is NavigationItem.Portfolio -> PortfolioScreen(viewModel = viewModel)
                is NavigationItem.AIWorkbench -> AIEnhancementsScreen(viewModel = viewModel)
                is NavigationItem.Resume -> ResumeScreen(viewModel = viewModel)
                is NavigationItem.Analytics -> AnalyticsScreen(viewModel = viewModel)
            }
        }
    }
}

// Helper to calculate custom Material 3 elevation surfaces
fun ColorScheme.surfaceColorAtElevation(elevation: androidx.compose.ui.unit.Dp): androidx.compose.ui.graphics.Color {
    return surface
}
