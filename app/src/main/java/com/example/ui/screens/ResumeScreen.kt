package com.example.ui.screens

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.widget.Toast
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.database.ResumeEntity
import com.example.data.database.RepositoryEntity
import com.example.ui.viewmodel.AiOperationState
import com.example.ui.viewmodel.PortfolioViewModel
import com.example.data.model.AtsResume
import com.example.data.model.AtsResumeParser
import androidx.compose.foundation.text.selection.SelectionContainer
import android.content.Intent
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.HtmlPortfolioGenerator
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ResumeScreen(
    viewModel: PortfolioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val profile by viewModel.profile.collectAsState()
    val repositories by viewModel.repositories.collectAsState()
    val resumesList by viewModel.resumesList.collectAsState()
    val config by viewModel.portfolioConfig.collectAsState()
    val aiState by viewModel.aiState.collectAsState()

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
                    imageVector = Icons.Outlined.Article,
                    contentDescription = "Resume Lock",
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "GitHub Profile Needed",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Please enter and sync your GitHub username on the Dashboard screen to configure your resumes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    // Active form state variables
    var resumeTitle by remember { mutableStateOf("My Technical Resume") }
    var selectedTemplate by remember { mutableStateOf("Modern Professional") } // "Modern Professional", "Tech Executive"
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var linkedin by remember { mutableStateOf("") }
    var website by remember { mutableStateOf("") }
    var currentBio by remember { mutableStateOf(profile!!.bio) }

    LaunchedEffect(config) {
        if (linkedin.isBlank() && config?.linkedinUrl?.isNotBlank() == true) {
            linkedin = config!!.linkedinUrl
        }
    }

    // Repos selection
    val activeRepos = repositories.filter { it.isSelectedForResume }

    // Bullet & Work Experience states
    var customBullets by remember { mutableStateOf<Map<Long, List<String>>>(emptyMap()) }
    var workExperiences by remember { mutableStateOf<List<com.example.data.model.AtsWorkExperience>>(emptyList()) }
    var targetRepoForBulletGen by remember { mutableStateOf<RepositoryEntity?>(activeRepos.firstOrNull()) }

    var expandedTemplate by remember { mutableStateOf(false) }
    var expandedRepoSelector by remember { mutableStateOf(false) }
    var showLinkedInExtractDialog by remember { mutableStateOf(false) }
    var rawLinkedInText by remember { mutableStateOf("") }

    var activeTab by remember { mutableStateOf(0) } // 0: Visual Form, 1: ATS JSON Schema, 2: HTML Portfolio

    // Construct the ATS Resume model dynamically
    val atsResume = remember(profile, activeRepos, email, phone, linkedin, website, currentBio, customBullets, workExperiences) {
        profile?.let { prof ->
            AtsResumeParser.parseToAtsResume(
                profile = prof,
                repositories = activeRepos,
                email = email,
                phone = phone,
                linkedin = linkedin,
                website = website,
                customBio = currentBio,
                customBullets = customBullets,
                workExperiences = workExperiences
            )
        }
    }

    val atsJsonString = remember(atsResume) {
        atsResume?.let { AtsResumeParser.toJson(it) } ?: "{}"
    }

    LaunchedEffect(repositories) {
        if (targetRepoForBulletGen == null && activeRepos.isNotEmpty()) {
            targetRepoForBulletGen = activeRepos.first()
        }
    }

    LaunchedEffect(aiState) {
        val activeAiState = aiState
        if (activeAiState is AiOperationState.Success && targetRepoForBulletGen != null) {
            val bullets = activeAiState.result.split("\n\n").map { it.trim() }.filter { it.isNotBlank() }
            if (bullets.size >= 3) {
                val updatedBullets = customBullets.toMutableMap()
                updatedBullets[targetRepoForBulletGen!!.id] = bullets
                customBullets = updatedBullets
                viewModel.clearAiState()
                Toast.makeText(context, "AI STAR bullets added successfully!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "ATS Resume Builder",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        // Custom Capsule Tab Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val tabs = listOf("Visual Form", "ATS JSON Schema", "HTML Portfolio")
            tabs.forEachIndexed { index, title ->
                val selected = activeTab == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .clickable { activeTab = index }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        if (activeTab == 0) {
            // Form Fields
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(text = "Resume Specifications", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                    OutlinedTextField(
                        value = resumeTitle,
                        onValueChange = { resumeTitle = it },
                        label = { Text("Resume Version Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    ExposedDropdownMenuBox(
                        expanded = expandedTemplate,
                        onExpandedChange = { expandedTemplate = !expandedTemplate }
                    ) {
                        OutlinedTextField(
                            value = selectedTemplate,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("ATS Design Template") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedTemplate) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = expandedTemplate,
                            onDismissRequest = { expandedTemplate = false }
                        ) {
                            listOf("Modern Professional", "Tech Executive").forEach { temp ->
                                DropdownMenuItem(
                                    text = { Text(temp) },
                                    onClick = {
                                        selectedTemplate = temp
                                        expandedTemplate = false
                                    }
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Email") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("Phone") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = linkedin,
                            onValueChange = { linkedin = it },
                            label = { Text("LinkedIn URL") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = website,
                            onValueChange = { website = it },
                            label = { Text("Portfolio Link") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    OutlinedTextField(
                        value = currentBio,
                        onValueChange = { currentBio = it },
                        label = { Text("Professional Summary") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            // LinkedIn Work Experience Card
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
                        Icon(Icons.Default.Work, contentDescription = "LinkedIn Experience", tint = Color(0xFF0A66C2))
                        Text(
                            text = "LinkedIn Work Experience",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = "Enrich your ATS resume with your corporate & internship experience extracted automatically from your LinkedIn profile.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (workExperiences.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            workExperiences.forEachIndexed { index, exp ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${exp.role} @ ${exp.company}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            IconButton(
                                                onClick = {
                                                    workExperiences = workExperiences.filterIndexed { i, _ -> i != index }
                                                },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Close,
                                                    contentDescription = "Remove",
                                                    modifier = Modifier.size(16.dp),
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${exp.period}${if (exp.location.isNotBlank()) " | ${exp.location}" else ""}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF0A66C2)
                                        )
                                        if (exp.description.isNotBlank()) {
                                            Text(
                                                text = exp.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        exp.bullets.forEach { b ->
                                            Text(
                                                text = "• $b",
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.padding(start = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { showLinkedInExtractDialog = true },
                        modifier = Modifier.fillMaxWidth().testTag("extract_linkedin_experience_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A66C2))
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = "AI", tint = Color.White)
                            Text("Import Experience from LinkedIn", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Repository Bullets Gen via AI
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(text = "AI STAR Bullet Generator", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(text = "Select a repository to automatically generate 3 ATS-optimized resume bullet points following the Google X-Y-Z and STAR methodologies using Gemini.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    ExposedDropdownMenuBox(
                        expanded = expandedRepoSelector,
                        onExpandedChange = { expandedRepoSelector = !expandedRepoSelector }
                    ) {
                        OutlinedTextField(
                            value = targetRepoForBulletGen?.name ?: "Select Repository",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Target Project") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedRepoSelector) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = expandedRepoSelector,
                            onDismissRequest = { expandedRepoSelector = false }
                        ) {
                            activeRepos.forEach { repo ->
                                DropdownMenuItem(
                                    text = { Text(repo.name) },
                                    onClick = {
                                        targetRepoForBulletGen = repo
                                        expandedRepoSelector = false
                                        viewModel.clearAiState()
                                    }
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            if (targetRepoForBulletGen != null) {
                                viewModel.generateResumeBullets(
                                    targetRepoForBulletGen!!.name,
                                    targetRepoForBulletGen!!.description,
                                    targetRepoForBulletGen!!.language
                                )
                            }
                        },
                        enabled = targetRepoForBulletGen != null && aiState != AiOperationState.Loading,
                        modifier = Modifier.fillMaxWidth().testTag("generate_bullets_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (aiState is AiOperationState.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = "Bullets")
                                Text("Generate Bullets with AI")
                            }
                        }
                    }
                }
            }
        } else if (activeTab == 1) {
            // ATS JSON tab content
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ATS JSON Standard",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Standardized, parsed JSON schema representing your profile, technical skills, and projects.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        
                        val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
                        IconButton(
                            onClick = {
                                clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(atsJsonString))
                                Toast.makeText(context, "Copied ATS JSON to clipboard!", Toast.LENGTH_SHORT).show()
                            },
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy JSON",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 400.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF1E1E1E))
                            .padding(12.dp)
                            .verticalScroll(rememberScrollState())
                            .horizontalScroll(rememberScrollState())
                    ) {
                        SelectionContainer {
                            Text(
                                text = highlightJson(atsJsonString),
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }
        } else {
            atsResume?.let { resume ->
                HtmlWebsiteTabContent(
                    atsResume = resume,
                    profile = profile!!,
                    context = context
                )
            } ?: run {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Please enter your details in Visual Form first to build your portfolio.")
                }
            }
        }

        if (activeTab != 2) {
            // Live Resume View Preview
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(text = "Live ATS Resume Preview", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(350.dp)
                        .background(Color(0xFFE2E2E2))
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, Color.LightGray)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Header
                            Text(
                                text = (atsResume?.personalInfo?.name ?: profile!!.name).uppercase(),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center
                            )
                            
                            val contactInfoList = atsResume?.let {
                                listOfNotNull(
                                    it.personalInfo.email.takeIf { e -> e.isNotBlank() },
                                    it.personalInfo.phone.takeIf { p -> p.isNotBlank() },
                                    it.personalInfo.linkedin.takeIf { l -> l.isNotBlank() },
                                    it.personalInfo.website.takeIf { w -> w.isNotBlank() },
                                    it.personalInfo.location.takeIf { loc -> loc.isNotBlank() }
                                )
                            } ?: emptyList()
                            
                            Text(
                                text = contactInfoList.joinToString("  |  "),
                                fontSize = 7.5.sp,
                                color = Color.DarkGray,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center
                            )

                            Divider(color = Color.Black, thickness = 1.dp)

                            // Bio / Summary
                            val summaryText = atsResume?.summary ?: currentBio
                            if (summaryText.isNotBlank()) {
                                Text(text = "PROFESSIONAL SUMMARY", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                Text(text = summaryText, fontSize = 7.5.sp, color = Color.Black)
                                Divider(color = Color.LightGray, thickness = 0.5.dp)
                            }

                            // Skills Section
                            val skillsList = atsResume?.skills ?: emptyList()
                            if (skillsList.isNotEmpty()) {
                                Text(text = "TECHNICAL SKILLS", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                Text(
                                    text = skillsList.joinToString(", "),
                                    fontSize = 7.5.sp,
                                    color = Color.Black
                                )
                                Divider(color = Color.LightGray, thickness = 0.5.dp)
                            }

                            // Professional Experience Section
                            val expList = atsResume?.workExperiences ?: emptyList()
                            if (expList.isNotEmpty()) {
                                Text(text = "PROFESSIONAL WORK EXPERIENCE", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                expList.forEach { exp ->
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text(
                                                text = "${exp.role} - ${exp.company}${if (exp.location.isNotBlank()) " (${exp.location})" else ""}",
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.Black
                                            )
                                            Text(text = exp.period, fontSize = 7.sp, color = Color.Gray)
                                        }
                                        if (exp.description.isNotBlank()) {
                                            Text(text = exp.description, fontSize = 7.5.sp, color = Color.DarkGray)
                                        }
                                        exp.bullets.forEach { b ->
                                            Row(modifier = Modifier.padding(start = 6.dp)) {
                                                Text(text = "• ", fontSize = 7.5.sp, color = Color.Black)
                                                Text(text = b, fontSize = 7.5.sp, color = Color.Black)
                                            }
                                        }
                                    }
                                }
                                Divider(color = Color.LightGray, thickness = 0.5.dp)
                            }

                            // Projects Section
                            Text(text = "TECHNICAL PROJECTS", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                            val projectsList = atsResume?.projects ?: emptyList()
                            if (projectsList.isEmpty()) {
                                Text(text = "No projects selected.", fontSize = 7.5.sp, color = Color.Gray)
                            } else {
                                projectsList.forEach { proj ->
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text(
                                                text = "${proj.name} | ${proj.primaryLanguage}",
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.Black
                                            )
                                            Text(text = "GitHub", fontSize = 6.sp, color = Color(0xFF0066CC))
                                        }
                                        proj.bullets.forEach { b ->
                                            Row(modifier = Modifier.padding(start = 6.dp)) {
                                                Text(text = "• ", fontSize = 7.5.sp, color = Color.Black)
                                                Text(text = b, fontSize = 7.5.sp, color = Color.Black)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    val entity = ResumeEntity(
                        title = resumeTitle,
                        templateName = selectedTemplate,
                        bio = currentBio,
                        email = email,
                        phone = phone,
                        linkedin = linkedin,
                        website = website,
                        selectedRepoIdsJson = activeRepos.joinToString(",") { it.id.toString() },
                        skillTagsJson = "",
                        customBulletsJson = customBulletsToJson(customBullets),
                        workExperiencesJson = AtsResumeParser.workExperiencesToJson(workExperiences)
                    )
                    viewModel.saveResume(entity) {
                        Toast.makeText(context, "Draft Saved successfully!", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.weight(1f).testTag("save_resume_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Save Draft")
            }

            Button(
                onClick = {
                    atsResume?.let { resume ->
                        exportResumeToPdf(context, resume)
                    } ?: run {
                        Toast.makeText(context, "Please configure your profile first", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.weight(1.2f).testTag("export_pdf_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Download, contentDescription = "Export")
                    Text("Export PDF", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Saved Drafts List
        if (resumesList.isNotEmpty()) {
            Text(text = "Your Saved Drafts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            resumesList.forEach { draft ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = draft.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Text(text = "Template: ${draft.templateName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        Row {
                            IconButton(onClick = {
                                resumeTitle = draft.title
                                selectedTemplate = draft.templateName
                                email = draft.email
                                phone = draft.phone
                                linkedin = draft.linkedin
                                website = draft.website
                                currentBio = draft.bio
                                customBullets = jsonToCustomBullets(draft.customBulletsJson)
                                workExperiences = AtsResumeParser.workExperiencesFromJson(draft.workExperiencesJson)
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = "Load")
                            }

                            IconButton(onClick = { viewModel.deleteResume(draft.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
    }

    if (showLinkedInExtractDialog) {
        AlertDialog(
            onDismissRequest = {
                if (aiState !is AiOperationState.Loading) {
                    showLinkedInExtractDialog = false
                }
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Work, contentDescription = "LinkedIn", tint = Color(0xFF0A66C2))
                    Text("Import LinkedIn Experience", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Paste text from your LinkedIn Experience section, About section, or corporate resume below. Gemini AI will automatically extract roles, companies, dates, and bullet points into ATS-compliant experience blocks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = rawLinkedInText,
                        onValueChange = { rawLinkedInText = it },
                        label = { Text("Paste LinkedIn Profile / Experience Text") },
                        placeholder = { Text("Senior Software Engineer at Google (2022 - Present)\nLed Kotlin development for mobile applications...") },
                        minLines = 5,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth().testTag("linkedin_raw_text_input"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    if (aiState is AiOperationState.Loading) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color(0xFF0A66C2))
                            Text("Extracting work experience with AI...", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    if (aiState is AiOperationState.Error) {
                        Text(
                            text = (aiState as AiOperationState.Error).message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (rawLinkedInText.isNotBlank()) {
                            viewModel.extractLinkedInExperienceFromText(rawLinkedInText) { extractedList ->
                                workExperiences = workExperiences + extractedList
                                showLinkedInExtractDialog = false
                                rawLinkedInText = ""
                                viewModel.clearAiState()
                            }
                        }
                    },
                    enabled = rawLinkedInText.isNotBlank() && aiState !is AiOperationState.Loading,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A66C2)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Extract Experience", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showLinkedInExtractDialog = false
                        viewModel.clearAiState()
                    },
                    enabled = aiState !is AiOperationState.Loading
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

// Full PDF Drawing Flow using Android's standard PdfDocument, built directly from the AtsResume JSON model
fun exportResumeToPdf(
    context: Context,
    resume: AtsResume
) {
    val document = PdfDocument()
    // Standard A4 page size in PostScript points: 595 x 842 points
    val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
    val page = document.startPage(pageInfo)
    val canvas = page.canvas

    val paint = Paint().apply {
        color = android.graphics.Color.BLACK
        isAntiAlias = true
    }

    var yPos = 40f

    // Draw Name (Centered)
    paint.apply {
        textSize = 18f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText(resume.personalInfo.name.uppercase(), 297.5f, yPos, paint)
    yPos += 18f

    // Draw Contact Details (Centered)
    paint.apply {
        textSize = 8.5f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
    }
    
    val contactStr = listOfNotNull(
        resume.personalInfo.email.takeIf { it.isNotBlank() },
        resume.personalInfo.phone.takeIf { it.isNotBlank() },
        resume.personalInfo.linkedin.takeIf { it.isNotBlank() },
        resume.personalInfo.website.takeIf { it.isNotBlank() },
        resume.personalInfo.location.takeIf { it.isNotBlank() }
    ).joinToString("  |  ")
    
    canvas.drawText(contactStr, 297.5f, yPos, paint)
    yPos += 14f

    // Draw Line
    paint.strokeWidth = 1f
    canvas.drawLine(40f, yPos, 555f, yPos, paint)
    yPos += 18f

    // Draw Summary Header
    paint.apply {
        textSize = 11f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.LEFT
    }
    canvas.drawText("PROFESSIONAL SUMMARY", 40f, yPos, paint)
    yPos += 14f

    // Draw Summary Content (Wrap Text)
    paint.apply {
        textSize = 9f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    }
    yPos = drawStringWrapped(canvas, resume.summary, 40f, yPos, 515f, paint)
    yPos += 15f

    // Draw Skills Section if present
    if (resume.skills.isNotEmpty()) {
        paint.apply {
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("CORE TECHNICAL SKILLS", 40f, yPos, paint)
        yPos += 14f

        paint.apply {
            textSize = 9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val skillsStr = resume.skills.joinToString(", ")
        yPos = drawStringWrapped(canvas, skillsStr, 40f, yPos, 515f, paint)
        yPos += 15f
    }

    // Draw Professional Experience Section if present
    if (resume.workExperiences.isNotEmpty()) {
        paint.apply {
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText("PROFESSIONAL WORK EXPERIENCE", 40f, yPos, paint)
        yPos += 14f

        resume.workExperiences.forEach { exp ->
            if (yPos > 780f) return@forEach

            paint.apply {
                textSize = 10f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.LEFT
            }
            val roleCompany = "${exp.role} - ${exp.company}${if (exp.location.isNotBlank()) " (${exp.location})" else ""}"
            canvas.drawText(roleCompany, 40f, yPos, paint)

            paint.apply {
                textSize = 8.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText(exp.period, 555f, yPos, paint)
            yPos += 12f

            paint.textAlign = Paint.Align.LEFT

            if (exp.description.isNotBlank()) {
                paint.apply {
                    textSize = 8.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                }
                yPos = drawStringWrapped(canvas, exp.description, 48f, yPos, 507f, paint)
                yPos += 3f
            }

            exp.bullets.forEach { bullet ->
                paint.apply {
                    textSize = 8.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                }
                canvas.drawText("• ", 48f, yPos, paint)
                yPos = drawStringWrapped(canvas, bullet, 58f, yPos, 497f, paint)
                yPos += 2f
            }
            yPos += 8f
        }
    }

    // Draw Projects Header
    paint.apply {
        textSize = 11f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    canvas.drawText("SELECTED TECHNICAL PROJECTS", 40f, yPos, paint)
    yPos += 14f

    // Draw Projects
    resume.projects.forEach { proj ->
        if (yPos > 780f) return@forEach // Basic single-page bounds check

        paint.apply {
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("${proj.name}  |  ${proj.primaryLanguage}", 40f, yPos, paint)

        // Draw Repo Link (Right Aligned)
        paint.apply {
            textSize = 8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            textAlign = Paint.Align.RIGHT
        }
        val displayUrl = proj.repositoryUrl.replace("https://", "").replace("www.", "")
        canvas.drawText(displayUrl, 555f, yPos, paint)
        yPos += 12f

        paint.textAlign = Paint.Align.LEFT // Reset align

        proj.bullets.forEach { bullet ->
            paint.apply {
                textSize = 8.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            canvas.drawText("• ", 48f, yPos, paint)
            yPos = drawStringWrapped(canvas, bullet, 58f, yPos, 497f, paint)
            yPos += 2f
        }
        yPos += 8f
    }

    document.finishPage(page)

    // Save document to external files directory
    val file = File(context.getExternalFilesDir(null), "ATS_Resume_${System.currentTimeMillis()}.pdf")
    try {
        val stream = FileOutputStream(file)
        document.writeTo(stream)
        stream.close()
        Toast.makeText(context, "PDF saved to: ${file.absolutePath}", Toast.LENGTH_LONG).show()
    } catch (e: Exception) {
        Toast.makeText(context, "PDF generation failed: ${e.message}", Toast.LENGTH_SHORT).show()
    } finally {
        document.close()
    }
}

// Simple text wrap helper
fun drawStringWrapped(canvas: Canvas, text: String, x: Float, y: Float, width: Float, paint: Paint): Float {
    var currentY = y
    val paragraphs = text.split("\n")
    for (paragraph in paragraphs) {
        val words = paragraph.split(" ")
        var line = ""
        for (word in words) {
            val testLine = if (line.isEmpty()) word else "$line $word"
            val testWidth = paint.measureText(testLine)
            if (testWidth > width) {
                canvas.drawText(line, x, currentY, paint)
                line = word
                currentY += paint.textSize + 3.5f
            } else {
                line = testLine
            }
        }
        if (line.isNotEmpty()) {
            canvas.drawText(line, x, currentY, paint)
            currentY += paint.textSize + 3.5f
        }
    }
    return currentY
}

// Map<Long, List<String>> -> JSON string
fun customBulletsToJson(bullets: Map<Long, List<String>>): String {
    val stringKeyMap = bullets.mapKeys { it.key.toString() }
    val moshi = Moshi.Builder().build()
    val type = Types.newParameterizedType(Map::class.java, String::class.java, Types.newParameterizedType(List::class.java, String::class.java))
    val adapter = moshi.adapter<Map<String, List<String>>>(type)
    return adapter.toJson(stringKeyMap)
}

// JSON string -> Map<Long, List<String>>
fun jsonToCustomBullets(json: String?): Map<Long, List<String>> {
    if (json.isNullOrBlank()) return emptyMap()
    return try {
        val moshi = Moshi.Builder().build()
        val type = Types.newParameterizedType(Map::class.java, String::class.java, Types.newParameterizedType(List::class.java, String::class.java))
        val adapter = moshi.adapter<Map<String, List<String>>>(type)
        val stringKeyMap = adapter.fromJson(json) ?: emptyMap()
        stringKeyMap.mapKeys { it.key.toLongOrNull() ?: 0L }.filterKeys { it != 0L }
    } catch (e: Exception) {
        emptyMap()
    }
}

// Private JSON syntax highlighter
private fun highlightJson(json: String): androidx.compose.ui.text.AnnotatedString {
    return androidx.compose.ui.text.buildAnnotatedString {
        var i = 0
        val length = json.length
        while (i < length) {
            val char = json[i]
            when {
                char == '"' -> {
                    val start = i
                    i++
                    while (i < length && json[i] != '"') {
                        if (json[i] == '\\' && i + 1 < length) {
                            i += 2
                        } else {
                            i++
                        }
                    }
                    if (i < length) i++
                    val str = json.substring(start, i)
                    
                    var isKey = false
                    var peek = i
                    while (peek < length && json[peek].isWhitespace()) {
                        peek++
                    }
                    if (peek < length && json[peek] == ':') {
                        isKey = true
                    }
                    
                    if (isKey) {
                        withStyle(style = SpanStyle(color = Color(0xFFDCDCAA), fontWeight = FontWeight.Bold)) { // Golden-yellow for keys
                            append(str)
                        }
                    } else {
                        withStyle(style = SpanStyle(color = Color(0xFFCE9178))) { // Terracotta/green-orange for string values
                            append(str)
                        }
                    }
                }
                char in "{}[]," -> {
                    withStyle(style = SpanStyle(color = Color(0xFF808080))) { // Gray brackets
                        append(char)
                    }
                    i++
                }
                char == ':' -> {
                    withStyle(style = SpanStyle(color = Color(0xFF56B6C2))) { // Teal colon
                        append(char)
                    }
                    i++
                }
                char.isDigit() -> {
                    val start = i
                    while (i < length && (json[i].isDigit() || json[i] == '.')) {
                        i++
                    }
                    val num = json.substring(start, i)
                    withStyle(style = SpanStyle(color = Color(0xFFB5CEA8))) { // Soft light green for numbers
                        append(num)
                    }
                }
                else -> {
                    append(char)
                    i++
                }
            }
        }
    }
}

@Composable
fun HtmlWebsiteTabContent(
    atsResume: AtsResume,
    profile: com.example.data.database.GitHubProfileEntity,
    context: android.content.Context
) {
    var websiteTemplate by remember { mutableStateOf("Minimal Slate") }
    var isCodeViewerExpanded by remember { mutableStateOf(false) }

    val htmlContent = remember(atsResume, websiteTemplate) {
        HtmlPortfolioGenerator.generateHtml(atsResume, websiteTemplate)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Template Selection
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Choose Website Style Template",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                val templates = listOf(
                    Triple("Minimal Slate", "Clean, high-contrast typography, focus on readability", Icons.Default.VerticalAlignBottom),
                    Triple("Cosmic Cyber", "Glowing grid boundaries, dark visual theme, sci-fi typography", Icons.Default.BlurOn),
                    Triple("Warm Editorial", "Spacious serif layouts, earth tones, creative magazine aura", Icons.Default.AutoStories)
                )

                templates.forEach { (name, desc, icon) ->
                    val isSelected = websiteTemplate == name
                    Card(
                        onClick = { websiteTemplate = name },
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

                            RadioButton(selected = isSelected, onClick = { websiteTemplate = name })
                        }
                    }
                }
            }
        }

        // 2. Interactive Browser Frame
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Live Interactive Website Preview",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                // Simulated Browser Top Bar
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 0.dp, bottomEnd = 0.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Three browser dots
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(Color(0xFFFF5F56), Color(0xFFFFBD2E), Color(0xFF27C93F)).forEach { color ->
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        // Address Bar
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .height(26.dp),
                            shape = RoundedCornerShape(6.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Secure",
                                    tint = Color(0xFF4CAF50),
                                    modifier = Modifier.size(10.dp)
                                )
                                Text(
                                    text = "localhost/portfolio_website.html",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // WebView Container
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp)
                        .clip(RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp))
                        .background(Color.White)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp))
                ) {
                    if (htmlContent.isNotBlank()) {
                        AndroidView(
                            factory = { ctx ->
                                android.webkit.WebView(ctx).apply {
                                    webViewClient = android.webkit.WebViewClient()
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.useWideViewPort = true
                                    settings.loadWithOverviewMode = true
                                }
                            },
                            update = { webView ->
                                webView.loadDataWithBaseURL(null, htmlContent, "text/html", "UTF-8", null)
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
            }
        }

        // 3. Export & Action Buttons Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
            Button(
                onClick = {
                    clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(htmlContent))
                    android.widget.Toast.makeText(context, "Copied Website HTML to clipboard!", android.widget.Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy")
                    Text("Copy Code", fontWeight = FontWeight.Bold)
                }
            }

            Button(
                onClick = {
                    val fileName = "${(atsResume.personalInfo.name).lowercase().replace(" ", "_")}_portfolio_website.html"
                    saveHtmlToDownloads(context, htmlContent, fileName)
                },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Download, contentDescription = "Save")
                    Text("Save HTML", fontWeight = FontWeight.Bold)
                }
            }

            Button(
                onClick = {
                    try {
                        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(android.content.Intent.EXTRA_SUBJECT, "My Professional HTML Portfolio Website")
                            putExtra(android.content.Intent.EXTRA_TEXT, htmlContent)
                        }
                        context.startActivity(android.content.Intent.createChooser(intent, "Share Website HTML Code"))
                    } catch (e: Exception) {
                        android.widget.Toast.makeText(context, "Error sharing code: ${e.localizedMessage}", android.widget.Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Share, contentDescription = "Share")
                    Text("Share Site", fontWeight = FontWeight.Bold)
                }
            }
        }

        // 4. Source Code Accordion
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isCodeViewerExpanded = !isCodeViewerExpanded }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Code, contentDescription = "Code", tint = MaterialTheme.colorScheme.primary)
                        Text("View Raw Production-Ready HTML Code", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    }
                    Icon(
                        imageVector = if (isCodeViewerExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Expand",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (isCodeViewerExpanded) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF1E1E1E))
                            .padding(12.dp)
                            .verticalScroll(rememberScrollState())
                            .horizontalScroll(rememberScrollState())
                    ) {
                        SelectionContainer {
                            Text(
                                text = htmlContent,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                color = Color(0xFFA9B7C6)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun saveHtmlToDownloads(context: android.content.Context, htmlContent: String, fileName: String) {
    try {
        val resolver = context.contentResolver
        val contentValues = android.content.ContentValues().apply {
            put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "text/html")
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS)
            }
        }
        val uri = resolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
        if (uri != null) {
            resolver.openOutputStream(uri)?.use { outputStream ->
                outputStream.write(htmlContent.toByteArray())
            }
            android.widget.Toast.makeText(context, "Successfully saved $fileName to Downloads!", android.widget.Toast.LENGTH_LONG).show()
        } else {
            val file = java.io.File(context.getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS), fileName)
            file.writeText(htmlContent)
            android.widget.Toast.makeText(context, "Saved to App Storage: ${file.absolutePath}", android.widget.Toast.LENGTH_LONG).show()
        }
    } catch (e: java.lang.Exception) {
        try {
            val file = java.io.File(context.getExternalFilesDir(null), fileName)
            file.writeText(htmlContent)
            android.widget.Toast.makeText(context, "Saved to App Folder: ${file.name}", android.widget.Toast.LENGTH_LONG).show()
        } catch (ex: java.lang.Exception) {
            android.widget.Toast.makeText(context, "Error saving HTML: ${ex.localizedMessage}", android.widget.Toast.LENGTH_LONG).show()
        }
    }
}
