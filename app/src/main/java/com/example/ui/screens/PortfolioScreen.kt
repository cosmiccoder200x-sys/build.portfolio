package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.database.PortfolioConfigEntity
import com.example.ui.viewmodel.GitHubFetchState
import com.example.ui.viewmodel.PortfolioViewModel
import coil.compose.AsyncImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortfolioScreen(
    viewModel: PortfolioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val profile by viewModel.profile.collectAsState()
    val config by viewModel.portfolioConfig.collectAsState()
    val fetchState by viewModel.fetchState.collectAsState()
    val apiUserDetails by viewModel.apiUserDetails.collectAsState()

    LaunchedEffect(profile) {
        profile?.let {
            if (apiUserDetails == null || apiUserDetails?.username != it.username) {
                viewModel.fetchDirectApiUserDetails(it.username, viewModel.patToken.value)
            }
        }
    }

    if (profile == null) {
        Box(
            modifier = modifier.fillMaxSize().padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.DashboardCustomize,
                    contentDescription = "Lock",
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "No GitHub Profile Synced",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Please enter and sync your GitHub username on the Dashboard screen to configure your portfolio.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    // Active Config State
    val activeConfig = config ?: PortfolioConfigEntity(username = profile!!.username)
    var templateName by remember(config) { mutableStateOf(activeConfig.templateName) }
    var isDarkMode by remember(config) { mutableStateOf(activeConfig.isDarkMode) }
    var customDomain by remember(config) { mutableStateOf(activeConfig.customDomain) }
    var showContributionGraph by remember(config) { mutableStateOf(activeConfig.showContributionGraph) }
    var seoTitle by remember(config) { mutableStateOf(activeConfig.seoTitle) }
    var seoDescription by remember(config) { mutableStateOf(activeConfig.seoDescription) }
    var seoKeywords by remember(config) { mutableStateOf(activeConfig.seoKeywords) }
    var customBio by remember(config) { mutableStateOf(activeConfig.customBio) }
    var linkedinUrl by remember(config) { mutableStateOf(activeConfig.linkedinUrl) }

    // Device size preview state
    var previewDevice by remember { mutableStateOf("Desktop") } // "Desktop", "Tablet", "Mobile"

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Portfolio Generator",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        // Template Selection
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Choose Design Template",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                val templates = listOf(
                    Triple("Minimal Slate", "Clean, high-contrast typography, focus on readability", Icons.Default.VerticalAlignBottom),
                    Triple("Cosmic Cyber", "Glowing grid boundaries, dark visual theme, sci-fi typography", Icons.Default.BlurOn),
                    Triple("Warm Editorial", "Spacious serif layouts, earth tones, creative magazine aura", Icons.Default.AutoStories)
                )

                templates.forEach { (name, desc, icon) ->
                    val isSelected = templateName == name
                    Card(
                        onClick = { templateName = name },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = name,
                                    tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                Text(text = desc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }

                            RadioButton(selected = isSelected, onClick = { templateName = name })
                        }
                    }
                }
            }
        }

        // Live Layout Preview Box (Responsive Device Mockup)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Live Interactive Preview",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    // Device Toggles
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(2.dp)
                    ) {
                        val devices = listOf("Desktop", "Tablet", "Mobile")
                        devices.forEach { dev ->
                            val isCurrent = previewDevice == dev
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isCurrent) MaterialTheme.colorScheme.primary else Color.Transparent)
                                    .clickable { previewDevice = dev }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = dev,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCurrent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Dynamic Aspect Ratio / Sizing of Preview Frame
                val widthFraction = when (previewDevice) {
                    "Mobile" -> 0.65f
                    "Tablet" -> 0.85f
                    else -> 1f
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .background(if (isDarkMode) Color(0xFF1E1E24) else Color(0xFFF0F2F5))
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth(widthFraction)
                            .fillMaxHeight()
                            .shadow(8.dp, RoundedCornerShape(12.dp)),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDarkMode) Color(0xFF121212) else Color.White
                        ),
                        border = BorderStroke(1.dp, if (isDarkMode) Color(0xFF333333) else Color(0xFFEEEEEE))
                    ) {
                        // Render Mini Generated Web View
                        when (templateName) {
                            "Minimal Slate" -> MinimalSlatePreview(profile!!, isDarkMode, customBio)
                            "Cosmic Cyber" -> CosmicCyberPreview(profile!!, isDarkMode, customBio)
                            else -> WarmEditorialPreview(profile!!, isDarkMode, customBio)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DarkMode, contentDescription = "Dark")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Dark Mode Enabled", style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(checked = isDarkMode, onCheckedChange = { isDarkMode = it })
                }
            }
        }

        // Custom Domain & SEO Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "SEO & Custom Domain",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = customDomain,
                    onValueChange = { customDomain = it },
                    label = { Text("Custom Domain") },
                    placeholder = { Text("e.g. www.johnsmith.dev") },
                    leadingIcon = { Icon(Icons.Default.Language, contentDescription = "Domain") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                if (customDomain.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f))
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("DNS Configuration Guide:", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text("1. Point an A record @ to 185.199.108.153 (GitHub Pages IP).", style = MaterialTheme.typography.labelSmall)
                            Text("2. Point a CNAME record www to ${profile!!.username.lowercase()}.github.io.", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                OutlinedTextField(
                    value = seoTitle,
                    onValueChange = { seoTitle = it },
                    label = { Text("SEO Meta Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = seoDescription,
                    onValueChange = { seoDescription = it },
                    label = { Text("SEO Meta Description") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = seoKeywords,
                    onValueChange = { seoKeywords = it },
                    label = { Text("SEO Meta Keywords") },
                    placeholder = { Text("developer, portfolio, kotlin") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = linkedinUrl,
                    onValueChange = { linkedinUrl = it },
                    label = { Text("LinkedIn Profile URL") },
                    placeholder = { Text("https://www.linkedin.com/in/username") },
                    leadingIcon = { Icon(Icons.Default.Work, contentDescription = "LinkedIn", tint = Color(0xFF0A66C2)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("portfolio_linkedin_url_input"),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        // Deployment & Action panel
        Button(
            onClick = {
                // Save current configuration
                val updatedConfig = PortfolioConfigEntity(
                    username = profile!!.username,
                    templateName = templateName,
                    isDarkMode = isDarkMode,
                    customDomain = customDomain,
                    showContributionGraph = showContributionGraph,
                    seoTitle = seoTitle,
                    seoDescription = seoDescription,
                    seoKeywords = seoKeywords,
                    customBio = customBio,
                    linkedinUrl = linkedinUrl,
                    deployedUrl = activeConfig.deployedUrl,
                    lastDeployed = activeConfig.lastDeployed
                )
                viewModel.savePortfolioConfig(updatedConfig)

                // Trigger deployment
                viewModel.deployPortfolio { url ->
                    // Callback on success
                }
            },
            enabled = fetchState != GitHubFetchState.Loading,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("deploy_portfolio_button"),
            shape = RoundedCornerShape(12.dp)
        ) {
            if (fetchState == GitHubFetchState.Loading) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Publish, contentDescription = "Deploy")
                    Text("Deploy Portfolio Website", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Deployed Status indicator
        if (activeConfig.deployedUrl.isNotBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = "Done", tint = MaterialTheme.colorScheme.onPrimary)
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text("Deployment Successful", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = activeConfig.deployedUrl,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(activeConfig.deployedUrl))
                                    context.startActivity(intent)
                                } catch (e: Exception) {}
                            }
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            try {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(activeConfig.deployedUrl))
                                context.startActivity(intent)
                            } catch (e: Exception) {}
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Visit Site")
                    }
                }
            }
        }

        // Live Portfolio Showcase & Profile README.md Gallery
        PortfolioGallerySection(
            apiUserDetails = apiUserDetails,
            fetchState = fetchState,
            linkedinUrl = linkedinUrl
        )
    }
}

@Composable
fun PortfolioGallerySection(
    apiUserDetails: com.example.data.api.GitHubUserFullDetails?,
    fetchState: GitHubFetchState,
    linkedinUrl: String = ""
) {
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("portfolio_gallery_section"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header with pulsating "LIVE" badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.GridView,
                        contentDescription = "Grid",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        Text(
                            text = "PORTFOLIO GALLERY",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Live API Sourced Grid Showcase",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Pulsating "Live" indicator
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF4CAF50)) // Pulsating green
                    )
                    Text(
                        text = "LIVE FEED",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (fetchState == GitHubFetchState.Loading && apiUserDetails == null) {
                // Loading Placeholder State
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(36.dp),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 3.dp
                    )
                    Text(
                        text = "Sourcing codebases and profile README...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else if (apiUserDetails == null) {
                // Empty state if profile not loaded
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudSync,
                            contentDescription = "Sync",
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                        Text(
                            text = "Waiting for Sync Details",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                // Live Sourced profile card
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AsyncImage(
                        model = apiUserDetails.avatarUrl,
                        contentDescription = "Avatar",
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = apiUserDetails.name ?: apiUserDetails.username,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        apiUserDetails.bio?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (linkedinUrl.isNotBlank()) {
                        IconButton(
                            onClick = {
                                try {
                                    val url = if (linkedinUrl.startsWith("http")) linkedinUrl else "https://$linkedinUrl"
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                    context.startActivity(intent)
                                } catch (e: Exception) {}
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Work,
                                contentDescription = "LinkedIn",
                                tint = Color(0xFF0A66C2)
                            )
                        }
                    }
                }

                // Grid Gallery of Repositories
                Text(
                    text = "REPOSITORIES GRID GALLERY",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                val repos = apiUserDetails.topRepositories
                if (repos.isEmpty()) {
                    Text(
                        text = "No public repositories found for this account.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Chunking to simulate responsive 2-column grid inside parent scrollable Column
                        repos.chunked(2).forEach { rowRepos ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowRepos.forEach { repo ->
                                    Card(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                try {
                                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(repo.html_url))
                                                    context.startActivity(intent)
                                                } catch (e: Exception) {}
                                            },
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.surface
                                        ),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Folder,
                                                    contentDescription = "Repo",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = repo.name,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }

                                            Text(
                                                text = repo.description ?: "No description provided.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                // Language badge
                                                if (!repo.language.isNullOrBlank()) {
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))
                                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                                    ) {
                                                        Text(
                                                            text = repo.language,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.primary,
                                                            fontWeight = FontWeight.Medium
                                                        )
                                                    }
                                                } else {
                                                    Spacer(modifier = Modifier.width(1.dp))
                                                }

                                                // Stars & Forks
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.StarBorder,
                                                            contentDescription = "Stars",
                                                            tint = Color(0xFFFFB300),
                                                            modifier = Modifier.size(12.dp)
                                                        )
                                                        Text(
                                                            text = repo.stargazers_count.toString(),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }

                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.ForkRight,
                                                            contentDescription = "Forks",
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(12.dp)
                                                        )
                                                        Text(
                                                            text = repo.forks_count.toString(),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                // Fill row if single item
                                if (rowRepos.size < 2) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // Profile README Panel
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = "README",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "PROFILE README.MD",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp)
                    ) {
                        val readmeText = apiUserDetails.readmeContent
                        if (!readmeText.isNullOrBlank()) {
                            Text(
                                text = readmeText,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "No custom profile README found.",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Create a public repo matching your username with a README.md to show here.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// Extension to get dark color schemes for the browser mock
fun MaterialTheme.neutralDarkOrLight(isDark: Boolean): Color {
    return if (isDark) Color(0xFF1E1E24) else Color(0xFFF0F2F5)
}

// Browser preview templates
@Composable
fun MinimalSlatePreview(profile: com.example.data.database.GitHubProfileEntity, isDark: Boolean, customBio: String) {
    val textColor = if (isDark) Color.White else Color.Black
    val secondaryText = if (isDark) Color.LightGray else Color.DarkGray
    val accentColor = Color(0xFF6200EE)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(text = profile.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = textColor)
        Text(text = "Software Engineer", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = accentColor)
        Divider(color = if (isDark) Color.DarkGray else Color.LightGray)
        Text(text = customBio.ifBlank { profile.bio }, fontSize = 9.sp, color = secondaryText)
        Text(text = "Projects", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = textColor)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("PortfolioApp", "GeminiEngine").forEach { name ->
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF1E1E1E) else Color(0xFFF9F9F9)),
                    border = BorderStroke(1.dp, if (isDark) Color(0xFF333333) else Color(0xFFE0E0E0))
                ) {
                    Column(modifier = Modifier.padding(6.dp)) {
                        Text(text = name, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = textColor)
                        Text(text = "Built with Kotlin", fontSize = 6.sp, color = secondaryText)
                    }
                }
            }
        }
    }
}

