package com.example.data.api

import android.util.Base64
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

// Response Models
data class GitHubUserResponse(
    val login: String,
    val name: String?,
    val avatar_url: String,
    val bio: String?,
    val company: String?,
    val location: String?,
    val blog: String?,
    val public_repos: Int,
    val followers: Int,
    val following: Int
)

data class GitHubReadmeResponse(
    val name: String,
    val path: String,
    val sha: String,
    val size: Int,
    val content: String?,
    val encoding: String?
)

data class GitHubRepoResponse(
    val id: Long,
    val name: String,
    val description: String?,
    val html_url: String,
    val language: String?,
    val stargazers_count: Int,
    val forks_count: Int,
    val fork: Boolean
)

// GraphQL Models
data class GitHubGraphQLRequest(
    val query: String
)

data class GitHubGraphQLResponse(
    val data: GraphQLData?
)

data class GraphQLData(
    val user: GraphQLUser?
)

data class GraphQLUser(
    val pinnedItems: GraphQLPinnedItems?
)

data class GraphQLPinnedItems(
    val nodes: List<GraphQLPinnedNode>?
)

data class GraphQLPinnedNode(
    val name: String,
    val description: String?,
    val url: String?,
    val stargazerCount: Int?,
    val forkCount: Int?
)

interface GitHubApiService {
    @GET("users/{username}")
    suspend fun getUserProfile(
        @Path("username") username: String,
        @Header("Authorization") token: String? = null
    ): GitHubUserResponse

    @GET("users/{username}/repos")
    suspend fun getUserRepos(
        @Path("username") username: String,
        @Query("per_page") perPage: Int = 100,
        @Header("Authorization") token: String? = null
    ): List<GitHubRepoResponse>

    @GET("repos/{owner}/{repo}/readme")
    suspend fun getRepositoryReadme(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Header("Authorization") token: String? = null
    ): GitHubReadmeResponse

    @POST("graphql")
    suspend fun getPinnedRepos(
        @Body request: GitHubGraphQLRequest,
        @Header("Authorization") token: String
    ): GitHubGraphQLResponse
}

object GitHubClient {
    private const val BASE_URL = "https://api.github.com/"

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    val service: GitHubApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GitHubApiService::class.java)
    }

    fun decodeBase64(base64Str: String): String {
        return try {
            val cleanStr = base64Str.replace("\n", "").replace("\r", "")
            val bytes = Base64.decode(cleanStr, Base64.DEFAULT)
            String(bytes, Charsets.UTF_8)
        } catch (e: Exception) {
            ""
        }
    }

    suspend fun fetchUserFullDetails(username: String, patToken: String?): GitHubUserFullDetails {
        val authHeader = if (patToken.isNullOrBlank()) null else "token $patToken"
        
        // 1. Fetch user's basic profile information (includes bio)
        val profile = service.getUserProfile(username, authHeader)
        
        // 2. Fetch repositories to determine top repositories
        val repos = service.getUserRepos(username, 100, authHeader)
        val topRepos = repos.filter { !it.fork }
            .sortedByDescending { it.stargazers_count }
            .take(5)
            
        // 3. Fetch real pinned projects using GraphQL if token is authenticated
        val pinnedList = mutableListOf<GraphQLPinnedNode>()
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
                              description
                              url
                              stargazerCount
                              forkCount
                            }
                          }
                        }
                      }
                    }
                """.trimIndent()
                val graphqlResponse = service.getPinnedRepos(
                    GitHubGraphQLRequest(queryText),
                    bearerToken
                )
                graphqlResponse.data?.user?.pinnedItems?.nodes?.let { nodes ->
                    pinnedList.addAll(nodes)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        
        // Fallback for pinned projects if no pinned items found via GraphQL or if token is empty
        if (pinnedList.isEmpty()) {
            val fallbackPinned = repos.filter { !it.fork && it.stargazers_count > 2 }
                .take(6)
                .map {
                    GraphQLPinnedNode(
                        name = it.name,
                        description = it.description,
                        url = it.html_url,
                        stargazerCount = it.stargazers_count,
                        forkCount = it.forks_count
                    )
                }
            pinnedList.addAll(fallbackPinned)
        }

        // 4. Fetch README content of user's special profile repository (named exactly as username)
        var readmeText: String? = null
        try {
            val readmeResp = service.getRepositoryReadme(username, username, authHeader)
            if (!readmeResp.content.isNullOrBlank()) {
                readmeText = decodeBase64(readmeResp.content)
            }
        } catch (e: Exception) {
            // Fallback to top non-fork repository README if profile README doesn't exist or fails
            val fallbackRepo = topRepos.firstOrNull()?.name
            if (fallbackRepo != null) {
                try {
                    val readmeResp = service.getRepositoryReadme(username, fallbackRepo, authHeader)
                    if (!readmeResp.content.isNullOrBlank()) {
                        readmeText = decodeBase64(readmeResp.content)
                    }
                } catch (ex: Exception) {
                    ex.printStackTrace()
                }
            }
        }
        
        return GitHubUserFullDetails(
            username = username,
            name = profile.name,
            avatarUrl = profile.avatar_url,
            bio = profile.bio,
            company = profile.company,
            location = profile.location,
            blog = profile.blog,
            publicRepos = profile.public_repos,
            followers = profile.followers,
            following = profile.following,
            topRepositories = topRepos,
            pinnedProjects = pinnedList,
            readmeContent = readmeText
        )
    }
}

data class GitHubUserFullDetails(
    val username: String,
    val name: String?,
    val avatarUrl: String,
    val bio: String?,
    val company: String?,
    val location: String?,
    val blog: String?,
    val publicRepos: Int,
    val followers: Int,
    val following: Int,
    val topRepositories: List<GitHubRepoResponse>,
    val pinnedProjects: List<GraphQLPinnedNode>,
    val readmeContent: String?
)
