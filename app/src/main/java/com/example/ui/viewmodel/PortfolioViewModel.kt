package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.api.GeminiClient
import com.example.data.api.GitHubUserFullDetails
import com.example.data.database.AppDatabase
import com.example.data.database.GitHubProfileEntity
import com.example.data.database.PortfolioConfigEntity
import com.example.data.database.RepositoryEntity
import com.example.data.database.ResumeEntity
import com.example.data.repository.PortfolioRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface GitHubFetchState {
    object Idle : GitHubFetchState
    object Loading : GitHubFetchState
    object Success : GitHubFetchState
    data class Error(val message: String) : GitHubFetchState
}

sealed interface AiOperationState {
    object Idle : AiOperationState
    object Loading : AiOperationState
    data class Success(val result: String) : AiOperationState
    data class Error(val message: String) : AiOperationState
}

class PortfolioViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: PortfolioRepository

    private val _username = MutableStateFlow("")
    val username: StateFlow<String> = _username.asStateFlow()

    private val _patToken = MutableStateFlow("")
    val patToken: StateFlow<String> = _patToken.asStateFlow()

    private val _fetchState = MutableStateFlow<GitHubFetchState>(GitHubFetchState.Idle)
    val fetchState: StateFlow<GitHubFetchState> = _fetchState.asStateFlow()

    private val _aiState = MutableStateFlow<AiOperationState>(AiOperationState.Idle)
    val aiState: StateFlow<AiOperationState> = _aiState.asStateFlow()

    init {
        val database = AppDatabase.getDatabase(application)
        repository = PortfolioRepository(database)
        
        // Populate analytics on start
        viewModelScope.launch {
            repository.generateInitialAnalytics()
        }
    }

    // Dynamic flows depending on active username
    val profile: StateFlow<GitHubProfileEntity?> = _username
        .flatMapLatest { user ->
            if (user.isBlank()) flowOf(null)
            else repository.getProfileFlow(user)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val repositories: StateFlow<List<RepositoryEntity>> = _username
        .flatMapLatest { user ->
            if (user.isBlank()) flowOf(emptyList())
            else repository.getRepositoriesFlow(user)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val portfolioConfig: StateFlow<PortfolioConfigEntity?> = _username
        .flatMapLatest { user ->
            if (user.isBlank()) flowOf(null)
            else repository.getConfigFlow(user)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val resumesList: StateFlow<List<ResumeEntity>> = repository.getResumesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val analyticsList = repository.getAnalyticsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setUsernameAndToken(user: String, pat: String) {
        _username.value = user
        _patToken.value = pat
    }

    private val _apiUserDetails = MutableStateFlow<GitHubUserFullDetails?>(null)
    val apiUserDetails: StateFlow<GitHubUserFullDetails?> = _apiUserDetails.asStateFlow()

    fun fetchDirectApiUserDetails(username: String, patToken: String?) {
        if (username.isBlank()) {
            _fetchState.value = GitHubFetchState.Error("Username cannot be empty")
            return
        }
        viewModelScope.launch {
            _fetchState.value = GitHubFetchState.Loading
            try {
                val details = repository.fetchUserFullDetails(username, patToken)
                _apiUserDetails.value = details
                _fetchState.value = GitHubFetchState.Success
            } catch (e: Exception) {
                _fetchState.value = GitHubFetchState.Error(e.localizedMessage ?: "Failed to load direct details.")
            }
        }
    }

    fun fetchGitHubProfile() {
        val user = _username.value
        val pat = _patToken.value
        if (user.isBlank()) {
            _fetchState.value = GitHubFetchState.Error("Username cannot be empty")
            return
        }

        viewModelScope.launch {
            _fetchState.value = GitHubFetchState.Loading
            try {
                repository.refreshGitHubData(user, pat)
                _fetchState.value = GitHubFetchState.Success
            } catch (e: Exception) {
                _fetchState.value = GitHubFetchState.Error(e.localizedMessage ?: "Failed to load GitHub data. Verify your username and internet connection.")
            }
        }
    }

    fun clearFetchState() {
        _fetchState.value = GitHubFetchState.Idle
    }

    fun clearAiState() {
        _aiState.value = AiOperationState.Idle
    }

    // Toggle repo visibility/resume inclusion
    fun toggleResumeSelection(repoId: Long, selected: Boolean) {
        viewModelScope.launch {
            repository.updateResumeSelection(repoId, selected)
        }
    }

    // Update custom settings
    fun savePortfolioConfig(config: PortfolioConfigEntity) {
        viewModelScope.launch {
            repository.updatePortfolioConfig(config)
        }
    }

    // Mock One-Click Deployment to GitHub Pages
    fun deployPortfolio(onSuccess: (String) -> Unit) {
        val user = _username.value
        val config = portfolioConfig.value ?: return
        viewModelScope.launch {
            _fetchState.value = GitHubFetchState.Loading
            kotlinx.coroutines.delay(2000) // Simulate build and deployment steps
            val deployedUrl = "https://${user.lowercase()}.github.io/portfolio"
            repository.updatePortfolioDeployed(user, deployedUrl)
            _fetchState.value = GitHubFetchState.Success
            onSuccess(deployedUrl)
        }
    }

    // Save Resume
    fun saveResume(resume: ResumeEntity, onSaved: () -> Unit) {
        viewModelScope.launch {
            repository.saveResume(resume)
            onSaved()
        }
    }

    // Delete Resume
    fun deleteResume(id: Long) {
        viewModelScope.launch {
            repository.deleteResume(id)
        }
    }

    // AI Feature: Write Professional Bio
    fun generateAiBio(name: String, bio: String, repos: List<RepositoryEntity>) {
        _aiState.value = AiOperationState.Loading
        viewModelScope.launch {
            val repoDetails = repos.take(4).joinToString("\n") { "- ${it.name}: ${it.description} (${it.language})" }
            val prompt = """
                Write a professional, compelling, and modern bio for a developer portfolio.
                Developer Name: $name
                Current Bio: $bio
                Key Projects:
                $repoDetails
                
                Please make it engaging, technical, and fit for a recruiter's first glance. Write it in 3 sentences, in the first person. Do not include any meta commentary.
            """.trimIndent()

            val result = GeminiClient.generate(prompt, "You are an expert tech career coach and resume writer.")
            if (result.startsWith("Error:") || result.startsWith("AI Generation failed:")) {
                _aiState.value = AiOperationState.Error(result)
            } else {
                _aiState.value = AiOperationState.Success(result)
            }
        }
    }

    // AI Feature: Improve Repository Description
    fun generateRepoDescription(repoId: Long, repoName: String, originalDesc: String, language: String) {
        _aiState.value = AiOperationState.Loading
        viewModelScope.launch {
            val prompt = """
                Rewrite this project's description to be highly descriptive, professional, and impact-oriented.
                Project Name: $repoName
                Current Description: $originalDesc
                Primary Tech Stack: $language
                
                Write a single, polished sentence that clearly states the problem, tech stack, and solution. No headers, no introductory text, no bullets.
            """.trimIndent()

            val result = GeminiClient.generate(prompt, "You are a professional GitHub project reviewer and tech copywriter.")
            if (result.startsWith("Error:") || result.startsWith("AI Generation failed:")) {
                _aiState.value = AiOperationState.Error(result)
            } else {
                repository.updateRepoAiDescription(repoId, result)
                _aiState.value = AiOperationState.Success(result)
            }
        }
    }

    // AI Feature: Suggest Skills to Showcase
    fun generateSkillSuggestions(repos: List<RepositoryEntity>) {
        _aiState.value = AiOperationState.Loading
        viewModelScope.launch {
            val repoNamesAndLangs = repos.joinToString(", ") { "${it.name} (${it.language})" }
            val prompt = """
                Based on this developer's active repositories:
                $repoNamesAndLangs
                
                Identify and suggest the top 6 core industry skills and tools they should feature in their resume or portfolio. Return them ONLY as a comma-separated list of simple, title-cased items (e.g. Kotlin, REST APIs, CI/CD, Material Design, Room Database, SQLite). Do not add bullet points, numbering, or introductory phrases.
            """.trimIndent()

            val result = GeminiClient.generate(prompt, "You are a senior hiring manager in software engineering.")
            if (result.startsWith("Error:") || result.startsWith("AI Generation failed:")) {
                _aiState.value = AiOperationState.Error(result)
            } else {
                _aiState.value = AiOperationState.Success(result)
            }
        }
    }

    // AI Feature: Deep Analysis of Code Repositories for Technical Summary & Skills Matrix
    fun generateTechnicalSummaryAndSkills(repos: List<RepositoryEntity>, bio: String) {
        _aiState.value = AiOperationState.Loading
        viewModelScope.launch {
            val repoSummary = repos.take(10).joinToString("\n") { repo ->
                "- ${repo.name} [Primary Tech: ${repo.language}]: ${repo.description} (${repo.stars} stars, ${repo.forks} forks)"
            }
            val prompt = """
                Perform a deep technical analysis of this software developer's code contributions and GitHub repositories:
                
                Developer Bio: $bio
                
                Repositories & Code Contributions:
                $repoSummary
                
                Based on these repository tech stacks, project descriptions, and contribution metrics, generate a comprehensive, executive-level 'Technical Summary' and 'Core Skills Matrix' for their developer portfolio and resume.
                
                Format as follows with clean Markdown headers:
                
                ### Technical Summary
                (Provide 2-3 impact-driven sentences detailing their core engineering strengths, primary domain expertise, software architecture capabilities, and practical strengths demonstrated in these projects.)
                
                ### Skills Matrix
                - **Languages**: (Extracted & inferred programming languages)
                - **Frameworks & Libraries**: (Core frameworks used in these repos)
                - **Architecture & Infrastructure**: (Design patterns, APIs, databases, CI/CD, and tools demonstrated)
                - **Domain Expertise**: (Key project areas like Android, Web, AI Integration, Cloud Services, etc.)
                
                Keep the tone professional, technical, and ready for recruiters and engineering managers. Do not include conversational filler or outer commentary.
            """.trimIndent()

            val result = GeminiClient.generate(prompt, "You are a Principal Tech Director and Engineering Hiring Lead.")
            if (result.startsWith("Error:") || result.startsWith("AI Generation failed:")) {
                _aiState.value = AiOperationState.Error(result)
            } else {
                _aiState.value = AiOperationState.Success(result)
            }
        }
    }

    // AI Feature: LinkedIn Profile Optimizer & Post Generator
    fun generateLinkedInProfileContent(repos: List<RepositoryEntity>, bio: String) {
        _aiState.value = AiOperationState.Loading
        viewModelScope.launch {
            val repoSummary = repos.take(8).joinToString("\n") { repo ->
                "- ${repo.name} [Tech: ${repo.language}]: ${repo.description} (${repo.stars} stars)"
            }
            val prompt = """
                You are a LinkedIn Personal Branding Specialist & Tech Career Strategist.
                Analyze this developer's GitHub background and repositories:
                
                Current Bio: $bio
                
                Top Repositories & Tech Stack:
                $repoSummary
                
                Create a high-impact LinkedIn optimization package for this developer:
                
                ### 🚀 LinkedIn Headline Option 1 (Punchy & Modern)
                (Under 220 characters with relevant tech keywords & developer impact)

                ### 💼 LinkedIn Headline Option 2 (Role & Industry Focused)
                (Under 220 characters)

                ### 📝 LinkedIn 'About' Summary
                (Write an engaging 3-paragraph first-person narrative highlighting their software journey, technical focus, key GitHub projects built, and what drives their engineering craft. Professional yet authentic.)

                ### 📢 LinkedIn Showcase Post Template
                (Write a viral, high-engagement LinkedIn post announcing their top projects / developer portfolio link to attract tech recruiters and engineering peers.)
                
                Do not include unnecessary conversational intros.
            """.trimIndent()

            val result = GeminiClient.generate(prompt, "You are a LinkedIn Developer Branding & Tech Hiring Consultant.")
            if (result.startsWith("Error:") || result.startsWith("AI Generation failed:")) {
                _aiState.value = AiOperationState.Error(result)
            } else {
                _aiState.value = AiOperationState.Success(result)
            }
        }
    }

    // AI Feature: Improve README.md content
    fun generateImprovedReadme(repoId: Long, repoName: String, description: String, language: String) {
        _aiState.value = AiOperationState.Loading
        viewModelScope.launch {
            val prompt = """
                Generate a highly professional, modern, and comprehensive README.md outline for a GitHub repository.
                Repository Name: $repoName
                Description: $description
                Tech Stack: $language
                
                Provide a clean, elegant README structure using standard markdown. Include:
                1. Beautiful title with description
                2. Key features (bullet points)
                3. Technologies used
                4. Getting started section (short CLI install and run code snippet)
                5. Contributing guideline
                
                Keep it concise but visually striking for prospective hirers. Do not write any outer wrapper or conversational introduction.
            """.trimIndent()

            val result = GeminiClient.generate(prompt, "You are an expert open-source maintainer and documentation writer.")
            if (result.startsWith("Error:") || result.startsWith("AI Generation failed:")) {
                _aiState.value = AiOperationState.Error(result)
            } else {
                repository.updateRepoImprovedReadme(repoId, result)
                _aiState.value = AiOperationState.Success(result)
            }
        }
    }

    // AI Feature: Generate Resume Bullet Points
    fun generateResumeBullets(repoName: String, description: String, language: String) {
        _aiState.value = AiOperationState.Loading
        viewModelScope.launch {
            val prompt = """
                Generate 3 ATS-friendly, professional, and impact-driven resume bullet points for a project built with $language.
                Project Name: $repoName
                Project Description: $description
                
                Each bullet point must follow the STAR format (Situation, Task, Action, Result) or Google's X-Y-Z formula ("Accomplished [X] as measured by [Y], by doing [Z]").
                Use active engineering verbs like "Designed", "Optimized", "Architected", or "Engineered". Include realistic quantitative estimations of performance boosts (e.g., "reducing latency by 20%", "improving load speed by 15%", or "streamlining queries").
                
                Return the 3 bullet points separated only by double newlines. Do not include numbering, markdown headings, or meta commentary.
            """.trimIndent()

            val result = GeminiClient.generate(prompt, "You are a professional ATS resume optimizer and engineering leader.")
            if (result.startsWith("Error:") || result.startsWith("AI Generation failed:")) {
                _aiState.value = AiOperationState.Error(result)
            } else {
                _aiState.value = AiOperationState.Success(result)
            }
        }
    }

    // AI Feature: LinkedIn Work Experience Extractor
    fun extractLinkedInExperienceFromText(
        inputText: String,
        onSuccess: (List<com.example.data.model.AtsWorkExperience>) -> Unit
    ) {
        _aiState.value = AiOperationState.Loading
        viewModelScope.launch {
            val prompt = """
                Extract work experiences from the following raw LinkedIn profile text / resume section:
                
                $inputText
                
                Format the output strictly as a JSON array of objects.
                Each object MUST have:
                - "company": string (Name of the company or organization)
                - "role": string (Job title / position)
                - "period": string (Date range, e.g., "Jan 2022 - Present" or "2021 - 2023")
                - "location": string (City/Country or "Remote" or "")
                - "description": string (Brief summary of key duties or team scope)
                - "bullets": array of strings (3 to 4 high-impact accomplishment bullets using strong action verbs and STAR methodology)
                
                Return ONLY valid JSON array without markdown backticks or explanations.
            """.trimIndent()

            val rawResult = GeminiClient.generate(prompt, "You are a professional ATS resume parser and LinkedIn data extraction specialist.")
            if (rawResult.startsWith("Error:") || rawResult.startsWith("AI Generation failed:")) {
                _aiState.value = AiOperationState.Error(rawResult)
            } else {
                try {
                    val cleanJson = rawResult.trim()
                        .removePrefix("```json")
                        .removePrefix("```")
                        .removeSuffix("```")
                        .trim()

                    val moshi = Moshi.Builder().build()
                    val type = Types.newParameterizedType(List::class.java, com.example.data.model.AtsWorkExperience::class.java)
                    val adapter = moshi.adapter<List<com.example.data.model.AtsWorkExperience>>(type)
                    val extracted = adapter.fromJson(cleanJson)
                    
                    if (extracted != null && extracted.isNotEmpty()) {
                        _aiState.value = AiOperationState.Success("Successfully extracted ${extracted.size} LinkedIn work experience items!")
                        onSuccess(extracted)
                    } else {
                        _aiState.value = AiOperationState.Error("Could not extract work experience items. Please check the text format.")
                    }
                } catch (e: Exception) {
                    _aiState.value = AiOperationState.Error("Failed to parse extracted experience: ${e.localizedMessage}")
                }
            }
        }
    }
}
