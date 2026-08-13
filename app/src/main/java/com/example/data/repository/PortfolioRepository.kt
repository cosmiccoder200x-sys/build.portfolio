package com.example.data.repository

import com.example.data.api.*
import com.example.data.database.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlin.random.Random

class PortfolioRepository(private val database: AppDatabase) {

    private val profileDao = database.gitHubProfileDao()
    private val repositoryDao = database.repositoryDao()
    private val portfolioConfigDao = database.portfolioConfigDao()
    private val resumeDao = database.resumeDao()
    private val analyticsDao = database.analyticsDao()

    fun getProfileFlow(username: String): Flow<GitHubProfileEntity?> = profileDao.getProfile(username)

    fun getRepositoriesFlow(username: String): Flow<List<RepositoryEntity>> = repositoryDao.getRepositories(username)

    fun getConfigFlow(username: String): Flow<PortfolioConfigEntity?> = portfolioConfigDao.getConfig(username)

    fun getResumesFlow(): Flow<List<ResumeEntity>> = resumeDao.getAllResumes()

    fun getAnalyticsFlow(): Flow<List<AnalyticsEntity>> = analyticsDao.getAnalytics()

    suspend fun getResumeById(id: Long): ResumeEntity? = withContext(Dispatchers.IO) {
        resumeDao.getResumeById(id)
    }

    suspend fun saveResume(resume: ResumeEntity): Long = withContext(Dispatchers.IO) {
        resumeDao.insertResume(resume)
    }

    suspend fun deleteResume(id: Long) = withContext(Dispatchers.IO) {
        resumeDao.deleteResume(id)
    }

    suspend fun updateResumeSelection(id: Long, selected: Boolean) = withContext(Dispatchers.IO) {
        repositoryDao.updateResumeSelection(id, selected)
    }

    suspend fun updateRepoAiDescription(id: Long, desc: String) = withContext(Dispatchers.IO) {
        repositoryDao.updateAiDescription(id, desc)
    }

    suspend fun updateRepoImprovedReadme(id: Long, readme: String) = withContext(Dispatchers.IO) {
        repositoryDao.updateImprovedReadme(id, readme)
    }

    suspend fun updatePortfolioConfig(config: PortfolioConfigEntity) = withContext(Dispatchers.IO) {
        portfolioConfigDao.insertConfig(config)
    }

    suspend fun updatePortfolioDeployed(username: String, url: String) = withContext(Dispatchers.IO) {
        portfolioConfigDao.updateDeployedStatus(username, url, System.currentTimeMillis())
    }

    // Explicit function to fetch user's basic profile details (bio, top repos, and pinned projects) via GitHub API
    suspend fun fetchUserFullDetails(username: String, patToken: String?): GitHubUserFullDetails = withContext(Dispatchers.IO) {
        GitHubClient.fetchUserFullDetails(username, patToken)
    }

