package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.database.RepositoryEntity
import com.example.ui.viewmodel.AiOperationState
import com.example.ui.viewmodel.PortfolioViewModel

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AIEnhancementsScreen(
    viewModel: PortfolioViewModel,
    modifier: Modifier = Modifier
) {
    val profile by viewModel.profile.collectAsState()
    val repositories by viewModel.repositories.collectAsState()
    val aiState by viewModel.aiState.collectAsState()

    var activeTab by remember { mutableStateOf("Bio Optimizer") } // "Bio Optimizer", "Skill Finder", "Repo Refiner"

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
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = "AI Lock",
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "GitHub Profile Needed",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Please enter and sync your GitHub username on the Dashboard screen to use AI enhancements.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "AI Portfolio Enhancements",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        // Tab Selector Row
        ScrollableTabRow(
            selectedTabIndex = when (activeTab) {
                "Bio Optimizer" -> 0
                "Skill Finder" -> 1
                "Tech Summary" -> 2
                "LinkedIn Optimizer" -> 3
                else -> 4
            },
            edgePadding = 0.dp,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
        ) {
            Tab(
                selected = activeTab == "Bio Optimizer",
                onClick = { activeTab = "Bio Optimizer"; viewModel.clearAiState() },
                text = { Text("Bio Optimizer") },
                icon = { Icon(Icons.Default.BorderColor, contentDescription = "Bio") }
            )
            Tab(
                selected = activeTab == "Skill Finder",
                onClick = { activeTab = "Skill Finder"; viewModel.clearAiState() },
                text = { Text("Skill Suggester") },
                icon = { Icon(Icons.Default.AutoAwesome, contentDescription = "Skills") }
            )
            Tab(
                selected = activeTab == "Tech Summary",
                onClick = { activeTab = "Tech Summary"; viewModel.clearAiState() },
                text = { Text("Tech Summary") },
                icon = { Icon(Icons.Default.Psychology, contentDescription = "Analysis") }
            )
            Tab(
                selected = activeTab == "LinkedIn Optimizer",
                onClick = { activeTab = "LinkedIn Optimizer"; viewModel.clearAiState() },
                text = { Text("LinkedIn") },
                icon = { Icon(Icons.Default.Work, contentDescription = "LinkedIn") }
            )
            Tab(
                selected = activeTab == "Repo Refiner",
                onClick = { activeTab = "Repo Refiner"; viewModel.clearAiState() },
                text = { Text("Repo Optimizer") },
                icon = { Icon(Icons.Default.Dns, contentDescription = "Repos") }
            )
        }

        // Active View Container
        when (activeTab) {
            "Bio Optimizer" -> BioOptimizerView(viewModel, profile!!.name, profile!!.bio, repositories, aiState)
            "Skill Finder" -> SkillFinderView(viewModel, repositories, aiState)
            "Tech Summary" -> TechSummaryView(viewModel, profile!!.bio, repositories, aiState)
            "LinkedIn Optimizer" -> LinkedInOptimizerView(viewModel, profile!!.bio, repositories, aiState)
            "Repo Refiner" -> RepoRefinerView(viewModel, repositories, aiState)
        }
    }
}

