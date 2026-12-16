package com.nuvio.app.features.mediaservers

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

internal object MediaServerClient {
    private val http = HttpClient()
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun authenticate(
        type: MediaServerType,
        serverUrl: String,
        username: String,
        passwordOrToken: String,
    ): Result<MediaServerConnection> = runCatching {
        val baseUrl = serverUrl.trim().trimEnd('/')
        require(baseUrl.startsWith("http://") || baseUrl.startsWith("https://")) {
            "Server URL must start with http:// or https://"
        }
        when (type) {
            MediaServerType.JELLYFIN, MediaServerType.EMBY -> {
                if (username.isBlank() && passwordOrToken.isNotBlank()) {
                    // API key / token login
                    val infoResp = http.get("$baseUrl/System/Info") {
                        header("X-Emby-Token", passwordOrToken.trim())
                    }
                    check(infoResp.status.isSuccess()) { "Auth failed (${infoResp.status.value})" }
                    MediaServerConnection(
                        id = "${type.name.lowercase()}-${baseUrl.hashCode()}",
                        type = type,
                        name = type.displayName,
                        serverUrl = baseUrl,
                        accessToken = passwordOrToken.trim(),
                    )
                } else {
                    val authHeader = "MediaBrowser Client=\"Flixio\", Device=\"Mobile\", DeviceId=\"flixio-kmp\", Version=\"1.0.0\""
                    val payload = """{"Username":${jsonString(username.trim())},"Pw":${jsonString(passwordOrToken)}}"""
                    val resp = http.post("$baseUrl/Users/AuthenticateByName") {
                        header("X-Emby-Authorization", authHeader)
                        contentType(ContentType.Application.Json)
                        setBody(payload)
                    }
                    check(resp.status.isSuccess()) { "Login failed (${resp.status.value})" }
                    val root = json.parseToJsonElement(resp.bodyAsText()).jsonObject
                    val token = root["AccessToken"]?.jsonPrimitive?.content.orEmpty()
                    val userId = root["User"]?.jsonObject?.get("Id")?.jsonPrimitive?.content
                    check(token.isNotBlank()) { "Missing AccessToken from server" }
                    MediaServerConnection(
                        id = "${type.name.lowercase()}-${baseUrl.hashCode()}-${userId.orEmpty()}",
                        type = type,
                        name = type.displayName,
                        serverUrl = baseUrl,
                        accessToken = token,
                        userId = userId,
                        username = username.trim().ifBlank { null },
                    )
                }
            }
            MediaServerType.PLEX -> {
                val token = passwordOrToken.trim()
                require(token.isNotBlank()) { "Plex requires an X-Plex-Token" }
                val resp = http.get("$baseUrl/library/sections") {
                    header("X-Plex-Token", token)
                    header("Accept", "application/json")
                }
                check(resp.status.isSuccess()) { "Plex auth failed (${resp.status.value})" }
                MediaServerConnection(
                    id = "plex-${baseUrl.hashCode()}",
                    type = type,
                    name = "Plex Media Server",
                    serverUrl = baseUrl,
                    accessToken = token,
                    username = username.trim().ifBlank { null },
                )
            }
            MediaServerType.SILO -> {
                val token = passwordOrToken.trim()
                val resp = http.get("$baseUrl/api/health") {
                    if (token.isNotBlank()) header("Authorization", "Bearer $token")
                }
                check(resp.status.isSuccess()) { "Silo connection failed (${resp.status.value})" }
                MediaServerConnection(
                    id = "silo-${baseUrl.hashCode()}",
                    type = type,
                    name = "Silo",
                    serverUrl = baseUrl,
                    accessToken = token,
                    username = username.trim().ifBlank { null },
                )
            }
        }
    }

