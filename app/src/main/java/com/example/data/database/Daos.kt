package com.example.data.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface GitHubProfileDao {
    @Query("SELECT * FROM github_profiles WHERE username = :username LIMIT 1")
    fun getProfile(username: String): Flow<GitHubProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: GitHubProfileEntity)

    @Query("DELETE FROM github_profiles WHERE username = :username")
    suspend fun deleteProfile(username: String)
}

@Dao
interface RepositoryDao {
    @Query("SELECT * FROM repositories WHERE ownerUsername = :username ORDER BY isPinned DESC, stars DESC")
    fun getRepositories(username: String): Flow<List<RepositoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRepositories(repositories: List<RepositoryEntity>)

    @Query("UPDATE repositories SET isSelectedForResume = :selected WHERE id = :id")
    suspend fun updateResumeSelection(id: Long, selected: Boolean)

    @Query("UPDATE repositories SET aiDescription = :desc WHERE id = :id")
    suspend fun updateAiDescription(id: Long, desc: String)

    @Query("UPDATE repositories SET improvedReadme = :readme WHERE id = :id")
    suspend fun updateImprovedReadme(id: Long, readme: String)

    @Query("DELETE FROM repositories WHERE ownerUsername = :username")
    suspend fun deleteRepositoriesForUser(username: String)
}

@Dao
interface PortfolioConfigDao {
    @Query("SELECT * FROM portfolio_configs WHERE username = :username LIMIT 1")
    fun getConfig(username: String): Flow<PortfolioConfigEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConfig(config: PortfolioConfigEntity)

    @Query("UPDATE portfolio_configs SET templateName = :template, isDarkMode = :darkMode, customDomain = :domain, seoTitle = :seoTitle, seoDescription = :seoDesc, seoKeywords = :seoKeywords, customBio = :bio, showContributionGraph = :showGraph WHERE username = :username")
    suspend fun updateConfig(
        username: String,
        template: String,
        darkMode: Boolean,
        domain: String,
        seoTitle: String,
        seoDesc: String,
        seoKeywords: String,
        bio: String,
        showGraph: Boolean
    )

    @Query("UPDATE portfolio_configs SET deployedUrl = :url, lastDeployed = :timestamp WHERE username = :username")
    suspend fun updateDeployedStatus(username: String, url: String, timestamp: Long)
}

@Dao
interface ResumeDao {
    @Query("SELECT * FROM resumes ORDER BY lastModified DESC")
    fun getAllResumes(): Flow<List<ResumeEntity>>

    @Query("SELECT * FROM resumes WHERE id = :id LIMIT 1")
    suspend fun getResumeById(id: Long): ResumeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResume(resume: ResumeEntity): Long

    @Query("DELETE FROM resumes WHERE id = :id")
    suspend fun deleteResume(id: Long)
}

@Dao
interface AnalyticsDao {
    @Query("SELECT * FROM analytics_data ORDER BY dateStr ASC")
    fun getAnalytics(): Flow<List<AnalyticsEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnalytics(data: List<AnalyticsEntity>)
}