@Composable
fun BioOptimizerView(
    viewModel: PortfolioViewModel,
    name: String,
    currentBio: String,
    repos: List<RepositoryEntity>,
    aiState: AiOperationState
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Professional Bio Optimizer",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Use Gemini to draft an high-impact, ATS-optimized developer bio. It scans your repositories, active languages, and profile descriptions to compile professional copy.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(12.dp)
            ) {
                Column {
                    Text("CURRENT BIO:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Text(currentBio, style = MaterialTheme.typography.bodySmall)
                }
            }

            Button(
                onClick = { viewModel.generateAiBio(name, currentBio, repos) },
                enabled = aiState != AiOperationState.Loading,
                modifier = Modifier.fillMaxWidth().testTag("optimize_bio_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = "AI")
                    Text("Write Professional Bio with AI")
                }
            }

            AiOutputResultCard(aiState, onApply = { generatedText ->
                val currentConfig = viewModel.portfolioConfig.value
                if (currentConfig != null) {
                    viewModel.savePortfolioConfig(currentConfig.copy(customBio = generatedText))
                }
                viewModel.clearAiState()
            })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SkillFinderView(
    viewModel: PortfolioViewModel,
    repos: List<RepositoryEntity>,
    aiState: AiOperationState
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "AI Skill Suggester",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "AI scans the code bases and tags of your repositories to suggest the most crucial technical skills and keywords you should list.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = { viewModel.generateSkillSuggestions(repos) },
                enabled = aiState != AiOperationState.Loading,
                modifier = Modifier.fillMaxWidth().testTag("suggest_skills_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Analytics, contentDescription = "Suggest")
                    Text("Suggest Core Technical Skills")
                }
            }

            if (aiState is AiOperationState.Loading) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            if (aiState is AiOperationState.Success) {
                val skills = remember(aiState) {
                    aiState.result.split(",").map { it.trim() }.filter { it.isNotBlank() }
                }

                Text(
                    text = "Suggested Skill Showcase:",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    skills.forEach { skill ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = skill,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TechSummaryView(
    viewModel: PortfolioViewModel,
    currentBio: String,
    repos: List<RepositoryEntity>,
    aiState: AiOperationState
) {
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
    val context = androidx.compose.ui.platform.LocalContext.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Repository Code Analysis & Technical Summary",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Gemini API performs a deep evaluation of your active codebases, repository tech stacks, stars, and contribution topics to construct an executive Technical Summary and categorized Skills Matrix.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = { viewModel.generateTechnicalSummaryAndSkills(repos, currentBio) },
                enabled = aiState != AiOperationState.Loading,
                modifier = Modifier.fillMaxWidth().testTag("analyze_code_contributions_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Psychology, contentDescription = "Analyze")
                    Text("Analyze Code Repositories with Gemini")
                }
            }

            if (aiState is AiOperationState.Loading) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator()
                        Text("Evaluating repository codebases...", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (aiState is AiOperationState.Success) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = "AI", tint = MaterialTheme.colorScheme.primary)
                                Text("Code Contribution Analysis", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }

                            IconButton(
                                onClick = {
                                    clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(aiState.result))
                                    android.widget.Toast.makeText(context, "Copied Technical Summary & Skills to clipboard!", android.widget.Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(18.dp))
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(12.dp)
                        ) {
                            SelectionContainer {
                                Text(
                                    text = aiState.result,
                                    style = MaterialTheme.typography.bodySmall,
                                    lineHeight = 20.sp
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val currentConfig = viewModel.portfolioConfig.value
                                if (currentConfig != null) {
                                    viewModel.savePortfolioConfig(currentConfig.copy(customBio = aiState.result))
                                    android.widget.Toast.makeText(context, "Applied to Resume & Portfolio Bio!", android.widget.Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Apply as Portfolio Summary")
                        }
                    }
                }
            }

            if (aiState is AiOperationState.Error) {
                Text(
                    text = aiState.message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepoRefinerView(
    viewModel: PortfolioViewModel,
    repos: List<RepositoryEntity>,
    aiState: AiOperationState
) {
    var selectedRepo by remember { mutableStateOf<RepositoryEntity?>(repos.firstOrNull()) }
    var expanded by remember { mutableStateOf(false) }

    LaunchedEffect(repos) {
        if (selectedRepo == null && repos.isNotEmpty()) {
            selectedRepo = repos.first()
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Repository Description & README Optimizer",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            // Spinner-like selector
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded }
            ) {
                OutlinedTextField(
                    value = selectedRepo?.name ?: "Select Repository",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Target Repository") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    shape = RoundedCornerShape(12.dp)
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    repos.forEach { repo ->
                        DropdownMenuItem(
                            text = { Text(repo.name) },
                            onClick = {
                                selectedRepo = repo
                                expanded = false
                                viewModel.clearAiState()
                            }
                        )
                    }
                }
            }

            if (selectedRepo != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("CURRENT DESCRIPTION:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text(selectedRepo!!.description, style = MaterialTheme.typography.bodySmall)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            viewModel.generateRepoDescription(
                                selectedRepo!!.id,
                                selectedRepo!!.name,
                                selectedRepo!!.description,
                                selectedRepo!!.language
                            )
                        },
                        enabled = aiState != AiOperationState.Loading,
                        modifier = Modifier.weight(1f).testTag("optimize_desc_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Optimize Description", fontSize = 11.sp)
                    }

                    Button(
                        onClick = {
                            viewModel.generateImprovedReadme(
                                selectedRepo!!.id,
                                selectedRepo!!.name,
                                selectedRepo!!.description,
                                selectedRepo!!.language
                            )
                        },
                        enabled = aiState != AiOperationState.Loading,
                        modifier = Modifier.weight(1f).testTag("generate_readme_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Draft README.md", fontSize = 11.sp)
                    }
                }

                // AI Output Block
                if (aiState is AiOperationState.Loading) {
                    Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                if (aiState is AiOperationState.Success) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = "AI", tint = MaterialTheme.colorScheme.primary)
                                Text("AI Optimized Output", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            }
                            
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = aiState.result,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.verticalScroll(rememberScrollState()).heightIn(max = 200.dp)
                                )
                            }

                            Text(
                                text = "✓ Applied & Cached Locally",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AiOutputResultCard(
    aiState: AiOperationState,
    onApply: (String) -> Unit
) {
    when (aiState) {
        is AiOperationState.Loading -> {
            Box(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }

        is AiOperationState.Success -> {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = "AI", tint = MaterialTheme.colorScheme.primary)
                        Text("AI Suggestion", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    }

                    Text(
                        text = aiState.result,
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Button(
                        onClick = { onApply(aiState.result) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Apply to Portfolio")
                    }
                }
            }
        }

        is AiOperationState.Error -> {
            Text(
                text = aiState.message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        else -> {}
    }
}

@Composable
fun LinkedInOptimizerView(
    viewModel: PortfolioViewModel,
    currentBio: String,
    repos: List<RepositoryEntity>,
    aiState: AiOperationState
) {
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
    val context = androidx.compose.ui.platform.LocalContext.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Work,
                    contentDescription = "LinkedIn",
                    tint = Color(0xFF0A66C2)
                )
                Text(
                    text = "LinkedIn Profile & Post Generator",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = "Generate recruiter-friendly LinkedIn Headlines, an engaging 'About Me' summary, and a viral LinkedIn showcase post crafted from your GitHub codebases.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = { viewModel.generateLinkedInProfileContent(repos, currentBio) },
                enabled = aiState != AiOperationState.Loading,
                modifier = Modifier.fillMaxWidth().testTag("generate_linkedin_content_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A66C2))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = "AI", tint = Color.White)
                    Text("Generate LinkedIn Package", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            if (aiState is AiOperationState.Loading) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(color = Color(0xFF0A66C2))
                        Text("Crafting your LinkedIn headline & story...", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (aiState is AiOperationState.Success) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF0A66C2).copy(alpha = 0.1f)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF0A66C2).copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "LinkedIn Strategy Output",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0A66C2)
                            )

                            IconButton(
                                onClick = {
                                    clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(aiState.result))
                                    android.widget.Toast.makeText(context, "Copied LinkedIn package to clipboard!", android.widget.Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(18.dp))
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(12.dp)
                        ) {
                            SelectionContainer {
                                Text(
                                    text = aiState.result,
                                    style = MaterialTheme.typography.bodySmall,
                                    lineHeight = 20.sp
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = {
                                    val currentConfig = viewModel.portfolioConfig.value
                                    if (currentConfig != null) {
                                        viewModel.savePortfolioConfig(currentConfig.copy(customBio = aiState.result))
                                        android.widget.Toast.makeText(context, "Saved to Portfolio Bio!", android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Use in Bio", fontSize = 12.sp)
                            }

                            OutlinedButton(
                                onClick = {
                                    try {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.linkedin.com/feed/"))
                                        context.startActivity(intent)
                                    } catch (e: Exception) {
                                        android.widget.Toast.makeText(context, "Unable to open LinkedIn", android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Open LinkedIn", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            if (aiState is AiOperationState.Error) {
                Text(
                    text = aiState.message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
