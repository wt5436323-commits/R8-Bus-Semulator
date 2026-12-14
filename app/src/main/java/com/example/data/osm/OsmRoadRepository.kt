package com.example.data.osm

import com.example.data.model.BangladeshRoute
import com.example.data.model.GeoPoint
import com.example.data.model.OsmChunkData
import com.example.data.model.OsmRoadSegment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Streams real OpenStreetMap highway geometry via the public Overpass API
 * for Bangladesh pilot regions, with proper attribution and cached pilot fallback.
 */
class OsmRoadRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    private val cache = mutableMapOf<String, OsmChunkData>()

    suspend fun loadRouteChunk(route: BangladeshRoute): OsmChunkData = withContext(Dispatchers.IO) {
        cache[route.id]?.let { return@withContext it }

        val minLat = route.waypoints.minOf { it.lat } - 0.008
        val maxLat = route.waypoints.maxOf { it.lat } + 0.008
        val minLon = route.waypoints.minOf { it.lon } - 0.008
        val maxLon = route.waypoints.maxOf { it.lon } + 0.008

        val query = """
            [out:json][timeout:6];
            way["highway"~"motorway|trunk|primary|secondary"]($minLat,$minLon,$maxLat,$maxLon);
            out geom 24;
        """.trimIndent()

        val liveData = try {
            val encoded = "data=" + URLEncoder.encode(query, "UTF-8")
            val req = Request.Builder()
                .url("https://overpass-api.de/api/interpreter")
                .header("User-Agent", "R8BangladeshBusSimulator/1.0")
                .post(encoded.toRequestBody("application/x-www-form-urlencoded".toMediaType()))
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string() ?: return@use null
                parseOverpassJson(route.id, body)
            }
        } catch (_: Exception) {
            null
        }

        val resolved = if (liveData != null && liveData.segments.isNotEmpty()) {
            liveData
        } else {
            buildPilotFallbackChunk(route)
        }
        cache[route.id] = resolved
        resolved
    }

    private fun parseOverpassJson(routeId: String, jsonText: String): OsmChunkData {
        val root = JSONObject(jsonText)
        val elements = root.optJSONArray("elements")
        val segments = mutableListOf<OsmRoadSegment>()
        if (elements != null) {
            for (i in 0 until minOf(elements.length(), 28)) {
                val el = elements.optJSONObject(i) ?: continue
                if (el.optString("type") != "way") continue
                val id = el.optLong("id", i.toLong())
                val tags = el.optJSONObject("tags")
                val name = tags?.optString("name").orEmpty().ifBlank {
                    tags?.optString("ref").orEmpty().ifBlank { "Bangladesh Highway" }
                }
                val highwayType = tags?.optString("highway").orEmpty().ifBlank { "primary" }
                val isBridge = tags?.optString("bridge") == "yes"
                val geom = el.optJSONArray("geometry") ?: continue
                val pts = mutableListOf<GeoPoint>()
                for (j in 0 until geom.length()) {
                    val g = geom.optJSONObject(j) ?: continue
                    pts.add(GeoPoint(g.optDouble("lat"), g.optDouble("lon")))
                }
                if (pts.size >= 2) {
                    segments.add(OsmRoadSegment(id, name, highwayType, isBridge, pts))
                }
            }
        }
        return OsmChunkData(
            routeId = routeId,
            sourceLabel = "Live OSM Overpass © OpenStreetMap",
            isLiveOsm = segments.isNotEmpty(),
            segments = segments,
            chunkCount = maxOf(1, segments.size)
        )
    }

    private fun buildPilotFallbackChunk(route: BangladeshRoute): OsmChunkData {
        val seg = OsmRoadSegment(
            id = route.id.hashCode().toLong(),
            name = "${route.nameEn} (${route.highwayCode})",
            highwayType = "trunk",
            isBridge = route.bridgeRanges.isNotEmpty(),
            points = route.waypoints
        )
        return OsmChunkData(
            routeId = route.id,
            sourceLabel = "Pilot OSM Cache • © OpenStreetMap",
            isLiveOsm = false,
            segments = listOf(seg),
            chunkCount = route.waypoints.size
        )
    }
}