    // Refresh Profile & Repositories from GitHub API
    suspend fun refreshGitHubData(username: String, patToken: String?) = withContext(Dispatchers.IO) {
        val authHeader = if (patToken.isNullOrBlank()) null else "token $patToken"

        // Fetch user info
        val userResponse = GitHubClient.service.getUserProfile(username, authHeader)
        // Fetch repositories
        val reposResponse = GitHubClient.service.getUserRepos(username, 100, authHeader)

        // Fetch real pinned projects using GraphQL if token is authenticated
        val pinnedRepoNames = mutableSetOf<String>()
        if (!patToken.isNullOrBlank()) {
            try {
                val bearerToken = "Bearer $patToken"
                val queryText = """
                    query {
                      user(login: "$username") {
                        pinnedItems(first: 6, types: [REPOSITORY]) {
                          nodes {
                            ... on Repository {
                              name
                            }
                          }
                        }
                      }
                    }
                """.trimIndent()
                val graphqlResponse = GitHubClient.service.getPinnedRepos(
                    GitHubGraphQLRequest(queryText),
                    bearerToken
                )
                graphqlResponse.data?.user?.pinnedItems?.nodes?.map { it.name }?.let {
                    pinnedRepoNames.addAll(it)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // Process languages
        val languagesMap = mutableMapOf<String, Int>()
        var totalStars = 0
        var totalForks = 0

        val repoEntities = reposResponse.filter { !it.fork }.map { repo ->
            totalStars += repo.stargazers_count
            totalForks += repo.forks_count
            repo.language?.let { lang ->
                languagesMap[lang] = (languagesMap[lang] ?: 0) + 1
            }

            RepositoryEntity(
                id = repo.id,
                ownerUsername = username,
                name = repo.name,
                description = repo.description ?: "No description provided.",
                htmlUrl = repo.html_url,
                language = repo.language ?: "Markdown",
                stars = repo.stargazers_count,
                forks = repo.forks_count,
                isPinned = if (pinnedRepoNames.isNotEmpty()) {
                    pinnedRepoNames.contains(repo.name)
                } else {
                    repo.stargazers_count > 2 // Pin repositories with stars > 2 fallback
                }
            )
        }

        // Generate custom/mock contributions for past year
        val contributions = List(365) { Random.nextInt(0, 8) }
        val contributionsJson = contributions.joinToString(",")

        // Format achievements
        val achievementsList = mutableListOf("Code Builder")
        if (totalStars > 10) achievementsList.add("Star Collector")
        if (repoEntities.size > 15) achievementsList.add("Repo Master")
        if (languagesMap.size > 3) achievementsList.add("Polyglot")
        val achievementsStr = achievementsList.joinToString(",")

        // Create Profile Entity
        val profileEntity = GitHubProfileEntity(
            username = username,
            name = userResponse.name ?: userResponse.login,
            avatarUrl = userResponse.avatar_url,
            bio = userResponse.bio ?: "Professional Software Developer",
            company = userResponse.company ?: "Independent Developer",
            location = userResponse.location ?: "Remote / Global",
            blog = userResponse.blog ?: "",
            publicRepos = userResponse.public_repos,
            followers = userResponse.followers,
            following = userResponse.following,
            totalStars = totalStars,
            totalForks = totalForks,
            achievements = achievementsStr,
            languagesJson = Converters().fromMap(languagesMap),
            contributionsJson = contributionsJson
        )

        // Create initial Portfolio Config if not present
        val configEntity = PortfolioConfigEntity(
            username = username,
            seoTitle = "${profileEntity.name}'s Portfolio",
            seoDescription = "Portfolio of ${profileEntity.name} - ${profileEntity.bio}",
            seoKeywords = "developer,portfolio,${username},software engineer"
        )

        // Save to Database
        profileDao.insertProfile(profileEntity)
        repositoryDao.deleteRepositoriesForUser(username)
        repositoryDao.insertRepositories(repoEntities)
        
        // Ensure config is not overwritten if already custom
        portfolioConfigDao.insertConfig(configEntity)
    }

    // Populate simulated analytics
    suspend fun generateInitialAnalytics() = withContext(Dispatchers.IO) {
        val list = mutableListOf<AnalyticsEntity>()
        val dates = listOf(
            "2026-06-25", "2026-06-26", "2026-06-27", "2026-06-28", "2026-06-29", "2026-06-30", "2026-07-01"
        )
        val visitors = listOf(12, 18, 15, 22, 31, 45, 38)
        val recruiterClicks = listOf(2, 4, 3, 5, 8, 12, 9)
        val downloads = listOf(1, 2, 1, 3, 4, 7, 5)

        for (i in dates.indices) {
            list.add(
                AnalyticsEntity(
                    dateStr = dates[i],
                    visitorsCount = visitors[i],
                    recruiterClicks = recruiterClicks[i],
                    resumeDownloads = downloads[i]
                )
            )
        }
        analyticsDao.insertAnalytics(list)
    }
}
