package com.example.data.model

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.example.data.database.GitHubProfileEntity
import com.example.data.database.RepositoryEntity

@JsonClass(generateAdapter = true)
data class AtsPersonalInfo(
    val name: String,
    val email: String,
    val phone: String,
    val linkedin: String,
    val website: String,
    val location: String
)

@JsonClass(generateAdapter = true)
data class AtsProject(
    val name: String,
    val primaryLanguage: String,
    val repositoryUrl: String,
    val description: String,
    val bullets: List<String>
)

@JsonClass(generateAdapter = true)
data class AtsWorkExperience(
    val company: String,
    val role: String,
    val period: String,
    val location: String = "",
    val description: String = "",
    val bullets: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AtsResume(
    val title: String,
    val personalInfo: AtsPersonalInfo,
    val summary: String,
    val skills: List<String>,
    val projects: List<AtsProject>,
    val workExperiences: List<AtsWorkExperience> = emptyList()
)

object AtsResumeParser {
    private val moshi = Moshi.Builder().build()

    /**
     * Parses the fetched GitHub data and formats it into an ATS-friendly JSON structure.
     */
    fun parseToAtsResume(
        profile: GitHubProfileEntity,
        repositories: List<RepositoryEntity>,
        email: String,
        phone: String,
        linkedin: String,
        website: String,
        customBio: String,
        customBullets: Map<Long, List<String>>,
        workExperiences: List<AtsWorkExperience> = emptyList()
    ): AtsResume {
        // 1. Gather all unique languages as skills
        val languages = repositories.map { it.language }
            .filter { it.isNotBlank() }
            .distinct()
        
        // Try parsing database profile language JSON if available to augment skills
        val parsedProfileLanguages = try {
            val type = Types.newParameterizedType(Map::class.java, String::class.java, java.lang.Integer::class.java)
            val adapter = moshi.adapter<Map<String, Int>>(type)
            adapter.fromJson(profile.languagesJson)?.keys?.toList() ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
        
        val skills = (languages + parsedProfileLanguages)
            .distinct()
            .filter { it != "Unknown" && it.isNotBlank() }

        // 2. Map repositories to ATS Projects
        val projects = repositories.map { repo ->
            val bullets = customBullets[repo.id] 
                ?: if (repo.description.isNotBlank()) listOf(repo.description) else emptyList()
            
            AtsProject(
                name = repo.name,
                primaryLanguage = repo.language,
                repositoryUrl = repo.htmlUrl,
                description = repo.description,
                bullets = bullets
            )
        }

        return AtsResume(
            title = profile.name + " - ATS Technical Resume",
            personalInfo = AtsPersonalInfo(
                name = profile.name,
                email = email,
                phone = phone,
                linkedin = linkedin,
                website = website,
                location = profile.location.ifBlank { "Remote" }
            ),
            summary = customBio.ifBlank { profile.bio },
            skills = skills,
            projects = projects,
            workExperiences = workExperiences
        )
    }

    /**
     * Serializes the AtsResume object to a formatted JSON string.
     */
    fun toJson(resume: AtsResume): String {
        val adapter = moshi.adapter(AtsResume::class.java).indent("  ")
        return adapter.toJson(resume)
    }

    fun workExperiencesToJson(list: List<AtsWorkExperience>): String {
        val type = com.squareup.moshi.Types.newParameterizedType(List::class.java, AtsWorkExperience::class.java)
        return moshi.adapter<List<AtsWorkExperience>>(type).toJson(list)
    }

    fun workExperiencesFromJson(json: String): List<AtsWorkExperience> {
        if (json.isBlank()) return emptyList()
        return try {
            val type = com.squareup.moshi.Types.newParameterizedType(List::class.java, AtsWorkExperience::class.java)
            moshi.adapter<List<AtsWorkExperience>>(type).fromJson(json) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    /**
     * Deserializes an AtsResume object from JSON.
     */
    fun fromJson(json: String): AtsResume? {
        return try {
            val adapter = moshi.adapter(AtsResume::class.java)
            adapter.fromJson(json)
        } catch (e: Exception) {
            null
        }
    }
}