    suspend fun fetchLibraryItems(connection: MediaServerConnection): Result<List<MediaServerLibraryItem>> = runCatching {
        val baseUrl = connection.serverUrl.trimEnd('/')
        when (connection.type) {
            MediaServerType.JELLYFIN, MediaServerType.EMBY -> {
                val userId = connection.userId
                val endpoint = if (!userId.isNullOrBlank()) {
                    "$baseUrl/Users/$userId/Items?Recursive=true&IncludeItemTypes=Movie,Series&Fields=Overview&Limit=100"
                } else {
                    "$baseUrl/Items?Recursive=true&IncludeItemTypes=Movie,Series&Fields=Overview&Limit=100"
                }
                val resp = http.get(endpoint) {
                    header("X-Emby-Token", connection.accessToken)
                }
                check(resp.status.isSuccess()) { "Failed to load items (${resp.status.value})" }
                val items = json.parseToJsonElement(resp.bodyAsText()).jsonObject["Items"]?.jsonArray ?: JsonArray(emptyList())
                items.mapNotNull { el ->
                    val obj = el.jsonObject
                    val id = obj["Id"]?.jsonPrimitive?.content ?: return@mapNotNull null
                    val title = obj["Name"]?.jsonPrimitive?.content ?: return@mapNotNull null
                    val rawType = obj["Type"]?.jsonPrimitive?.content?.lowercase() ?: "movie"
                    val userData = obj["UserData"]?.jsonObject
                    val played = userData?.get("Played")?.jsonPrimitive?.booleanOrNull ?: false
                    val ticks = userData?.get("PlaybackPositionTicks")?.jsonPrimitive?.longOrNull ?: 0L
                    MediaServerLibraryItem(
                        id = id,
                        serverId = connection.id,
                        serverType = connection.type,
                        title = title,
                        type = if (rawType == "series") "series" else "movie",
                        posterUrl = "$baseUrl/Items/$id/Images/Primary?maxHeight=480&api_key=${connection.accessToken}",
                        backdropUrl = "$baseUrl/Items/$id/Images/Backdrop?maxWidth=1280&api_key=${connection.accessToken}",
                        year = obj["ProductionYear"]?.jsonPrimitive?.content,
                        overview = obj["Overview"]?.jsonPrimitive?.content,
                        streamUrl = if (rawType != "series") "$baseUrl/Videos/$id/stream?Static=true&api_key=${connection.accessToken}" else null,
                        played = played,
                        resumePositionMs = ticks / 10_000L,
                    )
                }
            }
            MediaServerType.PLEX -> {
                val sectionsResp = http.get("$baseUrl/library/sections") {
                    header("X-Plex-Token", connection.accessToken)
                    header("Accept", "application/json")
                }
                check(sectionsResp.status.isSuccess()) { "Plex sections failed (${sectionsResp.status.value})" }
                val container = json.parseToJsonElement(sectionsResp.bodyAsText()).jsonObject["MediaContainer"]?.jsonObject
                val dirs = container?.get("Directory")?.jsonArray ?: JsonArray(emptyList())
                val results = mutableListOf<MediaServerLibraryItem>()
                for (dir in dirs.take(4)) {
                    val key = dir.jsonObject["key"]?.jsonPrimitive?.content ?: continue
                    val itemsResp = http.get("$baseUrl/library/sections/$key/all?X-Plex-Container-Size=50") {
                        header("X-Plex-Token", connection.accessToken)
                        header("Accept", "application/json")
                    }
                    if (!itemsResp.status.isSuccess()) continue
                    val metadata = json.parseToJsonElement(itemsResp.bodyAsText())
                        .jsonObject["MediaContainer"]?.jsonObject
                        ?.get("Metadata")?.jsonArray ?: continue
                    for (entry in metadata) {
                        val obj = entry.jsonObject
                        val ratingKey = obj["ratingKey"]?.jsonPrimitive?.content ?: continue
                        val title = obj["title"]?.jsonPrimitive?.content ?: continue
                        val rawType = obj["type"]?.jsonPrimitive?.content?.lowercase() ?: "movie"
                        val thumb = obj["thumb"]?.jsonPrimitive?.content
                        val art = obj["art"]?.jsonPrimitive?.content
                        val partKey = obj["Media"]?.jsonArray?.firstOrNull()?.jsonObject
                            ?.get("Part")?.jsonArray?.firstOrNull()?.jsonObject
                            ?.get("key")?.jsonPrimitive?.content
                        results += MediaServerLibraryItem(
                            id = ratingKey,
                            serverId = connection.id,
                            serverType = MediaServerType.PLEX,
                            title = title,
                            type = if (rawType == "show") "series" else "movie",
                            posterUrl = thumb?.let { "$baseUrl$it?X-Plex-Token=${connection.accessToken}" },
                            backdropUrl = art?.let { "$baseUrl$it?X-Plex-Token=${connection.accessToken}" },
                            year = obj["year"]?.jsonPrimitive?.content,
                            overview = obj["summary"]?.jsonPrimitive?.content,
                            streamUrl = partKey?.let { "$baseUrl$it?X-Plex-Token=${connection.accessToken}" },
                            played = (obj["viewCount"]?.jsonPrimitive?.longOrNull ?: 0L) > 0L,
                            resumePositionMs = obj["viewOffset"]?.jsonPrimitive?.longOrNull ?: 0L,
                        )
                    }
                }
                results
            }
            MediaServerType.SILO -> {
                val resp = http.get("$baseUrl/api/library") {
                    if (connection.accessToken.isNotBlank()) {
                        header("Authorization", "Bearer ${connection.accessToken}")
                    }
                }
                check(resp.status.isSuccess()) { "Silo library failed (${resp.status.value})" }
                val arr = json.parseToJsonElement(resp.bodyAsText()).jsonArray
                arr.mapNotNull { el ->
                    val obj = el.jsonObject
                    val id = obj["id"]?.jsonPrimitive?.content ?: return@mapNotNull null
                    val title = obj["title"]?.jsonPrimitive?.content ?: return@mapNotNull null
                    MediaServerLibraryItem(
                        id = id,
                        serverId = connection.id,
                        serverType = MediaServerType.SILO,
                        title = title,
                        type = obj["type"]?.jsonPrimitive?.content ?: "movie",
                        posterUrl = obj["posterUrl"]?.jsonPrimitive?.content,
                        backdropUrl = obj["backdropUrl"]?.jsonPrimitive?.content,
                        year = obj["year"]?.jsonPrimitive?.content,
                        overview = obj["overview"]?.jsonPrimitive?.content,
                        streamUrl = "$baseUrl/api/stream/$id",
                    )
                }
            }
        }
    }

    private fun jsonString(value: String): String =
        "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
}