@Composable
fun CosmicCyberPreview(profile: com.example.data.database.GitHubProfileEntity, isDark: Boolean, customBio: String) {
    val textColor = if (isDark) Color(0xFF00FFCC) else Color(0xFF003366)
    val secondaryText = if (isDark) Color.LightGray else Color.DarkGray
    val gridColor = if (isDark) Color(0xFF005544) else Color(0xFFCCDDF3)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
            .verticalScroll(rememberScrollState())
            .drawBehind {
                // Cyberpunk decorative background grid lines
                val step = 40f
                for (x in 0..size.width.toInt() step step.toInt()) {
                    drawLine(gridColor, Offset(x.toFloat(), 0f), Offset(x.toFloat(), size.height), strokeWidth = 1f)
                }
                for (y in 0..size.height.toInt() step step.toInt()) {
                    drawLine(gridColor, Offset(0f, y.toFloat()), Offset(size.width, y.toFloat()), strokeWidth = 1f)
                }
            },
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(Color(0xFF00FFCC)))
            Column {
                Text(text = profile.name.uppercase(), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = textColor, fontFamily = FontFamily.Monospace)
                Text(text = "SECURE_NET_PROFILE // ENG_MAIN", fontSize = 6.sp, color = secondaryText, fontFamily = FontFamily.Monospace)
            }
        }
        Text(text = customBio.ifBlank { profile.bio }, fontSize = 8.sp, color = if (isDark) Color.White else Color.Black, fontFamily = FontFamily.Monospace)
        Text(text = "> REPOSITORIES.BIN", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = textColor, fontFamily = FontFamily.Monospace)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, textColor, RoundedCornerShape(4.dp))
                .background(if (isDark) Color(0xFF0A1010) else Color(0xFFE6FFF9))
                .padding(6.dp)
        ) {
            Text(text = "[1] android-compose-gemini: Active model framework", fontSize = 7.sp, color = if (isDark) Color.White else Color.Black, fontFamily = FontFamily.Monospace)
        }
    }
}

@Composable
fun WarmEditorialPreview(profile: com.example.data.database.GitHubProfileEntity, isDark: Boolean, customBio: String) {
    val textColor = if (isDark) Color(0xFFF5E6CA) else Color(0xFF2C251E)
    val bodyColor = if (isDark) Color.LightGray else Color(0xFF53463B)
    val accentColor = Color(0xFF9E7E5A)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "The Work of ${profile.name}",
            fontSize = 15.sp,
            fontWeight = FontWeight.Light,
            color = textColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = "DESIGNER & ENGINEER",
            fontSize = 7.sp,
            fontWeight = FontWeight.Bold,
            color = accentColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(accentColor))
        Text(
            text = customBio.ifBlank { profile.bio },
            fontSize = 9.sp,
            color = bodyColor,
            textAlign = TextAlign.Justify,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
