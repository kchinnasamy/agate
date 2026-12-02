package com.lazydevs.gravel.store

import com.lazydevs.gravel.apps.LockerAppKind
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URLEncoder

/**
 * URL builders and parsers for the Pebble appstore API (served by Rebble and Core Devices) and
 * its Algolia search index. Pure functions over JSON text so they are unit-testable.
 */
object StoreApi {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun homeUrl(source: StoreSource, kind: LockerAppKind, hardware: String?): String =
        "${source.feedUrl}/v1/home/${if (kind == LockerAppKind.Watchface) "faces" else "apps"}" + query(hardware)

    fun appUrl(source: StoreSource, id: String, hardware: String?): String = "${source.feedUrl}/v1/apps/id/$id" + query(hardware)

    /** Lookup by the app's UUID (the id a watch knows); only the Core feed answers it today. */
    fun appByUuidUrl(source: StoreSource, uuid: String, hardware: String?): String = "${source.feedUrl}/v1/apps/uuid/$uuid" + query(hardware)

    private fun query(hardware: String?) = "?platform=android&filter_hardware=true" + (hardware?.let { "&hardware=$it" } ?: "")

    /** Collection links come back relative to the API host ("/api/v1/apps/collection/..."). */
    fun absolute(source: StoreSource, link: String): String {
        if (link.startsWith("http")) return link
        val host = source.feedUrl.removeSuffix("/api")
        return host + (if (link.startsWith("/")) link else "/$link")
    }

    fun parseHome(text: String, source: StoreSource): StoreHome {
        val root = json.parseToJsonElement(text).jsonObject
        val apps = root["applications"]?.jsonArray.orEmpty().mapNotNull { runCatching { parseApp(it.jsonObject) }.getOrNull() }
        val byId = apps.associateBy { it.id }
        val collections = root["collections"]?.jsonArray.orEmpty().mapNotNull { el ->
            val c = el.jsonObject
            val name = c.str("name") ?: return@mapNotNull null
            val ids = c["application_ids"]?.jsonArray.orEmpty().mapNotNull { it.jsonPrimitive.contentOrNull() }
            val more = c["links"]?.jsonObject?.str("apps")?.let { absolute(source, it) }
            StoreCollection(name, c.str("slug") ?: name, ids.mapNotNull(byId::get), more)
        }.filter { it.apps.isNotEmpty() }
        return StoreHome(collections)
    }

    fun parsePage(text: String): StorePage {
        val root = json.parseToJsonElement(text).jsonObject
        val apps = root["data"]?.jsonArray.orEmpty().mapNotNull { runCatching { parseApp(it.jsonObject) }.getOrNull() }
        val next = root["links"]?.jsonObject?.str("nextPage")
        return StorePage(apps, next)
    }

    fun parseAppById(text: String): StoreApp? = parsePage(text).apps.firstOrNull()

    data class SearchRequest(val url: String, val headers: Map<String, String>, val body: String)

    fun searchRequest(source: StoreSource, query: String, kind: LockerAppKind?, hardware: String?, limit: Int = 30): SearchRequest {
        val tags = buildList {
            hardware?.let { add("""["$it"]""") }
            kind?.let { add("""["${if (it == LockerAppKind.Watchface) "watchface" else "watchapp"}"]""") }
        }
        val params = buildString {
            append("query=").append(URLEncoder.encode(query, "UTF-8"))
            append("&hitsPerPage=").append(limit)
            if (tags.isNotEmpty()) append("&tagFilters=").append(URLEncoder.encode("[${tags.joinToString(",")}]", "UTF-8"))
        }
        return SearchRequest(
            url = "https://${source.algoliaAppId}-dsn.algolia.net/1/indexes/${source.algoliaIndex}/query",
            headers = mapOf("X-Algolia-API-Key" to source.algoliaKey, "X-Algolia-Application-Id" to source.algoliaAppId),
            body = """{"params":"$params"}""",
        )
    }

    fun parseSearch(text: String): List<StoreApp> {
        val root = json.parseToJsonElement(text).jsonObject
        return root["hits"]?.jsonArray.orEmpty().mapNotNull { runCatching { parseApp(it.jsonObject) }.getOrNull() }
    }

    /** Both the feed and the search index describe an app, with slightly different image shapes. */
    fun parseApp(o: JsonObject): StoreApp {
        val compat = o["compatibility"]?.jsonObject.orEmpty()
        return StoreApp(
            id = o.str("id") ?: o.str("objectID") ?: error("no id"),
            uuid = o.str("uuid").orEmpty(),
            title = o.str("title") ?: error("no title"),
            author = o.str("author").orEmpty(),
            kind = if (o.str("type") == "watchface") LockerAppKind.Watchface else LockerAppKind.Watchapp,
            iconUrl = image(o["icon_image"]),
            listImageUrl = image(o["list_image"]) ?: image(o["icon_image"]),
            screenshots = o["screenshot_images"]?.let { el -> (el as? JsonArray)?.mapNotNull { image(it) } }.orEmpty(),
            hearts = o["hearts"]?.jsonPrimitive?.contentOrNull()?.toDoubleOrNull()?.toInt() ?: 0,
            description = o.str("description").orEmpty(),
            category = o.str("category").orEmpty(),
            pbwUrl = o["latest_release"]?.let { it as? JsonObject }?.str("pbw_file"),
            version = o["latest_release"]?.let { it as? JsonObject }?.str("version"),
            platforms = compat.filter { (k, v) ->
                k !in setOf("ios", "android") && (v as? JsonObject)?.get("supported")?.jsonPrimitive?.booleanOrNull == true
            }.keys,
        )
    }

    /** A URL string, or a size-keyed map such as {"80x80": url, "144x144": url}: take the largest. */
    private fun image(el: JsonElement?): String? = when (el) {
        null -> null
        is JsonPrimitive -> el.contentOrNull()?.takeIf { it.isNotBlank() }
        is JsonObject -> el.entries
            .mapNotNull { (k, v) -> v.jsonPrimitive.contentOrNull()?.takeIf { it.isNotBlank() }?.let { k.substringBefore('x').toIntOrNull() to it } }
            .maxByOrNull { it.first ?: 0 }?.second
        else -> null
    }

    private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull()
    private fun JsonPrimitive.contentOrNull(): String? = if (this is kotlinx.serialization.json.JsonNull) null else content
}
